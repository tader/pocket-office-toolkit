# Pocket Office — Toolkit

Shared native Android views, keyboard handling, localization and EPOC-inspired UI. Includes a small example app and browser design previews.

Part of [Pocket Office](https://github.com/tader/pocket-office-launcher), an experimental Psion/EPOC-inspired office environment for Android 8.1 and later.

## Checkout and build

Clone the required repositories beside this one, keeping their names:

```sh
git clone https://github.com/tader/pocket-office-toolkit.git
cd pocket-office-toolkit/android
./gradlew :example:assembleDebug
```

Requires JDK 17, Android SDK 36 and the checked-in Gradle wrapper. Set `ANDROID_HOME` or an untracked `android/local.properties`. Native builds also require Rust with `aarch64-linux-android` and `x86_64-linux-android` targets, NDK 28.2.13676358 and CMake 3.22.1.

Run module tests with `cd android && ./gradlew :toolkit:testDebugUnitTest`.

Open `previews/index.html` for the browser prototype. Third-party notices remain in `android/toolkit/`.


Local configuration, credentials, device data, screenshots and build outputs are excluded. This is a source snapshot of work in progress.

## CI and release delivery

GitHub Actions checks every branch and pull request. Release Please manages versioned releases and artifact delivery. See [CI/CD, dependency pins, signing, and server images](https://github.com/tader/pocket-office-launcher/blob/main/docs/ci-cd.md).
