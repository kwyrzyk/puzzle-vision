plugins {
    id("puzzlevision.jvm-library")
    id("puzzlevision.serialization")
}

dependencies {
    api(project(":core"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.kotlinx.coroutines.test)
}
