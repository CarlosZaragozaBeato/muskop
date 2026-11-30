package com.muskop.session

import java.util.UUID
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class ResourceEditorInput(
    val id: String?,
    val title: String,
    val type: String,
    val category: String?,
    val tags: List<String>,
    val content: JsonElement,
)

fun SessionDocument.saveResource(input: ResourceEditorInput): SessionDocument {
    require(input.title.isNotBlank()) { "Resource title is required" }
    require(input.type.isNotBlank()) { "Resource type is required" }
    val resources = root["resources"] as? JsonArray
        ?: throw SessionFormatException("The resources field must be a JSON array")
    val id = input.id ?: UUID.randomUUID().toString()
    val existing = resources.mapNotNull { it as? JsonObject }.firstOrNull { it.stringValue("id") == id }
    val updated = JsonObject(
        (existing?.toMutableMap() ?: mutableMapOf()).apply {
            this["id"] = JsonPrimitive(id)
            this["title"] = JsonPrimitive(input.title.trim())
            this["type"] = JsonPrimitive(input.type.trim())
            this["category"] = input.category.trimOrNull().asJson()
            val oldTags = existing?.get("tags") as? JsonArray
            val wasDaily = (oldTags?.firstOrNull() as? JsonPrimitive)?.content?.equals("Daily", ignoreCase = true) == true
            val organization = existing?.get("organization") as? JsonObject
            if (wasDaily && organization?.containsKey("daily") != true) {
                this["organization"] = JsonObject(organization.orEmpty() + ("daily" to JsonPrimitive(true)))
            }
            this["tags"] = JsonArray(input.tags.map(String::trim).filter(String::isNotEmpty).distinct().take(1).map(::JsonPrimitive))
            this["content"] = input.content
        },
    )
    val next = resources.map { element ->
        if ((element as? JsonObject)?.stringValue("id") == id) updated else element
    }.toMutableList()
    if (existing == null) next += updated
    return withRootValue("resources", JsonArray(next))
}

fun SessionDocument.deleteResource(resourceId: String): SessionDocument {
    require(resourceId.isNotBlank()) { "Resource id is required" }
    return moveResourcesToTrash(setOf(resourceId))
}

fun SessionDocument.deleteCompletedResources(confirmedIds: Set<String>): SessionDocument {
    val completedIds = resources().filter { it.organizationStatus() == ResourceStatus.COMPLETED }.map { it.id }.toSet()
    require(completedIds == confirmedIds) { "Completed resources have changed. Review the count and try again." }
    return if (completedIds.isEmpty()) this else moveResourcesToTrash(completedIds)
}

private fun SessionDocument.moveResourcesToTrash(ids: Set<String>): SessionDocument {
    val resources = root["resources"] as? JsonArray
        ?: throw SessionFormatException("The resources field must be a JSON array")
    val (removed, kept) = resources.partition { (it as? JsonObject)?.stringValue("id") in ids }
    require(removed.size == ids.size && removed.map { (it as JsonObject).stringValue("id") }.toSet() == ids) {
        "A resource is missing or has an ambiguous ID."
    }
    val trash = root["trash"] as? JsonArray ?: JsonArray(emptyList())
    val archived = removed.map { original ->
        JsonObject(mapOf(
            "id" to JsonPrimitive(UUID.randomUUID().toString()),
            "kind" to JsonPrimitive("resource"),
            "resource" to original,
        ))
    }
    val routines = root["routines"] as? JsonArray
        ?: throw SessionFormatException("The routines field must be a JSON array")
    val updatedRoutines = JsonArray(routines.map routineLoop@{ item ->
        val routine = item as? JsonObject ?: return@routineLoop item
        val blocks = routine["blocks"] as? JsonArray ?: return@routineLoop item
        val updatedBlocks = JsonArray(blocks.map blockLoop@{ entry ->
            val block = entry as? JsonObject ?: return@blockLoop entry
            if (block.stringValue("resourceId") !in ids) entry
            else JsonObject(block.toMutableMap().apply { this["resourceId"] = JsonNull })
        })
        JsonObject(routine.toMutableMap().apply { this["blocks"] = updatedBlocks })
    })
    return withRootValues(mapOf(
        "resources" to JsonArray(kept),
        "trash" to JsonArray(trash + archived),
        "routines" to updatedRoutines,
    ))
}

fun theoryContent(body: String, previous: JsonElement? = null): JsonObject = JsonObject(
    ((previous as? JsonObject)?.toMap() ?: emptyMap()) +
        mapOf("kind" to JsonPrimitive("theory"), "body" to JsonPrimitive(body)),
)

private fun String?.trimOrNull(): String? = this?.trim()?.takeIf(String::isNotEmpty)

private fun String?.asJson(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull
