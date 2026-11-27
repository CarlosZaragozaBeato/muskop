package com.muskop.android.tuner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

@Composable
internal fun TunerDialog(
    selectedTuningId: String,
    resourceTuning: TunerTuning? = null,
    onSelectTuning: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionRequested by remember { mutableStateOf(false) }
    val availableTunings = remember(resourceTuning) { listOfNotNull(resourceTuning) + TUNER_TUNINGS }
    var tuningId by rememberSaveable(selectedTuningId, resourceTuning?.id) {
        mutableStateOf(resourceTuning?.id ?: selectedTuningId)
    }
    var tuningPickerOpen by rememberSaveable { mutableStateOf(false) }
    val tuning = availableTunings.firstOrNull { it.id == tuningId } ?: tunerTuning(selectedTuningId)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        permissionRequested = true
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        if (!permissionGranted) launcher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize()
                    .padding(WindowInsets.safeDrawing.asPaddingValues())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Tuner", style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f).semantics { heading() })
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close tuner")
                    }
                }
                if (permissionGranted) {
                    ListeningTuner(
                        tuning = tuning,
                        onChooseTuning = { tuningPickerOpen = true },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    PermissionRequired(
                        denied = permissionRequested,
                        onRequest = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
                        onOpenSettings = {
                            context.startActivity(Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ))
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    "Audio is analyzed on this device and is never recorded or saved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (tuningPickerOpen) {
        TuningPickerDialog(
            selectedId = tuning.id,
            tunings = availableTunings,
            onSelect = { selected ->
                tuningId = selected.id
                tuningPickerOpen = false
                if (selected.id != resourceTuning?.id) onSelectTuning(selected.id)
            },
            onClose = { tuningPickerOpen = false },
        )
    }
}

@Composable
private fun ListeningTuner(
    tuning: TunerTuning,
    onChooseTuning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var signal by remember { mutableStateOf<TunerSignal>(TunerSignal.Listening) }
    DisposableEffect(tuning.id) {
        signal = TunerSignal.Listening
        val engine = TunerAudioEngine(tuning.strings) { signal = it }
        engine.start()
        onDispose(engine::stop)
    }
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextButton(onClick = onChooseTuning, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(tuning.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    tuning.notesLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Choose tuning")
        }
        when (val current = signal) {
            TunerSignal.Listening -> TunerEmptyState("Listening…", "Play one string and let it ring.")
            TunerSignal.Weak -> TunerEmptyState("Signal unclear", "Play one string closer to the microphone and mute the others.")
            is TunerSignal.Error -> TunerEmptyState("Tuner unavailable", current.message)
            is TunerSignal.Detected -> DetectedPitch(current.pitch, tuning, fading = false)
            is TunerSignal.Fading -> DetectedPitch(current.pitch, tuning, fading = true)
        }
    }
}

@Composable
private fun DetectedPitch(pitch: TunerPitch, tuning: TunerTuning, fading: Boolean) {
    val inTune = abs(pitch.cents) <= 5.0
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "${pitch.note}${pitch.octave}",
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = if (inTune) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "${"%.1f".format(pitch.frequencyHz)} Hz · ${if (pitch.cents >= 0) "+" else ""}${"%.1f".format(pitch.cents)} cents",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            if (fading) "Signal fading…" else tuningInstruction(pitch.cents),
            style = MaterialTheme.typography.titleLarge,
            color = if (!fading && inTune) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TuningMeter(pitch.cents)
        TuningRow(tuning.strings, pitch.targetString)
        Text(
            pitch.targetString?.let { "Target string ${it.label} · ${it.note}${it.octave}" }
                ?: "Detected note is outside the selected open strings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TuningMeter(cents: Double) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val centerColor = MaterialTheme.colorScheme.primary
    val indicatorColor = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 8.dp)) {
        val centerY = size.height / 2f
        drawLine(lineColor, Offset(0f, centerY), Offset(size.width, centerY), strokeWidth = 5f, cap = StrokeCap.Round)
        for (tick in -50..50 step 10) {
            val x = (tick + 50) / 100f * size.width
            val height = if (tick == 0) 38f else 18f
            drawLine(if (tick == 0) centerColor else lineColor,
                Offset(x, centerY - height), Offset(x, centerY + height), strokeWidth = if (tick == 0) 5f else 3f)
        }
        val x = ((cents.coerceIn(-50.0, 50.0) + 50.0) / 100.0 * size.width).toFloat()
        drawCircle(indicatorColor, radius = 11f, center = Offset(x, centerY))
    }
}

@Composable
private fun TuningRow(strings: List<GuitarString>, active: GuitarString?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        strings.forEach { string ->
            val selected = active == string
            Column(
                Modifier.weight(1f)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        CircleShape,
                    )
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(string.note, style = MaterialTheme.typography.titleMedium)
                Text(string.label, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TuningPickerDialog(
    selectedId: String,
    tunings: List<TunerTuning>,
    onSelect: (TunerTuning) -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Choose tuning") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(tunings, key = TunerTuning::id) { tuning ->
                    TextButton(
                        onClick = { onSelect(tuning) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text(
                                tuning.name,
                                fontWeight = if (tuning.id == selectedId) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(
                                tuning.notesLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

@Composable
private fun TunerEmptyState(title: String, detail: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionRequired(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Microphone access", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (denied) "Microphone permission was not granted. The tuner cannot listen without it."
                    else "The tuner needs the microphone while this screen is open.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onRequest) { Text("Allow microphone") }
                if (denied) TextButton(onClick = onOpenSettings) { Text("Open app settings") }
            }
        }
    }
}
