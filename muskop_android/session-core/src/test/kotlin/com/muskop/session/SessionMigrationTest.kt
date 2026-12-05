package com.muskop.session

import java.nio.file.Files
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class SessionMigrationTest {
    private val json = Json { explicitNulls = true }

    @Test
    fun `migrating v1 retains every field except its version`() {
        val original = json.parseToJsonElement(fixture("session-v1-current.json")).jsonObject

        val migrated = SessionImporter.fromObject(original).toJsonObject()

        assertEquals(CURRENT_SESSION_VERSION, migrated.getValue("muskopSession").jsonPrimitive.int)
        assertEquals(original.keys, migrated.keys)
        original.forEach { (key, value) ->
            if (key != "muskopSession") assertEquals(value, migrated[key], "Se alteró $key")
        }
        assertEquals(1, migrated.getValue("projects").jsonArray.size)
        assertEquals(1, migrated.getValue("trash").jsonArray.size)
    }

    @Test
    fun `v2 export and import preserve the migrated document`() {
        val migrated = SessionImporter.fromJson(fixture("session-v1-current.json"))

        val reopened = SessionImporter.fromJson(migrated.toJson())

        assertEquals(migrated.toJsonObject(), reopened.toJsonObject())
    }

    @Test
    fun `atomic export can be read back`() {
        val destination = createTempDirectory("muskop-session-test").resolve("Carlos.muskop.json")
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))

        SessionFileStore.writeAtomically(destination.toFile(), session)

        val reopened = SessionFileStore.read(destination.toFile())
        assertEquals(session.toJsonObject(), reopened.toJsonObject())
        val backup = java.io.ByteArrayOutputStream()
        reopened.writeJson(backup)
        assertEquals(session.toJson(), backup.toString("UTF-8"))
        assertTrue(destination.toFile().length() < backup.size())
    }

    @Test
    fun `failed replacement leaves destination intact and cleans temporary file`() {
        val parent = createTempDirectory("muskop-store").toFile()
        try {
            // An empty directory cannot be replaced by renaming a regular file on Android.
            val destination = parent.resolve("active.json").apply { mkdir() }
            assertFailsWith<java.io.IOException> {
                SessionFileStore.writeAtomically(destination, SessionFactory.create("Test"))
            }
            assertTrue(destination.isDirectory)
            assertEquals(listOf(destination), parent.listFiles()?.toList())
        } finally {
            parent.deleteRecursively()
        }
    }

    @Test
    fun `future versions are rejected before they can be overwritten`() {
        val future = JsonObject(
            mapOf(
                "muskopSession" to JsonPrimitive(99),
                "user" to JsonObject(mapOf("username" to JsonPrimitive("Carlos"))),
                "resources" to kotlinx.serialization.json.JsonArray(emptyList()),
                "routines" to kotlinx.serialization.json.JsonArray(emptyList()),
                "practiceLog" to kotlinx.serialization.json.JsonArray(emptyList()),
            ),
        )

        assertFailsWith<SessionFormatException> {
            SessionImporter.fromObject(future)
        }
    }

    @Test
    fun `resources expose tags and tab sections without mutating the session`() {
        val resource = SessionImporter.fromJson(fixture("session-v1-current.json")).resources().single()

        assertEquals(listOf("bloque-5", "maj7"), resource.tags)
        assertEquals("Royal Road", resource.title)
        assertEquals("Subida", resource.tabSections().single().name)
    }

    @Test
    fun `practice records rich free practice entries while retaining session data`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))

        val updated = session.recordPractice(
            PracticeEntryInput(
                date = "2026-11-12",
                routineId = "free",
                routineName = "Free practice",
                minutes = 12,
                completed = false,
                skillMinutes = mapOf("cambios-acordes" to 12),
                seconds = 721,
            ),
        )

        assertEquals(session.resources(), updated.resources())
        assertEquals(session.routines(), updated.routines())
        val entry = updated.toJsonObject().getValue("practiceLog").jsonArray.last().jsonObject
        assertEquals("Free practice", entry.getValue("routineName").jsonPrimitive.content)
        assertEquals(721, entry.getValue("seconds").jsonPrimitive.int)
        assertEquals(12, entry.getValue("skillMinutes").jsonObject.getValue("cambios-acordes").jsonPrimitive.int)
    }

    @Test
    fun `daily totals aggregate exact seconds before converting to minutes`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
        val updated = session.recordPractice(
            PracticeEntryInput(
                date = "2026-11-11",
                routineId = "routine-1",
                routineName = "Royal Road",
                minutes = 10,
                completed = true,
                skillMinutes = mapOf("cambios-acordes" to 10),
                seconds = 601,
            ),
        )

        assertEquals(20, updated.practiceEntries().totalWholeMinutes())
        assertEquals(601, updated.practiceEntries().last().seconds)
    }

    @Test
    fun `progress reads legacy and enriched practice entries`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))

        val entry = session.practiceEntries().single()

        assertEquals("Free practice", entry.routineName)
        assertEquals(10, entry.skillMinutes.getValue("cambios-acordes"))
        assertEquals(700, session.practiceGoals().weekly)
        assertEquals(500, session.skillGoals().getValue("cambios-acordes"))
    }

    @Test
    fun `active practice survives a session update and can be cleared`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
        val snapshot = ActivePracticeSnapshot(
            kind = "routine",
            routineId = "routine-1",
            routineName = "Royal Road",
            skill = null,
            blockIndex = 0,
            secondsLeft = 515,
            elapsedBySkillSeconds = mapOf("cambios-acordes" to 85),
        )

        val resumed = session.saveActivePractice(snapshot).activePractice()

        assertEquals(snapshot, resumed)
        assertEquals(null, session.saveActivePractice(snapshot).clearActivePractice().activePractice())
    }

    @Test
    fun `routine edits retain block fields that the editor does not own`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))

        val updated = session.saveRoutine(
            RoutineEditorInput(
                id = "routine-1",
                name = "Royal Road actualizada",
                description = null,
                category = "cambios-acordes",
                blocks = listOf(
                    RoutineBlockInput("block-1", "Reto limpio", 12, 90, "resource-1", "cambios-acordes", "Sin tensión"),
                ),
            ),
        )

        val block = updated.toJsonObject().getValue("routines").jsonArray.single().jsonObject
            .getValue("blocks").jsonArray.single().jsonObject
        assertEquals(4, block.getValue("beatsPerMeasure").jsonPrimitive.int)
        assertEquals(4, block.getValue("subdivision").jsonPrimitive.int)
        assertEquals("Reto limpio", block.getValue("name").jsonPrimitive.content)
    }

    @Test
    fun `deleting a routine preserves history and unrelated session fields`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
            .saveActivePractice(ActivePracticeSnapshot(
                kind = "routine", routineId = "routine-1", routineName = "Royal Road",
                skill = null, blockIndex = 0, secondsLeft = 120,
                elapsedBySkillSeconds = mapOf("general" to 480),
            ))

        val updated = session.deleteRoutine("routine-1")

        assertEquals(emptyList(), updated.routines())
        assertEquals(session.practiceEntries(), updated.practiceEntries())
        assertEquals(session.resources(), updated.resources())
        assertEquals(null, updated.activePractice())
        assertEquals(session.toJsonObject()["projects"], updated.toJsonObject()["projects"])
    }

    @Test
    fun `editing practice goals preserves the history and other session data`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))

        val updated = session.savePracticeGoals(PracticeGoals(120, 600, 7200))

        assertEquals(PracticeGoals(120, 600, 7200), updated.practiceGoals())
        assertEquals(session.practiceEntries(), updated.practiceEntries())
        assertEquals(session.toJsonObject()["goalsClaimed"], updated.toJsonObject()["goalsClaimed"])
        assertEquals(session.toJsonObject()["skillGoals"], updated.toJsonObject()["skillGoals"])
        assertFailsWith<IllegalArgumentException> {
            session.savePracticeGoals(PracticeGoals(-1, 600, 7200))
        }
    }

    @Test
    fun `saving tuner tuning preserves session and unknown settings`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
        val withUnknownSetting = session.withRootValue(
            "settings",
            JsonObject(mapOf(
                "futureSetting" to JsonPrimitive("keep-me"),
                "tunerTuningId" to JsonPrimitive("future-tuning"),
            )),
        )

        assertEquals(DEFAULT_TUNER_TUNING_ID, withUnknownSetting.tunerTuningId())
        val updated = withUnknownSetting.saveTunerTuning("drop-d")

        assertEquals("drop-d", updated.tunerTuningId())
        assertEquals(
            "keep-me",
            updated.toJsonObject().getValue("settings").jsonObject
                .getValue("futureSetting").jsonPrimitive.content,
        )
        assertEquals(session.resources(), updated.resources())
        assertEquals(session.practiceEntries(), updated.practiceEntries())
        assertFailsWith<IllegalArgumentException> { session.saveTunerTuning("unknown") }
    }

    @Test
    fun `resource metadata edits keep tab content intact`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
        val originalContent = session.resources().single().content

        val updated = session.saveResource(
            ResourceEditorInput("resource-1", "Royal Road final", "TAB", "repertorio", listOf("repaso"), originalContent),
        ).resources().single()

        assertEquals(originalContent, updated.content)
        assertEquals(listOf("repaso"), updated.tags)
    }

    @Test
    fun `bulk deletion archives only confirmed completed resources and preserves practice history`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
            .saveResource(ResourceEditorInput("two", "Two", "THEORY", null, emptyList(), theoryContent("Notes")))
            .saveResource(ResourceEditorInput("keep", "Keep", "THEORY", null, emptyList(), theoryContent("Notes")))
            .updateResourceOrganization("resource-1", ResourceOrganizationUpdate(status = ResourceStatus.COMPLETED))
            .updateResourceOrganization("two", ResourceOrganizationUpdate(status = ResourceStatus.COMPLETED))
        assertFailsWith<IllegalArgumentException> { session.deleteCompletedResources(setOf("two")) }
        val updated = session.deleteCompletedResources(setOf("two", "resource-1"))
        assertEquals(listOf("keep"), updated.resources().map { it.id })
        val before = session.toJsonObject()
        val after = updated.toJsonObject()
        val trash = after.getValue("trash").jsonArray
        assertEquals(before.getValue("trash").jsonArray, trash.dropLast(2))
        assertEquals(before.getValue("resources").jsonArray.take(2), trash.takeLast(2).map { it.jsonObject["resource"] })
        assertEquals(before["practiceLog"], after["practiceLog"])
        assertEquals(null, updated.routines().single().blocks.single().resourceId)
        assertEquals(updated, updated.deleteCompletedResources(emptySet()))
    }

    @Test
    fun `deleting resource archives its full document and unlinks routine blocks`() {
        val session = SessionImporter.fromJson(fixture("session-v1-current.json"))
        val original = session.toJsonObject().getValue("resources").jsonArray.single()
        val previousTrash = session.toJsonObject().getValue("trash").jsonArray

        val updated = session.deleteResource("resource-1")

        assertEquals(emptyList(), updated.resources())
        val trash = updated.toJsonObject().getValue("trash").jsonArray
        assertEquals(previousTrash.size + 1, trash.size)
        assertEquals(original, trash.last().jsonObject.getValue("resource"))
        assertEquals(previousTrash, kotlinx.serialization.json.JsonArray(trash.dropLast(1)))
        assertEquals(null, updated.routines().single().blocks.single().resourceId)
        assertEquals(session.practiceEntries(), updated.practiceEntries())
        assertEquals(session.toJsonObject()["projects"], updated.toJsonObject()["projects"])
        assertFailsWith<IllegalArgumentException> { updated.deleteResource("resource-1") }
    }

    @Test
    fun `tab section edits preserve existing measures`() {
        val content = SessionImporter.fromJson(fixture("session-v1-current.json")).resources().single().content
        val updated = updateTabSections(content, listOf(TabSectionInput("section-1", "fingerstyle", "Subida lenta", 50, null)))

        val measures = (updated as JsonObject).getValue("sections").jsonArray.single().jsonObject.getValue("measures").jsonArray
        assertEquals(1, measures.size)
    }

    @Test
    fun `optional external fixture is migrated without data loss`() {
        val fixturePath = System.getProperty("muskop.sessionFixture").orEmpty()
        if (fixturePath.isBlank()) return

        val original = json.parseToJsonElement(Files.readString(java.nio.file.Path.of(fixturePath))).jsonObject
        val migrated = SessionImporter.fromObject(original).toJsonObject()

        assertEquals(original.keys, migrated.keys)
        original.forEach { (key, value) ->
            if (key != "muskopSession") assertEquals(value, migrated[key], "Se alteró $key")
        }
        assertTrue(migrated.getValue("muskopSession").jsonPrimitive.int == CURRENT_SESSION_VERSION)
    }

    private fun fixture(name: String): String = requireNotNull(
        javaClass.getResource("/fixtures/$name"),
    ).readText()
}

