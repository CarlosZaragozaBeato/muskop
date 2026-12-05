package com.muskop.android.library

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muskop.session.tabReadingRows
import com.muskop.session.tabRhythmMarkers
import com.muskop.session.tabTechniqueLinks
import com.muskop.session.TabDisplayNote
import com.muskop.session.TabRhythmKind
import com.muskop.session.TabTechniqueKind
import kotlinx.serialization.json.JsonObject

@Composable
internal fun PimaReadingOptions(notes: List<TabDisplayNote>, showPima: Boolean, onShowPima: (Boolean) -> Unit) {
    val hasPima = notes.any { it.pima != null }
    val hasTechniques = notes.any { it.techniqueKind != null }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (hasPima || hasTechniques) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasPima) {
                    FilterChip(
                        selected = showPima,
                        onClick = { onShowPima(!showPima) },
                        label = { Text("PIMA") },
                    )
                }
                FilterChip(
                    selected = showGuide,
                    onClick = { showGuide = !showGuide },
                    label = { Text("Notation guide") },
                )
            }
        }
        if (showGuide) {
            if (hasPima) Text("Right hand · p thumb · i index · m middle · a ring",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (hasTechniques) {
                Text(
                    "Techniques · H hammer-on · P pull-off · / slide · B bend · ~ vibrato · PM palm mute · ◇ harmonic",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun TabMeasureLines(
    measure: JsonObject, notes: List<TabDisplayNote>, number: Int, measureBeats: Double, stringCount: Int,
    tuning: List<String>, zoom: Float, availableWidth: Dp, showPima: Boolean,
    highlighted: Boolean = false, playing: Boolean = false,
) {
    val rhythm = remember(measure) { tabRhythmMarkers(measure) }
    val techniqueLinks = remember(notes) { tabTechniqueLinks(notes) }
    val scale = zoom * LocalDensity.current.fontScale
    val rows = remember(notes, measureBeats, stringCount, availableWidth, scale) {
        tabReadingRows(notes, measureBeats, stringCount, availableWidth.value, scale)
    }
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val textColor = MaterialTheme.colorScheme.onSurface
    val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val fingerColor = MaterialTheme.colorScheme.primary
    val onFingerColor = MaterialTheme.colorScheme.onPrimary
    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    val annotated = showPima && notes.any { it.pima != null }
    val spacingDp = if (annotated) 40f else 30f
    rows.forEachIndexed { index, row ->
        val label = "Measure $number" + if (rows.size > 1) " · Part ${index + 1}/${rows.size}" else ""
        val rowNotes = row.columns.flatMap { it.notes }
        val accessibleNotes = rowNotes.joinToString("; ") { note ->
            "beat ${note.beat}, string ${note.string}, fret ${note.fret}" +
                (note.pima?.let { ", right hand $it" } ?: ", PIMA not specified") +
                (note.technique?.let { ", technique $it" } ?: "")
        }
        val accessibleRhythm = rhythm.filter { it.beat >= row.startBeat && it.beat < row.endBeat }
            .joinToString("; ") { marker ->
                "beat ${marker.beat}, ${if (marker.rest) "rest" else "attack"}" +
                    (marker.duration?.let { ", $it" } ?: "")
            }
        val visibleTechniqueLinks = techniqueLinks.filter { link ->
            link.from.beat >= row.startBeat && link.to.beat < row.endBeat
        }
        val linkedDestinations = visibleTechniqueLinks.mapTo(mutableSetOf()) { it.to }
        Column(
            Modifier.width(row.widthDp.dp.coerceAtMost(availableWidth))
                .background(
                    if (highlighted) highlightColor else androidx.compose.ui.graphics.Color.Transparent,
                    MaterialTheme.shapes.small,
                )
                .padding(if (highlighted) 8.dp else 0.dp),
        ) {
            Text(
                label + if (highlighted && playing) " · Playing" else if (highlighted) " · Selected" else "",
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
            // Only extreme zoom needs horizontal scroll; ordinary dense measures wrap by attack.
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Canvas(Modifier.width(row.widthDp.dp)
                    .height(((60f + (stringCount - 1) * spacingDp + if (annotated) 32f else 18f) * scale).dp)
                    .semantics {
                        contentDescription = "$label, $stringCount strings. $accessibleRhythm. $accessibleNotes"
                    }) {
                    val unit = 1.dp.toPx() * scale
                    val top = 60f * unit
                    val spacing = spacingDp * unit
                    val bottom = top + (stringCount - 1) * spacing
                    val left = row.startXDp.dp.toPx()
                    val right = row.endXDp.dp.toPx()
                    repeat(stringCount) { string ->
                        val y = top + string * spacing
                        drawLine(lineColor, Offset(left, y), Offset(right, y), strokeWidth = 0.8f * unit)
                    }
                    repeat(measureBeats.toInt() + 1) { pulse ->
                        val beat = 1.0 + pulse
                        if (beat >= row.startBeat && beat < row.endBeat) {
                            val x = row.xAt(beat).dp.toPx()
                            drawLine(lineColor.copy(alpha = 0.25f), Offset(x, top), Offset(x, bottom), strokeWidth = 0.7f * unit)
                        }
                    }
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = Typeface.create("monospace", Typeface.BOLD)
                    }
                    rhythm.filter { it.beat >= row.startBeat && it.beat < row.endBeat }.forEach { marker ->
                        if (marker.rest || marker.kind != null) {
                            val x = row.xAt(marker.beat).dp.toPx()
                            drawRhythmSymbol(x, 19f * unit, marker.kind, marker.rest, textColor, unit)
                            marker.duration.rhythmLabel()?.let { labelText ->
                                paint.color = textColor.copy(alpha = 0.72f).toArgb()
                                paint.textAlign = Paint.Align.CENTER
                                paint.textSize = 7f * unit
                                drawIntoCanvas { it.nativeCanvas.drawText(labelText, x, 48f * unit, paint) }
                            }
                        }
                    }
                    tuning.asReversed().take(stringCount).forEachIndexed { string, name ->
                        paint.color = textColor.toArgb()
                        paint.textAlign = Paint.Align.RIGHT
                        paint.textSize = 12f * unit
                        drawIntoCanvas { it.nativeCanvas.drawText(name, 24f * unit, top + string * spacing + 4f * unit, paint) }
                    }
                    visibleTechniqueLinks.forEach { link ->
                        drawTechniqueLink(
                            fromX = row.xAt(link.from.beat).dp.toPx(),
                            toX = row.xAt(link.to.beat).dp.toPx(),
                            y = top + (link.to.string - 1) * spacing,
                            fromFret = link.from.fret,
                            toFret = link.to.fret,
                            kind = link.kind,
                            color = fingerColor,
                            unit = unit,
                            paint = paint,
                        )
                    }
                    row.columns.forEach { column ->
                        val x = column.xDp.dp.toPx()
                        column.notes.forEach { note ->
                            val y = top + (note.string - 1) * spacing
                            paint.textSize = 16f * unit
                            paint.textAlign = Paint.Align.CENTER
                            val fret = note.fret.toString()
                            val halfWidth = maxOf(11f * unit, paint.measureText(fret) / 2f + 3f * unit)
                            if (note.techniqueKind == TabTechniqueKind.HARMONIC) {
                                val diamond = Path().apply {
                                    moveTo(x, y - 12f * unit)
                                    lineTo(x + halfWidth, y)
                                    lineTo(x, y + 12f * unit)
                                    lineTo(x - halfWidth, y)
                                    close()
                                }
                                drawPath(diamond, surface)
                                drawPath(diamond, fingerColor, style = Stroke(width = 1.5f * unit))
                            } else {
                                drawRoundRect(surface, Offset(x - halfWidth, y - 11f * unit), Size(halfWidth * 2, 22f * unit), CornerRadius(3f * unit))
                            }
                            paint.color = textColor.toArgb()
                            drawIntoCanvas { it.nativeCanvas.drawText(fret, x, y + 5f * unit, paint) }
                            if (note !in linkedDestinations) {
                                note.techniqueKind?.let { technique ->
                                    drawStandaloneTechnique(x, y, technique, fingerColor, unit, paint)
                                }
                            }
                            val finger = note.pima
                            if (showPima && finger != null) {
                                drawRoundRect(fingerColor, Offset(x - 8f * unit, y + 12f * unit), Size(16f * unit, 16f * unit), CornerRadius(4f * unit))
                                paint.textSize = 11f * unit
                                paint.color = onFingerColor.toArgb()
                                drawIntoCanvas { it.nativeCanvas.drawText(finger, x, y + 24f * unit, paint) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawRhythmSymbol(
    x: Float,
    y: Float,
    kind: TabRhythmKind?,
    rest: Boolean,
    color: androidx.compose.ui.graphics.Color,
    unit: Float,
) {
    if (rest) {
        when (kind) {
            TabRhythmKind.WHOLE, TabRhythmKind.HALF -> {
                val offset = if (kind == TabRhythmKind.WHOLE) 0f else -3f * unit
                drawRect(color, Offset(x - 6f * unit, y + offset), Size(12f * unit, 4f * unit))
            }
            TabRhythmKind.QUARTER -> {
                val path = Path().apply {
                    moveTo(x + 2f * unit, y - 10f * unit)
                    lineTo(x - 3f * unit, y - 1f * unit)
                    lineTo(x + 3f * unit, y + 5f * unit)
                    lineTo(x - 2f * unit, y + 13f * unit)
                }
                drawPath(path, color, style = Stroke(width = 2.4f * unit))
            }
            TabRhythmKind.EIGHTH, TabRhythmKind.SIXTEENTH -> {
                drawLine(color, Offset(x, y - 11f * unit), Offset(x, y + 10f * unit), 2f * unit)
                drawCircle(color, 3.5f * unit, Offset(x - 2f * unit, y + 10f * unit))
                drawRhythmFlags(x, y - 10f * unit, if (kind == TabRhythmKind.SIXTEENTH) 2 else 1, color, unit)
            }
            null -> drawCircle(color, 4f * unit, Offset(x, y), style = Stroke(width = 1.5f * unit))
        }
        return
    }

    val openHead = kind == TabRhythmKind.WHOLE || kind == TabRhythmKind.HALF
    drawCircle(
        color = color,
        radius = 5f * unit,
        center = Offset(x - 2f * unit, y + 7f * unit),
        style = if (openHead) Stroke(width = 1.6f * unit) else androidx.compose.ui.graphics.drawscope.Fill,
    )
    if (kind != TabRhythmKind.WHOLE) {
        drawLine(color, Offset(x + 3f * unit, y + 7f * unit), Offset(x + 3f * unit, y - 12f * unit), 1.8f * unit)
    }
    val flags = when (kind) {
        TabRhythmKind.EIGHTH -> 1
        TabRhythmKind.SIXTEENTH -> 2
        else -> 0
    }
    drawRhythmFlags(x + 3f * unit, y - 12f * unit, flags, color, unit)
}

private fun DrawScope.drawRhythmFlags(
    x: Float,
    y: Float,
    count: Int,
    color: androidx.compose.ui.graphics.Color,
    unit: Float,
) {
    repeat(count) { index ->
        val top = y + index * 6f * unit
        val flag = Path().apply {
            moveTo(x, top)
            quadraticTo(x + 10f * unit, top + 3f * unit, x + 6f * unit, top + 10f * unit)
        }
        drawPath(flag, color, style = Stroke(width = 1.8f * unit))
    }
}

private fun DrawScope.drawTechniqueLink(
    fromX: Float,
    toX: Float,
    y: Float,
    fromFret: Int,
    toFret: Int,
    kind: TabTechniqueKind,
    color: androidx.compose.ui.graphics.Color,
    unit: Float,
    paint: Paint,
) {
    if (toX <= fromX + 20f * unit) return
    when (kind) {
        TabTechniqueKind.HAMMER, TabTechniqueKind.PULL -> {
            val path = Path().apply {
                moveTo(fromX + 10f * unit, y - 10f * unit)
                quadraticTo((fromX + toX) / 2f, y - 28f * unit, toX - 10f * unit, y - 10f * unit)
            }
            drawPath(path, color, style = Stroke(width = 1.5f * unit))
            paint.color = color.toArgb()
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 9f * unit
            val label = if (kind == TabTechniqueKind.HAMMER) "H" else "P"
            drawIntoCanvas { it.nativeCanvas.drawText(label, (fromX + toX) / 2f, y - 19f * unit, paint) }
        }
        TabTechniqueKind.SLIDE -> {
            val direction = if (toFret >= fromFret) 1f else -1f
            drawLine(
                color,
                Offset(fromX + 11f * unit, y + 6f * unit * direction),
                Offset(toX - 11f * unit, y - 6f * unit * direction),
                strokeWidth = 1.8f * unit,
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawStandaloneTechnique(
    x: Float,
    y: Float,
    kind: TabTechniqueKind,
    color: androidx.compose.ui.graphics.Color,
    unit: Float,
    paint: Paint,
) {
    paint.color = color.toArgb()
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 9f * unit
    when (kind) {
        TabTechniqueKind.BEND -> {
            drawLine(color, Offset(x + 10f * unit, y - 8f * unit), Offset(x + 10f * unit, y - 25f * unit), 1.5f * unit)
            drawLine(color, Offset(x + 10f * unit, y - 25f * unit), Offset(x + 6f * unit, y - 20f * unit), 1.5f * unit)
            drawLine(color, Offset(x + 10f * unit, y - 25f * unit), Offset(x + 14f * unit, y - 20f * unit), 1.5f * unit)
            drawIntoCanvas { it.nativeCanvas.drawText("B", x, y - 16f * unit, paint) }
        }
        TabTechniqueKind.VIBRATO -> {
            val wave = Path().apply {
                moveTo(x + 9f * unit, y - 15f * unit)
                repeat(2) {
                    relativeQuadraticTo(2f * unit, -3f * unit, 4f * unit, 0f)
                    relativeQuadraticTo(2f * unit, 3f * unit, 4f * unit, 0f)
                }
            }
            drawPath(wave, color, style = Stroke(width = 1.4f * unit))
        }
        TabTechniqueKind.PALM_MUTE -> drawIntoCanvas {
            it.nativeCanvas.drawText("PM—", x, y - 16f * unit, paint)
        }
        TabTechniqueKind.HARMONIC -> drawIntoCanvas {
            it.nativeCanvas.drawText("◇", x, y - 17f * unit, paint)
        }
        TabTechniqueKind.HAMMER, TabTechniqueKind.PULL, TabTechniqueKind.SLIDE -> {
            val label = when (kind) {
                TabTechniqueKind.HAMMER -> "H"
                TabTechniqueKind.PULL -> "P"
                else -> "/"
            }
            drawIntoCanvas { it.nativeCanvas.drawText(label, x, y - 16f * unit, paint) }
        }
    }
}

private fun String?.rhythmLabel(): String? = when (this?.trim()?.lowercase()) {
    "whole" -> "1"
    "half" -> "1/2"
    "quarter" -> "1/4"
    "eighth" -> "1/8"
    "sixteenth" -> "1/16"
    else -> null
}
