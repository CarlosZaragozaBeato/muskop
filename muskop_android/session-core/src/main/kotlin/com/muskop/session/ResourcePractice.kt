package com.muskop.session

import java.time.Instant

/** Time that actually elapsed. A resource may be absent without losing total/skill time. */
data class PracticeTime(
    val skillSeconds: Map<String, Int> = emptyMap(),
    val resourceSeconds: Map<String, Int> = emptyMap(),
    val resourceLastPracticedAt: Map<String, String> = emptyMap(),
) : java.io.Serializable {
    val totalSeconds: Int get() = skillSeconds.values.sum()

    fun tick(skill: String, resourceId: String?, at: String = Instant.now().toString()): PracticeTime =
        addSeconds(skill, resourceId, 1, at)
}

fun PracticeTime.addSeconds(skill: String, resourceId: String?, seconds: Int, at: String = Instant.now().toString()): PracticeTime {
    require(seconds > 0)
    val skills = skillSeconds + (skill to ((skillSeconds[skill] ?: 0) + seconds))
    if (resourceId.isNullOrBlank()) return copy(skillSeconds = skills)
    return copy(
        skillSeconds = skills,
        resourceSeconds = resourceSeconds + (resourceId to ((resourceSeconds[resourceId] ?: 0) + seconds)),
        resourceLastPracticedAt = resourceLastPracticedAt + (resourceId to at),
    )
}

data class ResourcePracticeSummary(val totalSeconds: Long, val lastPracticedAt: String?, val practiceCount: Int)

/** Aggregate the complete resource history in one pass for list screens. */
fun SessionDocument.resourcePracticeSummaries(): Map<String, ResourcePracticeSummary> {
    val entries = practiceEntries()
    data class Accumulator(var seconds: Long = 0, var last: Instant? = null, var count: Int = 0)
    val totals = mutableMapOf<String, Accumulator>()
    entries.forEach { entry ->
        entry.resourceSeconds.filterValues { it > 0 }.forEach { (resourceId, seconds) ->
            val accumulator = totals.getOrPut(resourceId) { Accumulator() }
            accumulator.seconds += seconds.toLong()
            accumulator.count += 1
            entry.resourceLastPracticedAt[resourceId]
                ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                ?.let { at -> if (accumulator.last?.let { previous -> at > previous } != false) accumulator.last = at }
        }
    }
    return totals.mapValues { (_, value) ->
        ResourcePracticeSummary(value.seconds, value.last?.toString(), value.count)
    }
}

fun SessionDocument.resourcePracticeSummary(resourceId: String): ResourcePracticeSummary =
    resourcePracticeSummaries()[resourceId] ?: ResourcePracticeSummary(0, null, 0)

internal fun validateResourcePractice(seconds: Map<String, Int>, lastAt: Map<String, String>, totalSeconds: Int) {
    require(seconds.keys.all { it.isNotBlank() } && seconds.values.all { it >= 0 }) { "Resource seconds must be non-negative with non-empty ids" }
    require(seconds.values.sumOf { it.toLong() } <= totalSeconds.toLong()) { "Resource time cannot exceed total practice time" }
    require(lastAt.keys == seconds.filterValues { it > 0 }.keys) { "Each practiced resource needs its last practice time" }
    require(lastAt.values.all { runCatching { Instant.parse(it) }.isSuccess }) { "Resource practice times must be ISO instants" }
}
