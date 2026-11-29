plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.autoclicker.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.aymen.autoclics"   // définitif après le 1er envoi sur Google Play
        minSdk = 24          // dispatchGesture() existe depuis Android 7.0
        targetSdk = 36
        versionCode = 4
        versionName = "1.3"
    }
    // La signature release est fournie par scripts/build-vps.sh (clé dans ~/.autoclics/ sur le VPS).
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
