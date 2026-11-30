package com.muskop.android.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun PracticeLayout(
    padding: PaddingValues,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onOpenTuner: () -> Unit,
    controls: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(padding)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave and continue later")
            }
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() })
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onOpenTuner) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = "Open tuner")
            }
        }
        content(Modifier.weight(1f).fillMaxWidth())
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) { controls() }
        }
    }
}

@Composable
internal fun PracticeControls(
    timer: String,
    status: String,
    running: Boolean,
    primaryLabel: String,
    onToggle: () -> Unit,
    onFinish: () -> Unit,
    finishEnabled: Boolean,
    finished: Boolean = false,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    previousEnabled: Boolean = false,
    nextDescription: String = "Next block",
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val actionCount = 1 + (if (finished) 0 else 1) +
            (if (onPrevious != null && !finished) 1 else 0) + (if (onNext != null && !finished) 1 else 0)
        val split = maxWidth < (52 * actionCount).dp + 128.dp * LocalDensity.current.fontScale
        Column(Modifier.fillMaxWidth()) {
            if (split) PracticeClock(timer, status)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                if (!split) PracticeClock(timer, status, Modifier.weight(1f))
                if (onPrevious != null && !finished) {
                    IconButton(onClick = onPrevious, enabled = previousEnabled) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous block")
                    }
                }
                FilledIconButton(onClick = if (finished) onFinish else onToggle) {
                    Icon(
                        if (finished) Icons.Rounded.Check else if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = primaryLabel,
                    )
                }
                if (onNext != null && !finished) {
                    IconButton(onClick = onNext) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = nextDescription)
                    }
                }
                if (!finished) {
                    IconButton(onClick = onFinish, enabled = finishEnabled) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Finish practice")
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeClock(timer: String, status: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(timer, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
