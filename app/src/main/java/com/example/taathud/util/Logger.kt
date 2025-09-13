package com.example.taathud.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

object Logger {
    private const val TAG = "TaatHud"
    private const val MAX_LOG_FILES = 5
    private const val MAX_LOG_SIZE = 5 * 1024 * 1024 // 5MB
    
    private var context: Context? = null
    private var logDir: File? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    
    fun init(context: Context) {
        this.context = context
        logDir = File(context.filesDir, "logs").apply {
            if (!exists()) mkdirs()
        }
    }
    
    fun d(message: String, tag: String = TAG) {
        Log.d(tag, message)
        writeToFile("DEBUG", message, tag)
    }
    
    fun i(message: String, tag: String = TAG) {
        Log.i(tag, message)
        writeToFile("INFO", message, tag)
    }
    
    fun w(message: String, tag: String = TAG) {
        Log.w(tag, message)
        writeToFile("WARN", message, tag)
    }
    
    fun e(message: String, throwable: Throwable? = null, tag: String = TAG) {
        Log.e(tag, message, throwable)
        val fullMessage = if (throwable != null) {
            "$message: ${throwable.message}\n${throwable.stackTraceToString()}"
        } else {
            message
        }
        writeToFile("ERROR", fullMessage, tag)
    }
    
    private fun writeToFile(level: String, message: String, tag: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val logFile = getCurrentLogFile() ?: return@launch
                val timestamp = dateFormat.format(Date())
                val logEntry = "$timestamp [$level] [$tag] $message\n"
                
                FileWriter(logFile, true).use { writer ->
                    writer.write(logEntry)
                }
                
                // Check if we need to rotate logs
                if (logFile.length() > MAX_LOG_SIZE) {
                    rotateLogs()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to write to log file", e)
            }
        }
    }
    
    private fun getCurrentLogFile(): File? {
        val logDir = this.logDir ?: return null
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return File(logDir, "taathud_$today.log")
    }
    
    private fun rotateLogs() {
        val logDir = this.logDir ?: return
        val logFiles = logDir.listFiles { _, name -> name.endsWith(".log") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        
        // Keep only the most recent files
        logFiles.drop(MAX_LOG_FILES).forEach { file ->
            file.delete()
        }
    }
    
    fun getLogFiles(): List<File> {
        return logDir?.listFiles { _, name -> name.endsWith(".log") }
            ?.sortedByDescending { it.lastModified() }
            ?.toList() ?: emptyList()
    }
} 