package com.muskop.android.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal const val MIN_SCORE_ZOOM = 0.5f
internal const val MAX_SCORE_ZOOM = 2f
private const val SCORE_ZOOM_STEP = 0.25f

@Composable
internal fun TabReadingSheet(
    title: String,
    onClose: () -> Unit,
    practiceControls: (@Composable () -> Unit)? = null,
    score: LazyListScope.(showDetails: Boolean, zoom: Float) -> Unit,
) {
    val list = rememberLazyListState()
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, modifier = Modifier.weight(1f).padding(start = 8.dp),
                        style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { showDetails = !showDetails }) {
                        Icon(Icons.Rounded.Info, contentDescription = if (showDetails) "Hide score details" else "Show score details")
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close full score")
                    }
                }
                LazyColumn(
                    state = list,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) { score(showDetails, zoom) }
                if (practiceControls != null) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            practiceControls()
                        }
                    }
                }
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(onClick = { zoom = (zoom - SCORE_ZOOM_STEP).coerceAtLeast(MIN_SCORE_ZOOM) }, enabled = zoom > MIN_SCORE_ZOOM) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out score")
                        }
                        Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { zoom = (zoom + SCORE_ZOOM_STEP).coerceAtMost(MAX_SCORE_ZOOM) }, enabled = zoom < MAX_SCORE_ZOOM) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in score")
                        }
                    }
                }
            }
        }
    }
}
