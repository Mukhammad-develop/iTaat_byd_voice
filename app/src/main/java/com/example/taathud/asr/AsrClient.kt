package com.example.taathud.asr

import com.example.taathud.util.Result

interface AsrClient {
    suspend fun transcribeAudio(audioData: ByteArray): Result<String>
    suspend fun startStreaming(onResult: (String) -> Unit, onError: (Exception) -> Unit)
    fun stopStreaming()
    fun isStreaming(): Boolean
} 