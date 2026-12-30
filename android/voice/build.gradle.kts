// voice/build.gradle.kts — Lekhani Voice companion RecognitionService app
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

base {
    archivesName.set("lekhani-voice-v0.1.0")
}

android {
    namespace = "com.lekhani.voice"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lekhani.voice"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            val keystorePropsFile = listOf(
                rootProject.file("keystore.properties"),
                file("keystore.properties"),
                File(System.getProperty("user.home"), ".gradle/lekhani-keystore.properties"),
            ).firstOrNull { it.exists() }

            val keystoreProps = Properties().apply {
                if (keystorePropsFile != null) {
                    FileInputStream(keystorePropsFile).use { load(it) }
                }
            }

            val keystorePath = System.getenv("KEYSTORE_PATH")
                ?: keystoreProps.getProperty("storeFile")
            val keystorePass = System.getenv("KEYSTORE_PASSWORD")
                ?: keystoreProps.getProperty("storePassword")
            val keyAliasStr = System.getenv("KEY_ALIAS")
                ?: keystoreProps.getProperty("keyAlias")
            val keyPass = System.getenv("KEY_PASSWORD")
                ?: keystoreProps.getProperty("keyPassword")

            val resolvedKeystore = keystorePath?.let {
                listOf(
                    rootProject.file(it),
                    file(it),
                    File(it),
                ).firstOrNull { f -> f.exists() }
            }

            if (resolvedKeystore != null && resolvedKeystore.exists() && !keystorePass.isNullOrEmpty()) {
                storeFile = resolvedKeystore
                storePassword = keystorePass
                keyAlias = keyAliasStr ?: "lekhani"
                keyPassword = keyPass ?: keystorePass
            } else {
                val debugKeystore = signingConfigs.getByName("debug").storeFile
                storeFile = debugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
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

    packaging {
        jniLibs {
            // Compress Sherpa-ONNX & ONNX Runtime .so files inside APK (~37 MB -> ~15 MB ARM64).
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(files("../app/libs/sherpa-onnx-2.0.4.aar"))
    implementation("org.apache.commons:commons-compress:1.27.1")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
}
