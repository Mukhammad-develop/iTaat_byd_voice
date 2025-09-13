package com.example.taathud.brain

import com.example.taathud.util.Logger
import com.example.taathud.vehicle.WindowPosition
import java.util.regex.Pattern

class IntentClassifier {
    
    private val windowPatterns = mapOf(
        WindowAction.OPEN to listOf(
            "open.*window",
            "roll.*down.*window",
            "lower.*window",
            "window.*down",
            "window.*open"
        ),
        WindowAction.CLOSE to listOf(
            "close.*window",
            "roll.*up.*window",
            "raise.*window",
            "window.*up",
            "window.*close",
            "shut.*window"
        )
    )
    
    private val windowPositionPatterns = mapOf(
        WindowPosition.FRONT_LEFT to listOf(
            "front.*left", "driver.*side", "fl", "front left"
        ),
        WindowPosition.FRONT_RIGHT to listOf(
            "front.*right", "passenger.*side", "fr", "front right"
        ),
        WindowPosition.REAR_LEFT to listOf(
            "rear.*left", "back.*left", "rl", "rear left"
        ),
        WindowPosition.REAR_RIGHT to listOf(
            "rear.*right", "back.*right", "rr", "rear right"
        ),
        WindowPosition.ALL to listOf(
            "all.*window", "every.*window", "both.*window", "windows"
        )
    )
    
    private val acPatterns = mapOf(
        AcAction.TURN_ON to listOf(
            "turn.*on.*ac", "ac.*on", "air.*conditioning.*on", "start.*ac", "enable.*ac"
        ),
        AcAction.TURN_OFF to listOf(
            "turn.*off.*ac", "ac.*off", "air.*conditioning.*off", "stop.*ac", "disable.*ac"
        ),
        AcAction.SET_TEMPERATURE to listOf(
            "set.*ac.*to", "temperature.*to", "ac.*temperature", "set.*temp", "make.*it"
        )
    )
    
    private val doorPatterns = mapOf(
        DoorAction.LOCK to listOf(
            "lock.*door", "secure.*door", "door.*lock"
        ),
        DoorAction.UNLOCK to listOf(
            "unlock.*door", "open.*door", "door.*unlock"
        )
    )
    
    private val lightPatterns = mapOf(
        LightAction.TURN_ON to listOf(
            "turn.*on.*light", "light.*on", "headlight.*on", "lights.*on"
        ),
        LightAction.TURN_OFF to listOf(
            "turn.*off.*light", "light.*off", "headlight.*off", "lights.*off"
        )
    )
    
    private val navigationPatterns = listOf(
        "navigate.*to", "go.*to", "drive.*to", "directions.*to", "take.*me.*to", "find.*way.*to"
    )
    
    private val mediaPatterns = mapOf(
        MediaAction.PLAY to listOf(
            "play.*music", "start.*music", "music.*on", "play.*song"
        ),
        MediaAction.PAUSE to listOf(
            "pause.*music", "stop.*music", "music.*pause"
        ),
        MediaAction.NEXT to listOf(
            "next.*song", "skip.*song", "next.*track"
        ),
        MediaAction.PREVIOUS to listOf(
            "previous.*song", "last.*song", "previous.*track"
        )
    )
    
    private val phonePatterns = listOf(
        "call", "phone", "dial", "ring"
    )
    
    fun classifyIntent(text: String): IntentClassificationResult {
        val normalizedText = text.lowercase().trim()
        Logger.d("Classifying intent for: '$normalizedText'")
        
        // Check for window control
        val windowIntent = classifyWindowIntent(normalizedText)
        if (windowIntent != null) {
            return IntentClassificationResult(windowIntent, 0.9f, text)
        }
        
        // Check for AC control
        val acIntent = classifyAcIntent(normalizedText)
        if (acIntent != null) {
            return IntentClassificationResult(acIntent, 0.9f, text)
        }
        
        // Check for door control
        val doorIntent = classifyDoorIntent(normalizedText)
        if (doorIntent != null) {
            return IntentClassificationResult(doorIntent, 0.9f, text)
        }
        
        // Check for light control
        val lightIntent = classifyLightIntent(normalizedText)
        if (lightIntent != null) {
            return IntentClassificationResult(lightIntent, 0.9f, text)
        }
        
        // Check for navigation
        val navigationIntent = classifyNavigationIntent(normalizedText)
        if (navigationIntent != null) {
            return IntentClassificationResult(navigationIntent, 0.8f, text)
        }
        
        // Check for media control
        val mediaIntent = classifyMediaIntent(normalizedText)
        if (mediaIntent != null) {
            return IntentClassificationResult(mediaIntent, 0.8f, text)
        }
        
        // Check for phone call
        val phoneIntent = classifyPhoneIntent(normalizedText)
        if (phoneIntent != null) {
            return IntentClassificationResult(phoneIntent, 0.7f, text)
        }
        
        // Default to general chat
        Logger.d("No specific intent found, classifying as general chat")
        return IntentClassificationResult(
            Intent.GeneralChat(text),
            0.5f,
            text
        )
    }
    
    private fun classifyWindowIntent(text: String): Intent.WindowControl? {
        var windowAction: WindowAction? = null
        var windowPosition: WindowPosition = WindowPosition.FRONT_LEFT // Default
        
        // Find window action
        for ((action, patterns) in windowPatterns) {
            if (patterns.any { pattern -> Pattern.compile(pattern).matcher(text).find() }) {
                windowAction = action
                break
            }
        }
        
        if (windowAction == null) return null
        
        // Find window position
        for ((position, patterns) in windowPositionPatterns) {
            if (patterns.any { pattern -> Pattern.compile(pattern).matcher(text).find() }) {
                windowPosition = position
                break
            }
        }
        
        Logger.d("Window intent: action=$windowAction, position=$windowPosition")
        return Intent.WindowControl(windowAction, windowPosition)
    }
    
    private fun classifyAcIntent(text: String): Intent.AcControl? {
        for ((action, patterns) in acPatterns) {
            if (patterns.any { pattern -> Pattern.compile(pattern).matcher(text).find() }) {
                
                // If setting temperature, try to extract the number
                if (action == AcAction.SET_TEMPERATURE) {
                    val temperature = extractTemperature(text)
                    Logger.d("AC intent: action=$action, temperature=$temperature")
                    return Intent.AcControl(action, temperature)
                }
                
                Logger.d("AC intent: action=$action")
                return Intent.AcControl(action)
            }
        }
        return null
    }
    
    private fun classifyDoorIntent(text: String): Intent.DoorControl? {
        for ((action, patterns) in doorPatterns) {
            if (patterns.any { pattern -> Pattern.compile(pattern).matcher(text).find() }) {
                Logger.d("Door intent: action=$action")
                return Intent.DoorControl(action)
            }
        }
        return null
    }
    
    private fun classifyLightIntent(text: String): Intent.LightControl? {
        for ((action, patterns) in lightPatterns) {
            if (patterns.any { pattern -> Pattern.compile(pattern).matcher(text).find() }) {
                Logger.d("Light intent: action=$action")
                return Intent.LightControl(action)
            }
        }
        return null
    }
    
    private fun classifyNavigationIntent(text: String): Intent.Navigation? {
        for (pattern in navigationPatterns) {
            val matcher = Pattern.compile(pattern).matcher(text)
            if (matcher.find()) {
                // Extract destination (everything after the pattern)
                val destination = text.substring(matcher.end()).trim()
                if (destination.isNotEmpty()) {
                    Logger.d("Navigation intent: destination='$destination'")
                    return Intent.Navigation(destination)
                }
            }
        }
        return null
    }
    
    private fun classifyMediaIntent(text: String): Intent.MediaControl? {
        for ((action, patterns) in mediaPatterns) {
            if (patterns.any { pattern -> Pattern.compile(pattern).matcher(text).find() }) {
                Logger.d("Media intent: action=$action")
                return Intent.MediaControl(action)
            }
        }
        return null
    }
    
    private fun classifyPhoneIntent(text: String): Intent.PhoneCall? {
        for (pattern in phonePatterns) {
            if (Pattern.compile(pattern).matcher(text).find()) {
                // Try to extract phone number or contact name
                val phoneNumber = extractPhoneNumber(text)
                val contactName = extractContactName(text)
                
                Logger.d("Phone intent: number=$phoneNumber, contact=$contactName")
                return Intent.PhoneCall(phoneNumber, contactName)
            }
        }
        return null
    }
    
    private fun extractTemperature(text: String): Int? {
        // Look for temperature patterns like "22 degrees", "set to 20", etc.
        val patterns = listOf(
            "\\b(\\d{1,2})\\s*degrees?\\b",
            "\\bto\\s+(\\d{1,2})\\b",
            "\\b(\\d{1,2})\\s*celsius\\b",
            "\\b(\\d{1,2})\\s*c\\b"
        )
        
        for (pattern in patterns) {
            val matcher = Pattern.compile(pattern).matcher(text)
            if (matcher.find()) {
                val temp = matcher.group(1).toIntOrNull()
                if (temp != null && temp in 16..30) { // Reasonable AC temperature range
                    return temp
                }
            }
        }
        return null
    }
    
    private fun extractPhoneNumber(text: String): String? {
        // Look for phone number patterns
        val phonePattern = "\\b\\d{3}[-.\\s]?\\d{3}[-.\\s]?\\d{4}\\b"
        val matcher = Pattern.compile(phonePattern).matcher(text)
        if (matcher.find()) {
            return matcher.group().replace("[-.\\s]".toRegex(), "")
        }
        return null
    }
    
    private fun extractContactName(text: String): String? {
        // Look for contact name patterns like "call mom", "phone john"
        val contactPatterns = listOf(
            "call\\s+(\\w+)",
            "phone\\s+(\\w+)",
            "dial\\s+(\\w+)"
        )
        
        for (pattern in contactPatterns) {
            val matcher = Pattern.compile(pattern).matcher(text)
            if (matcher.find()) {
                return matcher.group(1)
            }
        }
        return null
    }
} 