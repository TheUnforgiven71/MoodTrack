plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.moodtrack.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.moodtrack.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 14
        versionName = "1.4.0"

        // testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        val envKeystore = System.getenv("ANDROID_KEYSTORE_PATH")
        val projectKeystore = file("moodtrack-signing.p12")
        val resolvedKeystore = if (!envKeystore.isNullOrBlank()) file(envKeystore) else projectKeystore
        val storePass = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
        val aliasName = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
        val keyPass = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }

        if (resolvedKeystore.exists() && storePass != null && aliasName != null && keyPass != null) {
            create("moodtrack") {
                storeFile = resolvedKeystore
                storeType = System.getenv("ANDROID_KEYSTORE_TYPE")?.takeIf { it.isNotBlank() } ?: "PKCS12"
                storePassword = storePass
                keyAlias = aliasName
                keyPassword = keyPass
            }
        }
        val aiStudioDebugKeystore = rootProject.file("debug.keystore")
        if (aiStudioDebugKeystore.exists()) {
            create("debugConfig") {
                storeFile = aiStudioDebugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        val moodtrackSigning = signingConfigs.findByName("moodtrack")
        val debugSigning = moodtrackSigning ?: signingConfigs.findByName("debugConfig")
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (moodtrackSigning != null) {
                signingConfig = moodtrackSigning
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
            if (debugSigning != null) {
                signingConfig = debugSigning
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Jetpack Compose BOM & Material 3
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    // androidTestImplementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    // implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.3.1")
    implementation("androidx.compose.material:material-icons-extended")

    // Android Core, AppCompat (for Per-App Locale) & Lifecycle
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // WorkManager (Legacy cleanup & background fallback)
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Room Database (Local SQLite persistence)
    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // JSON serialization for Backup & Restore & Custom Choices
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Test dependencies
    testImplementation("junit:junit:4.13.2")
    // androidTestImplementation("androidx.test.ext:junit:1.2.1")
    // androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    // debugImplementation("androidx.compose.ui:ui-tooling")
    // debugImplementation("androidx.compose.ui:ui-test-manifest")
}
