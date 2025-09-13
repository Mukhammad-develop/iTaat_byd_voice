package com.example.taathud

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.taathud.databinding.ActivityMainBinding
import com.example.taathud.util.Logger
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private var isServiceRunning = false
    
    companion object {
        private const val PERMISSION_REQUEST_CODE = 1001
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize logger
        Logger.init(this)
        Logger.i("MainActivity created")
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        checkAndRequestPermissions()
    }
    
    private fun setupUI() {
        // Set up PTT button
        binding.pttButton.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    binding.pttButton.alpha = 0.7f
                    binding.statusText.text = "Listening..."
                    triggerVoiceProcessing()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    binding.pttButton.alpha = 1.0f
                    binding.statusText.text = "Press and hold to speak"
                    true
                }
                else -> false
            }
        }
        
        // Set up service control button
        binding.serviceToggleButton.setOnClickListener {
            if (isServiceRunning) {
                stopVoiceService()
            } else {
                startVoiceService()
            }
        }
        
        // Set up settings button
        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        
        // Set up test buttons
        binding.testWindowButton.setOnClickListener {
            testVehicleCommand("Open front left window")
        }
        
        binding.testAcButton.setOnClickListener {
            testVehicleCommand("Set AC to 22 degrees")
        }
        
        binding.testNavigationButton.setOnClickListener {
            testVehicleCommand("Navigate to Tashkent Airport")
        }
        
        binding.testChatButton.setOnClickListener {
            testVehicleCommand("How are you?")
        }
        
        updateServiceStatus()
    }
    
    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET,
            Manifest.permission.ACCESS_NETWORK_STATE,
            Manifest.permission.WAKE_LOCK
        )
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            permissions.add(Manifest.permission.FOREGROUND_SERVICE)
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            permissions.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
        }
        
        Dexter.withContext(this)
            .withPermissions(permissions)
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report?.areAllPermissionsGranted() == true) {
                        Logger.i("All permissions granted")
                        startVoiceService()
                    } else {
                        Logger.w("Some permissions denied")
                        showPermissionError()
                    }
                }
                
                override fun onPermissionRationaleShouldBeShown(
                    permissions: MutableList<PermissionRequest>?,
                    token: PermissionToken?
                ) {
                    token?.continuePermissionRequest()
                }
            })
            .check()
    }
    
    private fun showPermissionError() {
        binding.statusText.text = "Permissions required for voice assistant to work"
        Toast.makeText(this, "Please grant all permissions for the app to work properly", Toast.LENGTH_LONG).show()
    }
    
    private fun startVoiceService() {
        try {
            val serviceIntent = Intent(this, VoiceService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            isServiceRunning = true
            updateServiceStatus()
            Logger.i("Voice service started")
        } catch (e: Exception) {
            Logger.e("Failed to start voice service: ${e.message}", e)
            Toast.makeText(this, "Failed to start voice service", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun stopVoiceService() {
        try {
            val serviceIntent = Intent(this, VoiceService::class.java)
            stopService(serviceIntent)
            isServiceRunning = false
            updateServiceStatus()
            Logger.i("Voice service stopped")
        } catch (e: Exception) {
            Logger.e("Failed to stop voice service: ${e.message}", e)
        }
    }
    
    private fun triggerVoiceProcessing() {
        if (!isServiceRunning) {
            Toast.makeText(this, "Please start the voice service first", Toast.LENGTH_SHORT).show()
            return
        }
        
        val intent = Intent(this, VoiceService::class.java).apply {
            action = VoiceService.ACTION_PROCESS_VOICE
        }
        startService(intent)
        Logger.i("Manual voice processing triggered")
    }
    
    private fun testVehicleCommand(command: String) {
        binding.statusText.text = "Testing: $command"
        Logger.i("Testing command: $command")
        
        // For testing, we'll simulate the command processing
        // In a real scenario, this would go through the voice service
        Toast.makeText(this, "Test command: $command", Toast.LENGTH_SHORT).show()
        
        // Reset status after a delay
        binding.statusText.postDelayed({
            updateServiceStatus()
        }, 2000)
    }
    
    private fun updateServiceStatus() {
        if (isServiceRunning) {
            binding.serviceToggleButton.text = "Stop Voice Service"
            binding.serviceToggleButton.setBackgroundColor(
                ContextCompat.getColor(this, android.R.color.holo_red_light)
            )
            binding.statusText.text = "Voice service is running. Press and hold the button to speak."
            binding.pttButton.isEnabled = true
            binding.pttButton.alpha = 1.0f
        } else {
            binding.serviceToggleButton.text = "Start Voice Service"
            binding.serviceToggleButton.setBackgroundColor(
                ContextCompat.getColor(this, android.R.color.holo_green_light)
            )
            binding.statusText.text = "Voice service is stopped. Please start the service first."
            binding.pttButton.isEnabled = false
            binding.pttButton.alpha = 0.5f
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Check if service is still running
        // This is a simple check - in production you might want a more robust method
        updateServiceStatus()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Logger.i("MainActivity destroyed")
    }
} 