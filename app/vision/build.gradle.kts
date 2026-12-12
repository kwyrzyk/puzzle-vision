plugins {
    id("puzzlevision.android-library")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.vision"
}

dependencies {
    api(project(":core"))
}
