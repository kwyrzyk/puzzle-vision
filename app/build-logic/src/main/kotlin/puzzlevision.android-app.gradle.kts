plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("puzzlevision.ktlint")
}

configureAndroid(extensions.getByType<com.android.build.api.dsl.ApplicationExtension>())

android {
    defaultConfig.targetSdk = catalogVersion("compileSdk").toInt()
    buildFeatures.compose = true
}

dependencies {
    testImplementation(catalogLibrary("junit"))
}
