plugins {
    id("puzzlevision.android-library")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.ocr"
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    defaultConfig.consumerProguardFiles("consumer-rules.pro")
}

dependencies {
    api(project(":core"))
    implementation(libs.onnxruntime)
    implementation(libs.opencv)
    androidTestImplementation(project(":puzzles:cube3x3:model"))
    androidTestImplementation(project(":puzzles:clock:model"))
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.core)
}
