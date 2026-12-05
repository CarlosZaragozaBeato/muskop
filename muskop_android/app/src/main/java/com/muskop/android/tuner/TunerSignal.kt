package com.muskop.android.tuner

internal sealed interface TunerSignal {
    data object Listening : TunerSignal
    data object Weak : TunerSignal
    data class Detected(val pitch: TunerPitch, val confidence: Double) : TunerSignal
    data class Fading(val pitch: TunerPitch) : TunerSignal
    data class Error(val message: String) : TunerSignal
}
