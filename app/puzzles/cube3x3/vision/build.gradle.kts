plugins {
    id("puzzlevision.android-library")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision"
}

dependencies {
    api(project(":puzzles:cube3x3:model"))
    implementation(project(":vision"))
}
