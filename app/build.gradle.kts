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
        versionName = "0.9-nusantara"
    }
    // Build di CI memakai kunci rilis dari GitHub Secrets; build lokal dan PR dari fork memakai kunci uji.
    signingConfigs {
        getByName("debug") {
            val rilis = System.getenv("BERKAS_KUNCI")
            storeFile = if (rilis != null) file(rilis) else file("uji.keystore")
            storePassword = if (rilis != null) System.getenv("SANDI_KUNCI").trim() else "android"
            keyAlias = if (rilis != null) "rilis" else "uji"
            keyPassword = storePassword
        }
    }
    buildTypes {
        // Yang dibagikan ke pemain: tanpa mode debug, sehingga jauh lebih lancar di HP.
        getByName("release") {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }
    lint { checkReleaseBuilds = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation(project(":inti")) }

// Hanya di cabang pratinjau: menggambar layar game di JVM (Robolectric) untuk dilihat tanpa HP.
android {
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Robolectric mengunduh android-all sendiri; Maven Central kadang membalas 429.
            all {
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
                it.systemProperty("robolectric.dependency.repo.id", "cermin")
            }
        }
    }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
