package com.muskop.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class StudyPathRoutineDraftTest {
    private fun resource(id: String, title: String, role: String, relation: String, bpm: Int? = null) =
        SessionResource(
            id = id,
            title = title,
            type = if (role == "theory") "THEORY" else "TAB",
            category = null,
            tags = emptyList(),
            content = kotlinx.serialization.json.Json.parseToJsonElement("""{
              "version":2,
              "musical":{"version":1,"role":"$role","concepts":[
                {"id":"transition:a-minor_to_c-major","label":"Am to C","relation":"$relation"}
              ]},
              "sections":[{"id":"part","kind":"tab","name":"Part"${bpm?.let { ",\"bpm\":$it" }.orEmpty()},"measures":[]}]
            }"""),
            exercise = null,
        )

    @Test fun `selected study path resources become an editable ordered routine draft`() {
        val theory = resource("theory", "Why changes matter", "theory", "explains")
        val exercise = resource("exercise", "Am to C drill", "exercise", "trains", 70)
        val target = resource("song", "Small song", "song", "uses", 90)
        val path = resourceStudyPath(target, listOf(theory, exercise, target))

        val draft = path.routineDraft(StudyPathRoutineSelection(
            explanationResourceIds = setOf(theory.id),
            preparationResourceIds = setOf(exercise.id),
        ))

        assertNull(draft.id)
        assertEquals("Small song study path", draft.name)
        assertEquals(listOf("theory", "exercise", "song"), draft.blocks.map { it.resourceId })
        assertEquals(listOf(5, 5, 10), draft.blocks.map { it.minutes })
        assertEquals(listOf(null, 70, 90), draft.blocks.map { it.bpm })
        assertEquals(listOf("general", "cambios-acordes", "repertorio"), draft.blocks.map { it.skill })
    }

    @Test fun `target remains when optional material is not selected`() {
        val target = resource("target", "Target", "fragment", "uses")
        val draft = resourceStudyPath(target, listOf(target)).routineDraft(StudyPathRoutineSelection())
        assertEquals(listOf("target"), draft.blocks.map { it.resourceId })
        assertEquals(10, draft.blocks.single().minutes)
    }

    @Test fun `selection cannot inject a resource outside the study path`() {
        val target = resource("target", "Target", "fragment", "uses")
        val path = resourceStudyPath(target, listOf(target))
        assertFailsWith<IllegalArgumentException> {
            path.routineDraft(StudyPathRoutineSelection(preparationResourceIds = setOf("other")))
        }
    }
}
