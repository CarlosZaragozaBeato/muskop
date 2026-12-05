package com.muskop.android.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muskop.session.ConceptLocation
import com.muskop.session.ResourceConnection
import com.muskop.session.SessionResource

@Composable
internal fun ResourceConnectionCard(connection: ResourceConnection, onOpen: (SessionResource) -> Unit) {
    Card(onClick = { onOpen(connection.resource) }, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(connection.resource.title, style = MaterialTheme.typography.titleMedium)
                    connection.resource.learningSummaryLabel()?.let {
                        Text("Learning · $it", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
            connection.concepts.forEach { concept ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(concept.label, style = MaterialTheme.typography.labelLarge)
                    Text("Here: ${locationLabel(concept.sourceLocation)}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("In ${connection.resource.title}: ${locationLabel(concept.targetLocation)}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

internal fun locationLabel(location: ConceptLocation): String = buildList {
    if (location.wholeResource) add("Whole resource")
    addAll(location.sectionNames)
    if (location.unavailableSectionIds.isNotEmpty()) add("A referenced section is no longer available")
}.joinToString(" · ")
