package com.muskop.session

import kotlin.test.Test
import kotlin.test.assertEquals

class PracticeClockTest {
    @Test fun `late updates and changes of resource do not reset the active interval`() {
        var now = 0L
        val clock = PracticeClock { now }
        var time = PracticeTime()
        clock.start()
        now = 2_750
        time = time.addSeconds("general", "a", seconds = clock.takeSeconds())
        now = 3_120
        time = time.addSeconds("arpegios", "b", seconds = clock.takeSeconds())
        now = 6_020
        time = time.addSeconds("arpegios", null, seconds = clock.takeSeconds(pause = true))
        assertEquals(6, time.totalSeconds)
        assertEquals(mapOf("a" to 2, "b" to 1), time.resourceSeconds)
        assertEquals(mapOf("general" to 2, "arpegios" to 4), time.skillSeconds)
        assertEquals(0, clock.takeSeconds())
    }

    @Test fun `paused intervals contribute nothing and active fractions survive a pause`() {
        var now = 0L
        val clock = PracticeClock { now }
        clock.start()
        now = 650
        assertEquals(0, clock.takeSeconds(pause = true))
        now = 90_000
        assertEquals(0, clock.takeSeconds())
        clock.start()
        now += 350
        clock.start()
        assertEquals(1, clock.takeSeconds())
    }
}
