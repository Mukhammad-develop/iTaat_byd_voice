package com.example.taathud

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.taathud.asr.AsrClient
import com.example.taathud.asr.WhisperAsrClient
import com.example.taathud.audio.SimpleWakeWordEngine
import com.example.taathud.audio.WakeWordEngine
import com.example.taathud.brain.BrainClient
import com.example.taathud.brain.IntentClassifier
import com.example.taathud.brain.LocalLlmClient
import com.example.taathud.tts.TtsEngine
import com.example.taathud.util.Logger
import com.example.taathud.vehicle.BydSdkVehicleController
import com.example.taathud.vehicle.MockVehicleController
import com.example.taathud.vehicle.VehicleController
import com.example.taathud.vehicle.VehicleMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VoiceService : Service() {
    
    private var wakeLock: PowerManager.WakeLock? = null
    private var serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    
    // Core components
    private lateinit var wakeWordEngine: WakeWordEngine
    private lateinit var asrClient: AsrClient
    private lateinit var ttsEngine: TtsEngine
    private lateinit var brainClient: BrainClient
    private lateinit var intentClassifier: IntentClassifier
    private lateinit var vehicleController: VehicleController
    private lateinit var sharedPrefs: SharedPreferences
    
    // State
    private var isWakeWordEnabled = true
    private var currentVehicleMode = VehicleMode.MOCK
    private var isProcessingVoice = false
    
    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "voice_service_channel"
        const val ACTION_TOGGLE_WAKE_WORD = "toggle_wake_word"
        const val ACTION_TOGGLE_VEHICLE_MODE = "toggle_vehicle_mode"
        const val ACTION_PROCESS_VOICE = "process_voice"
        
        private const val PREF_WAKE_WORD_ENABLED = "wake_word_enabled"
        private const val PREF_VEHICLE_MODE = "vehicle_mode"
    }
    
    override fun onCreate() {
        super.onCreate()
        Logger.i("VoiceService created")
        
        // Initialize shared preferences
        sharedPrefs = getSharedPreferences("taathud_prefs", Context.MODE_PRIVATE)
        loadSettings()
        
        // Initialize components
        initializeComponents()
        
        // Create notification channel
        createNotificationChannel()
        
        // Acquire wake lock to keep service running
        acquireWakeLock()
        
        Logger.i("VoiceService initialization complete")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Logger.i("VoiceService started with action: ${intent?.action}")
        
        when (intent?.action) {
            ACTION_TOGGLE_WAKE_WORD -> toggleWakeWord()
            ACTION_TOGGLE_VEHICLE_MODE -> toggleVehicleMode()
            ACTION_PROCESS_VOICE -> processVoiceManually()
            else -> startVoiceMonitoring()
        }
        
        // Start foreground service
        startForeground(NOTIFICATION_ID, createNotification())
        
        return START_STICKY // Restart if killed
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        Logger.i("VoiceService destroyed")
        
        stopVoiceMonitoring()
        releaseWakeLock()
        serviceJob.cancel()
        
        // Cleanup components
        ttsEngine.shutdown()
        wakeWordEngine.release()
        asrClient.stopStreaming()
        
        super.onDestroy()
    }
    
    private fun initializeComponents() {
        // Initialize TTS first as other components depend on it
        ttsEngine = TtsEngine(this)
        ttsEngine.initialize { success ->
            if (success) {
                Logger.i("TTS engine initialized successfully")
            } else {
                Logger.e("Failed to initialize TTS engine")
            }
        }
        
        // Initialize other components
        wakeWordEngine = SimpleWakeWordEngine(this)
        asrClient = WhisperAsrClient(this)
        brainClient = LocalLlmClient(this)
        intentClassifier = IntentClassifier()
        
        // Initialize vehicle controller based on mode
        updateVehicleController()
        
        Logger.i("All components initialized")
    }
    
    private fun startVoiceMonitoring() {
        if (!isWakeWordEnabled) {
            Logger.i("Wake word disabled, not starting voice monitoring")
            return
        }
        
        serviceScope.launch {
            try {
                if (wakeWordEngine.initialize()) {
                    wakeWordEngine.start(
                        onWakeWordDetected = { onWakeWordDetected() },
                        onError = { error -> onWakeWordError(error) }
                    )
                    Logger.i("Voice monitoring started")
                } else {
                    Logger.e("Failed to initialize wake word engine")
                    ttsEngine.speak("Voice assistant initialization failed")
                }
            } catch (e: Exception) {
                Logger.e("Error starting voice monitoring: ${e.message}", e)
            }
        }
    }
    
    private fun stopVoiceMonitoring() {
        wakeWordEngine.stop()
        asrClient.stopStreaming()
        Logger.i("Voice monitoring stopped")
    }
    
    private fun onWakeWordDetected() {
        if (isProcessingVoice) {
            Logger.w("Already processing voice, ignoring wake word")
            return
        }
        
        Logger.i("Wake word detected!")
        isProcessingVoice = true
        
        serviceScope.launch {
            try {
                // Start ASR streaming
                asrClient.startStreaming(
                    onResult = { transcription -> processTranscription(transcription) },
                    onError = { error -> onAsrError(error) }
                )
                
                // Set a timeout to stop ASR if no speech is detected
                launch {
                    kotlinx.coroutines.delay(10000) // 10 seconds timeout
                    if (asrClient.isStreaming()) {
                        asrClient.stopStreaming()
                        isProcessingVoice = false
                        Logger.w("ASR timeout, stopping streaming")
                    }
                }
                
            } catch (e: Exception) {
                Logger.e("Error processing wake word: ${e.message}", e)
                isProcessingVoice = false
            }
        }
    }
    
    private fun processVoiceManually() {
        Logger.i("Processing voice manually (PTT)")
        onWakeWordDetected() // Reuse the same logic
    }
    
    private fun processTranscription(transcription: String) {
        Logger.i("Processing transcription: '$transcription'")
        
        serviceScope.launch {
            try {
                // Stop ASR streaming
                asrClient.stopStreaming()
                
                // Classify intent
                val intentResult = intentClassifier.classifyIntent(transcription)
                Logger.i("Intent classified: ${intentResult.intent::class.simpleName} (confidence: ${intentResult.confidence})")
                
                // Execute intent
                when (val intent = intentResult.intent) {
                    is com.example.taathud.brain.Intent.WindowControl -> {
                        val result = when (intent.action) {
                            com.example.taathud.brain.WindowAction.OPEN -> vehicleController.openWindow(intent.position)
                            com.example.taathud.brain.WindowAction.CLOSE -> vehicleController.closeWindow(intent.position)
                        }
                        result.onFailure { exception ->
                            Logger.e("Window control failed: ${exception.message}")
                        }
                    }
                    
                    is com.example.taathud.brain.Intent.AcControl -> {
                        when (intent.action) {
                            com.example.taathud.brain.AcAction.TURN_ON -> vehicleController.setAcOn(true)
                            com.example.taathud.brain.AcAction.TURN_OFF -> vehicleController.setAcOn(false)
                            com.example.taathud.brain.AcAction.SET_TEMPERATURE -> {
                                intent.temperature?.let { temp ->
                                    vehicleController.setAcTemperature(temp)
                                } ?: run {
                                    ttsEngine.speak("Please specify a temperature.")
                                }
                            }
                        }
                    }
                    
                    is com.example.taathud.brain.Intent.DoorControl -> {
                        when (intent.action) {
                            com.example.taathud.brain.DoorAction.LOCK -> vehicleController.lockDoors()
                            com.example.taathud.brain.DoorAction.UNLOCK -> vehicleController.unlockDoors()
                        }
                    }
                    
                    is com.example.taathud.brain.Intent.LightControl -> {
                        vehicleController.setLights(intent.action == com.example.taathud.brain.LightAction.TURN_ON)
                    }
                    
                    is com.example.taathud.brain.Intent.Navigation -> {
                        vehicleController.startNavigation(intent.destination)
                    }
                    
                    is com.example.taathud.brain.Intent.MediaControl -> {
                        when (intent.action) {
                            com.example.taathud.brain.MediaAction.PLAY -> vehicleController.playMusic()
                            else -> ttsEngine.speak("Media control for ${intent.action.name.lowercase()} is not yet implemented.")
                        }
                    }
                    
                    is com.example.taathud.brain.Intent.PhoneCall -> {
                        val target = intent.contact ?: intent.number ?: "unknown"
                        vehicleController.makeCall(target)
                    }
                    
                    is com.example.taathud.brain.Intent.GeneralChat -> {
                        // Get response from brain client
                        val response = brainClient.chat(intent.message)
                        response.onSuccess { reply ->
                            ttsEngine.speak(reply)
                        }.onFailure { exception ->
                            Logger.e("Brain client error: ${exception.message}")
                            ttsEngine.speak("I'm sorry, I couldn't process that request.")
                        }
                    }
                    
                    com.example.taathud.brain.Intent.Unknown -> {
                        ttsEngine.speak("I'm not sure what you want me to do. Could you please rephrase that?")
                    }
                }
                
            } catch (e: Exception) {
                Logger.e("Error processing transcription: ${e.message}", e)
                ttsEngine.speak("Sorry, I encountered an error processing your request.")
            } finally {
                isProcessingVoice = false
            }
        }
    }
    
    private fun onWakeWordError(error: Exception) {
        Logger.e("Wake word detection error: ${error.message}", error)
        
        // Try to restart wake word detection after a delay
        serviceScope.launch {
            kotlinx.coroutines.delay(5000)
            if (!wakeWordEngine.isRunning() && isWakeWordEnabled) {
                Logger.i("Attempting to restart wake word detection")
                startVoiceMonitoring()
            }
        }
    }
    
    private fun onAsrError(error: Exception) {
        Logger.e("ASR error: ${error.message}", error)
        isProcessingVoice = false
        ttsEngine.speak("Sorry, I had trouble understanding you.")
    }
    
    private fun toggleWakeWord() {
        isWakeWordEnabled = !isWakeWordEnabled
        sharedPrefs.edit().putBoolean(PREF_WAKE_WORD_ENABLED, isWakeWordEnabled).apply()
        
        if (isWakeWordEnabled) {
            startVoiceMonitoring()
            ttsEngine.speak("Wake word detection enabled")
        } else {
            stopVoiceMonitoring()
            ttsEngine.speak("Wake word detection disabled")
        }
        
        // Update notification
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification())
        
        Logger.i("Wake word toggled: $isWakeWordEnabled")
    }
    
    private fun toggleVehicleMode() {
        currentVehicleMode = if (currentVehicleMode == VehicleMode.MOCK) {
            VehicleMode.BYD_SDK
        } else {
            VehicleMode.MOCK
        }
        
        sharedPrefs.edit().putString(PREF_VEHICLE_MODE, currentVehicleMode.name).apply()
        updateVehicleController()
        
        val modeText = if (currentVehicleMode == VehicleMode.MOCK) "test mode" else "BYD SDK mode"
        ttsEngine.speak("Switched to $modeText")
        
        // Update notification
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification())
        
        Logger.i("Vehicle mode toggled: $currentVehicleMode")
    }
    
    private fun updateVehicleController() {
        vehicleController = if (currentVehicleMode == VehicleMode.MOCK) {
            MockVehicleController(ttsEngine)
        } else {
            BydSdkVehicleController(this, ttsEngine)
        }
        Logger.i("Vehicle controller updated to: ${vehicleController::class.simpleName}")
    }
    
    private fun loadSettings() {
        isWakeWordEnabled = sharedPrefs.getBoolean(PREF_WAKE_WORD_ENABLED, true)
        currentVehicleMode = try {
            VehicleMode.valueOf(sharedPrefs.getString(PREF_VEHICLE_MODE, VehicleMode.MOCK.name) ?: VehicleMode.MOCK.name)
        } catch (e: Exception) {
            VehicleMode.MOCK
        }
        
        Logger.i("Settings loaded - Wake word: $isWakeWordEnabled, Vehicle mode: $currentVehicleMode")
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Voice Assistant Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Voice assistant background service"
                setShowBadge(false)
                setSound(null, null)
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        val mainIntent = Intent(this, MainActivity::class.java)
        val mainPendingIntent = PendingIntent.getActivity(
            this, 0, mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val wakeWordToggleIntent = Intent(this, VoiceService::class.java).apply {
            action = ACTION_TOGGLE_WAKE_WORD
        }
        val wakeWordPendingIntent = PendingIntent.getService(
            this, 1, wakeWordToggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val modeToggleIntent = Intent(this, VoiceService::class.java).apply {
            action = ACTION_TOGGLE_VEHICLE_MODE
        }
        val modePendingIntent = PendingIntent.getService(
            this, 2, modeToggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val statusText = buildString {
            append("Voice Assistant")
            if (!isWakeWordEnabled) append(" (Wake word OFF)")
            if (currentVehicleMode == VehicleMode.MOCK) append(" - Test Mode")
        }
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TaatHud Voice Assistant")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentIntent(mainPendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                R.drawable.ic_mic,
                if (isWakeWordEnabled) "Disable Wake Word" else "Enable Wake Word",
                wakeWordPendingIntent
            )
            .addAction(
                R.drawable.ic_settings,
                if (currentVehicleMode == VehicleMode.MOCK) "Switch to BYD SDK" else "Switch to Mock",
                modePendingIntent
            )
            .build()
    }
    
    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "TaatHud::VoiceServiceWakeLock"
        ).apply {
            acquire(10 * 60 * 1000L /*10 minutes*/)
        }
        Logger.d("Wake lock acquired")
    }
    
    private fun releaseWakeLock() {
        wakeLock?.let { wl ->
            if (wl.isHeld) {
                wl.release()
                Logger.d("Wake lock released")
            }
        }
        wakeLock = null
    }
} 