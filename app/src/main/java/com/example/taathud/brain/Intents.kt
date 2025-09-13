package com.example.taathud.brain

import com.example.taathud.vehicle.WindowPosition

sealed class Intent {
    data class WindowControl(val action: WindowAction, val position: WindowPosition) : Intent()
    data class AcControl(val action: AcAction, val temperature: Int? = null) : Intent()
    data class DoorControl(val action: DoorAction) : Intent()
    data class LightControl(val action: LightAction) : Intent()
    data class SeatHeaterControl(val position: String, val level: Int) : Intent()
    data class Navigation(val destination: String) : Intent()
    data class MediaControl(val action: MediaAction) : Intent()
    data class PhoneCall(val number: String? = null, val contact: String? = null) : Intent()
    data class GeneralChat(val message: String) : Intent()
    object Unknown : Intent()
}

enum class WindowAction {
    OPEN, CLOSE
}

enum class AcAction {
    TURN_ON, TURN_OFF, SET_TEMPERATURE
}

enum class DoorAction {
    LOCK, UNLOCK
}

enum class LightAction {
    TURN_ON, TURN_OFF
}

enum class MediaAction {
    PLAY, PAUSE, STOP, NEXT, PREVIOUS
}

data class IntentClassificationResult(
    val intent: Intent,
    val confidence: Float,
    val originalText: String
) 