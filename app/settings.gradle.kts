pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Puzzle Vision"

include(
    ":core",
    ":puzzles:cube-nxn:common:model",
    ":puzzles:cube-nxn:cube3x3:model",
    ":puzzles:cube-nxn:cube3x3:vision",
    ":puzzles:clock:model",
    ":puzzles:clock:vision",
    ":vision",
    ":ocr",
    ":data",
    ":app",
)
