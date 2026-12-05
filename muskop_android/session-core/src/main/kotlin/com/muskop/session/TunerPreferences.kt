package com.muskop.session

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

const val DEFAULT_TUNER_TUNING_ID = "standard"

val SUPPORTED_TUNER_TUNING_IDS = setOf(
    DEFAULT_TUNER_TUNING_ID,
    "drop-d",
    "half-step-down",
    "d-standard",
    "open-g",
    "open-d",
)

fun SessionDocument.tunerTuningId(): String {
    val settings = root["settings"] as? JsonObject ?: return DEFAULT_TUNER_TUNING_ID
    return settings.stringValue("tunerTuningId")
        ?.takeIf(SUPPORTED_TUNER_TUNING_IDS::contains)
        ?: DEFAULT_TUNER_TUNING_ID
}

fun SessionDocument.saveTunerTuning(tuningId: String): SessionDocument {
    require(tuningId in SUPPORTED_TUNER_TUNING_IDS) { "Unsupported tuner tuning" }
    val settings = root["settings"] as? JsonObject
    val updated = JsonObject(settings.orEmpty().toMutableMap().apply {
        this["tunerTuningId"] = JsonPrimitive(tuningId)
    })
    return withRootValue("settings", updated)
}
