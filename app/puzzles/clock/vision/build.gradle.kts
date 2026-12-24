plugins {
    id("puzzlevision.android-library")
    id("puzzlevision.serialization")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.puzzles.clock.vision"
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
}

dependencies {
    api(project(":puzzles:clock:model"))
    api(project(":vision"))
    implementation(libs.kotlinx.serialization.json)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
}
