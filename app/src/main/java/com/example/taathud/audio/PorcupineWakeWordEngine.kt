package com.example.taathud.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.app.ActivityCompat
import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineException
import com.example.taathud.util.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive

class PorcupineWakeWordEngine(private val context: Context) : WakeWordEngine {
    
    private var porcupine: Porcupine? = null
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var isInitialized = false
    private var isRecording = false
    private var sensitivity = 0.5f
    
    // Audio configuration
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    
    companion object {
        // For custom wake word, we'll use a built-in keyword as fallback
        // In production, you would train a custom model for "Salom Ta'at"
        private val BUILT_IN_KEYWORDS = arrayOf("hey pico", "porcupine", "picovoice")
        private const val ACCESS_KEY = "YOUR_PICOVOICE_ACCESS_KEY" // Replace with actual key
    }
    
    override fun initialize(): Boolean {
        try {
            // Check audio permission
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Logger.e("Audio recording permission not granted")
                return false
            }
            
            // Initialize Porcupine with built-in keywords
            // Note: For "Salom Ta'at", you would need to train a custom model
            // and use: Porcupine.Builder().setAccessKey(ACCESS_KEY).setKeywordPath("path/to/salom_taat.ppn").build()
            porcupine = Porcupine.Builder()
                .setAccessKey(ACCESS_KEY)
                .setKeywords(arrayOf("hey pico")) // Using built-in keyword as fallback
                .setSensitivities(floatArrayOf(sensitivity))
                .build(context)
            
            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                channelConfig,
                audioFormat
            )
            
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize * 2
            )
            
            isInitialized = true
            Logger.i("Porcupine wake word engine initialized successfully")
            return true
            
        } catch (e: PorcupineException) {
            Logger.e("Failed to initialize Porcupine: ${e.message}", e)
            return false
        } catch (e: Exception) {
            Logger.e("Failed to initialize audio recording: ${e.message}", e)
            return false
        }
    }
    
    override fun start(onWakeWordDetected: () -> Unit, onError: (Exception) -> Unit) {
        if (!isInitialized) {
            onError(IllegalStateException("Wake word engine not initialized"))
            return
        }
        
        if (isRecording) {
            Logger.w("Wake word detection already running")
            return
        }
        
        try {
            audioRecord?.startRecording()
            isRecording = true
            
            recordingJob = CoroutineScope(Dispatchers.IO).launch {
                val frameLength = porcupine?.frameLength ?: 512
                val buffer = ShortArray(frameLength)
                
                Logger.i("Started wake word detection")
                
                while (isActive && isRecording) {
                    try {
                        val numRead = audioRecord?.read(buffer, 0, frameLength) ?: -1
                        
                        if (numRead == frameLength) {
                            val keywordIndex = porcupine?.process(buffer)
                            
                            if (keywordIndex != null && keywordIndex >= 0) {
                                Logger.i("Wake word detected! Keyword index: $keywordIndex")
                                
                                // Play a short beep sound to indicate detection
                                playDetectionBeep()
                                
                                // Notify callback
                                CoroutineScope(Dispatchers.Main).launch {
                                    onWakeWordDetected()
                                }
                            }
                        } else if (numRead < 0) {
                            Logger.w("AudioRecord read error: $numRead")
                        }
                        
                    } catch (e: PorcupineException) {
                        Logger.e("Porcupine processing error: ${e.message}", e)
                        CoroutineScope(Dispatchers.Main).launch {
                            onError(e)
                        }
                        break
                    } catch (e: Exception) {
                        Logger.e("Audio recording error: ${e.message}", e)
                        CoroutineScope(Dispatchers.Main).launch {
                            onError(e)
                        }
                        break
                    }
                }
            }
            
        } catch (e: Exception) {
            Logger.e("Failed to start wake word detection: ${e.message}", e)
            isRecording = false
            onError(e)
        }
    }
    
    override fun stop() {
        isRecording = false
        recordingJob?.cancel()
        recordingJob = null
        
        try {
            audioRecord?.stop()
            Logger.i("Wake word detection stopped")
        } catch (e: Exception) {
            Logger.e("Error stopping audio recording: ${e.message}", e)
        }
    }
    
    override fun release() {
        stop()
        
        try {
            audioRecord?.release()
            audioRecord = null
            
            porcupine?.delete()
            porcupine = null
            
            isInitialized = false
            Logger.i("Wake word engine released")
            
        } catch (e: Exception) {
            Logger.e("Error releasing wake word engine: ${e.message}", e)
        }
    }
    
    override fun isRunning(): Boolean = isRecording
    
    override fun setSensitivity(sensitivity: Float) {
        this.sensitivity = sensitivity.coerceIn(0.0f, 1.0f)
        
        // If already initialized, we need to reinitialize with new sensitivity
        if (isInitialized && !isRecording) {
            release()
            initialize()
        }
    }
    
    private fun playDetectionBeep() {
        // Simple beep using ToneGenerator
        try {
            val toneGen = android.media.ToneGenerator(
                android.media.AudioManager.STREAM_NOTIFICATION,
                50
            )
            toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 200)
            toneGen.release()
        } catch (e: Exception) {
            Logger.w("Could not play detection beep: ${e.message}")
        }
    }
} 