package com.example.taathud

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.taathud.util.Logger

class BootReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        Logger.init(context)
        
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.PACKAGE_REPLACED" -> {
                Logger.i("Boot completed or package replaced, starting voice service")
                
                try {
                    val serviceIntent = Intent(context, VoiceService::class.java)
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                    
                    Logger.i("Voice service started from boot receiver")
                    
                } catch (e: Exception) {
                    Logger.e("Failed to start voice service from boot receiver: ${e.message}", e)
                }
            }
            else -> {
                Logger.d("Received intent with action: ${intent.action}")
            }
        }
    }
} 