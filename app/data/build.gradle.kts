plugins {
    id("puzzlevision.android-library")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.data"
}

dependencies {
    api(project(":core"))
}
