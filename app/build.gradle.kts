plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val ksPath = System.getenv("STRIDE_KEYSTORE").orEmpty()
val ksPass = System.getenv("STRIDE_KEYSTORE_PASSWORD").orEmpty()
val ksAlias = System.getenv("STRIDE_KEY_ALIAS").orEmpty().ifEmpty { "stride" }
val ksReady = ksPath.isNotEmpty() && ksPass.isNotEmpty() && file(ksPath).exists()

android {
    namespace = "io.github.itsrawdevvvvvv.stride"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.itsrawdevvvvvv.stride"
        minSdk = 28
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (ksReady) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = ksPass
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // A stable key means every update installs over the previous build.
            signingConfig = if (ksReady) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { viewBinding = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.fragment:fragment-ktx:1.8.2")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
}
