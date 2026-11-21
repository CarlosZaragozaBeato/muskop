package com.muskop.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TabEditingTest {
    @Test
    fun `editing sections without ids preserves their musical content`() {
        val original = Json.parseToJsonElement("""{"custom":true,"sections":[{"kind":"tab","name":"A","measures":[{"events":[{"beat":1,"notes":[{"string":1,"fret":3}]}]}],"extra":"keep"}]}""")
        val prepared = ensureTabSectionIds(original)
        val section = prepared.jsonObject.getValue("sections").jsonArray.single().jsonObject
        val id = section.getValue("id").jsonPrimitive.content
        val saved = updateTabSections(prepared, listOf(TabSectionInput(id, "tab", "Edited", null, null)))
        val result = saved.jsonObject.getValue("sections").jsonArray.single().jsonObject
        assertEquals(section["measures"], result["measures"])
        assertEquals(section["extra"], result["extra"])
        assertEquals(original.jsonObject["custom"], saved.jsonObject["custom"])
    }

    @Test
    fun `editing notes preserves simultaneous events and unknown fields`() {
        val measure = Json.parseToJsonElement("""{"events":[{"beat":1,"duration":"eighth","extra":true,"notes":[{"string":1,"fret":3,"technique":"slide"},{"string":2,"fret":1}]},{"beat":1,"custom":"keep","notes":[{"string":3,"fret":2}]}]}""").jsonObject
        val updated = updateMeasureNote(measure, 1.0, 1, 5, null)
        val events = updated.getValue("events").jsonArray
        assertEquals(measure.getValue("events").jsonArray[1], events[1])
        val event = events[0].jsonObject
        assertEquals("eighth", event.getValue("duration").jsonPrimitive.content)
        assertNotNull(event["extra"])
        assertEquals("slide", event.getValue("notes").jsonArray.last().jsonObject.getValue("technique").jsonPrimitive.content)
        assertEquals(2, event.getValue("notes").jsonArray.size)
        val removed = updateMeasureNote(updated, 1.0, 3, null, null)
        assertEquals("keep", removed.getValue("events").jsonArray[1].jsonObject.getValue("custom").jsonPrimitive.content)
    }

    @Test
    fun `native editor writes duration technique and explicit rests without replacing unknown fields`() {
        val measure = Json.parseToJsonElement("""{"future":true,"events":[
          {"beat":1,"duration":"quarter","custom":"keep","notes":[{"string":1,"fret":3}]}
        ]}""").jsonObject
        val note = updateMeasureNote(measure, 1.0, 1, 5, "i", "eighth", "hammer")
        val attack = note.getValue("events").jsonArray.single().jsonObject
        assertEquals("eighth", attack.getValue("duration").jsonPrimitive.content)
        assertEquals("keep", attack.getValue("custom").jsonPrimitive.content)
        assertEquals("hammer", attack.getValue("notes").jsonArray.single().jsonObject.getValue("technique").jsonPrimitive.content)
        val cleared = updateMeasureNote(note, 1.0, 1, 5, "i", "eighth", null, replaceTechnique = true)
        assertEquals(null, cleared.getValue("events").jsonArray.single().jsonObject
            .getValue("notes").jsonArray.single().jsonObject["technique"])

        val changedDuration = updateMeasureRhythm(note, 1.0, "half")
        assertEquals("half", changedDuration.getValue("events").jsonArray.single().jsonObject.getValue("duration").jsonPrimitive.content)
        val withRest = updateMeasureRhythm(changedDuration, 2.0, "sixteenth")
        val rest = withRest.getValue("events").jsonArray.last().jsonObject
        assertEquals("sixteenth", rest.getValue("duration").jsonPrimitive.content)
        assertEquals(0, rest.getValue("notes").jsonArray.size)
        val removedRest = updateMeasureRhythm(withRest, 2.0, "sixteenth")
        assertEquals(1, removedRest.getValue("events").jsonArray.size)
        assertEquals(measure["future"], removedRest["future"])
    }
}
