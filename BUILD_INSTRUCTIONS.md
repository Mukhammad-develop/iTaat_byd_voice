# Build Instructions - TaatHud Voice Assistant

## Prerequisites

1. **Android Studio**: Install Android Studio with Android SDK
2. **Java Development Kit (JDK)**: Install JDK 8 or higher
3. **Android SDK**: API level 28-34 (Android 9.0 - Android 14)

## Build Steps

### 1. Environment Setup

```bash
# Install Java (if not already installed)
# On macOS with Homebrew:
brew install openjdk@17

# On Ubuntu/Debian:
sudo apt install openjdk-17-jdk

# On Windows: Download and install from Oracle or use OpenJDK
```

### 2. Clone and Open Project

```bash
# Navigate to project directory
cd /path/to/byd-voice-testapp

# Open in Android Studio
# File -> Open -> Select project folder
```

### 3. Gradle Sync

1. Open Android Studio
2. Let Gradle sync automatically
3. If sync fails, click "Sync Project with Gradle Files"

### 4. Build Release APK

#### Option A: Android Studio GUI
1. Build -> Generate Signed Bundle/APK
2. Choose APK
3. Create or use existing keystore
4. Select "release" build variant
5. Click "Finish"

#### Option B: Command Line
```bash
# Make gradlew executable (if needed)
chmod +x gradlew

# Build release APK
./gradlew assembleRelease

# APK will be generated at:
# app/build/outputs/apk/release/app-release.apk
```

### 5. Debug Build (for testing)

```bash
# Build debug APK (faster, no signing required)
./gradlew assembleDebug

# APK location:
# app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure Verification

Ensure all these files are present:

```
byd-voice-testapp/
├── app/
│   ├── build.gradle.kts          ✅ Module build config
│   ├── proguard-rules.pro        ✅ ProGuard rules
│   └── src/main/
│       ├── AndroidManifest.xml   ✅ App manifest
│       ├── java/com/example/taathud/
│       │   ├── MainActivity.kt           ✅ Main UI
│       │   ├── VoiceService.kt          ✅ Core service
│       │   ├── BootReceiver.kt          ✅ Auto-start
│       │   ├── audio/                   ✅ Wake word detection
│       │   ├── asr/                     ✅ Speech recognition
│       │   ├── brain/                   ✅ Intent & LLM
│       │   ├── tts/                     ✅ Text-to-speech
│       │   ├── vehicle/                 ✅ Vehicle control
│       │   └── util/                    ✅ Utilities
│       └── res/                         ✅ UI resources
├── build.gradle.kts              ✅ Root build config
├── settings.gradle.kts           ✅ Project settings
├── gradlew                       ✅ Gradle wrapper
├── gradle/wrapper/               ✅ Wrapper files
├── README.md                     ✅ Documentation
└── BYD_SDK_INTEGRATION.md       ✅ SDK integration guide
```

## Build Variants

### Debug Build
- **Purpose**: Development and testing
- **Features**: Debug logging, no obfuscation
- **Signing**: Debug keystore (auto-generated)
- **Command**: `./gradlew assembleDebug`

### Release Build  
- **Purpose**: Production deployment
- **Features**: Optimized, minimal logging
- **Signing**: Requires release keystore
- **Command**: `./gradlew assembleRelease`

## Keystore Configuration

For release builds, you'll need a keystore:

### Create Keystore
```bash
keytool -genkey -v -keystore taathud-release-key.keystore \
  -alias taathud -keyalg RSA -keysize 2048 -validity 10000
```

### Configure Gradle (Optional)
Add to `app/build.gradle.kts`:

```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("../taathud-release-key.keystore")
            storePassword = "your_store_password"
            keyAlias = "taathud"
            keyPassword = "your_key_password"
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

## Installation Methods

### 1. ADB Install (Recommended)
```bash
# Enable Developer Options on BYD head unit
# Enable USB Debugging
# Connect via USB

# Install APK
adb install app-release.apk

# Or install debug version
adb install app-debug.apk
```

### 2. File Manager Install
1. Copy APK to USB drive
2. Insert into BYD head unit
3. Use file manager to navigate to APK
4. Tap to install

### 3. Wireless ADB
```bash
# Connect to same WiFi network
adb connect <head-unit-ip>:5555
adb install app-release.apk
```

## Build Troubleshooting

### Common Issues

**Gradle Sync Failed**:
```
Error: Could not resolve dependencies
Solution: Check internet connection, update Gradle wrapper
```

**Java Not Found**:
```
Error: Unable to locate a Java Runtime
Solution: Install JDK and set JAVA_HOME environment variable
```

**SDK Not Found**:
```
Error: Android SDK not found
Solution: Install Android SDK via Android Studio
```

**Build Failed - Dependency Issues**:
```
Error: Could not resolve dependency
Solution: Check build.gradle.kts dependencies, update versions
```

**Signing Failed**:
```
Error: Keystore not found
Solution: Create keystore or build debug version instead
```

### Clean Build
If you encounter issues:

```bash
# Clean project
./gradlew clean

# Clean and rebuild
./gradlew clean assembleRelease
```

### Gradle Wrapper Update
If Gradle version issues occur:

```bash
# Update wrapper
./gradlew wrapper --gradle-version=8.4
```

## Build Configuration

### Current Settings
- **Min SDK**: 28 (Android 9.0)
- **Target SDK**: 34 (Android 14)
- **Compile SDK**: 34
- **Build Tools**: Latest
- **Kotlin**: 1.9.10
- **Gradle**: 8.4

### Dependencies Status
- ✅ **Core Android**: Included
- ✅ **Material Design**: Included
- ✅ **Coroutines**: Included
- ✅ **HTTP Client**: OkHttp included
- ✅ **JSON**: Moshi included
- ✅ **Permissions**: Dexter included
- ⚠️ **BYD SDK**: Commented out (add when available)
- ⚠️ **Porcupine**: Requires API key
- ⚠️ **Whisper**: Requires API key

## Testing the Build

### 1. Install and Launch
```bash
# Install
adb install app-release.apk

# Launch app
adb shell am start -n com.example.taathud/.MainActivity
```

### 2. Check Logs
```bash
# View app logs
adb logcat -s TaatHud

# View all logs
adb logcat
```

### 3. Test Features
1. **Permissions**: Grant microphone and other permissions
2. **Service**: Start voice service
3. **PTT**: Test push-to-talk button
4. **Mock Commands**: Test vehicle control in mock mode
5. **Settings**: Verify settings screen works

## Performance Optimization

### Release Build Optimizations
- **ProGuard**: Code obfuscation and optimization
- **Resource Shrinking**: Removes unused resources
- **APK Size**: Optimized for smaller size

### Debug Build Features
- **Logging**: Extensive debug logging
- **Debugging**: Debugger attachment support
- **Fast Builds**: Faster compilation

## Final APK

After successful build:
- **Location**: `app/build/outputs/apk/release/app-release.apk`
- **Size**: ~15-20 MB (estimated)
- **Architecture**: Universal (all architectures)
- **Min Android**: 9.0 (API 28)

Ready for deployment to BYD DiLink head units! 🚗🎤 