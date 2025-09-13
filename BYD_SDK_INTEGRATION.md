# BYD SDK Integration Guide

This document provides detailed instructions for integrating the BYD Auto SDK into the TaatHud Voice Assistant app.

## Overview

The TaatHud app is designed with clean abstractions to easily switch between Mock mode (testing) and real BYD SDK integration. The BYD SDK provides comprehensive vehicle control APIs for:

- **Window Control**: Open/close windows by position
- **Air Conditioning**: Temperature control, on/off
- **Door Control**: Lock/unlock doors  
- **Multimedia**: Music playback control
- **Instrument Panel**: Dashboard information
- **Vehicle Settings**: Various vehicle configurations
- **Sensors**: Light intensity, tire pressure, etc.

## Current Implementation Status

✅ **Completed**: Mock implementation with full TTS feedback
✅ **Completed**: BYD SDK integration code structure (commented out)
⚠️ **Pending**: Actual BYD SDK library integration (requires BYD approval)

## BYD SDK Classes Used

Based on the API documentation, the following BYD SDK classes are integrated:

### Core Device Classes
- `BYDAutoWindowDevice` - Window control
- `BYDAutoAirConditionDevice` - AC control  
- `BYDAutoDoorDevice` - Door control
- `BYDAutoMultimediaDevice` - Media control
- `BYDAutoInstrumentDevice` - Dashboard info
- `BYDAutoSettingDevice` - Vehicle settings
- `BYDAutoSensorDevice` - Sensor data

### Listener Classes (for callbacks)
- `AbsBYDAutoWindowListener` - Window state changes
- `AbsBYDAutoAirConditionListener` - AC state changes
- `AbsBYDAutoMultimediaListener` - Media state changes
- `AbsBYDAutoInstrumentListener` - Instrument changes
- `AbsBYDAutoSettingListener` - Settings changes
- `AbsBYDAutoSensorListener` - Sensor changes

## Integration Steps

### 1. Add BYD SDK Dependencies

Add the BYD SDK libraries to `app/build.gradle.kts`:

```kotlin
dependencies {
    // BYD Auto SDK (add when libraries are available)
    implementation("com.byd.auto:byd-auto-sdk:1.0.5") // Replace with actual version
    implementation("com.byd.auto:byd-auto-window:1.0.5")
    implementation("com.byd.auto:byd-auto-ac:1.0.5")
    implementation("com.byd.auto:byd-auto-multimedia:1.0.5")
    // Add other BYD SDK modules as needed
}
```

### 2. Add BYD Permissions

Update `AndroidManifest.xml` with BYD-specific permissions:

```xml
<!-- BYD Vehicle Control Permissions -->
<uses-permission android:name="com.byd.auto.permission.WINDOW_CONTROL" />
<uses-permission android:name="com.byd.auto.permission.AC_CONTROL" />
<uses-permission android:name="com.byd.auto.permission.DOOR_CONTROL" />
<uses-permission android:name="com.byd.auto.permission.MULTIMEDIA_CONTROL" />
<uses-permission android:name="com.byd.auto.permission.INSTRUMENT_ACCESS" />
<uses-permission android:name="com.byd.auto.permission.SETTING_CONTROL" />
<uses-permission android:name="com.byd.auto.permission.SENSOR_ACCESS" />
```

### 3. Uncomment BYD SDK Code

In `BydSdkVehicleController.kt`, uncomment the following sections:

#### Device Initialization
```kotlin
// Uncomment these lines:
private val windowDevice = BYDAutoWindowDevice.getInstance(context)
private val acDevice = BYDAutoAirConditionDevice.getInstance(context)
private val doorDevice = BYDAutoDoorDevice.getInstance(context)
private val multimediaDevice = BYDAutoMultimediaDevice.getInstance(context)
```

#### API Method Calls
Uncomment the actual BYD SDK calls in each method:
- `openWindow()` - Uses `windowDevice.controlWindow()`
- `closeWindow()` - Uses `windowDevice.controlWindow()`
- `setAcTemperature()` - Uses `acDevice.setTargetTemperature()`
- `setAcOn()` - Uses `acDevice.controlAirCondition()`
- `playMusic()` - Uses `multimediaDevice.controlMedia()`

#### Event Listeners
Uncomment the listener registration code in `initializeListeners()`.

### 4. API Reference

#### Window Control API
```kotlin
// Open/Close window
val result = windowDevice.controlWindow(area, command)

// Areas:
WINDOW_COMMAND_AREA_LEFT_FRONT = 0x1
WINDOW_COMMAND_AREA_RIGHT_FRONT = 0x2  
WINDOW_COMMAND_AREA_LEFT_REAR = 0x3
WINDOW_COMMAND_AREA_RIGHT_REAR = 0x4
WINDOW_COMMAND_AREA_ALL = 0x5

// Commands:
WINDOW_COMMAND_UP = 0x1    // Open
WINDOW_COMMAND_DOWN = 0x2  // Close

// Return values:
WINDOW_COMMAND_SUCCESS = 0x1
WINDOW_COMMAND_FAILED = 0x2
WINDOW_COMMAND_TIMEOUT = 0x4
```

#### Air Conditioning API
```kotlin
// Set temperature (16-32°C)
val result = acDevice.setTargetTemperature(temperature)

// Control AC on/off
val result = acDevice.controlAirCondition(command)

// Commands:
AC_COMMAND_ON = 0x1
AC_COMMAND_OFF = 0x2

// Return values:
AC_COMMAND_SUCCESS = 0x1
AC_COMMAND_FAILED = 0x2
AC_COMMAND_TIMEOUT = 0x4
```

#### Multimedia API
```kotlin
// Control media playback
val result = multimediaDevice.controlMedia(mode, action, param)

// Modes:
MODE_MUSIC = 0x1
MODE_VIDEO = 0x2
MODE_RADIO = 0x3

// Actions:
ACTION_PLAY = 0x1
ACTION_PAUSE = 0x2
ACTION_PLAY_NEXT = 0x3
ACTION_PLAY_PRE = 0x4
```

### 5. Testing Procedure

1. **Build with BYD SDK**: Ensure the app builds successfully with BYD SDK dependencies
2. **Permission Testing**: Verify all BYD permissions are granted
3. **Device Detection**: Check if BYD devices are detected and initialized
4. **Function Testing**: Test each vehicle control function systematically
5. **Error Handling**: Verify proper error handling for failed commands
6. **Listener Testing**: Confirm state change listeners work correctly

### 6. Error Handling

The BYD SDK returns specific error codes for different failure scenarios:

```kotlin
when (result) {
    COMMAND_SUCCESS -> {
        // Success - provide positive feedback
        tts.speak("Command completed successfully.")
    }
    COMMAND_FAILED -> {
        // Command failed - inform user
        tts.speak("Command failed. Please try again.")
    }
    COMMAND_TIMEOUT -> {
        // Timeout - suggest retry
        tts.speak("Command timed out. Please try again.")
    }
    COMMAND_INVALID -> {
        // Invalid parameters
        tts.speak("Invalid command parameters.")
    }
    COMMAND_BUSY -> {
        // System busy
        tts.speak("System is busy. Please wait and try again.")
    }
}
```

### 7. Voice Command Mapping

The app maps voice commands to BYD SDK calls:

| Voice Command | BYD SDK Call | Parameters |
|---------------|--------------|------------|
| "Open front left window" | `windowDevice.controlWindow()` | `AREA_LEFT_FRONT, COMMAND_UP` |
| "Set AC to 22 degrees" | `acDevice.setTargetTemperature()` | `22` |
| "Turn on AC" | `acDevice.controlAirCondition()` | `AC_COMMAND_ON` |
| "Play music" | `multimediaDevice.controlMedia()` | `MODE_MUSIC, ACTION_PLAY` |

### 8. Configuration Switches

The app provides runtime switching between modes:

```kotlin
// In Settings or via voice command
when (mode) {
    VehicleMode.MOCK -> {
        // Uses MockVehicleController - safe testing
        vehicleController = MockVehicleController(ttsEngine)
    }
    VehicleMode.BYD_SDK -> {
        // Uses BydSdkVehicleController - real vehicle control
        vehicleController = BydSdkVehicleController(context, ttsEngine)
    }
}
```

### 9. Safety Considerations

⚠️ **Important Safety Notes**:

1. **Test in Safe Environment**: Always test BYD SDK integration in a controlled environment
2. **Gradual Rollout**: Start with non-critical functions (AC, media) before windows/doors
3. **Fallback Mechanisms**: Ensure manual override is always available
4. **Permission Validation**: Always check permissions before executing commands
5. **User Confirmation**: Consider requiring confirmation for critical functions
6. **Error Recovery**: Implement robust error recovery mechanisms

### 10. Troubleshooting

#### Common Issues:

**SDK Not Found**:
```
Error: BYD SDK classes not found
Solution: Ensure BYD SDK libraries are properly added to dependencies
```

**Permission Denied**:
```
Error: Permission denied for vehicle control
Solution: Check AndroidManifest.xml permissions and runtime permission grants
```

**Device Not Responding**:
```
Error: Command timeout
Solution: Check vehicle ignition state and BYD system status
```

**Invalid Commands**:
```
Error: Command invalid
Solution: Verify parameter ranges (e.g., temperature 16-32°C)
```

### 11. Future Enhancements

When BYD SDK is fully integrated, consider adding:

1. **Advanced Vehicle Status**: Battery level, fuel level, maintenance alerts
2. **Navigation Integration**: Route planning and guidance
3. **Climate Zones**: Multi-zone AC control
4. **Seat Controls**: Heating, cooling, positioning
5. **Lighting Control**: Interior/exterior lighting
6. **Security Features**: Alarm system, remote monitoring

### 12. Support and Documentation

- **BYD SDK Documentation**: Refer to official BYD Auto SDK documentation
- **API Reference**: Version 1.0.5 as documented in provided PDF
- **Support Contact**: Contact BYD developer support for SDK access and issues
- **Testing Environment**: Use BYD-provided testing tools and simulators

---

## Quick Start Checklist

- [ ] Obtain BYD SDK libraries and documentation
- [ ] Add SDK dependencies to `build.gradle.kts`
- [ ] Add BYD permissions to `AndroidManifest.xml`
- [ ] Uncomment BYD SDK code in `BydSdkVehicleController.kt`
- [ ] Test in safe environment with non-critical functions first
- [ ] Implement proper error handling and user feedback
- [ ] Validate all vehicle control functions
- [ ] Deploy with appropriate safety warnings and user guidance

The app is designed to make this integration as smooth as possible, with clear separation between mock and real implementations. 