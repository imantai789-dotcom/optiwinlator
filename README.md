# OptiWinlator

An Android launcher for managing Windows-compatible game containers and performance profiles.

> This MVP is a management and launch companion for an existing Winlator-compatible runtime. It does not bundle Wine, Box64, drivers, or copyrighted game assets.

## Features

- Container dashboard with estimated resource usage
- Add or duplicate container profiles
- Automatic and manual performance profiles
- APK launch integration through configurable intent packages
- Local persisted container metadata
- Material 3-inspired dark interface
- MediaTek/ABI/RAM/Vulkan device information and safer startup checks

## Build

The APK is built automatically with GitHub Actions. The workflow uses the Android SDK and Gradle, then uploads both debug and unsigned release APK artifacts.

For local builds:

```bash
./gradlew assembleDebug
```

## Runtime compatibility

OptiWinlator is a launcher companion; it does not include Wine, Box64, graphics drivers, or a game runtime. The device check reports Android-provided hardware information but cannot certify a specific game's compatibility. MediaTek support depends on the installed runtime, GPU driver, Android version, and game. The compatibility profile is a saved hint and does not change renderer or CPU settings inside Winlator.
