# Pomodoro Timer

Pomodoro Timer is a focus timer for PICO headsets. A 3D kitchen timer (a tomato, a pumpkin or an egg) stands between two glass panels: the timer panel sets and runs a work session, and its dial turns as the time counts down. When the time is up, the model hops and rattles, the chosen alarm sound plays and a system notification appears. The app is available in English and Simplified Chinese.

## Tech Stack

**Platform**
- PICO OS 6, spatial app: one volumetric WindowContainer (fixed world scale, no base panel), holding the 3D timer and floating SpatialUI glass panels: the timer panel, the Customize panel (model, alarm sound, language), an intro card, a stop confirmation, and a chip that brings the panels back in minimal mode.

**Language and SDK**
- Kotlin 2.0.0, Jetpack Compose (Kotlin Compose compiler plugin)
- PICO Spatial SDK 6.2.8 (BOM `com.pico.spatial:bom`), modules:
  - `com.pico.spatial.core:core`: Spatial ECS (entities, transforms, lights, opacity), scene loading
  - `com.pico.spatial.ui:platform`: the launch activity that hosts the WindowContainer, glass materials, dp-to-meters conversion, UI sound effects
  - `com.pico.spatial.ui:foundation`: `SpatialView` with attachment panels, 3D tap gestures, hover, controller haptics, glass backgrounds
  - `com.pico.spatial.ui:design`: PicoTheme, text, icons and the time wheel pickers
- PICO Spatial Editor 6.2 scene, packed into the APK by the `com.pico.spatial.tools` Gradle plugin 6.2.2 (module `:editor-asset`)

**Build**

| | |
|---|---|
| Gradle | 8.13 (wrapper included) |
| Android Gradle Plugin | 8.11.2 |
| Java | 11 |
| compileSdk / minSdk / targetSdk | 35 |
| ABI | arm64-v8a |

**Content creation tools**
- ElevenLabs, Tripo AI, Figma Make, Weavy, Blender, OpenAI

## AI Model

Claude Opus 5.5 (Anthropic).

## Requirements and Setup

- PICO Spatial SDK 6.2 installed, including the Spatial Editor 6.2
- JDK 17 or newer, needed to run Android Gradle Plugin 8.11 (the code targets Java 11)
- Android SDK with API level 35
- A PICO headset running PICO OS 6, or the PICO emulator
- Recommended: the PICO CLI (`npm install -g @picoxr/pico-cli`), to run the PICO emulator and install the app on a headset or emulator

Create `local.properties` in the project root:

```properties
sdk.dir=/path/to/Android/sdk
spatial.tools.dir=/path/to/PICO/sdk
```

`spatial.tools.dir` is the root of the PICO SDK install; the `:editor-asset` module needs it to pack the 3D scene.

## Build

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. A release build needs a signing configuration of your own.

## Project Structure

- `app/`: the application
  - `src/main/java/.../content/`: the 3D scene and its layout, panels, timer state, dial and finish animation, settings, alarm sounds, notification
  - `src/main/java/.../theme/`: theme and typography (Latin and Chinese)
  - `src/main/java/.../platform/`: application and launch activity
  - `src/main/res/`: strings (English and Simplified Chinese), fonts, icons, model thumbnails, alarm sounds
- `editor-asset/`: the Spatial Editor project (the three timer models), packed into the APK at build time
