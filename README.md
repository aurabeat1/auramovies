# Aura Movies

A multi-platform media player for Android, iOS, Desktop, and TV.

## Overview

Aura Movies is a Kotlin Multiplatform Compose project for streaming and local media playback. It supports:
- **Android** (phones, tablets, TV)
- **iOS** (iPhone, iPad, Apple TV)
- **Desktop** (Windows, macOS, Linux)
- **Web** (via KMP)

## Build

```bash
./gradlew assembleRelease
```

## Architecture

The project uses Kotlin Multiplatform with:
- **Common**: Shared business logic, models, and utilities
- **Android**: Platform-specific UI and integration
- **iOS**: SwiftUI wrapper with Compose integration
- **Desktop**: JVM-based desktop application

## Media Engines

Aura Movies uses multiple media playback engines:
- **ExoPlayer** for Android with custom Media3 extensions
- **mpv** via MPVKit for styled ASS subtitles and advanced decoding
- **Sherpa-onnx** for audio synchronization features

## License

This project is licensed under GPL-3.0.

## Credits

- Built with Jetpack Compose Multiplatform
- Powered by MPVKit (mpv video player)
- Sherpa-onnx for audio processing
- Various open-source libraries