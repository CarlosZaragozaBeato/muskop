package com.muskop.session

import java.util.Locale
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

const val MAX_RESOURCE_IMPORT_ITEMS = 100
const val MAX_RESOURCE_IMPORT_FILE_BYTES = 2_000_000
const val MAX_RESOURCE_IMPORT_BYTES = 10_000_000

data class ResourceImportSource(val name: String, val text: String)

/** Prepared content, never a set of edits to existing resource identities. */
class ResourceImportBatch internal constructor(
    internal val documents: List<JsonObject>,
    val warnings: List<String> = emptyList(),
) {
    val size: Int get() = documents.size

    val resources: List<SessionResource> get() = documents.mapIndexed { index, resource ->
        SessionResource(
            "import-preview-$index", resource.requiredText("title"), resource.requiredText("type"),
            (resource["category"] as? JsonPrimitive)?.takeIf { it.isString }?.content,
            resource.importedResourceTags(), resource.getValue("content"), resource["exercise"] as? JsonObject,
            resource["learning"], resource["organization"],
        )
    }
}

fun prepareResourceImport(raw: String): ResourceImportBatch = prepareResourceImports(listOf(ResourceImportSource("JSON", raw)))

fun prepareResourceImports(sources: List<ResourceImportSource>): ResourceImportBatch {
    require(sources.isNotEmpty()) { "Choose at least one JSON file or paste resource JSON." }
    require(sources.size <= MAX_RESOURCE_IMPORT_ITEMS) { "Choose at most $MAX_RESOURCE_IMPORT_ITEMS files." }
    val sizes = sources.map { it.text.toByteArray(Charsets.UTF_8).size }
    sizes.forEachIndexed { index, bytes ->
        require(bytes <= MAX_RESOURCE_IMPORT_FILE_BYTES) { "${sources[index].name}: file is larger than 2 MB." }
    }
    require(sizes.sumOf { it.toLong() } <= MAX_RESOURCE_IMPORT_BYTES) { "The selected files exceed 10 MB in total." }
    val documents = mutableListOf<JsonObject>()
    val warnings = mutableListOf<String>()
    sources.forEach { source ->
        try {
            val root = Json.parseToJsonElement(source.text.trimStart().removePrefix("\uFEFF"))
            var exercisePack = false
            val entries = when (root) {
                is JsonArray -> root
                is JsonObject -> {
                    require("muskopSession" !in root) { "Use Settings to import a session. This action adds resources only." }
                    if ("muskopExercisePack" in root) {
                        exercisePack = true
                        require((root["muskopExercisePack"] as? JsonPrimitive)?.let { !it.isString && it.intOrNull == 1 } == true) {
                            "Expected exercise pack version 1."
                        }
                        root["exercises"] as? JsonArray ?: throw IllegalArgumentException("The exercise pack needs an exercises array.")
                    } else if ("muskopResources" in root) {
                        require((root["muskopResources"] as? JsonPrimitive)?.let { !it.isString && it.intOrNull == 1 } == true) {
                            "Expected resource package version 1."
                        }
                        root["resources"] as? JsonArray ?: throw IllegalArgumentException("The package needs a resources array.")
                    } else JsonArray(listOf(root))
                }
                else -> throw IllegalArgumentException("Expected a resource, an array or a resource package.")
            }
            val block = if (root is JsonObject && ("muskopResources" in root || exercisePack) && "blockContext" in root) {
                val context = root["blockContext"] as? JsonObject ?: throw IllegalArgumentException("blockContext must be an object.")
                for (key in listOf("name", "description")) {
                    val text = context[key] as? JsonPrimitive
                    require(text?.isString == true && text.content.isNotBlank()) { "blockContext needs a non-empty $key." }
                }
                context
            } else null
            require(entries.isNotEmpty()) { "The resource selection is empty." }
            require(documents.size + entries.size <= MAX_RESOURCE_IMPORT_ITEMS) { "Import at most $MAX_RESOURCE_IMPORT_ITEMS resources at once." }
            entries.forEachIndexed { index, item ->
                try {
                    val resource = item as? JsonObject ?: throw IllegalArgumentException("A resource must be an object.")
                    val normalized = normalizeImportedResource(
                        if (exercisePack) normalizeExercisePackResource(resource, warnings) else resource,
                    )
                    documents += if (block == null) normalized else attachBlockContext(normalized, block)
                } catch (error: IllegalArgumentException) {
                    throw IllegalArgumentException("Resource ${index + 1}: ${error.message}", error)
                }
            }
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("${source.name}: ${error.message}", error)
        }
    }
    checkBatchSize(documents)
    return ResourceImportBatch(documents.toList(), warnings.toList())
}

/** Validate all entries first, then append everything with fresh ids in one session mutation. */
fun SessionDocument.importResources(batch: ResourceImportBatch): SessionDocument {
    require(batch.documents.isNotEmpty() && batch.documents.size <= MAX_RESOURCE_IMPORT_ITEMS) { "Import between 1 and $MAX_RESOURCE_IMPORT_ITEMS resources." }
    val prepared = batch.documents.map(::normalizeImportedResource)
    checkBatchSize(prepared)
    val existing = root["resources"] as? JsonArray ?: throw SessionFormatException("The resources field must be a JSON array")
    val ids = existing.mapNotNull { ((it as? JsonObject)?.get("id") as? JsonPrimitive)?.content }.toMutableSet()
    val additions = prepared.map { resource ->
        var id: String
        do { id = UUID.randomUUID().toString() } while (!ids.add(id))
        JsonObject(resource + ("id" to JsonPrimitive(id)))
    }
    return withRootValue("resources", JsonArray(existing + additions))
}

private fun attachBlockContext(resource: JsonObject, block: JsonObject): JsonObject {
    val name = block.getValue("name").jsonPrimitive.content.trim()
    val tag = resource.importedResourceTags().firstOrNull()
    require(tag == null || tag.equals(name, ignoreCase = true)) { "Resource block '$tag' conflicts with '$name'." }
    val content = resource.getValue("content") as JsonObject
    require("blockContext" !in content || content["blockContext"] == block) {
        "Resource blockContext differs from the package."
    }
    return JsonObject(resource + mapOf(
        "tags" to JsonArray(listOf(JsonPrimitive(name))),
        "content" to JsonObject(content + ("blockContext" to block)),
    ))
}

private fun normalizeImportedResource(resource: JsonObject): JsonObject {
    require(listOf("muskopSession", "muskopRoutine", "muskopExercisePack", "muskopResources").none { it in resource }) {
        "Expected a TAB or THEORY resource, not a session, routine or nested package."
    }
    if ("version" in resource && "sections" in resource) {
        val input = importTabResource(resource)
        return JsonObject(mapOf(
            "title" to JsonPrimitive(input.title), "type" to JsonPrimitive("TAB"),
            "category" to (input.category?.let(::JsonPrimitive) ?: JsonNull),
            "tags" to JsonArray(input.tags.take(1).map(::JsonPrimitive)), "content" to input.content,
        ))
    }
    val title = resource.requiredText("title")
    val type = resource.requiredText("type").uppercase(Locale.ROOT)
    require(type in setOf("TAB", "THEORY")) { "Only TAB and THEORY resources are supported in this import." }
    val content = resource["content"] as? JsonObject ?: throw IllegalArgumentException("The resource needs object content.")
    val preparedContent = if (type == "TAB") {
        importTabResource(content).content
    } else {
        require((content["kind"] as? JsonPrimitive)?.content == "theory") { "Theory content needs kind theory." }
        require((content["body"] as? JsonPrimitive)?.isString == true) { "Theory content needs a text body." }
        readMusicalMetadata(content, validateSectionReferences = true)
        content
    }
    val category = resource["category"]
    require(category == null || category is JsonNull || (category is JsonPrimitive && category.isString)) { "Category must be text." }
    val tags = if ("tags" in resource) resource.importedResourceTags() else content.importedResourceTags()
    return JsonObject((resource - "id") + mapOf(
        "title" to JsonPrimitive(title), "type" to JsonPrimitive(type), "content" to preparedContent,
        "tags" to JsonArray(tags.take(1).map(::JsonPrimitive)),
    ))
}

private fun normalizeExercisePackResource(
    exercise: JsonObject,
    warnings: MutableList<String>,
): JsonObject {
    val title = exercise.requiredText("title").trim()
    val rawType = exercise["type"]
    require(rawType == null || rawType is JsonPrimitive && rawType.isString) { "Exercise type must be text." }
    val type = (rawType as? JsonPrimitive)?.content?.uppercase(Locale.ROOT) ?: "TAB"
    require(type in setOf("TAB", "THEORY")) { "Exercise type must be TAB or THEORY." }

    val rawSkill = (exercise["skill"] as? JsonPrimitive)?.takeIf { it.isString }?.content
    val skill = rawSkill?.takeIf(EXERCISE_PACK_SKILLS::contains) ?: "general"
    if (exercise["skill"] != null && rawSkill !in EXERCISE_PACK_SKILLS) {
        warnings += "$title: unsupported skill was changed to general."
    }

    val rawLevel = (exercise["level"] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
    val level = rawLevel?.takeIf { it >= 1 } ?: 1
    if (exercise["level"] != null && rawLevel?.takeIf { it >= 1 } == null) {
        warnings += "$title: invalid level was changed to 1."
    }

    val description = exercise["description"]
    require(description == null || description is JsonNull || description is JsonPrimitive && description.isString) {
        "Exercise description must be text."
    }
    val existingExercise = exercise["exercise"] as? JsonObject
    val normalizedDescription = (description as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
    val metadata = JsonObject(existingExercise.orEmpty().toMutableMap().apply {
        this["skill"] = JsonPrimitive(skill)
        this["level"] = JsonPrimitive(level)
        this["description"] = JsonPrimitive(normalizedDescription)
    })
    return JsonObject(exercise + mapOf(
        "title" to JsonPrimitive(title),
        "type" to JsonPrimitive(type),
        "category" to (exercise["category"] ?: JsonPrimitive(skill)),
        "exercise" to metadata,
    ))
}

private fun JsonObject.requiredText(key: String): String = (this[key] as? JsonPrimitive)
    ?.takeIf { it.isString && it.content.isNotBlank() }?.content
    ?: throw IllegalArgumentException("The resource needs a non-empty $key.")

private fun checkBatchSize(documents: List<JsonObject>) {
    require(documents.sumOf { it.toString().toByteArray(Charsets.UTF_8).size.toLong() } <= MAX_RESOURCE_IMPORT_BYTES) {
        "Prepared resources exceed 10 MB in total."
    }
}

private val EXERCISE_PACK_SKILLS = setOf(
    "arpegios",
    "cambios-acordes",
    "patrones",
    "velocidad",
    "tecnica",
    "repertorio",
    "general",
)
