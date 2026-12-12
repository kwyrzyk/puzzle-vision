plugins {
    id("puzzlevision.android-library")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.puzzles.clock.vision"
}

dependencies {
    api(project(":puzzles:clock:model"))
    implementation(project(":vision"))
}
