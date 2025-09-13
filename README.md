# TaatHud Voice Assistant for BYD DiLink

A voice-controlled assistant app designed for BYD DiLink head units, featuring wake word detection, vehicle control commands, and conversational AI capabilities.

## Features

- **Wake Word Detection**: Responds to "Salom Ta'at" (currently using simple audio level detection)
- **Vehicle Control**: Window control, AC, doors, lights, seat heaters
- **Navigation**: Voice-activated navigation to destinations  
- **Media Control**: Music playback control
- **Phone Integration**: Voice-activated calling
- **General Chat**: Conversational AI responses
- **Mock/Real Mode**: Switch between test mode and actual BYD SDK integration
- **Foreground Service**: Always-on voice monitoring
- **Auto-start**: Launches automatically on boot

## Architecture

The app is structured with clean separation between components:

- **Audio Layer**: Wake word detection and ASR processing
- **Brain Layer**: Intent classification and LLM integration  
- **Vehicle Layer**: Abstract vehicle control with Mock/BYD SDK implementations
- **TTS Engine**: Text-to-speech synthesis
- **Service Layer**: Background voice monitoring service

## Requirements

- **Android Version**: 9.0+ (API 28+)
- **Target Device**: BYD DiLink head unit (DiLink 4.x)
- **Permissions**: Microphone, foreground service, boot receiver
- **Hardware**: Microphone access required

## Installation

### Method 1: ADB Install (Recommended)

1. Enable Developer Options on your BYD head unit
2. Enable USB Debugging
3. Connect via USB cable
4. Install the APK:
   ```bash
   adb install app-release.apk
   ```

### Method 2: USB File Manager

1. Copy `app-release.apk` to a USB drive
2. Insert USB drive into BYD head unit
3. Use the built-in file manager to navigate to the APK
4. Tap to install (may require enabling "Install from Unknown Sources")

### Method 3: Wireless ADB (Advanced)

1. Enable Wireless ADB on head unit
2. Connect to same WiFi network
3. Connect via ADB:
   ```bash
   adb connect <head-unit-ip>:5555
   adb install app-release.apk
   ```

## Setup & Configuration

### First Launch

1. **Grant Permissions**: The app will request microphone and other necessary permissions
2. **Start Service**: Tap "Start Voice Service" to begin voice monitoring
3. **Test Functionality**: Use the test buttons to verify vehicle commands work

### Settings Configuration

Access settings via the Settings button in the main interface:

- **Wake Word Detection**: Enable/disable "Salom Ta'at" detection
- **Vehicle Mode**: Switch between Mock (test) and BYD SDK modes
- **Test Functions**: Test TTS and view debug logs

### Switching Between Mock and BYD SDK Mode

#### Mock Mode (Default)
- Safe testing without affecting actual vehicle
- All commands return success with "(test mode)" TTS feedback
- Recommended for development and initial testing

#### BYD SDK Mode  
- **WARNING**: Only use when you have proper BYD SDK permissions
- Currently returns "permission denied" messages
- Will control actual vehicle functions when BYD SDK is integrated

To switch modes:
1. Open Settings
2. Toggle "BYD SDK Mode" switch
3. Or use notification actions

## Usage

### Voice Commands

#### Wake Word Activation
- Say "Salom Ta'at" to activate (when wake word detection is enabled)
- Wait for beep confirmation
- Speak your command within 10 seconds

#### Push-to-Talk (PTT)
- Press and hold the large green button
- Speak your command while holding
- Release when finished

#### Supported Commands

**Window Control:**
- "Open front left window"
- "Close rear right window"  
- "Open all windows"

**Climate Control:**
- "Turn on AC"
- "Set AC to 22 degrees"
- "Turn off air conditioning"

**Door Control:**
- "Lock the doors"
- "Unlock doors"

**Lighting:**
- "Turn on lights"
- "Turn off headlights"

**Navigation:**
- "Navigate to Tashkent Airport"
- "Go to [destination]"
- "Find directions to [place]"

**Media:**
- "Play music"
- "Pause music"

**Phone:**
- "Call mom"
- "Phone [contact name]"

**General Chat:**
- "How are you?"
- "What can you do?"
- "What's the weather like?"

## Development

### Project Structure

```
app/src/main/java/com/example/taathud/
├── MainActivity.kt              # Main UI with PTT button
├── SettingsActivity.kt          # Settings configuration  
├── VoiceService.kt             # Background voice service
├── BootReceiver.kt             # Auto-start on boot
├── TaatHudApplication.kt       # Application class
├── audio/
│   ├── WakeWordEngine.kt       # Wake word detection interface
│   ├── PorcupineWakeWordEngine.kt # Porcupine implementation
│   └── SimpleWakeWordEngine.kt # Fallback implementation
├── asr/
│   ├── AsrClient.kt           # Speech recognition interface
│   └── WhisperAsrClient.kt    # Whisper implementation
├── brain/
│   ├── BrainClient.kt         # LLM interface
│   ├── LocalLlmClient.kt      # LLM implementation
│   ├── IntentClassifier.kt    # Command classification
│   └── Intents.kt            # Intent data classes
├── tts/
│   └── TtsEngine.kt          # Text-to-speech wrapper
├── vehicle/
│   ├── VehicleController.kt   # Vehicle control interface
│   ├── MockVehicleController.kt # Test implementation
│   └── BydSdkVehicleController.kt # BYD SDK implementation
└── util/
    ├── Logger.kt             # File logging utility
    └── Result.kt            # Result wrapper class
```

### Building from Source

1. **Clone Repository**:
   ```bash
   git clone <repository-url>
   cd byd-voice-testapp
   ```

2. **Open in Android Studio**:
   - Import the project
   - Sync Gradle files
   - Ensure Android SDK 34 is installed

3. **Configure API Keys** (Optional):
   - Edit `WhisperAsrClient.kt` and add your OpenAI API key for real ASR
   - Edit `LocalLlmClient.kt` and add your OpenAI API key for real LLM
   - Edit `PorcupineWakeWordEngine.kt` and add Picovoice access key for real wake word

4. **Build APK**:
   ```bash
   ./gradlew assembleRelease
   ```
   
   The APK will be generated at: `app/build/outputs/apk/release/app-release.apk`

### BYD SDK Integration

The app is now **fully prepared** for BYD SDK integration based on the official BYD Auto SDK v1.0.5 documentation:

✅ **Ready**: Complete BYD SDK integration code (commented out)
✅ **Mapped**: All BYD API calls properly implemented
✅ **Documented**: Comprehensive integration guide available

#### Quick Integration Steps:

1. **Add BYD SDK Libraries**: Get official BYD SDK JARs and add to dependencies
2. **Uncomment Code**: Remove comment blocks in `BydSdkVehicleController.kt`
3. **Add Permissions**: BYD-specific permissions in AndroidManifest.xml
4. **Test Safely**: Start with non-critical functions (AC, media) first

#### Real BYD SDK Calls Implemented:

```kotlin
// Window Control (Ready to uncomment)
windowDevice.controlWindow(area, BYDAutoWindowDevice.WINDOW_COMMAND_UP)

// AC Control (Ready to uncomment)  
acDevice.setTargetTemperature(celsius)
acDevice.controlAirCondition(BYDAutoAirConditionDevice.AC_COMMAND_ON)

// Media Control (Ready to uncomment)
multimediaDevice.controlMedia(MODE_MUSIC, ACTION_PLAY, null)
```

📋 **See `BYD_SDK_INTEGRATION.md`** for complete step-by-step integration guide with API reference, error handling, and safety considerations.

## Troubleshooting

### Common Issues

**Voice Service Won't Start**
- Check microphone permissions are granted
- Verify Android version compatibility (9.0+)
- Check logs via Settings > View Debug Logs

**Wake Word Not Detecting**
- Ensure microphone is not muted
- Try speaking louder and clearer
- Adjust sensitivity in code if needed
- Use PTT button as fallback

**Commands Not Working**
- Check if service is running (should show persistent notification)
- Verify command syntax matches supported patterns
- Check logs for intent classification results

**TTS Not Speaking**
- Ensure device volume is up
- Check if TTS engine is available on device
- Test via Settings > Test Text-to-Speech

**Auto-start Not Working**
- Verify RECEIVE_BOOT_COMPLETED permission is granted
- Check if app is allowed to auto-start in system settings
- Some head units may restrict background app launches

### Debug Information

The app logs extensively to help with debugging:

- **Log Location**: App's private files directory under `logs/`
- **Log Rotation**: Keeps last 5 log files, max 5MB each
- **Log Levels**: DEBUG, INFO, WARN, ERROR
- **Access**: Settings > View Debug Logs

### Performance Optimization

For optimal performance on head units:

- **Keep wake word sensitivity reasonable** to avoid false positives
- **Monitor battery usage** - the foreground service uses power continuously
- **Test in actual vehicle environment** for real-world audio conditions
- **Consider disabling wake word** if not needed to save resources

## License

This project is provided as-is for development and testing purposes. Ensure you have proper permissions before using with actual BYD vehicle systems.

## Support

For issues and questions:
1. Check the troubleshooting section above
2. Review debug logs via the app settings
3. Test with mock mode first before using BYD SDK mode

---

**Note**: This app is currently in beta/test mode. The BYD SDK integration requires proper authorization from BYD. Always test thoroughly in mock mode before enabling real vehicle control. # iTaat_byd_voice
