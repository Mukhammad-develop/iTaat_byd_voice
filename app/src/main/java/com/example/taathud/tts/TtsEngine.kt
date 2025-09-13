package com.example.taathud.tts

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.taathud.util.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class TtsEngine(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    
    companion object {
        private const val UTTERANCE_ID_PREFIX = "taathud_"
        private var utteranceCounter = 0
    }
    
    fun initialize(onInitialized: (Boolean) -> Unit) {
        tts = TextToSpeech(context) { status ->
            isInitialized = status == TextToSpeech.SUCCESS
            if (isInitialized) {
                setupTts()
                Logger.i("TTS initialized successfully")
            } else {
                Logger.e("TTS initialization failed")
            }
            onInitialized(isInitialized)
        }
    }
    
    private fun setupTts() {
        tts?.apply {
            // Set language to English (US) as default
            val result = setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Logger.w("TTS language not supported, using default")
            }
            
            // Set speech rate and pitch
            setSpeechRate(1.0f)
            setPitch(1.0f)
            
            // Set up utterance listener
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    Logger.d("TTS started: $utteranceId")
                }
                
                override fun onDone(utteranceId: String?) {
                    Logger.d("TTS completed: $utteranceId")
                    // Release audio focus after speaking
                    releaseAudioFocus()
                }
                
                override fun onError(utteranceId: String?) {
                    Logger.e("TTS error: $utteranceId")
                    releaseAudioFocus()
                }
            })
        }
    }
    
    fun speak(text: String, priority: Int = TextToSpeech.QUEUE_FLUSH) {
        if (!isInitialized) {
            Logger.w("TTS not initialized, cannot speak: $text")
            return
        }
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                requestAudioFocus()
                
                val utteranceId = "${UTTERANCE_ID_PREFIX}${++utteranceCounter}"
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
                
                val result = tts?.speak(text, priority, params, utteranceId)
                
                if (result == TextToSpeech.ERROR) {
                    Logger.e("Failed to speak text: $text")
                    releaseAudioFocus()
                } else {
                    Logger.i("Speaking: $text")
                }
            } catch (e: Exception) {
                Logger.e("Error in speak(): ${e.message}", e)
                releaseAudioFocus()
            }
        }
    }
    
    suspend fun speakAndWait(text: String): Boolean = suspendCoroutine { continuation ->
        if (!isInitialized) {
            Logger.w("TTS not initialized, cannot speak: $text")
            continuation.resume(false)
            return@suspendCoroutine
        }
        
        val utteranceId = "${UTTERANCE_ID_PREFIX}${++utteranceCounter}"
        
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                if (id == utteranceId) {
                    Logger.d("TTS started: $id")
                }
            }
            
            override fun onDone(id: String?) {
                if (id == utteranceId) {
                    Logger.d("TTS completed: $id")
                    releaseAudioFocus()
                    continuation.resume(true)
                }
            }
            
            override fun onError(id: String?) {
                if (id == utteranceId) {
                    Logger.e("TTS error: $id")
                    releaseAudioFocus()
                    continuation.resume(false)
                }
            }
        })
        
        requestAudioFocus()
        
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        
        if (result == TextToSpeech.ERROR) {
            Logger.e("Failed to speak text: $text")
            releaseAudioFocus()
            continuation.resume(false)
        } else {
            Logger.i("Speaking and waiting: $text")
        }
    }
    
    fun stop() {
        tts?.stop()
        releaseAudioFocus()
        Logger.d("TTS stopped")
    }
    
    fun isSpeaking(): Boolean {
        return tts?.isSpeaking ?: false
    }
    
    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        Logger.i("TTS shutdown")
    }
    
    private fun requestAudioFocus() {
        try {
            val result = audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
            
            if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                Logger.d("Audio focus granted")
            } else {
                Logger.w("Audio focus request failed")
            }
        } catch (e: Exception) {
            Logger.e("Error requesting audio focus: ${e.message}", e)
        }
    }
    
    private fun releaseAudioFocus() {
        try {
            audioManager.abandonAudioFocus(null)
            Logger.d("Audio focus released")
        } catch (e: Exception) {
            Logger.e("Error releasing audio focus: ${e.message}", e)
        }
    }
    
    fun setLanguage(locale: Locale): Boolean {
        if (!isInitialized) return false
        
        val result = tts?.setLanguage(locale)
        return result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
    }
    
    fun setSpeechRate(rate: Float) {
        tts?.setSpeechRate(rate)
    }
    
    fun setPitch(pitch: Float) {
        tts?.setPitch(pitch)
    }
} 