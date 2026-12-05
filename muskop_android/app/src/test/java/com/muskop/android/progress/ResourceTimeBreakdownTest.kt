package com.muskop.android.progress

import com.muskop.session.PracticeLogEntry
import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.test.Test
import kotlin.test.assertEquals

class ResourceTimeBreakdownTest {
    @Test fun `periods exclude future dates and preserve unattributed time`() {
        fun entry(date: String, id: String, seconds: Int, resources: Map<String, Int>) =
            PracticeLogEntry(date, "free", null, seconds / 60, seconds, true, emptyMap(), id, resources)
        val entries = listOf(
            entry("2026-03-01", "a", 120, mapOf("r" to 90)),
            entry("2026-03-01", "a", 120, mapOf("r" to 90)),
            entry("2026-02-28", "b", 60, emptyMap()),
            entry("2026-03-02", "c", 60, mapOf("r" to 60)),
        )
        val now = GregorianCalendar(2026, Calendar.MARCH, 1)
        assertEquals(ResourceTimeBreakdown(mapOf("r" to 90L), 30L), ResourceTimeBreakdown.from(entries, "day", now))
        assertEquals(ResourceTimeBreakdown(mapOf("r" to 90L), 90L), ResourceTimeBreakdown.from(entries, "week", now))
        assertEquals(ResourceTimeBreakdown(mapOf("r" to 90L), 30L), ResourceTimeBreakdown.from(entries, "month", now))
    }
}
