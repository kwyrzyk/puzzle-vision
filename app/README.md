# app

Android app DisMiss: checks with the camera whether a puzzle is scrambled as given.

## Modules

| module | kind | role |
|---|---|---|
| `:core` | Kotlin/JVM | puzzle abstraction, domain, ports |
| `:puzzles:<puzzle>:model` | Kotlin/JVM | state, mechanics, notation of one puzzle |
| `:puzzles:<puzzle>:vision` | Android | reading one puzzle from a photo |
| `:vision` | Android | generic OpenCV blocks |
| `:ocr` | Android | scramble text reader |
| `:data` | Android | storage |
| `:app` | Android app | screens, wiring, puzzle registry |

Shared build settings are convention plugins in `build-logic/` (`puzzlevision.jvm-library`,
`puzzlevision.android-library`, `puzzlevision.android-app`).

## Commands

```sh
.\gradlew.bat ktlintCheck lint test assembleDebug  # same as CI
.\gradlew.bat ktlintFormat
.\gradlew.bat installDebug
```
