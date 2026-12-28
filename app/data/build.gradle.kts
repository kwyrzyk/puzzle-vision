plugins {
    id("puzzlevision.android-library")
    id("puzzlevision.room")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.data"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    api(project(":core"))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
