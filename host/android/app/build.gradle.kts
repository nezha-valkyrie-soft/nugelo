plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jlleitschuh.gradle.ktlint")
}

android {
    namespace = "org.nezha.nugelo"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.nezha.nugelo"
        minSdk = 24
        targetSdk = 35
        versionCode = 5
        versionName = "0.4.1"
        // Universal: 32-bit phones (armeabi-v7a) + 64-bit (arm64-v8a).
        // x86_64 is allowed for the CI emulator build; the release
        // build only compiles the two ARM ABIs, so it ships without it.
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        debug {
            // The spike ships as a directly installable debug APK.
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }

    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

tasks.withType<com.android.build.gradle.tasks.PackageAndroidArtifact> {
    if (name.contains("Debug")) {
        outputDirectory.set(layout.buildDirectory.dir("outputs/apk/debug"))
    }
}

// Fixed APK name so the release download is predictable.
android.applicationVariants.all {
    outputs.all {
        (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl)
            .outputFileName = "nugelo.apk"
    }
}
