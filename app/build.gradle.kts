plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.taathud"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.taathud"
        minSdk = 28
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        buildConfigField("boolean", "MOCK_MODE_DEFAULT", "true")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.10.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.lifecycle:lifecycle-service:2.7.0")
    implementation("androidx.work:work-runtime-ktx:2.8.1")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // Porcupine for wake word detection
    implementation("ai.picovoice:porcupine-android:3.0.1")
    
    // HTTP client for ASR/LLM
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    
    // JSON parsing
    implementation("com.squareup.moshi:moshi:1.15.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.0")
    
    // Dependency injection (simple)
    implementation("io.insert-koin:koin-android:3.5.0")
    
    // Permissions
    implementation("com.karumi:dexter:6.2.3")
    
    // BYD Auto SDK (uncomment when libraries are available)
    // implementation("com.byd.auto:byd-auto-sdk:1.0.5")
    // implementation("com.byd.auto:byd-auto-window:1.0.5") 
    // implementation("com.byd.auto:byd-auto-ac:1.0.5")
    // implementation("com.byd.auto:byd-auto-door:1.0.5")
    // implementation("com.byd.auto:byd-auto-multimedia:1.0.5")
    // implementation("com.byd.auto:byd-auto-instrument:1.0.5")
    // implementation("com.byd.auto:byd-auto-setting:1.0.5")
    // implementation("com.byd.auto:byd-auto-sensor:1.0.5")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
} 