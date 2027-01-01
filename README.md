# Shadowveil

Shadowveil is a landscape 2D gothic action-platformer for Android. It is built in Java and uses a custom Canvas-based game loop.

## Download

**[Download Shadowveil for Android (APK)](https://github.com/Jixsaw79/Shadowveil/raw/refs/heads/main/Shadowveil.apk)**

Download the APK to your Android device, open it, and follow Android's installation prompts. You may need to allow installation from your browser or file manager.

## Game

- **Package:** `com.jixsaw.shadowveil`
- **Current version:** 2.8 (version code 17)
- **Minimum Android version:** Android 5.0 (API 21)
- **Target Android version:** Android 14 (API 34)
- **Orientation:** Landscape

## Repository contents

- `src/g/Main.java` — game loop, rendering, controls, combat, enemies, traps and progression.
- `app/assets/` — game artwork, backgrounds, sprites and other runtime assets.
- `res/` — Android resources and launcher icon.
- `AndroidManifest.xml` — Android package and activity configuration.
- `build.sh` — command-line Android build script.
- `Shadowveil.apk` — packaged Android build.

## Build

The project uses a custom command-line Android build pipeline rather than a standard Gradle project. The build script expects an Android SDK at `/usr/lib/android-sdk`, plus Java, DEX tooling, `aapt`, `zipalign` and `apksigner`.

On a compatible Linux environment, inspect `build.sh` and ensure the Android SDK/tool paths are correct before running:

```bash
bash build.sh
```

Keep your signing keystore and its passwords backed up securely outside version control.

## Contributing

Changes to gameplay, assets or build configuration should be tested on an Android device or emulator before being described as release-ready.
