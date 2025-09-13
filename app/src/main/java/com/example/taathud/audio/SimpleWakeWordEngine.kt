package com.example.taathud.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.media.AudioManager
import androidx.core.app.ActivityCompat
import com.example.taathud.util.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Simple wake word detection engine that uses audio level detection
 * as a fallback when Porcupine is not available.
 * 
 * This detects when someone speaks by monitoring audio levels and
 * triggers after detecting speech patterns. In production, this should
 * be replaced with proper wake word detection using trained models.
 */
class SimpleWakeWordEngine(private val context: Context) : WakeWordEngine {
    
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var isInitialized = false
    private var isRecording = false
    private var sensitivity = 0.5f
    
    // Audio configuration
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    
    // Detection parameters
    private var silenceThreshold = 1000.0 // Adjust based on environment
    private var speechThreshold = 3000.0 // Adjust based on environment
    private val minSpeechDuration = 500L // milliseconds
    private val maxSilenceGap = 200L // milliseconds
    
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
            
            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                channelConfig,
                audioFormat
            )
            
            if (bufferSize == AudioRecord.ERROR || bufferSize == AudioRecord.ERROR_BAD_VALUE) {
                Logger.e("Invalid buffer size for audio recording")
                return false
            }
            
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize * 4
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Logger.e("AudioRecord failed to initialize")
                return false
            }
            
            // Adjust thresholds based on sensitivity
            updateThresholds()
            
            isInitialized = true
            Logger.i("Simple wake word engine initialized successfully")
            return true
            
        } catch (e: Exception) {
            Logger.e("Failed to initialize simple wake word engine: ${e.message}", e)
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
                val bufferSize = 1024
                val buffer = ShortArray(bufferSize)
                
                var speechStartTime = 0L
                var lastSpeechTime = 0L
                var isSpeechDetected = false
                
                Logger.i("Started simple wake word detection (audio level based)")
                Logger.i("Note: Say something loudly to trigger detection. In production, use trained wake word model.")
                
                while (isActive && isRecording) {
                    try {
                        val numRead = audioRecord?.read(buffer, 0, bufferSize) ?: -1
                        
                        if (numRead > 0) {
                            val currentTime = System.currentTimeMillis()
                            val rms = calculateRMS(buffer, numRead)
                            
                            if (rms > speechThreshold) {
                                // Speech detected
                                if (!isSpeechDetected) {
                                    speechStartTime = currentTime
                                    isSpeechDetected = true
                                    Logger.d("Speech started (RMS: $rms)")
                                }
                                lastSpeechTime = currentTime
                                
                            } else if (rms < silenceThreshold && isSpeechDetected) {
                                // Check if we've had enough speech duration
                                val speechDuration = currentTime - speechStartTime
                                val silenceGap = currentTime - lastSpeechTime
                                
                                if (speechDuration >= minSpeechDuration && silenceGap >= maxSilenceGap) {
                                    Logger.i("Wake word detected! (Speech duration: ${speechDuration}ms)")
                                    
                                    // Play detection beep
                                    playDetectionBeep()
                                    
                                    // Reset detection state
                                    isSpeechDetected = false
                                    speechStartTime = 0L
                                    lastSpeechTime = 0L
                                    
                                    // Notify callback
                                    CoroutineScope(Dispatchers.Main).launch {
                                        onWakeWordDetected()
                                    }
                                    
                                    // Add a small delay to prevent immediate re-triggering
                                    delay(1000)
                                }
                            }
                        } else if (numRead < 0) {
                            Logger.w("AudioRecord read error: $numRead")
                        }
                        
                    } catch (e: Exception) {
                        Logger.e("Audio processing error: ${e.message}", e)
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
            
            isInitialized = false
            Logger.i("Wake word engine released")
            
        } catch (e: Exception) {
            Logger.e("Error releasing wake word engine: ${e.message}", e)
        }
    }
    
    override fun isRunning(): Boolean = isRecording
    
    override fun setSensitivity(sensitivity: Float) {
        this.sensitivity = sensitivity.coerceIn(0.0f, 1.0f)
        updateThresholds()
        Logger.i("Sensitivity updated to $sensitivity")
    }
    
    private fun updateThresholds() {
        // Adjust thresholds based on sensitivity (0.0 = less sensitive, 1.0 = more sensitive)
        val baseSilence = 1000.0
        val baseSpeech = 3000.0
        
        silenceThreshold = baseSilence * (2.0 - sensitivity) // Higher sensitivity = lower threshold
        speechThreshold = baseSpeech * (2.0 - sensitivity)
        
        Logger.d("Thresholds updated - Silence: $silenceThreshold, Speech: $speechThreshold")
    }
    
    private fun calculateRMS(buffer: ShortArray, length: Int): Double {
        var sum = 0.0
        for (i in 0 until length) {
            sum += (buffer[i] * buffer[i]).toDouble()
        }
        return sqrt(sum / length)
    }
    
    private fun playDetectionBeep() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 50)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
            
            // Release after a delay
            CoroutineScope(Dispatchers.IO).launch {
                delay(300)
                toneGen.release()
            }
        } catch (e: Exception) {
            Logger.w("Could not play detection beep: ${e.message}")
        }
    }
} 