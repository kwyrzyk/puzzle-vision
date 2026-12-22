plugins {
    id("puzzlevision.android-app")
    id("puzzlevision.serialization")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision"

    defaultConfig {
        applicationId = "io.github.kwyrzyk.puzzlevision"
        versionCode = 1
        versionName = "0.1.0"
        // OpenCV ships 4 ABIs; phones are arm64, the emulator x86_64. To decide before release.
        ndk.abiFilters += listOf("arm64-v8a", "x86_64")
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

    buildTypes {
        release {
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
