package com.example.taathud.vehicle

import com.example.taathud.tts.TtsEngine
import com.example.taathud.util.Logger
import com.example.taathud.util.Result

class MockVehicleController(private val tts: TtsEngine) : VehicleController {
    
    override fun openWindow(position: WindowPosition): Result<Unit> {
        return Result.success(Unit).also {
            val message = "${sayPosition(position)} window opened (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] openWindow($position)")
        }
    }
    
    override fun closeWindow(position: WindowPosition): Result<Unit> {
        return Result.success(Unit).also {
            val message = "${sayPosition(position)} window closed (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] closeWindow($position)")
        }
    }
    
    override fun setAcTemperature(celsius: Int): Result<Unit> {
        return Result.success(Unit).also {
            val message = "AC set to $celsius degrees (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] setAcTemperature($celsius)")
        }
    }
    
    override fun setAcOn(on: Boolean): Result<Unit> {
        return Result.success(Unit).also {
            val message = "AC ${if (on) "on" else "off"} (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] setAcOn($on)")
        }
    }
    
    override fun lockDoors(): Result<Unit> {
        return Result.success(Unit).also {
            val message = "Doors locked (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] lockDoors()")
        }
    }
    
    override fun unlockDoors(): Result<Unit> {
        return Result.success(Unit).also {
            val message = "Doors unlocked (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] unlockDoors()")
        }
    }
    
    override fun setLights(on: Boolean): Result<Unit> {
        return Result.success(Unit).also {
            val message = "Lights ${if (on) "on" else "off"} (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] setLights($on)")
        }
    }
    
    override fun setSeatHeater(position: String, level: Int): Result<Unit> {
        return Result.success(Unit).also {
            val message = "$position seat heater set to level $level (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] setSeatHeater($position, $level)")
        }
    }
    
    override fun startNavigation(destination: String): Result<Unit> {
        return Result.success(Unit).also {
            val message = "Starting navigation to $destination (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] startNavigation($destination)")
        }
    }
    
    override fun playMusic(): Result<Unit> {
        return Result.success(Unit).also {
            val message = "Starting music playback (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] playMusic()")
        }
    }
    
    override fun makeCall(number: String): Result<Unit> {
        return Result.success(Unit).also {
            val message = "Calling $number (test mode)."
            tts.speak(message)
            Logger.i("[MOCK] makeCall($number)")
        }
    }
    
    private fun sayPosition(position: WindowPosition): String {
        return when (position) {
            WindowPosition.FRONT_LEFT -> "Front left"
            WindowPosition.FRONT_RIGHT -> "Front right"
            WindowPosition.REAR_LEFT -> "Rear left"
            WindowPosition.REAR_RIGHT -> "Rear right"
            WindowPosition.ALL -> "All"
        }
    }
} 