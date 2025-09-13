package com.example.taathud

import android.app.Application
import com.example.taathud.util.Logger

class TaatHudApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize logger
        Logger.init(this)
        Logger.i("TaatHud application started")
        
        // Initialize any other global components here if needed
    }
} 