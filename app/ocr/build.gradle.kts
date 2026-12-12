plugins {
    id("puzzlevision.android-library")
}

android {
    namespace = "io.github.kwyrzyk.puzzlevision.ocr"
}

dependencies {
    api(project(":core"))
}
