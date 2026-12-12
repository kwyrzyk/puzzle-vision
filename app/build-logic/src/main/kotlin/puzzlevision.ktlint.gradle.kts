plugins {
    id("org.jlleitschuh.gradle.ktlint")
}

ktlint {
    version.set(catalogVersion("ktlint"))
}
