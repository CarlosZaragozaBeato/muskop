package com.muskop.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class RoutineImportTest {
    private val resource = SessionResource(
        id = "resource-1",
        title = "My exercise",
        type = "THEORY",
        category = null,
        tags = emptyList(),
        content = JsonObject(emptyMap()),
        exercise = null,
        learning = null,
        organization = null,
    )

    @Test fun `historical routine opens as a new draft and resolves a unique resource title`() {
        val draft = prepareRoutineImport(routineJson(), listOf(resource))

        assertEquals("Daily fingerstyle", draft.routine.name)
        assertEquals("resource-1", draft.routine.blocks.single().resourceId)
        assertEquals(emptyList(), draft.warnings)
        assertNull(draft.routine.id)
        assertNull(draft.routine.blocks.single().id)
    }

    @Test fun `routine package prepares every routine and aggregates warnings`() {
        val raw = """{"muskopRoutines":1,"routines":[
          {"name":"First routine","blocks":[{"name":"PIMA","minutes":10,"resourceTitle":"My exercise"}]},
          {"name":"Second routine","blocks":[{"name":"Review","minutes":5,"resourceTitle":"Missing"}]}
        ]}"""

        val batch = prepareRoutineImports(raw, listOf(resource))

        assertEquals(listOf("First routine", "Second routine"), batch.routines.map { it.name })
        assertEquals("resource-1", batch.routines.first().blocks.single().resourceId)
        assertEquals(1, batch.warnings.size)
        assertTrue(batch.warnings.single().contains("Missing"))
    }

    @Test fun `routine package saves all routines atomically with fresh identities`() {
        val raw = """{"muskopRoutines":1,"routines":[
          {"name":"First","future":"one","blocks":[{"name":"A","minutes":5}]},
          {"name":"Second","future":"two","blocks":[{"name":"B","minutes":10}]}
        ]}"""
        val original = SessionFactory.create("Test")
        val updated = original.importRoutines(prepareRoutineImports(raw, emptyList()))

        assertEquals(listOf("First", "Second"), updated.routines().map { it.name })
        assertEquals(2, updated.routines().map { it.id }.toSet().size)
        val saved = updated.toJsonObject().getValue("routines").jsonArray.map { it.jsonObject }
        assertEquals(listOf("one", "two"), saved.map { it.getValue("future").jsonPrimitive.content })
        assertEquals(original.resources(), updated.resources())
        assertEquals(original.practiceEntries(), updated.practiceEntries())
        assertEquals(updated.toJsonObject(), SessionImporter.fromJson(updated.toJson()).toJsonObject())
    }

    @Test fun `saving imported draft assigns fresh ids and preserves unknown fields`() {
        val original = SessionFactory.create("Test")
        val imported = prepareRoutineImport(routineJson(), listOf(resource)).routine
        val edited = imported.copy(
            name = "Edited routine",
            blocks = imported.blocks.map { it.copy(notes = "Edited notes") },
        )
        val updated = original.saveRoutine(edited)
        val saved = updated.toJsonObject().getValue("routines").jsonArray.single().jsonObject
        val block = saved.getValue("blocks").jsonArray.single().jsonObject

        assertTrue(saved.getValue("id").jsonPrimitive.content.isNotBlank())
        assertTrue(block.getValue("id").jsonPrimitive.content.isNotBlank())
        assertEquals("keep", saved.getValue("future").jsonPrimitive.content)
        assertEquals("block-keep", block.getValue("futureBlock").jsonPrimitive.content)
        assertEquals("Edited routine", saved.getValue("name").jsonPrimitive.content)
        assertEquals("Edited notes", block.getValue("notes").jsonPrimitive.content)
        assertTrue("muskopRoutine" !in saved)
        assertEquals(original.resources(), updated.resources())
        assertEquals(original.practiceEntries(), updated.practiceEntries())
    }

    @Test fun `missing and ambiguous resources stay unlinked with a warning`() {
        val missing = prepareRoutineImport(routineJson(), emptyList())
        assertNull(missing.routine.blocks.single().resourceId)
        assertTrue(missing.warnings.single().contains("was not found"))

        val duplicate = resource.copy(id = "resource-2")
        val ambiguous = prepareRoutineImport(routineJson(), listOf(resource, duplicate))
        assertNull(ambiguous.routine.blocks.single().resourceId)
        assertTrue(ambiguous.warnings.single().contains("several resources"))
    }

    @Test fun `invalid routines and unrelated packages are rejected before editing`() {
        listOf(
            "[]",
            "{}",
            "{\"muskopRoutine\":2,\"name\":\"Bad\",\"blocks\":[]}",
            "{\"muskopSession\":2}",
            "{\"muskopResources\":1}",
            "{\"muskopRoutines\":2,\"routines\":[]}",
            "{\"muskopRoutines\":1,\"routines\":[]}",
            "{\"name\":\"No version\",\"blocks\":[{\"name\":\"A\",\"minutes\":5}]}",
            "{\"muskopRoutine\":1,\"name\":\"Bad\",\"blocks\":[{\"name\":\"A\",\"minutes\":0}]}",
            "{\"muskopRoutine\":1,\"name\":\"Bad\",\"blocks\":[{\"name\":\"A\",\"minutes\":5,\"bpm\":500}]}",
        ).forEach { raw -> assertFailsWith<IllegalArgumentException> { prepareRoutineImport(raw, emptyList()) } }
        assertFailsWith<IllegalArgumentException> {
            prepareRoutineImport(" ".repeat(MAX_ROUTINE_IMPORT_BYTES + 1), emptyList())
        }
    }

    private fun routineJson() = """{
      "muskopRoutine":1,
      "name":"Daily fingerstyle",
      "description":"Short review",
      "category":"daily",
      "future":"keep",
      "blocks":[{
        "name":"PIMA",
        "minutes":10,
        "bpm":60,
        "skill":"arpegios",
        "resourceTitle":"My exercise",
        "notes":"Stay relaxed",
        "futureBlock":"block-keep"
      }]
    }"""
}
