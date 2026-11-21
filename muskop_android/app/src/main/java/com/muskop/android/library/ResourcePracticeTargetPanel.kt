package com.muskop.android.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muskop.session.ResourceLearningUpdate
import com.muskop.session.ResourcePracticeSummary
import com.muskop.session.SessionResource
import com.muskop.session.practiceTargetMinutes

@Composable
internal fun ResourcePracticeTargetPanel(
    resource: SessionResource,
    summary: ResourcePracticeSummary,
    currentSessionSeconds: Int = 0,
    onSave: ((ResourceLearningUpdate) -> Unit)? = null,
) {
    val targetMinutes = resource.practiceTargetMinutes()
    if (targetMinutes == null && onSave == null) return
    val totalSeconds = summary.totalSeconds + currentSessionSeconds.coerceAtLeast(0)
    val targetSeconds = (targetMinutes ?: 0) * 60L
    var editing by rememberSaveable(resource.id) { mutableStateOf(false) }
    var draft by rememberSaveable(resource.id) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Practice target", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (targetMinutes == null) "No target set"
                    else "${formatTargetTime(totalSeconds)} / ${formatTargetTime(targetSeconds)}" +
                        if (totalSeconds >= targetSeconds) " · Reached" else "",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onSave != null) TextButton(onClick = {
                draft = targetMinutes?.toString().orEmpty()
                editing = true
            }) { Text(if (targetMinutes == null) "Set" else "Edit") }
        }
        if (targetMinutes != null) {
            LinearProgressIndicator(
                progress = { (totalSeconds.toFloat() / targetSeconds.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Recorded time is evidence of practice, not a mastery score.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (editing && onSave != null) AlertDialog(
        onDismissRequest = { editing = false },
        title = { Text("Resource practice target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Set the total number of minutes you want to invest in this resource. Leave empty to remove the target.")
                OutlinedTextField(
                    value = draft,
                    onValueChange = { value -> if (value.all(Char::isDigit) && value.length <= 6) draft = value },
                    label = { Text("Target minutes") },
                    singleLine = true,
                )
                Text("This target is independent of learning status and mastery.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            val value = draft.toIntOrNull()
            TextButton(
                enabled = draft.isBlank() || (value != null && value in 1..100_000),
                onClick = {
                    onSave(ResourceLearningUpdate(
                        status = null,
                        masteryPercent = null,
                        updateStatus = false,
                        updateMastery = false,
                        practiceTargetMinutes = value,
                        updatePracticeTarget = true,
                    ))
                    editing = false
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
    )
}

private fun formatTargetTime(seconds: Long): String = when {
    seconds >= 3600 -> "${seconds / 3600}h ${seconds % 3600 / 60}m"
    else -> "${seconds / 60}m"
}
