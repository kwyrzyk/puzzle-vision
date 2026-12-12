plugins {
    id("com.android.library")
    id("puzzlevision.ktlint")
}

configureAndroid(extensions.getByType<com.android.build.api.dsl.LibraryExtension>())

dependencies {
    testImplementation(catalogLibrary("junit"))
}
