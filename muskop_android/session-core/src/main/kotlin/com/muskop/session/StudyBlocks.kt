package com.muskop.session

import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

enum class StudyBlockKind(val value: String) { LEVELS("levels"), SONG("song"), CUSTOM("custom") }
enum class StudyBlockStatus(val value: String) { ACTIVE("active"), COMPLETED("completed"), ARCHIVED("archived") }
enum class StudyStageStatus(val value: String) { PLANNED("planned"), CURRENT("current"), COMPLETED("completed") }
enum class StudyItemStatus(val value: String) { PLANNED("planned"), CURRENT("current"), COMPLETED("completed"), SKIPPED("skipped") }

data class StudyItem(
    val id: String,
    val resourceId: String,
    val role: String?,
    val status: StudyItemStatus?,
    val addedAt: String?,
    val completedAt: String?,
    val resourceAvailable: Boolean,
)

data class StudyStage(
    val id: String,
    val title: String,
    val order: Int,
    val status: StudyStageStatus?,
    val notes: String?,
    val items: List<StudyItem>,
)

data class StudyBlock(
    val id: String,
    val title: String,
    val kind: StudyBlockKind?,
    val description: String?,
    val status: StudyBlockStatus?,
    val createdAt: String?,
    val updatedAt: String?,
    val stages: List<StudyStage>,
)

data class StudyItemInput(
    val id: String? = null,
    val resourceId: String,
    val role: String? = null,
    val status: StudyItemStatus = StudyItemStatus.PLANNED,
)

data class StudyStageInput(
    val id: String? = null,
    val title: String,
    val status: StudyStageStatus = StudyStageStatus.PLANNED,
    val notes: String? = null,
    val items: List<StudyItemInput> = emptyList(),
)

data class StudyBlockInput(
    val id: String? = null,
    val title: String,
    val kind: StudyBlockKind,
    val description: String? = null,
    val status: StudyBlockStatus = StudyBlockStatus.ACTIVE,
    val stages: List<StudyStageInput> = emptyList(),
)

fun SessionDocument.studyBlocks(): List<StudyBlock> {
    val resourceIds = resources().mapTo(mutableSetOf()) { it.id }
    return (root["studyBlocks"] as? JsonArray).orEmpty().mapNotNull { element ->
        val block = element as? JsonObject ?: return@mapNotNull null
        val id = block.stringValue("id") ?: return@mapNotNull null
        val title = block.stringValue("title") ?: return@mapNotNull null
        StudyBlock(
            id = id,
            title = title,
            kind = block.enumValue("kind", StudyBlockKind.entries, StudyBlockKind::value),
            description = block.stringValue("description"),
            status = block.enumValue("status", StudyBlockStatus.entries, StudyBlockStatus::value),
            createdAt = block.stringValue("createdAt"),
            updatedAt = block.stringValue("updatedAt"),
            stages = block.objectList("stages").mapNotNull stageLoop@{ stage ->
                val stageId = stage.stringValue("id") ?: return@stageLoop null
                val stageTitle = stage.stringValue("title") ?: return@stageLoop null
                StudyStage(
                    id = stageId,
                    title = stageTitle,
                    order = stage["order"]?.jsonPrimitive?.intOrNull ?: 0,
                    status = stage.enumValue("status", StudyStageStatus.entries, StudyStageStatus::value),
                    notes = stage.stringValue("notes"),
                    items = stage.objectList("items").mapNotNull itemLoop@{ item ->
                        val itemId = item.stringValue("id") ?: return@itemLoop null
                        val resourceId = item.stringValue("resourceId") ?: return@itemLoop null
                        StudyItem(
                            itemId, resourceId, item.stringValue("role"),
                            item.enumValue("status", StudyItemStatus.entries, StudyItemStatus::value),
                            item.stringValue("addedAt"), item.stringValue("completedAt"), resourceId in resourceIds,
                        )
                    },
                )
            }.sortedBy(StudyStage::order),
        )
    }
}

fun SessionDocument.saveStudyBlock(input: StudyBlockInput): SessionDocument {
    validateStudyBlock(input)
    val blocks = (root["studyBlocks"] as? JsonArray).orEmpty()
    val id = input.id ?: UUID.randomUUID().toString()
    val matches = blocks.filterIsInstance<JsonObject>().filter { it.stringValue("id") == id }
    require(matches.size <= 1) { "Study block id is ambiguous" }
    val existing = matches.singleOrNull()
    val now = Instant.now().toString()
    val existingStages = existing?.objectList("stages").orEmpty().associateBy { it.stringValue("id") }
    val stages = input.stages.mapIndexed { order, stage ->
        val stageId = stage.id ?: UUID.randomUUID().toString()
        val previous = existingStages[stageId]
        val previousItems = previous?.objectList("items").orEmpty().associateBy { it.stringValue("id") }
        val items = stage.items.map { item ->
            val itemId = item.id ?: UUID.randomUUID().toString()
            val old = previousItems[itemId]
            val wasCompleted = old?.stringValue("status") == StudyItemStatus.COMPLETED.value
            JsonObject((old?.toMutableMap() ?: mutableMapOf()).apply {
                this["id"] = JsonPrimitive(itemId)
                this["resourceId"] = JsonPrimitive(item.resourceId)
                this["role"] = item.role.trimOrNull().asJson()
                this["status"] = JsonPrimitive(item.status.value)
                this["addedAt"] = old?.get("addedAt") ?: JsonPrimitive(now)
                this["completedAt"] = when {
                    item.status == StudyItemStatus.COMPLETED && wasCompleted -> old?.get("completedAt") ?: JsonPrimitive(now)
                    item.status == StudyItemStatus.COMPLETED -> JsonPrimitive(now)
                    else -> JsonNull
                }
            })
        }
        JsonObject((previous?.toMutableMap() ?: mutableMapOf()).apply {
            this["id"] = JsonPrimitive(stageId)
            this["title"] = JsonPrimitive(stage.title.trim())
            this["order"] = JsonPrimitive(order)
            this["status"] = JsonPrimitive(stage.status.value)
            this["notes"] = stage.notes.trimOrNull().asJson()
            this["items"] = JsonArray(items)
        })
    }
    val saved = JsonObject((existing?.toMutableMap() ?: mutableMapOf()).apply {
        this["id"] = JsonPrimitive(id)
        this["title"] = JsonPrimitive(input.title.trim())
        this["kind"] = JsonPrimitive(input.kind.value)
        this["description"] = input.description.trimOrNull().asJson()
        this["status"] = JsonPrimitive(input.status.value)
        this["createdAt"] = existing?.get("createdAt") ?: JsonPrimitive(now)
        this["updatedAt"] = JsonPrimitive(now)
        this["stages"] = JsonArray(stages)
    })
    val updated = blocks.map { if ((it as? JsonObject)?.stringValue("id") == id) saved else it }.toMutableList()
    if (existing == null) updated += saved
    return withRootValue("studyBlocks", JsonArray(updated))
}

fun SessionDocument.updateStudyItemStatus(
    blockId: String,
    stageId: String,
    itemId: String,
    status: StudyItemStatus,
): SessionDocument {
    val blocks = (root["studyBlocks"] as? JsonArray).orEmpty()
    var matches = 0
    val now = Instant.now().toString()
    val updated = blocks.map blockLoop@{ blockElement ->
        val block = blockElement as? JsonObject ?: return@blockLoop blockElement
        if (block.stringValue("id") != blockId) return@blockLoop blockElement
        val stages = (block["stages"] as? JsonArray).orEmpty().map stageLoop@{ stageElement ->
            val stage = stageElement as? JsonObject ?: return@stageLoop stageElement
            if (stage.stringValue("id") != stageId) return@stageLoop stageElement
            val items = (stage["items"] as? JsonArray).orEmpty().map itemLoop@{ itemElement ->
                val item = itemElement as? JsonObject ?: return@itemLoop itemElement
                if (item.stringValue("id") != itemId) return@itemLoop itemElement
                matches += 1
                JsonObject(item.toMutableMap().apply {
                    val alreadyCompleted = item.stringValue("status") == StudyItemStatus.COMPLETED.value
                    this["status"] = JsonPrimitive(status.value)
                    this["completedAt"] = when {
                        status != StudyItemStatus.COMPLETED -> JsonNull
                        alreadyCompleted -> item["completedAt"] ?: JsonPrimitive(now)
                        else -> JsonPrimitive(now)
                    }
                })
            }
            JsonObject(stage.toMutableMap().apply { this["items"] = JsonArray(items) })
        }
        JsonObject(block.toMutableMap().apply {
            this["stages"] = JsonArray(stages)
            this["updatedAt"] = JsonPrimitive(now)
        })
    }
    require(matches == 1) { "Study item is missing or ambiguous" }
    return withRootValue("studyBlocks", JsonArray(updated))
}

fun SessionDocument.deleteStudyBlock(blockId: String): SessionDocument {
    val blocks = (root["studyBlocks"] as? JsonArray).orEmpty()
    val block = blocks.filterIsInstance<JsonObject>().singleOrNull { it.stringValue("id") == blockId }
        ?: throw IllegalArgumentException("Study block is missing or ambiguous")
    val trash = (root["trash"] as? JsonArray).orEmpty()
    val archived = JsonObject(mapOf(
        "id" to JsonPrimitive(UUID.randomUUID().toString()),
        "kind" to JsonPrimitive("studyBlock"),
        "studyBlock" to block,
    ))
    return withRootValues(mapOf(
        "studyBlocks" to JsonArray(blocks.filterNot { it === block }),
        "trash" to JsonArray(trash + archived),
    ))
}

private fun validateStudyBlock(input: StudyBlockInput) {
    require(input.title.isNotBlank()) { "Study block title is required" }
    require(input.stages.mapNotNull { it.id }.let { it.size == it.distinct().size }) { "Stage ids must be unique" }
    input.stages.forEach { stage ->
        require(stage.title.isNotBlank()) { "Stage title is required" }
        require(stage.items.all { it.resourceId.isNotBlank() }) { "Study items need a resource id" }
        require(stage.items.mapNotNull { it.id }.let { it.size == it.distinct().size }) { "Item ids must be unique within a stage" }
    }
}

private fun <T> JsonObject.enumValue(key: String, values: List<T>, raw: (T) -> String): T? =
    stringValue(key)?.let { value -> values.firstOrNull { raw(it) == value } }

private fun String?.trimOrNull(): String? = this?.trim()?.takeIf(String::isNotEmpty)
private fun String?.asJson(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull
