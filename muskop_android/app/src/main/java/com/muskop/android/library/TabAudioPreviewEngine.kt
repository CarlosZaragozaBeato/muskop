package com.muskop.android.library

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.muskop.session.TabPlaybackPlan
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream

internal sealed interface TabPreviewState {
    data object Idle : TabPreviewState
    data object Preparing : TabPreviewState
    data class Playing(val truncated: Boolean) : TabPreviewState
    data class Paused(val truncated: Boolean) : TabPreviewState
    data class Completed(val truncated: Boolean) : TabPreviewState
    data class Error(val message: String) : TabPreviewState
}

internal class TabAudioPreviewEngine(
    context: Context,
    private val onState: (TabPreviewState) -> Unit,
) {
    private val cacheDir = context.cacheDir
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        mainHandler.post {
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> player?.setVolume(0.25f, 0.25f)
                AudioManager.AUDIOFOCUS_GAIN -> player?.setVolume(1f, 1f)
            }
        }
    }
    private val focusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(focusListener)
            .build()
    } else null

    @Volatile private var generation = 0
    private var player: MediaPlayer? = null
    private var previewFile: File? = null
    private var truncated = false
    private var released = false

    fun prepareAndPlay(planProvider: () -> TabPlaybackPlan?) {
        val request = ++generation
        releasePlayer()
        emit(TabPreviewState.Preparing)
        Thread({
            try {
                val plan = planProvider()
                    ?: throw IllegalArgumentException("The selected tablature cannot be played.")
                if (request != generation) return@Thread
                val rendered = TabPreviewSynth.render(plan) { request != generation } ?: return@Thread
                val file = File.createTempFile("muskop-tab-", ".wav", cacheDir)
                try {
                    writePcmWav(file, rendered)
                } catch (error: Throwable) {
                    file.delete()
                    throw error
                }
                mainHandler.post {
                    if (released || request != generation) file.delete()
                    else preparePlayer(file, rendered.truncated, request)
                }
            } catch (error: Throwable) {
                emitPreparationError(request, error)
            }
        }, "muskop-tab-preview").start()
    }

    fun pause() {
        val current = player ?: return
        if (runCatching { current.isPlaying }.getOrDefault(false)) {
            runCatching { current.pause() }
            abandonFocus()
            emit(TabPreviewState.Paused(truncated))
        }
    }

    fun resumeOrReplay() {
        val current = player ?: return
        if (!requestFocus()) {
            emit(TabPreviewState.Error("Another app is using audio."))
            return
        }
        runCatching {
            if (current.currentPosition >= current.duration - 100) current.seekTo(0)
            current.start()
            emit(TabPreviewState.Playing(truncated))
        }.onFailure {
            emit(TabPreviewState.Error("Audio preview could not resume: ${it.shortReason()}"))
        }
    }

    fun stop() {
        generation += 1
        releasePlayer()
        emit(TabPreviewState.Idle)
    }

    fun progress(): Float {
        val current = player ?: return 0f
        return runCatching {
            if (current.duration <= 0) 0f
            else current.currentPosition.toFloat().div(current.duration).coerceIn(0f, 1f)
        }.getOrDefault(0f)
    }

    fun positionSeconds(): Double {
        val current = player ?: return 0.0
        return runCatching { current.currentPosition / 1000.0 }.getOrDefault(0.0)
    }

    fun release() {
        released = true
        generation += 1
        releasePlayer()
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun preparePlayer(file: File, wasTruncated: Boolean, request: Int) {
        val prepared = MediaPlayer()
        previewFile = file
        player = prepared
        truncated = wasTruncated
        prepared.setAudioAttributes(attributes)
        prepared.setOnPreparedListener { current ->
            if (released || request != generation || player !== current) {
                current.release()
                file.delete()
                return@setOnPreparedListener
            }
            if (!requestFocus()) {
                releasePlayer()
                emit(TabPreviewState.Error("Another app is using audio."))
                return@setOnPreparedListener
            }
            runCatching { current.start() }
                .onSuccess { emit(TabPreviewState.Playing(truncated)) }
                .onFailure { error ->
                    releasePlayer()
                    emit(TabPreviewState.Error("Audio preview could not start: ${error.shortReason()}"))
                }
        }
        prepared.setOnCompletionListener {
            abandonFocus()
            emit(TabPreviewState.Completed(truncated))
        }
        prepared.setOnErrorListener { _, what, extra ->
            Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
            releasePlayer()
            emit(TabPreviewState.Error("Audio preview failed while playing ($what/$extra)."))
            true
        }
        runCatching {
            prepared.setDataSource(file.absolutePath)
            prepared.prepareAsync()
        }.onFailure { error ->
            releasePlayer()
            emit(TabPreviewState.Error("Audio preview could not be prepared: ${error.shortReason()}"))
        }
    }

    private fun releasePlayer() {
        player?.let { current ->
            current.setOnPreparedListener(null)
            current.setOnCompletionListener(null)
            current.setOnErrorListener(null)
            runCatching { current.stop() }
            current.release()
        }
        player = null
        previewFile?.delete()
        previewFile = null
        truncated = false
        abandonFocus()
    }

    private fun requestFocus(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        audioManager.requestAudioFocus(requireNotNull(focusRequest)) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    } else {
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let(audioManager::abandonAudioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }

    private fun emit(state: TabPreviewState) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!released) onState(state)
        } else mainHandler.post { if (!released) onState(state) }
    }

    private fun emitPreparationError(request: Int, error: Throwable) {
        Log.e(TAG, "Audio preview preparation failed", error)
        mainHandler.post {
            if (!released && request == generation) {
                emit(TabPreviewState.Error("Audio preview could not be prepared: ${error.shortReason()}"))
            }
        }
    }

    private companion object {
        const val TAG = "MuskopTabPreview"
    }
}

internal fun writePcmWav(file: File, audio: RenderedTabAudio) {
    val dataSize = audio.samples.size * Short.SIZE_BYTES
    BufferedOutputStream(FileOutputStream(file)).use { output ->
        output.write("RIFF".toByteArray(Charsets.US_ASCII))
        output.writeLittleEndian(36 + dataSize, 4)
        output.write("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        output.writeLittleEndian(16, 4)
        output.writeLittleEndian(1, 2)
        output.writeLittleEndian(1, 2)
        output.writeLittleEndian(audio.sampleRate, 4)
        output.writeLittleEndian(audio.sampleRate * Short.SIZE_BYTES, 4)
        output.writeLittleEndian(Short.SIZE_BYTES, 2)
        output.writeLittleEndian(16, 2)
        output.write("data".toByteArray(Charsets.US_ASCII))
        output.writeLittleEndian(dataSize, 4)
        val buffer = ByteArray(8192)
        var sampleIndex = 0
        while (sampleIndex < audio.samples.size) {
            val samplesInChunk = minOf(buffer.size / 2, audio.samples.size - sampleIndex)
            repeat(samplesInChunk) { offset ->
                val sample = audio.samples[sampleIndex + offset].toInt()
                buffer[offset * 2] = (sample and 0xff).toByte()
                buffer[offset * 2 + 1] = (sample ushr 8 and 0xff).toByte()
            }
            output.write(buffer, 0, samplesInChunk * 2)
            sampleIndex += samplesInChunk
        }
    }
}

private fun BufferedOutputStream.writeLittleEndian(value: Int, bytes: Int) {
    repeat(bytes) { shift -> write(value ushr (shift * 8) and 0xff) }
}

private fun Throwable.shortReason(): String = message?.takeIf(String::isNotBlank) ?: javaClass.simpleName
