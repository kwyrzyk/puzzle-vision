plugins {
    id("com.google.devtools.ksp")
    id("androidx.room")
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    "implementation"(catalogLibrary("androidx-room-runtime"))
    "ksp"(catalogLibrary("androidx-room-compiler"))
}
