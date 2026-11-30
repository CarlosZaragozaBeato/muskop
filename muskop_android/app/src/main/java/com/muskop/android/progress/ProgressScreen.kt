package com.muskop.android.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muskop.session.PracticeGoals
import com.muskop.session.PracticeLogEntry
import com.muskop.session.MusicalAssessmentInput
import com.muskop.session.PracticeRoutine
import com.muskop.session.SessionDocument
import com.muskop.session.practiceEntries
import com.muskop.session.practiceGoals
import com.muskop.session.routines
import com.muskop.session.skillGoals
import com.muskop.session.totalWholeMinutes
import com.muskop.session.resources
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProgressScreen(
    session: SessionDocument,
    padding: PaddingValues,
    onSavePracticeGoals: (PracticeGoals) -> Unit,
    onSaveMusicalAssessment: (MusicalAssessmentInput) -> Unit,
) {
    val entries = remember(session) { session.practiceEntries() }
    val routines = remember(session) { session.routines() }
    val snapshot = remember(entries, routines, session) {
        ProgressSnapshot.from(entries, routines, session.practiceGoals(), session.skillGoals())
    }
    val trends = remember(entries) { PracticeTrends.from(entries) }
    val resources = remember(session) { session.resources().associateBy { it.id } }
    var resourcePeriod by rememberSaveable { mutableStateOf("month") }
    var showAllResources by rememberSaveable { mutableStateOf(false) }
    val resourceTime = remember(entries, resourcePeriod) { ResourceTimeBreakdown.from(entries, resourcePeriod) }
    var skillPeriod by rememberSaveable { mutableStateOf("month") }
    var showAllSkills by rememberSaveable { mutableStateOf(false) }
    val periodSkillMinutes = remember(entries, routines, skillPeriod) {
        resolvedSkills(entriesInPeriod(entries, skillPeriod), routines)
            .toList().sortedByDescending { it.second }
    }
    val largeText = LocalDensity.current.fontScale >= 1.5f

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Metric("Total practice", practiceTime(snapshot.totalMinutes), prominent = true)
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (largeText) {
                        Metric("This week", practiceTime(snapshot.weekMinutes))
                        Metric("Current streak", "${snapshot.streak} days")
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Metric("This week", practiceTime(snapshot.weekMinutes), Modifier.weight(1f))
                            Metric("Current streak", "${snapshot.streak} days", Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (entries.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Every practice counts")
                    Text("Finish and save a practice to start building your history.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("Last 7 days")
                WeekActivity(snapshot.lastDays.asReversed())
            }
        }
        item { PracticeTrendsSection(trends) }
        item { GoalsCard(snapshot.goals, snapshot.weekMinutes, snapshot.monthMinutes, snapshot.yearMinutes, onSavePracticeGoals) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Time by resource")
                Text("Only explicitly recorded resource time is included.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(periodFilters) { (value, label) ->
                        FilterChip(selected = resourcePeriod == value, onClick = { resourcePeriod = value; showAllResources = false }, label = { Text(label) })
                    }
                }
                if (resourceTime.unattributedSeconds > 0) {
                    Text("${resourceTime.unattributedSeconds / 60} min without resource attribution", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val rankedResources = resourceTime.secondsByResource.entries.filter { it.key in resources }
            .sortedWith(compareByDescending<Map.Entry<String, Long>> { it.value }.thenBy { resources[it.key]?.title.orEmpty() })
        val visibleResources = if (showAllResources) rankedResources else rankedResources.take(5)
        if (rankedResources.isEmpty()) {
            item { Text("No resource-attributed time in this period.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            val maximum = rankedResources.first().value.coerceAtLeast(1L)
            items(visibleResources, key = { it.key }) { (id, seconds) ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(resources[id]?.title ?: "Unavailable resource", style = MaterialTheme.typography.titleMedium)
                        Text("${seconds / 3600} h ${(seconds % 3600) / 60} min", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { (seconds.toDouble() / maximum).toFloat() }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            if (rankedResources.size > 5) item {
                TextButton(onClick = { showAllResources = !showAllResources }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showAllResources) "Show top 5" else "View all ${rankedResources.size} resources")
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Practice by skill")
                Text("Your most practiced skills in the selected period", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(periodFilters) { (value, label) ->
                        FilterChip(selected = skillPeriod == value, onClick = { skillPeriod = value; showAllSkills = false }, label = { Text(label) })
                    }
                }
                if (entries.any { it.skillMinutes.isEmpty() }) {
                    Text("Older entries without skill details use the current routine blocks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (periodSkillMinutes.isEmpty()) {
            item { Text("No practice time by skill yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        val visibleSkills = if (showAllSkills) periodSkillMinutes else periodSkillMinutes.take(3)
        val totalSkillMinutes = periodSkillMinutes.sumOf { it.second }.coerceAtLeast(1)
        items(visibleSkills, key = { it.first }) { (skill, minutes) ->
            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(skillLabel(skill), style = MaterialTheme.typography.titleMedium)
                    Text(practiceTime(minutes), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${(minutes.toFloat() / totalSkillMinutes * 100).toInt()}% of logged skill time",
                        style = MaterialTheme.typography.bodySmall)
                    TimeProgress(minutes, totalSkillMinutes)
                }
            }
        }
        if (periodSkillMinutes.size > 3) item {
            TextButton(onClick = { showAllSkills = !showAllSkills }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showAllSkills) "Show top 3" else "View all ${periodSkillMinutes.size} skills")
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String, screenTitle: Boolean = false) {
    Text(text, style = if (screenTitle) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() })
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier, prominent: Boolean = false) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = if (prominent) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun WeekActivity(days: List<DayMinutes>) {
    val maxMinutes = days.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
    val largeText = LocalDensity.current.fontScale >= 1.3f
    Card(modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        if (largeText) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                days.forEach { day ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${dayLabel(day.date, "EEE, MMM d")} · ${day.minutes} min",
                            style = MaterialTheme.typography.bodyMedium)
                        TimeProgress(day.minutes, maxMinutes)
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                days.forEach { day ->
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = "${day.date}: ${day.minutes} minutes"
                        },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${day.minutes}", style = MaterialTheme.typography.bodySmall)
                        Box(Modifier.fillMaxWidth().height(72.dp).clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.outlineVariant), contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight((day.minutes.toFloat() / maxMinutes).coerceIn(0f, 1f))
                                .background(MaterialTheme.colorScheme.primary))
                        }
                        Text(dayLabel(day.date, "EEE"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("Minutes per day · ${dayLabel(days.first().date, "MMM d")} – ${dayLabel(days.last().date, "MMM d")}",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GoalsCard(
    goals: PracticeGoals,
    week: Int,
    month: Int,
    year: Int,
    onSavePracticeGoals: (PracticeGoals) -> Unit,
) {
    var showMore by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) {
        PracticeGoalsEditor(goals, onDismiss = { editing = false }, onSave = {
            onSavePracticeGoals(it)
            editing = false
        })
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle("Practice goals")
            TextButton(onClick = { editing = true }) { Text("Edit goals") }
        }
        Card(modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GoalLine("This week", week, goals.weekly)
                if (showMore) {
                    GoalLine("This month", month, goals.monthly)
                    GoalLine("This year", year, goals.yearly)
                }
                TextButton(onClick = { showMore = !showMore },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Text(if (showMore) "Less detail" else "Monthly and yearly goals")
                }
            }
        }
    }
}

@Composable
private fun GoalLine(label: String, current: Int, target: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Text(if (target > 0) "$current / $target min${if (current >= target) " · Reached" else ""}" else "$current min · No goal set",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (target > 0) TimeProgress(current, target)
    }
}

@Composable
private fun TimeProgress(current: Int, target: Int) {
    LinearProgressIndicator(
        progress = { (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outlineVariant,
    )
}

private fun practiceTime(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

private fun dayLabel(date: String, pattern: String): String = runCatching {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return@runCatching date
    SimpleDateFormat(pattern, Locale.US).format(parsed)
}.getOrDefault(date)

private val periodFilters = listOf(
    "day" to "Day",
    "week" to "Week",
    "month" to "Month",
    "year" to "Year",
)

internal fun entriesInPeriod(
    entries: List<PracticeLogEntry>,
    period: String,
    now: Calendar = Calendar.getInstance(),
): List<PracticeLogEntry> {
    val today = dateKey(now)
    val start = when (period) {
        "day" -> today
        "week" -> weekStart(now)
        "month" -> today.take(7) + "-01"
        "year" -> today.take(4) + "-01-01"
        else -> "0000-00-00"
    }
    return entries.filter { it.date in start..today }
}

private data class DayMinutes(val date: String, val minutes: Int)

private data class ProgressSnapshot(
    val totalMinutes: Int,
    val weekMinutes: Int,
    val monthMinutes: Int,
    val yearMinutes: Int,
    val streak: Int,
    val goals: PracticeGoals,
    val skillGoals: Map<String, Int>,
    val skillMinutes: Map<String, Int>,
    val focusSkill: Pair<String, Int>?,
    val lastDays: List<DayMinutes>,
) {
    companion object {
        fun from(
            entries: List<PracticeLogEntry>,
            routines: List<PracticeRoutine>,
            goals: PracticeGoals,
            skillGoals: Map<String, Int>,
        ): ProgressSnapshot {
            val totalsByDay = entries.groupBy(PracticeLogEntry::date)
                .mapValues { (_, day) -> day.totalWholeMinutes() }
            val now = Calendar.getInstance()
            val today = dateKey(now)
            val weekStart = weekStart(now)
            val monthPrefix = today.take(7)
            val yearPrefix = today.take(4)
            val skillMinutes = resolvedSkills(entries, routines)
            return ProgressSnapshot(
                totalMinutes = entries.totalWholeMinutes(),
                weekMinutes = entries.filter { it.date in weekStart..today }.totalWholeMinutes(),
                monthMinutes = entries.filter { it.date.startsWith(monthPrefix) && it.date <= today }.totalWholeMinutes(),
                yearMinutes = entries.filter { it.date.startsWith(yearPrefix) && it.date <= today }.totalWholeMinutes(),
                streak = streak(totalsByDay.keys, now),
                goals = goals,
                skillGoals = skillGoals,
                skillMinutes = skillMinutes.toList().sortedByDescending { it.second }.toMap(),
                focusSkill = focusSkill(skillMinutes, skillGoals),
                lastDays = lastDays(totalsByDay, now),
            )
        }
    }
}

private fun focusSkill(skillMinutes: Map<String, Int>, skillGoals: Map<String, Int>): Pair<String, Int>? {
    val goalFocus = skillGoals
        .filter { (skill, target) -> target > (skillMinutes[skill] ?: 0) }
        .maxByOrNull { (skill, target) -> target - (skillMinutes[skill] ?: 0) }
        ?.key
    if (goalFocus != null) return goalFocus to (skillMinutes[goalFocus] ?: 0)
    return skillMinutes
        .filterKeys { it != "general" }
        .minByOrNull { (_, minutes) -> minutes }
        ?.let { it.key to it.value }
}

private fun resolvedSkills(entries: List<PracticeLogEntry>, routines: List<PracticeRoutine>): Map<String, Int> {
    val routineSkills = routines.associate { routine ->
        routine.id to routine.blocks.groupBy { it.skill ?: "general" }.mapValues { (_, blocks) -> blocks.sumOf { it.minutes } }
    }
    val result = mutableMapOf<String, Int>()
    entries.forEach { entry ->
        val skills = entry.skillMinutes.ifEmpty { allocateLegacy(entry.minutes, routineSkills[entry.routineId]) }
        skills.forEach { (skill, minutes) -> result[skill] = (result[skill] ?: 0) + minutes }
    }
    return result
}

private fun allocateLegacy(minutes: Int, planned: Map<String, Int>?): Map<String, Int> {
    if (planned.isNullOrEmpty()) return mapOf("general" to minutes)
    val plannedTotal = planned.values.sum().coerceAtLeast(1)
    val allocated = planned.mapValues { (_, value) -> value * minutes / plannedTotal }.toMutableMap()
    var missing = minutes - allocated.values.sum()
    planned.keys.sortedByDescending { skill -> (planned.getValue(skill) * minutes) % plannedTotal }.forEach { skill ->
        if (missing > 0) {
            allocated[skill] = allocated.getValue(skill) + 1
            missing -= 1
        }
    }
    return allocated.filterValues { it > 0 }
}

private fun streak(activeDays: Set<String>, now: Calendar): Int {
    val cursor = now.clone() as Calendar
    if (dateKey(cursor) !in activeDays) cursor.add(Calendar.DAY_OF_YEAR, -1)
    var count = 0
    while (dateKey(cursor) in activeDays) {
        count += 1
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }
    return count
}

private fun lastDays(byDay: Map<String, Int>, now: Calendar): List<DayMinutes> {
    val cursor = now.clone() as Calendar
    return List(7) {
        val date = dateKey(cursor)
        cursor.add(Calendar.DAY_OF_YEAR, -1)
        DayMinutes(date, byDay[date] ?: 0)
    }
}

private fun weekStart(calendar: Calendar): String {
    val start = calendar.clone() as Calendar
    val offset = (start.get(Calendar.DAY_OF_WEEK) + 5) % 7
    start.add(Calendar.DAY_OF_YEAR, -offset)
    return dateKey(start)
}

private fun dateKey(calendar: Calendar): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)

private fun skillLabel(skill: String): String = when (skill) {
    "arpegios" -> "Arpeggios"
    "cambios-acordes" -> "Chord changes"
    "patrones" -> "Patterns"
    "velocidad" -> "Speed"
    "tecnica" -> "Technique"
    "repertorio" -> "Repertoire"
    else -> "General practice"
}
