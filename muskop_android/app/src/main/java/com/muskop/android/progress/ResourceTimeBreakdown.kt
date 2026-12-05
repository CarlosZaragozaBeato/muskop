package com.muskop.android.progress

import com.muskop.session.distinctPractices
import com.muskop.session.PracticeLogEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal data class ResourceTimeBreakdown(
    val secondsByResource: Map<String, Long>,
    val unattributedSeconds: Long,
) {
    companion object {
        fun from(entries: List<PracticeLogEntry>, period: String, now: Calendar = Calendar.getInstance()): ResourceTimeBreakdown {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = formatter.format(now.time)
            val start = (now.clone() as Calendar).apply {
                when (period) {
                    "week" -> {
                        val mondayOffset = (get(Calendar.DAY_OF_WEEK) + 5) % 7
                        add(Calendar.DAY_OF_YEAR, -mondayOffset)
                    }
                    "month" -> set(Calendar.DAY_OF_MONTH, 1)
                    "year" -> set(Calendar.DAY_OF_YEAR, 1)
                }
            }.let { if (period == "all") "0000-00-00" else formatter.format(it.time) }
            val resources = mutableMapOf<String, Long>()
            var unattributed = 0L
            entries.distinctPractices().forEach { entry ->
                if (entry.date !in start..today) return@forEach
                val attributed = entry.resourceSeconds.values.filter { it > 0 }.sumOf { it.toLong() }
                unattributed += (entry.seconds.toLong() - attributed).coerceAtLeast(0)
                entry.resourceSeconds.forEach { (id, seconds) ->
                    if (seconds > 0) resources[id] = (resources[id] ?: 0) + seconds
                }
            }
            return ResourceTimeBreakdown(resources, unattributed)
        }
    }
}
