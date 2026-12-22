plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.aon.game"
    compileSdk = 35
    defaultConfig {
        applicationId = "id.aon.game"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.6-pembaruan"
    }
    // Kunci uji tetap, supaya APK baru bisa menimpa yang lama. Bukan untuk rilis resmi.
    signingConfigs {
        getByName("debug") {
            storeFile = file("uji.keystore")
            storePassword = "android"
            keyAlias = "uji"
            keyPassword = "android"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation(project(":inti")) }
