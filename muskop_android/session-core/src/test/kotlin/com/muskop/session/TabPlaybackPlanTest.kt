package com.muskop.session

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class TabPlaybackPlanTest {
    @Test fun `standard tuning without octaves maps low and high E`() {
        val plan = tabPlaybackPlan(resource(measures = """[{"events":[{"beat":1,"duration":"quarter","notes":[
          {"string":6,"fret":0},{"string":1,"fret":0}]}]}]"""), 0)
        assertNotNull(plan)
        assertEquals(2, plan.notes.size)
        assertTrue(abs(plan.notes[0].frequencyHz - 82.4069) < 0.01)
        assertTrue(abs(plan.notes[1].frequencyHz - 329.6276) < 0.01)
    }

    @Test fun `plan preserves chords rests durations and section tempo`() {
        val plan = tabPlaybackPlan(resource(
            sectionBpm = 60,
            measures = """[{"events":[
              {"beat":1,"duration":"eighth","notes":[{"string":6,"fret":0},{"string":2,"fret":1}]},
              {"beat":1.5,"duration":"eighth","notes":[]},
              {"beat":2,"duration":"half","notes":[{"string":1,"fret":3}]}
            ]}]""",
        ), 0)
        assertNotNull(plan)
        assertEquals(60, plan.bpm)
        assertEquals(4.0, plan.durationSeconds)
        assertEquals(listOf(0.0, 0.0, 1.0), plan.notes.map { it.startSeconds })
        assertEquals(listOf(0.5, 0.5, 2.0), plan.notes.map { it.durationSeconds })
    }

    @Test fun `measure selection starts at zero and keeps the timeline length`() {
        val plan = tabPlaybackPlan(resource(measures = """[
          {"events":[{"beat":4,"duration":"quarter","notes":[{"string":1,"fret":0}]}]},
          {"events":[{"beat":2,"duration":"quarter","notes":[{"string":1,"fret":1}]}]}
        ]"""), sectionIndex = 0, measureIndex = 1)
        assertNotNull(plan)
        assertEquals(0.75, plan.notes.single().startSeconds)
        assertEquals(3.0, plan.durationSeconds)
    }

    @Test fun `unsupported resources scopes and signatures do not create a plan`() {
        val tab = resource(measures = "[]")
        assertNull(tabPlaybackPlan(tab, 0))
        assertNull(tabPlaybackPlan(tab.copy(type = "THEORY"), 0))
        assertNull(tabPlaybackPlan(tab.copy(content = Json.parseToJsonElement("""{"timeSignature":"free","sections":[]}""")), 0))
        assertNull(tabPlaybackPlan(resource(measures = "[{}]"), 2))
    }

    private fun resource(
        sectionBpm: Int? = null,
        measures: String,
    ): SessionResource {
        val bpm = sectionBpm?.let { "\"bpm\":$it," }.orEmpty()
        val content = Json.parseToJsonElement("""{
          "version":2,"tuning":["E","A","D","G","B","E"],
          "timeSignature":"4/4","baseBpm":80,
          "sections":[{$bpm"kind":"tab","name":"Study","measures":$measures}]
        }""")
        return SessionResource("r1", "Study", "TAB", null, emptyList(), content, null)
    }
}
