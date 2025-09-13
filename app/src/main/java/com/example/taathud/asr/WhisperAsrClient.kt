package com.example.taathud.asr

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.taathud.util.Logger
import com.example.taathud.util.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class WhisperAsrClient(private val context: Context) : AsrClient {
    
    private var audioRecord: AudioRecord? = null
    private var streamingJob: Job? = null
    private var isStreamingActive = false
    
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    
    // Audio configuration
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    
    // Whisper API configuration (replace with actual endpoints)
    private val whisperApiUrl = "https://api.openai.com/v1/audio/transcriptions"
    private val apiKey = "YOUR_OPENAI_API_KEY" // Replace with actual API key
    
    // Mock responses for testing
    private val mockResponses = listOf(
        "Open front left window",
        "Close all windows",
        "Set AC to 22 degrees",
        "Navigate to Tashkent Airport",
        "Play music",
        "Call mom",
        "Turn on the lights",
        "Lock the doors",
        "What's the weather like?",
        "Hello, how are you?"
    )
    
    override suspend fun transcribeAudio(audioData: ByteArray): Result<String> {
        return try {
            // For demo purposes, we'll use mock responses
            // In production, this would send audio to Whisper API
            if (apiKey == "YOUR_OPENAI_API_KEY") {
                // Mock mode - return random response
                delay(1000) // Simulate API call delay
                val mockResponse = mockResponses.random()
                Logger.i("Mock ASR result: $mockResponse")
                Result.success(mockResponse)
            } else {
                // Real API call to Whisper
                transcribeWithWhisperApi(audioData)
            }
        } catch (e: Exception) {
            Logger.e("ASR transcription failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    override suspend fun startStreaming(onResult: (String) -> Unit, onError: (Exception) -> Unit) {
        if (isStreamingActive) {
            Logger.w("ASR streaming already active")
            return
        }
        
        try {
            val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize * 4
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                onError(IllegalStateException("Failed to initialize AudioRecord for streaming"))
                return
            }
            
            audioRecord?.startRecording()
            isStreamingActive = true
            
            streamingJob = CoroutineScope(Dispatchers.IO).launch {
                val buffer = ShortArray(bufferSize)
                val audioBuffer = mutableListOf<Short>()
                var silenceCount = 0
                val maxSilenceFrames = 50 // About 1 second of silence
                val minAudioFrames = 100 // Minimum audio length
                
                Logger.i("Started ASR streaming")
                
                while (isActive && isStreamingActive) {
                    try {
                        val numRead = audioRecord?.read(buffer, 0, bufferSize) ?: -1
                        
                        if (numRead > 0) {
                            // Check for speech activity
                            val rms = calculateRMS(buffer, numRead)
                            
                            if (rms > 500) { // Speech detected
                                audioBuffer.addAll(buffer.take(numRead))
                                silenceCount = 0
                            } else { // Silence
                                silenceCount++
                                
                                // If we have enough audio and sufficient silence, process it
                                if (audioBuffer.size >= minAudioFrames && silenceCount >= maxSilenceFrames) {
                                    val audioData = convertToByteArray(audioBuffer.toShortArray())
                                    
                                    // Transcribe the audio
                                    val result = transcribeAudio(audioData)
                                    result.onSuccess { text ->
                                        if (text.isNotBlank()) {
                                            CoroutineScope(Dispatchers.Main).launch {
                                                onResult(text)
                                            }
                                        }
                                    }.onFailure { exception ->
                                        CoroutineScope(Dispatchers.Main).launch {
                                            onError(exception)
                                        }
                                    }
                                    
                                    // Clear buffer for next utterance
                                    audioBuffer.clear()
                                    silenceCount = 0
                                }
                            }
                        }
                        
                    } catch (e: Exception) {
                        Logger.e("ASR streaming error: ${e.message}", e)
                        CoroutineScope(Dispatchers.Main).launch {
                            onError(e)
                        }
                        break
                    }
                }
            }
            
        } catch (e: Exception) {
            Logger.e("Failed to start ASR streaming: ${e.message}", e)
            isStreamingActive = false
            onError(e)
        }
    }
    
    override fun stopStreaming() {
        isStreamingActive = false
        streamingJob?.cancel()
        streamingJob = null
        
        try {
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
            Logger.i("ASR streaming stopped")
        } catch (e: Exception) {
            Logger.e("Error stopping ASR streaming: ${e.message}", e)
        }
    }
    
    override fun isStreaming(): Boolean = isStreamingActive
    
    private suspend fun transcribeWithWhisperApi(audioData: ByteArray): Result<String> {
        return try {
            // Save audio data to temporary file
            val tempFile = File(context.cacheDir, "temp_audio_${System.currentTimeMillis()}.wav")
            writeWavFile(tempFile, audioData)
            
            // Create multipart request
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file", "audio.wav",
                    tempFile.readBytes().toRequestBody("audio/wav".toMediaType())
                )
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("language", "en") // Change to "uz" for Uzbek if needed
                .build()
            
            val request = Request.Builder()
                .url(whisperApiUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(requestBody)
                .build()
            
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                val responseBody = response.body?.string() ?: ""
                val jsonResponse = JSONObject(responseBody)
                val transcription = jsonResponse.getString("text")
                
                // Clean up temp file
                tempFile.delete()
                
                Logger.i("Whisper API result: $transcription")
                Result.success(transcription)
            } else {
                tempFile.delete()
                Result.failure(Exception("Whisper API error: ${response.code} ${response.message}"))
            }
            
        } catch (e: Exception) {
            Logger.e("Whisper API call failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    private fun calculateRMS(buffer: ShortArray, length: Int): Double {
        var sum = 0.0
        for (i in 0 until length) {
            sum += (buffer[i] * buffer[i]).toDouble()
        }
        return kotlin.math.sqrt(sum / length)
    }
    
    private fun convertToByteArray(shortArray: ShortArray): ByteArray {
        val byteArray = ByteArray(shortArray.size * 2)
        for (i in shortArray.indices) {
            val value = shortArray[i].toInt()
            byteArray[i * 2] = (value and 0xFF).toByte()
            byteArray[i * 2 + 1] = ((value shr 8) and 0xFF).toByte()
        }
        return byteArray
    }
    
    private fun writeWavFile(file: File, audioData: ByteArray) {
        val sampleRate = 16000
        val channels = 1
        val bitsPerSample = 16
        
        FileOutputStream(file).use { fos ->
            // WAV header
            fos.write("RIFF".toByteArray())
            fos.write(intToByteArray(36 + audioData.size))
            fos.write("WAVE".toByteArray())
            fos.write("fmt ".toByteArray())
            fos.write(intToByteArray(16)) // PCM format chunk size
            fos.write(shortToByteArray(1)) // PCM format
            fos.write(shortToByteArray(channels.toShort()))
            fos.write(intToByteArray(sampleRate))
            fos.write(intToByteArray(sampleRate * channels * bitsPerSample / 8))
            fos.write(shortToByteArray((channels * bitsPerSample / 8).toShort()))
            fos.write(shortToByteArray(bitsPerSample.toShort()))
            fos.write("data".toByteArray())
            fos.write(intToByteArray(audioData.size))
            fos.write(audioData)
        }
    }
    
    private fun intToByteArray(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte()
        )
    }
    
    private fun shortToByteArray(value: Short): ByteArray {
        return byteArrayOf(
            (value.toInt() and 0xFF).toByte(),
            ((value.toInt() shr 8) and 0xFF).toByte()
        )
    }
} 