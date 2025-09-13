package com.example.taathud.brain

import com.example.taathud.util.Result

interface BrainClient {
    suspend fun chat(message: String, context: String? = null): Result<String>
    suspend fun generateResponse(intent: Intent, context: String? = null): Result<String>
    fun isAvailable(): Boolean
} 