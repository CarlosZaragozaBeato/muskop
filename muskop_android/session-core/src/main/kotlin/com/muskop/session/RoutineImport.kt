package com.muskop.session

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

const val MAX_ROUTINE_IMPORT_BYTES = 2_000_000
const val MAX_ROUTINE_IMPORT_BLOCKS = 100
const val MAX_ROUTINE_IMPORT_ITEMS = 50

data class RoutineImportDraft(
    val routine: RoutineEditorInput,
    val warnings: List<String>,
)

class RoutineImportBatch internal constructor(val drafts: List<RoutineImportDraft>) {
    val routines: List<RoutineEditorInput> get() = drafts.map(RoutineImportDraft::routine)
    val warnings: List<String> get() = drafts.flatMap(RoutineImportDraft::warnings)
}

fun prepareRoutineImport(raw: String, resources: List<SessionResource>): RoutineImportDraft {
    val batch = prepareRoutineImports(raw, resources)
    require(batch.drafts.size == 1) { "Choose one routine JSON or use package import." }
    return batch.drafts.single()
}

fun prepareRoutineImports(raw: String, resources: List<SessionResource>): RoutineImportBatch {
    require(raw.toByteArray(Charsets.UTF_8).size <= MAX_ROUTINE_IMPORT_BYTES) {
        "The routine file or package is larger than 2 MB."
    }
    val root = try {
        Json.parseToJsonElement(raw.trimStart().removePrefix("\uFEFF")) as? JsonObject
            ?: throw IllegalArgumentException("Expected one routine object.")
    } catch (error: IllegalArgumentException) {
        throw error
    } catch (error: Exception) {
        throw IllegalArgumentException("The routine JSON could not be read.", error)
    }
    require("muskopSession" !in root) { "Use Settings to import a complete session." }
    require("muskopResources" !in root && "muskopExercisePack" !in root) {
        "Expected a routine or routine package, not a resource package."
    }
    val documents = if ("muskopRoutines" in root) {
        require(root.version("muskopRoutines") == 1) { "Expected routine package version 1." }
        val routines = root["routines"] as? JsonArray
            ?: throw IllegalArgumentException("The routine package needs a routines array.")
        require(routines.isNotEmpty()) { "The routine package is empty." }
        require(routines.size <= MAX_ROUTINE_IMPORT_ITEMS) { "Import at most $MAX_ROUTINE_IMPORT_ITEMS routines at once." }
        routines.mapIndexed { index, item ->
            val routine = item as? JsonObject
                ?: throw IllegalArgumentException("Routine ${index + 1} must be an object.")
            if ("muskopRoutine" in routine) {
                require(routine.version("muskopRoutine") == 1) { "Routine ${index + 1} has an unsupported version." }
                routine
            } else JsonObject(routine + ("muskopRoutine" to JsonPrimitive(1)))
        }
    } else listOf(root)
    return RoutineImportBatch(documents.mapIndexed { index, document ->
        try {
            prepareRoutineObject(document, resources)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("Routine ${index + 1}: ${error.message}", error)
        }
    })
}

fun SessionDocument.importRoutines(batch: RoutineImportBatch): SessionDocument {
    require(batch.drafts.isNotEmpty() && batch.drafts.size <= MAX_ROUTINE_IMPORT_ITEMS) {
        "Import between 1 and $MAX_ROUTINE_IMPORT_ITEMS routines."
    }
    return batch.drafts.fold(this) { session, draft ->
        session.saveRoutine(draft.routine.copy(
            id = null,
            blocks = draft.routine.blocks.map { it.copy(id = null) },
        ))
    }
}

private fun prepareRoutineObject(root: JsonObject, resources: List<SessionResource>): RoutineImportDraft {
    val version = root["muskopRoutine"]
    require((version as? JsonPrimitive)?.let { !it.isString && it.intOrNull == 1 } == true) {
        "Expected routine format version 1."
    }
    val name = root.requiredRoutineText("name")
    val blocks = root["blocks"] as? JsonArray ?: throw IllegalArgumentException("The routine needs a blocks array.")
    require(blocks.isNotEmpty()) { "The routine needs at least one block." }
    require(blocks.size <= MAX_ROUTINE_IMPORT_BLOCKS) { "A routine can import at most $MAX_ROUTINE_IMPORT_BLOCKS blocks." }
    val warnings = mutableListOf<String>()
    val importedBlocks = blocks.mapIndexed { index, item ->
        val block = item as? JsonObject ?: throw IllegalArgumentException("Block ${index + 1} must be an object.")
        val blockName = block.requiredRoutineText("name")
        val minutes = block.integer("minutes")
            ?: throw IllegalArgumentException("Block ${index + 1} needs integer minutes.")
        require(minutes in 1..240) { "Block ${index + 1} minutes must be between 1 and 240." }
        val bpm = block.optionalInteger("bpm")
        require(bpm == null || bpm in 20..300) { "Block ${index + 1} BPM must be between 20 and 300." }
        val skill = block.optionalText("skill")
        require(skill == null || skill in ROUTINE_IMPORT_SKILLS) { "Block ${index + 1} has an unsupported skill." }
        RoutineBlockInput(
            id = null,
            name = blockName,
            minutes = minutes,
            bpm = bpm,
            resourceId = resolveResource(block, resources, index, warnings),
            skill = skill,
            notes = block.optionalText("notes"),
            source = block,
        )
    }
    return RoutineImportDraft(
        routine = RoutineEditorInput(
            id = null,
            name = name,
            description = root.optionalText("description"),
            category = root.optionalText("category"),
            blocks = importedBlocks,
            source = root,
        ),
        warnings = warnings,
    )
}

private fun JsonObject.version(key: String): Int? = (this[key] as? JsonPrimitive)
    ?.takeIf { !it.isString }?.intOrNull

private fun resolveResource(
    block: JsonObject,
    resources: List<SessionResource>,
    index: Int,
    warnings: MutableList<String>,
): String? {
    val resourceId = block.optionalText("resourceId")
    if (resourceId != null && resources.any { it.id == resourceId }) return resourceId
    val resourceTitle = block.optionalText("resourceTitle")
    if (resourceTitle != null) {
        val matches = resources.filter { it.title == resourceTitle }
        if (matches.size == 1) return matches.single().id
        warnings += if (matches.isEmpty()) {
            "Block ${index + 1}: resource ‘$resourceTitle’ was not found and will remain unlinked."
        } else {
            "Block ${index + 1}: several resources are named ‘$resourceTitle’; choose one in the editor."
        }
        return null
    }
    if (resourceId != null) {
        warnings += "Block ${index + 1}: resource id ‘$resourceId’ is unavailable and will remain unlinked."
    }
    return null
}

private fun JsonObject.requiredRoutineText(key: String): String = optionalText(key)
    ?: throw IllegalArgumentException("The routine needs a non-empty $key.")

private fun JsonObject.optionalText(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return (value as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf(String::isNotEmpty)
        ?: throw IllegalArgumentException("$key must be text.")
}

private fun JsonObject.integer(key: String): Int? = (this[key] as? JsonPrimitive)
    ?.takeIf { !it.isString }?.intOrNull

private fun JsonObject.optionalInteger(key: String): Int? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return integer(key) ?: throw IllegalArgumentException("$key must be an integer.")
}

private val ROUTINE_IMPORT_SKILLS = setOf(
    "arpegios",
    "cambios-acordes",
    "patrones",
    "velocidad",
    "tecnica",
    "repertorio",
    "general",
)
