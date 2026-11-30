plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val runNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "com.voxelnova.chess"

    // Android 17 QPR1 SDK (API 37.1) — required by the Compose November 2026 release.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.voxelnova.chess"
        // Stockfish is cross-compiled with the NDK for API 29 (Android 10).
        minSdk = 29
        targetSdk = 37
        versionCode = runNumber
        versionName = "1.0.$runNumber"

        buildConfigField("String", "SOURCE_URL", "\"https://github.com/VoxelNova/voxelnova-chess\"")
    }

    signingConfigs {
        // Permanent test key (public, in the repo): used only when the real upload key
        // secrets are not available, so test APKs always install over each other.
        create("test") {
            storeFile = file("test-key.p12")
            storePassword = "android"
            keyAlias = "test"
            keyPassword = "android"
        }
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(
                if (System.getenv("KEYSTORE_FILE") != null) "release" else "test"
            )
        }
    }

    // One APK per ABI for installing on a phone (the .aab for Google Play contains all ABIs).
    // Enabled only for the APK build (-PabiSplit): splits can't be combined with bundleRelease.
    splits {
        abi {
            isEnable = project.hasProperty("abiSplit")
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }

    // Stockfish runs as an executable (lib/<abi>/libstockfish.so). It must be extracted
    // to nativeLibraryDir to be executable, so native libs are stored the legacy way.
    packaging {
        jniLibs {
            useLegacyPackaging = true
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

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
}
