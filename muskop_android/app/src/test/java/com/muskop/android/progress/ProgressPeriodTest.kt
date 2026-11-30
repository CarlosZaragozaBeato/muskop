package com.muskop.android.progress

import com.muskop.session.PracticeLogEntry
import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.test.Test
import kotlin.test.assertEquals

class ProgressPeriodTest {
    @Test fun `day week month and year use calendar boundaries`() {
        fun entry(date: String, id: String) =
            PracticeLogEntry(date, "free", null, 1, 60, true, emptyMap(), id, emptyMap())
        val entries = listOf(
            entry("2025-12-31", "old-year"),
            entry("2026-02-28", "old-month"),
            entry("2026-03-01", "old-week"),
            entry("2026-03-02", "monday"),
            entry("2026-03-04", "today"),
            entry("2026-03-05", "future"),
        )
        val now = GregorianCalendar(2026, Calendar.MARCH, 4)

        assertEquals(listOf("today"), entriesInPeriod(entries, "day", now).mapNotNull { it.id })
        assertEquals(listOf("monday", "today"), entriesInPeriod(entries, "week", now).mapNotNull { it.id })
        assertEquals(listOf("old-week", "monday", "today"), entriesInPeriod(entries, "month", now).mapNotNull { it.id })
        assertEquals(listOf("old-month", "old-week", "monday", "today"), entriesInPeriod(entries, "year", now).mapNotNull { it.id })
    }
}
