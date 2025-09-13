package com.example.taathud

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.taathud.databinding.ActivitySettingsBinding
import com.example.taathud.util.Logger
import com.example.taathud.vehicle.VehicleMode

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var sharedPrefs: SharedPreferences
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        sharedPrefs = getSharedPreferences("taathud_prefs", Context.MODE_PRIVATE)
        
        setupUI()
        loadSettings()
        
        Logger.i("SettingsActivity created")
    }
    
    private fun setupUI() {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = "Settings"
        
        // Wake word toggle
        binding.wakeWordSwitch.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("wake_word_enabled", isChecked).apply()
            Logger.i("Wake word setting changed: $isChecked")
            
            // Notify service of change
            val intent = Intent(this, VoiceService::class.java).apply {
                action = VoiceService.ACTION_TOGGLE_WAKE_WORD
            }
            startService(intent)
        }
        
        // Vehicle mode toggle
        binding.vehicleModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            val mode = if (isChecked) VehicleMode.BYD_SDK else VehicleMode.MOCK
            sharedPrefs.edit().putString("vehicle_mode", mode.name).apply()
            Logger.i("Vehicle mode changed: $mode")
            
            // Notify service of change
            val intent = Intent(this, VoiceService::class.java).apply {
                action = VoiceService.ACTION_TOGGLE_VEHICLE_MODE
            }
            startService(intent)
        }
        
        // Test TTS button
        binding.testTtsButton.setOnClickListener {
            val intent = Intent(this, VoiceService::class.java).apply {
                action = VoiceService.ACTION_PROCESS_VOICE
            }
            startService(intent)
            Toast.makeText(this, "TTS test triggered", Toast.LENGTH_SHORT).show()
        }
        
        // View logs button
        binding.viewLogsButton.setOnClickListener {
            val logFiles = Logger.getLogFiles()
            if (logFiles.isNotEmpty()) {
                Toast.makeText(this, "Found ${logFiles.size} log files", Toast.LENGTH_SHORT).show()
                // In a real app, you might show a log viewer activity
            } else {
                Toast.makeText(this, "No log files found", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun loadSettings() {
        val wakeWordEnabled = sharedPrefs.getBoolean("wake_word_enabled", true)
        val vehicleMode = try {
            VehicleMode.valueOf(
                sharedPrefs.getString("vehicle_mode", VehicleMode.MOCK.name) ?: VehicleMode.MOCK.name
            )
        } catch (e: Exception) {
            VehicleMode.MOCK
        }
        
        binding.wakeWordSwitch.isChecked = wakeWordEnabled
        binding.vehicleModeSwitch.isChecked = (vehicleMode == VehicleMode.BYD_SDK)
        
        // Update descriptions
        binding.wakeWordDescription.text = if (wakeWordEnabled) {
            "Wake word detection is enabled"
        } else {
            "Wake word detection is disabled"
        }
        
        binding.vehicleModeDescription.text = if (vehicleMode == VehicleMode.MOCK) {
            "Using mock vehicle controller (test mode)"
        } else {
            "Using BYD SDK vehicle controller"
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
} 