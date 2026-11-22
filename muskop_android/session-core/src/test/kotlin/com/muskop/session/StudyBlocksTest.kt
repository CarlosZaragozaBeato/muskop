package com.muskop.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class StudyBlocksTest {
    private fun session() = SessionFactory.create("Study")
        .saveResource(ResourceEditorInput("r1", "Level 1", "TAB", null, emptyList(), theoryContent("One")))
        .saveResource(ResourceEditorInput("r2", "Song", "TAB", null, emptyList(), theoryContent("Two")))
        .withRootValue("custom", JsonPrimitive("keep"))

    private fun input() = StudyBlockInput(
        id = "block",
        title = "Technique levels",
        kind = StudyBlockKind.LEVELS,
        description = "Ten levels",
        stages = listOf(
            StudyStageInput("s1", "Level 1", StudyStageStatus.CURRENT, items = listOf(
                StudyItemInput("i1", "r1", "exercise", StudyItemStatus.CURRENT),
            )),
            StudyStageInput("s2", "Level 2", items = listOf(
                StudyItemInput("i2", "r2", "application"),
            )),
        ),
    )

    @Test fun `study blocks round trip with stable ordered ids and missing resources remain visible`() {
        val saved = session().saveStudyBlock(input())
        val reopened = SessionImporter.fromJson(saved.toJson())
        val block = reopened.studyBlocks().single()
        assertEquals(listOf("s1", "s2"), block.stages.map { it.id })
        assertTrue(block.stages.flatMap { it.items }.all { it.resourceAvailable })
        assertNotNull(block.createdAt)
        assertNotNull(block.updatedAt)
        assertEquals("keep", reopened.toJsonObject().getValue("custom").jsonPrimitive.content)

        val withoutResource = reopened.deleteResource("r1")
        val missing = withoutResource.studyBlocks().single().stages.first().items.single()
        assertEquals("r1", missing.resourceId)
        assertFalse(missing.resourceAvailable)
    }

    @Test fun `editing reorders stages and preserves unknown fields on retained identities`() {
        val saved = session().saveStudyBlock(input())
        val rawBlock = (saved.toJsonObject().getValue("studyBlocks") as JsonArray).single().jsonObject
        val stages = rawBlock.getValue("stages").jsonArray
        val firstStage = stages.first().jsonObject
        val firstItem = firstStage.getValue("items").jsonArray.first().jsonObject
        val futureItem = JsonObject(firstItem + ("futureItem" to JsonPrimitive(true)))
        val futureStage = JsonObject(firstStage + mapOf(
            "futureStage" to JsonPrimitive(true),
            "items" to JsonArray(listOf(futureItem)),
        ))
        val futureBlock = JsonObject(rawBlock + mapOf(
            "futureBlock" to JsonPrimitive(true),
            "stages" to JsonArray(listOf(futureStage, stages[1])),
        ))
        val imported = saved.withRootValue("studyBlocks", JsonArray(listOf(futureBlock)))
        val edited = imported.saveStudyBlock(input().copy(
            title = "Renamed",
            stages = listOf(input().stages[1], input().stages[0]),
        ))
        val result = edited.toJsonObject().getValue("studyBlocks").jsonArray.single().jsonObject
        assertEquals(true, result.getValue("futureBlock").jsonPrimitive.content.toBoolean())
        val reordered = result.getValue("stages").jsonArray
        assertEquals(listOf("s2", "s1"), reordered.map { it.jsonObject.getValue("id").jsonPrimitive.content })
        val retained = reordered[1].jsonObject
        assertEquals(true, retained.getValue("futureStage").jsonPrimitive.content.toBoolean())
        assertEquals(true, retained.getValue("items").jsonArray.single().jsonObject.getValue("futureItem").jsonPrimitive.content.toBoolean())
    }

    @Test fun `item status updates one item and block deletion archives without deleting resources`() {
        val saved = session().saveStudyBlock(input())
        val completed = saved.updateStudyItemStatus("block", "s1", "i1", StudyItemStatus.COMPLETED)
        val item = completed.studyBlocks().single().stages.first().items.single()
        assertEquals(StudyItemStatus.COMPLETED, item.status)
        assertNotNull(item.completedAt)
        assertEquals(2, completed.resources().size)

        val deleted = completed.deleteStudyBlock("block")
        assertTrue(deleted.studyBlocks().isEmpty())
        assertEquals(2, deleted.resources().size)
        val trash = deleted.toJsonObject().getValue("trash").jsonArray
        assertEquals("studyBlock", trash.last().jsonObject.getValue("kind").jsonPrimitive.content)
    }
}
