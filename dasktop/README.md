<div align="center">

  <img src="https://auramovies.tv/assets/auramovies-app-logo-wordmark.webp" alt="Auramovies" width="320" />

  <p>
    A free, open-source media app for Windows, macOS, and Linux.
    <br />
    Bring your own sources. Auramovies turns them into a library with artwork, ratings, subtitles, and your place saved on every screen.
  </p>

  [Website](https://auramovies.tv) · [GitHub releases](https://github.com/AuramoviesMedia/AuramoviesDesktop/releases/latest) · [Support Auramovies](https://auramovies.tv/support)

</div>

## Get Auramovies Desktop

Download the latest build from [GitHub Releases](https://github.com/AuramoviesMedia/AuramoviesDesktop/releases/latest).

- Windows: MSI installer
- macOS: DMG installer
- Linux: DEB, RPM, Flatpak, or AppImage

## Build from source

```bash
git clone https://github.com/AuramoviesMedia/AuramoviesDesktop.git
cd AuramoviesDesktop
```

### Run the app

```bash
./gradlew :composeApp:run
```

On Windows PowerShell:

```powershell
.\gradlew.bat :composeApp:run
```

### Package the app

Build a release package for the current host:

```bash
./gradlew :composeApp:packageReleaseDistributionForCurrentOS
```

For platform-specific packaging:

Windows PowerShell:

```powershell
.\gradlew.bat :composeApp:packageReleaseMsi --rerun-tasks
```

macOS:

```bash
./scripts/build-macos-release-dmgs.sh --package-only
```

Linux:

```bash
./gradlew :composeApp:packageReleaseDeb
```

The shared app is built with Kotlin Multiplatform and Compose Multiplatform.

## License

[GNU General Public License v3.0](./LICENSE)
