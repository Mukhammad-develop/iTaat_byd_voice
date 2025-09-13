package com.example.taathud.brain

import android.content.Context
import com.example.taathud.util.Logger
import com.example.taathud.util.Result
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class LocalLlmClient(private val context: Context) : BrainClient {
    
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    
    // Configuration for cloud LLM fallback
    private val cloudApiUrl = "https://api.openai.com/v1/chat/completions"
    private val apiKey = "YOUR_OPENAI_API_KEY" // Replace with actual API key
    
    // Mock responses for different scenarios
    private val generalChatResponses = listOf(
        "I'm here to help you with your vehicle and answer any questions you have.",
        "How can I assist you today?",
        "I'm your in-car assistant. What would you like to know?",
        "I'm doing well, thank you for asking! How can I help you?",
        "That's an interesting question. Let me think about that for you.",
        "I'm here to make your driving experience better. What can I do for you?",
        "I understand you're asking about that. Let me help you with information.",
        "I'm designed to help with vehicle controls and general conversation.",
        "That's a great question! I'm here to assist you however I can.",
        "I'm your digital assistant, ready to help with whatever you need."
    )
    
    private val weatherResponses = listOf(
        "I don't have access to current weather data, but you can check your phone or ask me to help you find a weather app.",
        "For current weather information, I'd recommend checking your weather app or asking me to help you navigate to a weather service.",
        "I can't provide real-time weather data, but I can help you with vehicle climate control if needed."
    )
    
    private val timeResponses = listOf(
        "I don't have access to the current time, but you can check your dashboard display or phone.",
        "The current time should be displayed on your vehicle's dashboard or infotainment system.",
        "For the current time, please check your car's clock or your mobile device."
    )
    
    override suspend fun chat(message: String, context: String?): Result<String> {
        return try {
            Logger.i("Processing chat message: '$message'")
            
            // Check for specific patterns and provide appropriate responses
            val response = when {
                isWeatherQuery(message) -> weatherResponses.random()
                isTimeQuery(message) -> timeResponses.random()
                isGreeting(message) -> "Hello! I'm your in-car assistant. How can I help you today?"
                isThankYou(message) -> "You're welcome! Is there anything else I can help you with?"
                isGoodbye(message) -> "Goodbye! Drive safely and have a great day!"
                else -> {
                    // Try cloud LLM if available, otherwise use mock response
                    if (apiKey != "YOUR_OPENAI_API_KEY") {
                        chatWithCloudLlm(message, context).getOrNull() ?: generalChatResponses.random()
                    } else {
                        generateMockResponse(message)
                    }
                }
            }
            
            // Add some delay to simulate processing
            delay(500)
            
            Logger.i("Chat response: '$response'")
            Result.success(response)
            
        } catch (e: Exception) {
            Logger.e("Chat processing failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    override suspend fun generateResponse(intent: Intent, context: String?): Result<String> {
        return try {
            val response = when (intent) {
                is Intent.GeneralChat -> {
                    chat(intent.message, context).getOrNull() ?: "I'm here to help you."
                }
                is Intent.WindowControl -> {
                    "I'll ${intent.action.name.lowercase()} the ${intent.position.name.lowercase().replace("_", " ")} window for you."
                }
                is Intent.AcControl -> {
                    when (intent.action) {
                        AcAction.TURN_ON -> "Turning on the air conditioning."
                        AcAction.TURN_OFF -> "Turning off the air conditioning."
                        AcAction.SET_TEMPERATURE -> {
                            val temp = intent.temperature ?: 22
                            "Setting the air conditioning to $temp degrees."
                        }
                    }
                }
                is Intent.DoorControl -> {
                    "I'll ${intent.action.name.lowercase()} the doors for you."
                }
                is Intent.LightControl -> {
                    "I'll turn ${intent.action.name.lowercase().replace("_", " ")} the lights."
                }
                is Intent.Navigation -> {
                    "Starting navigation to ${intent.destination}."
                }
                is Intent.MediaControl -> {
                    "I'll ${intent.action.name.lowercase()} the music for you."
                }
                is Intent.PhoneCall -> {
                    val target = intent.contact ?: intent.number ?: "the number you specified"
                    "I'll help you call $target."
                }
                is Intent.SeatHeaterControl -> {
                    "Setting the ${intent.position} seat heater to level ${intent.level}."
                }
                Intent.Unknown -> {
                    "I'm not sure what you want me to do. Could you please rephrase that?"
                }
            }
            
            Logger.i("Generated response for intent: '$response'")
            Result.success(response)
            
        } catch (e: Exception) {
            Logger.e("Response generation failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    override fun isAvailable(): Boolean {
        return true // Always available with mock responses
    }
    
    private suspend fun chatWithCloudLlm(message: String, context: String?): Result<String> {
        return try {
            val systemPrompt = """
                You are an in-car voice assistant for a BYD vehicle. You should be helpful, concise, and focused on automotive assistance. 
                Keep responses brief and conversational. You can help with vehicle controls, navigation, entertainment, and general questions.
                ${context?.let { "Additional context: $it" } ?: ""}
            """.trimIndent()
            
            val requestBody = JSONObject().apply {
                put("model", "gpt-3.5-turbo")
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", message)
                    })
                })
                put("max_tokens", 150)
                put("temperature", 0.7)
            }
            
            val request = Request.Builder()
                .url(cloudApiUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(requestBody.toString().toRequestBody("application/json".toMediaType()))
                .build()
            
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                val responseBody = response.body?.string() ?: ""
                val jsonResponse = JSONObject(responseBody)
                val choices = jsonResponse.getJSONArray("choices")
                if (choices.length() > 0) {
                    val message = choices.getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim()
                    
                    Logger.i("Cloud LLM response: '$message'")
                    Result.success(message)
                } else {
                    Result.failure(Exception("No response from cloud LLM"))
                }
            } else {
                Result.failure(Exception("Cloud LLM error: ${response.code} ${response.message}"))
            }
            
        } catch (e: Exception) {
            Logger.e("Cloud LLM call failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    private fun generateMockResponse(message: String): String {
        val lowerMessage = message.lowercase()
        
        return when {
            lowerMessage.contains("how are you") -> "I'm doing well, thank you! Ready to assist you with your vehicle."
            lowerMessage.contains("what can you do") -> "I can help you control windows, AC, lights, navigation, music, and answer general questions."
            lowerMessage.contains("help") -> "I'm here to help! You can ask me to control vehicle functions or ask general questions."
            lowerMessage.contains("weather") -> weatherResponses.random()
            lowerMessage.contains("time") -> timeResponses.random()
            lowerMessage.contains("music") || lowerMessage.contains("song") -> "I can help you control music playback. Just ask me to play, pause, or skip songs."
            lowerMessage.contains("navigation") || lowerMessage.contains("directions") -> "I can help you navigate to places. Just tell me where you'd like to go."
            lowerMessage.contains("temperature") || lowerMessage.contains("hot") || lowerMessage.contains("cold") -> "I can help you adjust the air conditioning. What temperature would you like?"
            else -> generalChatResponses.random()
        }
    }
    
    private fun isWeatherQuery(message: String): Boolean {
        val weatherKeywords = listOf("weather", "temperature outside", "forecast", "rain", "sunny", "cloudy")
        return weatherKeywords.any { message.lowercase().contains(it) }
    }
    
    private fun isTimeQuery(message: String): Boolean {
        val timeKeywords = listOf("time", "clock", "what time is it", "current time")
        return timeKeywords.any { message.lowercase().contains(it) }
    }
    
    private fun isGreeting(message: String): Boolean {
        val greetings = listOf("hello", "hi", "hey", "good morning", "good afternoon", "good evening")
        return greetings.any { message.lowercase().startsWith(it) }
    }
    
    private fun isThankYou(message: String): Boolean {
        val thankYouPhrases = listOf("thank you", "thanks", "appreciate", "grateful")
        return thankYouPhrases.any { message.lowercase().contains(it) }
    }
    
    private fun isGoodbye(message: String): Boolean {
        val goodbyePhrases = listOf("goodbye", "bye", "see you", "farewell", "take care")
        return goodbyePhrases.any { message.lowercase().contains(it) }
    }
} 