package com.muskop.session

import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

const val MUSICAL_PROFILE_VERSION = 1

enum class AssessmentConfidence(val value: String) {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high");

    companion object {
        fun fromValue(value: String?): AssessmentConfidence? = entries.firstOrNull { it.value == value }
    }
}

data class MusicalAssessment(
    val id: String,
    val score: Int,
    val confidence: AssessmentConfidence,
    val note: String?,
    val assessedAt: String,
)

data class MusicalProfileArea(
    val id: String,
    val label: String,
    val conceptIds: List<String>,
    val assessments: List<MusicalAssessment>,
) {
    val currentAssessment: MusicalAssessment? get() = assessments.lastOrNull()
}

data class MusicalAssessmentInput(
    val areaId: String,
    val areaLabel: String,
    val conceptIds: List<String> = emptyList(),
    val score: Int,
    val confidence: AssessmentConfidence,
    val note: String? = null,
    val assessedAt: String = Instant.now().toString(),
    val id: String = UUID.randomUUID().toString(),
)

fun SessionDocument.musicalProfileAreas(): List<MusicalProfileArea> {
    val profile = root["musicalProfile"] as? JsonObject ?: return emptyList()
    if (profile["version"]?.jsonPrimitive?.intOrNull != MUSICAL_PROFILE_VERSION) return emptyList()
    return (profile["areas"] as? JsonArray).orEmpty().mapNotNull { areaValue ->
        val area = areaValue as? JsonObject ?: return@mapNotNull null
        val id = area.stringValue("id") ?: return@mapNotNull null
        val label = area.stringValue("label") ?: return@mapNotNull null
        val assessments = (area["assessments"] as? JsonArray).orEmpty().mapNotNull { value ->
            val assessment = value as? JsonObject ?: return@mapNotNull null
            val assessmentId = assessment.stringValue("id") ?: return@mapNotNull null
            val score = assessment["score"]?.jsonPrimitive?.intOrNull?.takeIf { it in 0..100 }
                ?: return@mapNotNull null
            val confidence = AssessmentConfidence.fromValue(assessment.stringValue("confidence"))
                ?: return@mapNotNull null
            val assessedAt = assessment.stringValue("assessedAt") ?: return@mapNotNull null
            MusicalAssessment(
                id = assessmentId,
                score = score,
                confidence = confidence,
                note = assessment.stringValue("note"),
                assessedAt = assessedAt,
            )
        }
        MusicalProfileArea(id, label, area.stringList("conceptIds").distinct(), assessments)
    }
}

fun SessionDocument.saveMusicalAssessment(input: MusicalAssessmentInput): SessionDocument {
    require(AREA_ID.matches(input.areaId)) { "Area id must use the area:slug format." }
    require(input.areaLabel.isNotBlank()) { "Area label is required." }
    require(input.score in 0..100) { "Assessment score must be between 0 and 100." }
    require(input.id.isNotBlank()) { "Assessment id is required." }
    Instant.parse(input.assessedAt)

    val existingProfile = root["musicalProfile"] as? JsonObject
    val existingVersion = existingProfile?.get("version")?.jsonPrimitive?.intOrNull
    require(existingVersion == null || existingVersion == MUSICAL_PROFILE_VERSION) {
        "Unsupported musical profile version: $existingVersion"
    }
    val existingAreas = (existingProfile?.get("areas") as? JsonArray).orEmpty()
    require(existingAreas.count { (it as? JsonObject)?.stringValue("id") == input.areaId } <= 1) {
        "Musical profile area ids must be unique."
    }

    val normalizedConcepts = input.conceptIds.map(String::trim).filter(String::isNotEmpty).distinct()
    val assessment = JsonObject(buildMap {
        put("id", JsonPrimitive(input.id))
        put("score", JsonPrimitive(input.score))
        put("confidence", JsonPrimitive(input.confidence.value))
        input.note?.trim()?.takeIf(String::isNotEmpty)?.let { put("note", JsonPrimitive(it)) }
        put("assessedAt", JsonPrimitive(input.assessedAt))
        put("source", JsonPrimitive("self"))
    })

    var found = false
    val updatedAreas = existingAreas.map { value ->
        val area = value as? JsonObject
        if (area?.stringValue("id") != input.areaId) return@map value
        found = true
        val history = (area["assessments"] as? JsonArray).orEmpty()
        require(history.none { (it as? JsonObject)?.stringValue("id") == input.id }) {
            "Assessment id already exists."
        }
        JsonObject(area.toMutableMap().apply {
            this["label"] = JsonPrimitive(input.areaLabel.trim())
            this["conceptIds"] = JsonArray(normalizedConcepts.map(::JsonPrimitive))
            this["assessments"] = JsonArray(history + assessment)
            this["updatedAt"] = JsonPrimitive(input.assessedAt)
        })
    }.toMutableList()

    if (!found) {
        updatedAreas += JsonObject(mapOf(
            "id" to JsonPrimitive(input.areaId),
            "label" to JsonPrimitive(input.areaLabel.trim()),
            "conceptIds" to JsonArray(normalizedConcepts.map(::JsonPrimitive)),
            "assessments" to JsonArray(listOf(assessment)),
            "createdAt" to JsonPrimitive(input.assessedAt),
            "updatedAt" to JsonPrimitive(input.assessedAt),
        ))
    }

    val updatedProfile = JsonObject((existingProfile?.toMutableMap() ?: mutableMapOf()).apply {
        this["version"] = JsonPrimitive(MUSICAL_PROFILE_VERSION)
        this["areas"] = JsonArray(updatedAreas)
    })
    return withRootValue("musicalProfile", updatedProfile)
}

private val AREA_ID = Regex("area:[a-z0-9]+(?:[._-][a-z0-9]+)*")
