plugins {
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    "implementation"(catalogLibrary("kotlinx-serialization-core"))
}
