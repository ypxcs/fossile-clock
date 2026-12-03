<p align="center">
  <img src="docs/assets/fossile-clock.png" width="112" height="112" alt="Fossile Clock app icon">
</p>

<h1 align="center">Fossile Clock</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Android-2E7D32?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-1E5AA8?style=for-the-badge&amp;logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Gradle-02303A?style=for-the-badge&amp;logo=gradle&amp;logoColor=white" alt="Gradle">
</p>

## About

Fossile Clock is an offline clock app for Android 8.0 and later. It has a local clock, searchable world clocks, repeating alarms, a countdown timer, and a stopwatch with laps.

## How to download

Download the signed `fossile-clock-vX.Y.Z.apk` from [GitHub Releases](https://github.com/ypxcs/fossile-clock/releases) and use the accompanying `.sha256` file to check the download. Until the first release is available, you can build the APK yourself.

See the [release setup guide](docs/releases.md) for how signed builds are published.

## Build it yourself

Install **Eclipse Temurin JDK 21**, **Android SDK Platform 37.0**, and **Build Tools 37.0.0**. Point `ANDROID_HOME` to your SDK directory or open the project in Android Studio to configure the SDK. `gradle/gradle-daemon-jvm.properties` pins the Gradle daemon to Temurin 21 whatever JDK starts the build, so a Temurin 21 installation is required rather than another vendor. From the repo root:

```sh
./gradlew :app:assembleDebug
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`. To build and install it on a connected phone with USB debugging enabled, run `./gradlew :app:installDebug`.

## Privacy

No internet permission, telemetry, or account. City search works offline. Alarms, saved cities, and preferences stay on your device, and Android backups are disabled.

## License

[Apache License 2.0](LICENSE). The bundled city catalog is derived from [GeoNames](app/src/main/assets/THIRD_PARTY_NOTICES.txt) and is licensed separately under CC BY 4.0.
