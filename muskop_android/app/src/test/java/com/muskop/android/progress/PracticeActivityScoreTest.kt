package com.muskop.android.progress

import kotlin.test.Test
import kotlin.test.assertEquals
import java.util.Calendar
import java.util.GregorianCalendar

class PracticeActivityScoreTest {
    @Test fun `activity combines consistency and time with capped values`() {
        assertEquals(0, practiceActivityScore(0, 0))
        assertEquals(50, practiceActivityScore(5, 9_000))
        assertEquals(100, practiceActivityScore(10, 18_000))
        assertEquals(100, practiceActivityScore(30, 100_000))
        assertEquals(0, practiceActivityScore(-1, -1))
    }

    @Test fun `streak counts consecutive days ending today or yesterday`() {
        val today = GregorianCalendar(2026, Calendar.MARCH, 1)
        assertEquals(3, areaCurrentStreak(setOf("2026-03-01", "2026-02-28", "2026-02-27"), today))
        assertEquals(2, areaCurrentStreak(setOf("2026-02-28", "2026-02-27"), today))
        assertEquals(0, areaCurrentStreak(setOf("2026-02-27"), today))
    }
}
