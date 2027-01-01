# Shadowveil

Shadowveil is a landscape 2D gothic action-platformer for Android. It is built in Java and uses a custom Canvas-based game loop.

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
- `Shadowveil.apk` — packaged Android build included in this repository.

## Build

The project uses a custom command-line Android build pipeline rather than a standard Gradle project. The build script expects an Android SDK at `/usr/lib/android-sdk`, plus Java, DEX tooling, `aapt`, `zipalign` and `apksigner`.

On a compatible Linux environment, inspect `build.sh` and ensure the Android SDK/tool paths are correct before running:

```bash
bash build.sh
```

A signing keystore is intentionally not stored in this repository. Keep your release keystore and its passwords backed up securely and outside version control. Configure signing locally before producing a release APK.

## Security

Never commit `key.jks`, `*.keystore`, signing passwords, API tokens or other private credentials. If a signing keystore has previously been pushed to a public repository, treat it as compromised and create a new release signing key. Removing a file from the latest commit does not remove it from earlier Git history.

## Contributing

Changes to gameplay, assets or build configuration should be tested on an Android device or emulator before being described as release-ready.
