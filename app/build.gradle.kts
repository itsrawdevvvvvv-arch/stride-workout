import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Signing: env vars (CI secret) win, otherwise the committed key in app/signing is used.
val signProps = Properties()
val signPropsFile = file("signing/signing.properties")
if (signPropsFile.exists()) signPropsFile.inputStream().use { signProps.load(it) }

val ksPath = System.getenv("STRIDE_KEYSTORE").orEmpty()
    .ifEmpty { signProps.getProperty("storeFile").orEmpty() }
val ksPass = System.getenv("STRIDE_KEYSTORE_PASSWORD").orEmpty()
    .ifEmpty { signProps.getProperty("storePassword").orEmpty() }
val ksAlias = System.getenv("STRIDE_KEY_ALIAS").orEmpty()
    .ifEmpty { signProps.getProperty("keyAlias").orEmpty() }
    .ifEmpty { "stride" }
val ksFile = if (ksPath.isEmpty()) null else file(ksPath)
val ksReady = ksFile != null && ksFile.exists() && ksPass.isNotEmpty()

android {
    namespace = "io.github.itsrawdevvvvvv.stride"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.itsrawdevvvvvv.stride"
        minSdk = 28
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (ksReady) {
            create("release") {
                storeFile = ksFile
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
