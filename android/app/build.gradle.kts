plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val signingValues = listOf("KEYSTORE_PATH", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
    .associateWith { providers.environmentVariable(it).orNull.orEmpty() }
val hasReleaseKey = signingValues.values.all { it.isNotBlank() }
require(hasReleaseKey || signingValues.values.all { it.isBlank() }) {
    "APK imzalama ayarlarÄ± eksik. KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS ve KEY_PASSWORD birlikte verilmeli."
}

android {
    namespace = "com.spatt.spattube"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.spatt.spattube"
        minSdk = 29
        targetSdk = 35
        versionCode = providers.environmentVariable("SPATTUBE_CODE").orNull?.toInt() ?: 2
        versionName = providers.environmentVariable("SPATTUBE_VERSION").orElse("0.2").get()
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    signingConfigs {
        if (hasReleaseKey) create("release") {
            storeFile = file(signingValues.getValue("KEYSTORE_PATH"))
            storePassword = signingValues.getValue("KEYSTORE_PASSWORD")
            keyAlias = signingValues.getValue("KEY_ALIAS")
            keyPassword = signingValues.getValue("KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (hasReleaseKey) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { jniLibs { useLegacyPackaging = true } }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    val ytdl = "0.18.1"
    implementation("io.github.junkfood02.youtubedl-android:library:$ytdl")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:$ytdl")
    implementation("io.github.junkfood02.youtubedl-android:aria2c:$ytdl")
}
