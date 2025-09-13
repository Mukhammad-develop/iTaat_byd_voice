package com.example.taathud.vehicle

import com.example.taathud.util.Result

enum class WindowPosition {
    FRONT_LEFT,
    FRONT_RIGHT,
    REAR_LEFT,
    REAR_RIGHT,
    ALL
}

enum class VehicleMode {
    MOCK,
    BYD_SDK
}

interface VehicleController {
    fun openWindow(position: WindowPosition): Result<Unit>
    fun closeWindow(position: WindowPosition): Result<Unit>
    fun setAcTemperature(celsius: Int): Result<Unit>
    fun setAcOn(on: Boolean): Result<Unit>
    fun lockDoors(): Result<Unit>
    fun unlockDoors(): Result<Unit>
    fun setLights(on: Boolean): Result<Unit>
    fun setSeatHeater(position: String, level: Int): Result<Unit>
    
    // Navigation and media helpers
    fun startNavigation(destination: String): Result<Unit>
    fun playMusic(): Result<Unit>
    fun makeCall(number: String): Result<Unit>
} 