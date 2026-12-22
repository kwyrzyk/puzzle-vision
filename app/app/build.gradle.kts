import java.util.Properties

plugins {
    id("puzzlevision.android-app")
    id("puzzlevision.serialization")
}

// Release signing, kept out of git: storeFile, storePassword, keyAlias, keyPassword.
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use(::load)
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision"

    defaultConfig {
        applicationId = "io.github.kwyrzyk.puzzlevision"
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    // BuildConfig.DEBUG keeps the time log out of release.
    buildFeatures {
        buildConfig = true
    }

    // Calls of android.util.Log by the time log do nothing in unit tests.
    testOptions.unitTests.isReturnDefaultValues = true

    // Lets the system offer the languages of res/values-* in the app language settings.
    androidResources {
        generateLocaleConfig = true
    }

    // OpenCV and ONNX Runtime ship 4 ABIs; the phones are arm64, the emulator x86_64.
    buildTypes {
        debug {
            ndk.abiFilters += listOf("arm64-v8a", "x86_64")
        }
        release {
            // Phones only, no ChromeOS.
            //noinspection ChromeOsAbiSupport
            ndk.abiFilters += "arm64-v8a"
            signingConfig = signingConfigs.findByName("release")
            proguardFiles("proguard-rules.pro")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
}

dependencies {
    implementation(project(":puzzles:cube3x3:vision"))
    implementation(project(":puzzles:clock:vision"))
    implementation(project(":ocr"))
    implementation(project(":data"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.kotlinx.coroutines.test)
}
