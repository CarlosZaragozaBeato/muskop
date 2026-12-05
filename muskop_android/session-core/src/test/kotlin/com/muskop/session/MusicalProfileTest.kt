package com.muskop.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MusicalProfileTest {
    @Test fun `manual assessments round trip and preserve their history`() {
        val first = MusicalAssessmentInput(
            areaId = "area:chord-changes",
            areaLabel = "Chord changes",
            conceptIds = listOf("transition:c-g", "transition:c-g"),
            score = 42,
            confidence = AssessmentConfidence.LOW,
            note = "Still stopping between shapes",
            assessedAt = "2026-11-01T10:00:00Z",
            id = "assessment-1",
        )
        val second = first.copy(
            score = 57,
            confidence = AssessmentConfidence.MEDIUM,
            note = "Clean at 70 BPM",
            assessedAt = "2026-11-22T10:00:00Z",
            id = "assessment-2",
        )

        val reopened = SessionImporter.fromJson(
            SessionFactory.create("Profile").saveMusicalAssessment(first).saveMusicalAssessment(second).toJson(),
        )
        val area = reopened.musicalProfileAreas().single()
        assertEquals(listOf(42, 57), area.assessments.map { it.score })
        assertEquals(57, area.currentAssessment?.score)
        assertEquals(AssessmentConfidence.MEDIUM, area.currentAssessment?.confidence)
        assertEquals(listOf("transition:c-g"), area.conceptIds)
    }

    @Test fun `saving an assessment preserves future profile area and root fields`() {
        val original = SessionFactory.create("Profile")
        val profile = JsonObject(mapOf(
            "version" to JsonPrimitive(1),
            "futureProfile" to JsonPrimitive("keep"),
            "areas" to JsonArray(listOf(JsonObject(mapOf(
                "id" to JsonPrimitive("area:technique"),
                "label" to JsonPrimitive("Technique"),
                "conceptIds" to JsonArray(emptyList()),
                "assessments" to JsonArray(emptyList()),
                "futureArea" to JsonPrimitive(true),
            )))),
        ))
        val imported = original.withRootValues(mapOf(
            "musicalProfile" to profile,
            "futureRoot" to JsonPrimitive(7),
        ))
        val saved = imported.saveMusicalAssessment(MusicalAssessmentInput(
            areaId = "area:technique",
            areaLabel = "Technique",
            score = 65,
            confidence = AssessmentConfidence.HIGH,
            assessedAt = "2026-11-22T11:00:00Z",
            id = "assessment",
        ))
        val savedProfile = saved.toJsonObject().getValue("musicalProfile").jsonObject
        assertEquals("keep", savedProfile.getValue("futureProfile").jsonPrimitive.content)
        assertEquals(true, savedProfile.getValue("areas").jsonArray.single().jsonObject
            .getValue("futureArea").jsonPrimitive.content.toBoolean())
        assertEquals(7, saved.toJsonObject().getValue("futureRoot").jsonPrimitive.content.toInt())
    }

    @Test fun `activity and resource difficulty never modify manual level`() {
        val assessed = SessionFactory.create("Profile").saveMusicalAssessment(MusicalAssessmentInput(
            areaId = "area:arpeggios",
            areaLabel = "Arpeggios",
            score = 30,
            confidence = AssessmentConfidence.LOW,
            assessedAt = "2026-11-22T11:00:00Z",
            id = "assessment",
        ))
        val practiced = assessed.recordPractice(PracticeEntryInput(
            date = "2026-11-22",
            routineId = "free",
            routineName = "Free practice",
            minutes = 90,
            completed = true,
            skillMinutes = mapOf("arpegios" to 90),
        ))
        assertEquals(30, practiced.musicalProfileAreas().single().currentAssessment?.score)
    }

    @Test fun `invalid values and future profile versions are rejected without mutation`() {
        val session = SessionFactory.create("Profile")
        assertFailsWith<IllegalArgumentException> {
            session.saveMusicalAssessment(MusicalAssessmentInput(
                areaId = "invalid", areaLabel = "Area", score = 101,
                confidence = AssessmentConfidence.HIGH,
            ))
        }
        val future = session.withRootValue("musicalProfile", JsonObject(mapOf(
            "version" to JsonPrimitive(2),
            "areas" to JsonArray(emptyList()),
        )))
        assertFailsWith<IllegalArgumentException> {
            future.saveMusicalAssessment(MusicalAssessmentInput(
                areaId = "area:future", areaLabel = "Future", score = 50,
                confidence = AssessmentConfidence.MEDIUM,
            ))
        }
    }
}
