package com.muskop.session

/** Accumulates active intervals from a monotonic clock. Only whole seconds enter the session. */
class PracticeClock(private val nowMillis: () -> Long) {
    private var previous: Long? = null
    private var remainder = 0L

    fun start() {
        if (previous == null) previous = nowMillis()
    }

    fun takeSeconds(pause: Boolean = false): Int {
        val start = previous ?: return 0
        val now = nowMillis()
        val active = remainder + (now - start)
        previous = if (pause) null else now
        remainder = active % 1000
        return (active / 1000).toInt()
    }
}
