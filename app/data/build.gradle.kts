plugins {
    id("puzzlevision.android-library")
    id("puzzlevision.room")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.data"
}

dependencies {
    api(project(":core"))
}
