import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("puzzlevision.ktlint")
}

java {
    sourceCompatibility = JavaVersion.toVersion(catalogVersion("jvmTarget"))
    targetCompatibility = JavaVersion.toVersion(catalogVersion("jvmTarget"))
}

kotlin {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(catalogVersion("jvmTarget")))
}

dependencies {
    testImplementation(platform(catalogLibrary("junit-bom")))
    testImplementation(catalogLibrary("junit-jupiter"))
    testRuntimeOnly(catalogLibrary("junit-platform-launcher"))
}

tasks.test {
    useJUnitPlatform()
}
