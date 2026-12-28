# SHADOWVEIL

A dark-fantasy, pixel-inspired action platformer for Android. Built natively with Kotlin and Android Canvas — **no Godot, Unity, or other game engine**.

## Download

After the Android workflow finishes, open the [Actions page](https://github.com/Jixsaw79/Shadowveil/actions), select the latest successful **Build Shadowveil APK** run, and download the `shadowveil-debug-apk` artifact. Extract the ZIP and install `app-debug.apk` on your Android device. Android may ask you to allow installs from the app you used to download it.

## Controls

- ◀ / ▶: move
- JUMP: leap
- HIT: attack nearby enemies
- Ⅱ: pause

## Build

Requires JDK 17, Android SDK Platform 35, and Gradle 8.7.

```bash
gradle --no-daemon assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Tech

- Kotlin + native Android Canvas
- Landscape touch controls
- Procedural pixel-inspired scenery
- Enemies, melee combat, health, coins, hazards and a portal objective
- GitHub Actions builds and publishes the APK as a downloadable artifact
