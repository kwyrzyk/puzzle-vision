# app

Android app DisMiss: checks with the camera whether a puzzle is scrambled as given.

## Modules

| module | kind | role |
|---|---|---|
| `:core` | Kotlin/JVM | puzzle abstraction, domain, ports |
| `:puzzles:<puzzle>:model` | Kotlin/JVM | state, mechanics, notation of one puzzle |
| `:puzzles:<puzzle>:vision` | Android | reading one puzzle from a photo |
| `:vision` | Android | generic OpenCV blocks |
| `:ocr` | Android | scramble text reader: PaddleOCR PP-OCRv6 small on ONNX Runtime |
| `:data` | Android | storage |
| `:app` | Android app | screens, wiring, puzzle registry |

Shared build settings are convention plugins in `build-logic/` (`puzzlevision.jvm-library`,
`puzzlevision.android-library`, `puzzlevision.android-app`).

A puzzle is added as its `model` and `vision` modules and one entry in `PuzzleRegistry.DEFAULT`;
no other code changes. Scan and vision parameters are in `scan.json` and `vision.json` next to the
puzzle's classes, keyed as in the research notebooks.

The OCR networks are in `ocr/src/main/assets/ocr/` (ONNX files of RapidOCR, about 30 MB, in git).

## Commands

```sh
.\gradlew.bat ktlintCheck lintRelease test assembleRelease  # same as CI
.\gradlew.bat ktlintFormat
.\gradlew.bat installDebug
```

## Builds

- **debug**: arm64 and x86_64 (emulator), writes the time log.
- **release**: arm64 only, R8 on `androidx`, `kotlin`, `kotlinx` (`app/proguard-rules.pro`),
  no time log.

Release signing: `keystore.properties` in this directory, not in git:

```properties
storeFile=C:/path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without it the release APK is unsigned. CI writes the file from the repository secrets
`KEYSTORE_BASE64` (the `.jks` file in base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
and uploads the APK as the artifact `dismiss-release`.

## Time log

Debug builds log to Logcat, tags `DisMiss.<area>`:

| tag | what |
|---|---|
| `DisMiss.frame` | each analysed frame: time, capture state, every value it is judged by as `name=value/limit` |
| `DisMiss.scan` | each capture with its time and measures, decoding time, whole scan |
| `DisMiss.trial` | each result: scramble, times, frames, duplicates, decoded state, verdict; then the readings of each view |
| `DisMiss.ocr` | each reading (source, turns, time, scrambles); each saved or chosen scramble, as read and as saved |

`DisMiss.trial` and `DisMiss.ocr` lines are `key=value` separated by ` | `, for the test analysis.
The frame lines fill the log buffer quickly; enlarge it before tests.

```sh
adb -s <device> logcat -G 16M
adb -s <device> logcat -d -s DisMiss.frame DisMiss.scan DisMiss.trial DisMiss.ocr > log.txt
```

## Licenses

Every module keeps the licenses of what it ships in `src/main/assets/licenses/`; the first line of
a file names what it covers. The settings screen shows them all. A new dependency adds its file.
