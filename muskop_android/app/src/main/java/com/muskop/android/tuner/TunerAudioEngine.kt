package com.muskop.android.tuner

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import kotlin.math.max

internal class TunerAudioEngine(
    private val targetStrings: List<GuitarString>,
    private val onSignal: (TunerSignal) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    @Volatile private var recorder: AudioRecord? = null
    private var worker: Thread? = null

    @SuppressLint("MissingPermission")
    fun start() {
        if (running) return
        running = true
        worker = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val sampleRate = chooseSampleRate()
            if (sampleRate == null) {
                emit(TunerSignal.Error("No compatible microphone input is available."))
                running = false
                return@Thread
            }
            val samples = ShortArray(WINDOW_SIZE)
            val detector = PitchDetector(sampleRate, WINDOW_SIZE)
            val tracker = PitchSignalTracker(targetStrings = targetStrings)
            var bufferedSamples = 0
            try {
                val minBytes = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                val audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    max(minBytes, WINDOW_SIZE * 2),
                )
                recorder = audioRecord
                if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    emit(TunerSignal.Error("The microphone could not be initialized."))
                    return@Thread
                }
                audioRecord.startRecording()
                emit(TunerSignal.Listening)
                while (running) {
                    if (bufferedSamples == WINDOW_SIZE) {
                        samples.copyInto(
                            destination = samples,
                            destinationOffset = 0,
                            startIndex = HOP_SIZE,
                            endIndex = WINDOW_SIZE,
                        )
                        bufferedSamples = WINDOW_SIZE - HOP_SIZE
                    }
                    val count = audioRecord.read(
                        samples,
                        bufferedSamples,
                        WINDOW_SIZE - bufferedSamples,
                        AudioRecord.READ_BLOCKING,
                    )
                    if (count <= 0) continue
                    bufferedSamples += count
                    if (bufferedSamples < WINDOW_SIZE) continue
                    val estimate = detector.detect(samples, WINDOW_SIZE)
                    emit(tracker.update(estimate, SystemClock.elapsedRealtimeNanos()))
                }
            } catch (_: SecurityException) {
                emit(TunerSignal.Error("Microphone permission is required for the tuner."))
            } catch (_: Exception) {
                if (running) emit(TunerSignal.Error("Microphone input stopped unexpectedly."))
            } finally {
                recorder?.let { audioRecord ->
                    runCatching { if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) audioRecord.stop() }
                    audioRecord.release()
                }
                recorder = null
                running = false
            }
        }, "muskop-tuner")
        worker?.start()
    }

    fun stop() {
        running = false
        recorder?.let { runCatching { it.stop() } }
        worker?.interrupt()
        worker = null
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun emit(signal: TunerSignal) {
        mainHandler.post { onSignal(signal) }
    }

    private fun chooseSampleRate(): Int? = listOf(44_100, 48_000).firstOrNull { rate ->
        AudioRecord.getMinBufferSize(
            rate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ) > 0
    }

    private companion object {
        const val WINDOW_SIZE = 4096
        const val HOP_SIZE = WINDOW_SIZE / 2
    }
}
