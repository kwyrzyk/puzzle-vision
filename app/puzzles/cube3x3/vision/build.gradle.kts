plugins {
    id("puzzlevision.android-library")
    id("puzzlevision.serialization")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision"
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
}

dependencies {
    api(project(":puzzles:cube3x3:model"))
    api(project(":vision"))
    implementation(libs.kotlinx.serialization.json)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
}
