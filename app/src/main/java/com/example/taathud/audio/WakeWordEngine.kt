package com.example.taathud.audio

interface WakeWordEngine {
    fun initialize(): Boolean
    fun start(onWakeWordDetected: () -> Unit, onError: (Exception) -> Unit)
    fun stop()
    fun release()
    fun isRunning(): Boolean
    fun setSensitivity(sensitivity: Float)
} 