package com.muskop.android.practice

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.muskop.session.MAX_ROUTINE_IMPORT_BYTES
import com.muskop.session.RoutineEditorInput
import com.muskop.session.RoutineImportDraft
import com.muskop.session.SessionResource
import com.muskop.session.prepareRoutineImport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun RoutineImportDialog(
    resources: List<SessionResource>,
    onReview: (RoutineEditorInput) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<RoutineImportDraft?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun prepare(load: suspend () -> String) {
        draft = null
        error = null
        loading = true
        scope.launch {
            try {
                draft = withContext(Dispatchers.IO) { prepareRoutineImport(load(), resources) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "The routine could not be read."
            } finally {
                loading = false
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) prepare {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (output.size() <= MAX_ROUTINE_IMPORT_BYTES) {
                    val count = input.read(
                        buffer,
                        0,
                        minOf(buffer.size, MAX_ROUTINE_IMPORT_BYTES + 1 - output.size()),
                    )
                    if (count < 0) break
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: throw IllegalArgumentException("The selected file could not be opened.")
            require(bytes.size <= MAX_ROUTINE_IMPORT_BYTES) { "The routine file is larger than 2 MB." }
            bytes.toString(Charsets.UTF_8)
        }
    }

    Dialog(onDismissRequest = { if (!loading) onClose() }) {
        Surface(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Import routine", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, enabled = !loading) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close routine import")
                    }
                }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("Choose one muskopRoutine JSON file or paste it here. Nothing is saved until you review the normal routine editor.")
                        TextButton(
                            enabled = !loading,
                            onClick = { picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        ) { Text("Choose file") }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it; draft = null; error = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Routine JSON") },
                            minLines = 4,
                            maxLines = 9,
                            enabled = !loading,
                        )
                        TextButton(
                            enabled = text.isNotBlank() && !loading,
                            onClick = { val raw = text; prepare { raw } },
                        ) { Text("Review pasted JSON") }
                        Text(
                            "One routine · up to 100 blocks · 2 MB maximum",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (loading) item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator()
                            Text("Checking routine…")
                        }
                    }
                    error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
                    draft?.let { prepared ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(prepared.routine.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${prepared.routine.blocks.size} blocks · ${prepared.routine.blocks.sumOf { it.minutes }} min",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                prepared.warnings.forEach { warning ->
                                    Text(warning, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                Button(
                    enabled = draft != null && !loading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { draft?.routine?.let(onReview) },
                ) { Text("Review in routine editor") }
            }
        }
    }
}
