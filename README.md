<div align="center">

<br/>

<img src="auramovies-logo.png" alt="AuraMovies Logo" width="170" />

# AuraMovies

### Premium Multi-Platform Movie & TV Discovery Experience

*Open-source movie and TV discovery, Stremio-compatible addon hub, and 4K HDR media player for **Android**, **Android TV / Fire TV**, **iOS**, **Windows**, **LG webOS**, and **Web**.*

**Web App:** https://auramovies-umber.vercel.app/ · **TV Pairing:** https://auramovies-umber.vercel.app/tv-login · **Repository:** https://github.com/aurabeat1/auramovies

<br/>

[![Latest Release](https://img.shields.io/github/v/release/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117&color=24e0e8&label=Release)](https://github.com/aurabeat1/auramovies/releases/latest)
[![Multi-Platform Release](https://img.shields.io/github/actions/workflow/status/aurabeat1/auramovies/release-multi-platform.yml?style=for-the-badge&labelColor=0d1117&label=Release%20CI)](https://github.com/aurabeat1/auramovies/actions/workflows/release-multi-platform.yml)
[![Build All Platforms](https://img.shields.io/github/actions/workflow/status/aurabeat1/auramovies/build-all-platforms.yml?style=for-the-badge&labelColor=0d1117&label=CI)](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml)
[![License](https://img.shields.io/github/license/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117&color=8b5cf6)](LICENSE)

<br/>

![Android](https://img.shields.io/badge/Android-APK-3DDC84?style=flat-square&logo=android&logoColor=white)
![Android TV](https://img.shields.io/badge/Android%20TV%20%2F%20Fire%20TV-R8%20APK-3DDC84?style=flat-square&logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-Unsigned%20IPA-000000?style=flat-square&logo=apple&logoColor=white)
![Windows](https://img.shields.io/badge/Windows-MSI-0078D6?style=flat-square&logo=windows&logoColor=white)
![LG webOS](https://img.shields.io/badge/LG%20webOS-IPK-A50034?style=flat-square&logo=lg&logoColor=white)
![Web](https://img.shields.io/badge/Web-React%20%2B%20Vite-61DAFB?style=flat-square&logo=react&logoColor=0d1117)

<br/>

[**Download**](#platform-support) · [**Features**](#features) · [**Install Guides**](#installation-guide) · [**Tech Stack**](#technology-stack) · [**Building**](#build-instructions) · [**Known Issues**](#known-issues) · [**Contributing**](#contributing)

</div>

<br/>

> [!IMPORTANT]
> **AuraMovies** is an independent open-source fork based on the [**NuvioMedia**](https://github.com/NuvioMedia) ecosystem. It does **not** host, store, provide, or distribute any media content. Users connect their own addons, media servers, and authorized sources.

---

## About AuraMovies

**AuraMovies** brings movie and TV discovery, TMDB metadata, customizable catalogs, multi-profile cloud sync, and high-performance native playback together in one cohesive cross-platform app. Built for both touchscreens and living-room TV remotes, it delivers a crisp dark cinematic UI, optional frosted-glass **Aether Glass / GlassOS** styling, and reliable playback tuning across phones, tablets, desktops, smart TVs, and web browsers.

---

## Preview

<div align="center">
  <img src="auramovies-banner.png" alt="AuraMovies Banner" width="100%" />
</div>

---

## <a id="features"></a>Features

### Cinematic UI & Themes
- **Dual Interface Modes** — switch between the **Original AuraMovies** interface and the **Aether Glass / GlassOS** styled interface (`web`, `lg tv`, mobile/TV overlays).
- **Multiple Visual Themes** — `Original`, `Gold`, `Jade`, `Rose Gold`, `Arctic Blue`, `Graphite`, and `AMOLED` mode.
- **Responsive Multi-Device Layouts** — touch-first layouts on Android/iOS, desktop mouse/keyboard/gamepad UI on Windows, D-pad/Magic Remote navigation on Android TV / Fire TV / LG webOS.
- **Branded Animated Splash** — crisp transparent neon TV+play wordmark, seamless `#0d0d0d` launch artwork, and 72-frame animated WebP launch intro on webOS (respects `prefers-reduced-motion`).

### Discovery, Details & Library
- **Recommendation-First Home** — dynamic hero carousel with backdrops, clearlogos, ratings badges, `Latest Releases`, `Upcoming (Theatrical / TBA)`, and personalized recommendation rows.
- **Movie & TV Details** — rich backdrop, synopsis, director/writer, runtime, genres, IMDb ratings, seasons & episodes, cast filmographies, and trailers.
- **Global Search & Discover** — fast search across installed addons/TMDB plus Discover filters by Type (`Movie` / `Series`), Catalog, and Genre.
- **Custom Collections & Catalog Ordering** — organize folders, reorder home catalogs, and browse virtualized "See All" grids.
- **Continue Watching & Watchlist** — smart resume, next-up episodes, library lists, release **Calendar**, random episode shuffle, and post-play recommendations. (Default Continue Watching click opens the full **Details** screen on LG webOS.)

### Playback, Audio & Subtitles
- **Native Video Engines** — **ExoPlayer (Media3)** on Android/TV, **libmpv / MPVKit** on Android, iOS, and Desktop, and **HTML5 / HLS.js / dash.js** on LG webOS and Web.
- **4K HDR & Hardware Decoding** — HDR10+, Dolby Vision (with DV7→HEVC option), VideoToolbox, D3D11VA, MediaCodec, fast-start buffering, and HTTP reconnect recovery.
- **Subtitles & Audio Sync** — styled ASS/SSA (**libass**), OpenSubtitles integration, external `.srt`/`.vtt` upload on Web, HDR subtitle styling, RTL shaping, volume amplification, per-device audio delay, and **Sherpa-onnx** auto-sync.
- **Smart Speed Diagnostic & Fallback** — measures live bandwidth and latency, recommends optimal stream quality (`4K UHD` / `1080p` / `720p` / `480p`), ranks stream servers, includes a Cloudflare fallback in Advanced speed tests, and skips HEVC streams automatically in non-HEVC runtimes.
- **Offline Downloads & PiP** — VOD caching/offline support on mobile (plus Live Activity / Downloads Widget on iOS) and Picture-in-Picture / Now Playing controls.

### Addons, Plugins & Sync
- **Stremio-Compatible Addons** — manage catalog, meta, stream, and subtitle addons with custom ordering and toggles.
- **Plugin & Source Management** — extensible plugin repositories, Debrid integration, **Plex** / **Silo** media servers, and built-in P2P/Usenet engines.
- **Multi-Profile & Cloud Sync** — switchable profiles with PIN locks and Supabase cloud sync across settings, addons, library, and progress.
- **Tracking & Social** — **Trakt**, **SIMKL**, and **MDBList** scrobbling/sync, **Watch Party**, Discord Rich Presence (Desktop), and fast QR/code TV pairing.

---

## <a id="platform-support"></a>Platform Support

Download official artifacts from [**GitHub Releases**](https://github.com/aurabeat1/auramovies/releases/latest):

| Platform | Status | Artifact | Engine | Notes |
| --- | --- | --- | --- | --- |
| **Android Mobile** | Available | `AuraMovies-Android.apk` | ExoPlayer (Media3) & libmpv | Full APK (CI-built) |
| **Android TV / Fire TV** | Available | `AuraMovies-Android-TV-*.apk` | ExoPlayer (Media3) & libmpv | R8-optimized release APKs |
| **iOS** | Available | `AuraMovies-iOS.ipa` | MPVKit (VideoToolbox) | Unsigned IPA (sideload required) |
| **Windows Desktop** | Available | `AuraMovies-Windows.msi` | libmpv (D3D11VA) + WebView2 | x64 MSI installer |
| **LG webOS TV** | Available | `AuraMovies-LG-webOS.ipk` | Native webOS `<video>` / HLS.js | Developer Mode sideload |
| **Web** | Available | [auramovies-umber.vercel.app](https://auramovies-umber.vercel.app/) | HTML5 Video & HLS.js | Browser SPA & TV pairing |
| **Linux** | Excluded | — | — | Intentionally skipped from releases |
| **macOS** | Excluded | — | — | Intentionally skipped from releases |

---

## <a id="installation-guide"></a>Installation Guide

### Android Mobile
1. Download **`AuraMovies-Android.apk`** from the [latest Release](https://github.com/aurabeat1/auramovies/releases/latest).
2. On your Android device, open the downloaded file and allow **Install unknown apps** for your browser or file manager if prompted.
   *(Or install via ADB: `adb install -r AuraMovies-Android.apk`.)*
3. Launch **AuraMovies**, sign in or choose a profile, and configure your addons in **Settings → Addons**.

### Android TV / Fire TV
1. Download the matching **`AuraMovies-Android-TV-*.apk`** (`arm64-v8a` for most modern TVs, `armeabi-v7a` for Fire TV Sticks / older devices, or `universal`).
2. Transfer the APK via **Downloader**, **Send Files to TV**, or ADB:
   ```bash
   adb connect <TV_IP>:5555
   adb install -r AuraMovies-Android-TV-armeabi-v7a.apk
   ```
3. Launch **AuraMovies**, then sign in quickly using the QR code or visit https://auramovies-umber.vercel.app/tv-login on your phone.

### iOS (Unsigned IPA)
1. Download **`AuraMovies-iOS.ipa`** from the [latest Release](https://github.com/aurabeat1/auramovies/releases/latest).
2. Sideload the unsigned IPA using **AltStore**, **SideStore**, or **Sideloadly** with your Apple ID.
3. On iOS, open **Settings → General → VPN & Device Management**, select your developer profile, and tap **Trust**.
4. *(iOS 16+)* Enable **Developer Mode** under **Settings → Privacy & Security → Developer Mode** if prompted, then launch **AuraMovies**.

### Windows Desktop
1. Download **`AuraMovies-Windows.msi`** from the [latest Release](https://github.com/aurabeat1/auramovies/releases/latest).
2. Double-click the `.msi` file and follow the installer wizard. *(If Windows SmartScreen warns about an unsigned open-source build, click **More info → Run anyway**.)*
3. WebView2 is pre-installed on Windows 11 and most Windows 10 systems; install the [Microsoft Edge WebView2 Runtime](https://developer.microsoft.com/en-us/microsoft-edge/webview2/) only if prompted.
4. Launch **AuraMovies** from the Start Menu and sign in.

### LG webOS TV
1. Download **`AuraMovies-LG-webOS.ipk`** from the [latest Release](https://github.com/aurabeat1/auramovies/releases/latest).
2. On your LG TV, install **Developer Mode** from the LG Content Store, sign in with a free LG developer account, enable **Dev Mode Status**, and turn on **Key Server**.
3. Install the `.ipk` from your computer using **webOS Dev Manager** or the official **webOS CLI**:
   ```bash
   ares-install --device <TV_DEVICE_NAME> AuraMovies-LG-webOS.ipk
   ```
4. Launch **Auramovies** from the TV home launcher and pair your account using the QR code or https://auramovies-umber.vercel.app/tv-login.

### Web
1. Open **https://auramovies-umber.vercel.app/** in any modern browser (Chrome, Edge, Safari, Firefox).
2. Sign in to manage your account, pair TV devices (`/tv-login`, `/link`), or use the browser **HLS.js** player.

---

## <a id="technology-stack"></a>Technology Stack

| Layer | Technologies |
| --- | --- |
| **Android / iOS Shared** | Kotlin Multiplatform, Compose Multiplatform, Ktor, Coil 3, Haze |
| **Android / TV Playback** | AndroidX Media3 (ExoPlayer), libmpv, nuvio-libass, Sherpa-onnx |
| **iOS Playback** | SwiftUI host, MPVKit (MoltenVK + VideoToolbox), Downloads Widget |
| **Windows Desktop** | Compose Multiplatform Desktop (JVM), libmpv (D3D11VA), WebView2 |
| **LG webOS TV** | Vanilla ES Modules, esbuild, Babel, PostCSS, HLS.js, dash.js, assjs, webOS Luna Service |
| **Web Companion** | React 18, TypeScript, Vite 5, HLS.js, Supabase JS |
| **Backend / Sync** | Supabase (Auth, Postgres, RPC, Cloud Sync), TMDB, Trakt, SIMKL, MDBList |
| **CI/CD** | GitHub Actions (`release-multi-platform.yml`, `build-all-platforms.yml`) |

---

## <a id="project-structure"></a>Project Structure

```text
auramovies/
├── androidApp/          # Android mobile app (com.auramovies.app)
├── composeApp/          # Shared Kotlin Multiplatform UI & core logic
├── iosApp/              # SwiftUI host, PiP, Now Playing & MPVKit integration
├── dasktop/             # Compose Multiplatform Desktop app (Windows MSI)
├── NuvioTV-dev/         # Android TV & Fire TV app (com.auramovies.tv, R8)
├── lg tv/               # LG webOS TV app, brand assets, build scripts & tests
├── web/                 # React + Vite web player & TV pairing companion
├── baselineprofile/     # Android startup/runtime baseline profiles
├── .github/
│   ├── ISSUE_TEMPLATE/  # Bug report & feature request templates
│   └── workflows/       # Release & multi-platform CI workflows
├── CHANGELOG.md         # Version history & release notes
├── CONTRIBUTING.md      # Contribution rules & review policy
├── SECURITY.md          # Security reporting policy
└── LICENSE              # GNU General Public License v3.0
```

---

## <a id="build-instructions"></a>Build Instructions & Development Setup

### Prerequisites
- **Git** & **JDK 17** (Android/iOS) / **JDK 25** (Windows Desktop)
- **Node.js 22/24** & **npm** (LG webOS & Web)
- **Android SDK** (for Android / Android TV)
- **Xcode + CocoaPods/SwiftPM** on macOS (for iOS only)

### Configuration
Create a `local.properties` file (never commit it — already gitignored):

```properties
AURAMOVIES_SUPABASE_URL=<your-supabase-project-url>
AURAMOVIES_SUPABASE_ANON_KEY=<your-supabase-publishable-key>
AURAMOVIES_SUPABASE_FALLBACK_URL=<your-supabase-project-url>
TV_LOGIN_WEB_BASE_URL=https://auramovies-umber.vercel.app/tv-login
DEVICE_LOGIN_WEB_BASE_URL=https://auramovies-umber.vercel.app/link
SUPPORTERS_API_BASE_URL=https://auramovies-umber.vercel.app/
SUPPORT_URL=https://auramovies-umber.vercel.app/#supporters
```

### Local Build Commands
```bash
# Android Mobile
./gradlew :androidApp:assembleFullDebug

# Android TV / Fire TV (R8 Release)
cd NuvioTV-dev && ./gradlew :app:assembleFullRelease

# Windows Desktop (.msi)
cd dasktop && ./gradlew.bat :composeApp:packageMsi

# LG webOS TV (.ipk)
cd "lg tv" && npm ci && npm run package:webos

# Web App
cd web && npm ci && npm run build
```

### Automated GitHub Actions Releases
Push a version tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`) or manually run **Multi-Platform Release** in the [Actions tab](https://github.com/aurabeat1/auramovies/actions/workflows/release-multi-platform.yml). All supported platforms build in parallel, generate `SHA256SUMS.txt`, and publish automatically to **Releases** (Linux and macOS are skipped).

---

## Troubleshooting

- **LG webOS TV shows black screen during playback:** Select an **H.264 / x264 / WEB-DL** stream if testing inside the PC Simulator (Chromium 132 lacks HEVC, AC-3, and E-AC-3 decoders). On a real LG TV, hardware HEVC/Dolby decoding works natively.
- **Streams requiring custom HTTP headers fail in browser/simulator:** Those streams rely on the packaged webOS companion proxy (`space.auramovies.webos.service`) running on a real LG TV.
- **Windows installer asks for WebView2:** Install the [Microsoft Edge WebView2 Evergreen Runtime](https://developer.microsoft.com/en-us/microsoft-edge/webview2/).
- **iOS app shows "Untrusted Developer":** Go to **Settings → General → VPN & Device Management** and trust the signing certificate.

---

## <a id="known-issues"></a>Known Issues

- **Unsigned iOS IPA & CI-signed APKs:** Distribution certificates are not stored in this repository, so `AuraMovies-iOS.ipa` must be sideloaded and Android CI builds use debug/CI signing keys.
- **LG webOS Simulator codec limits:** PC simulator (`webOS TV 26 Simulator 1.5.0`) does not decode HEVC/H.265, AC-3, or E-AC-3; auto-play automatically skips labeled HEVC streams when HEVC decoding is unavailable.
- **Browser CORS warnings on third-party poster CDNs:** `images.metahub.space` does not send `Access-Control-Allow-Origin` headers for JS color-extraction `fetch()` calls on `localhost`; `<img>` posters still render normally.
- **Some legacy webOS unit tests reference upstream strings:** A small subset of inherited test fixtures still assert `nuvio.tv` URLs or pre-optimization dimensions (`w500` vs `w342`, `1366` vs `1920`).

---

## <a id="contributing"></a>Contributing, Bug Reports & Security

- **Bug Reports:** Open an issue using the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.yml) (include platform, version, steps, and logs for crashes).
- **Feature Requests:** Use the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.yml).
- **Pull Requests:** Read [**CONTRIBUTING.md**](CONTRIBUTING.md) first before submitting PRs.
- **Security Vulnerabilities:** Please read [**SECURITY.md**](SECURITY.md) before disclosing security issues publicly.

---

## License & Credits

Licensed under the [**GNU General Public License v3.0**](LICENSE).

AuraMovies is built on and grateful to the open-source [**NuvioMedia**](https://github.com/NuvioMedia) ecosystem (`NuvioMobile`, `NuvioTV`, `NuvioDesktop`, `NuvioTVSmart`, `MPVKit`, `nuvio-libass`, `nuvio-engine`, `nuvio-usenet-engine`) as well as [mpv](https://mpv.io/), [FFmpeg](https://ffmpeg.org/), [AndroidX Media3](https://developer.android.com/media/media3), [HLS.js](https://github.com/video-dev/hls.js/), [dash.js](https://github.com/Dash-Industry-Forum/dash.js), [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/), [Coil 3](https://coil-kt.github.io/coil/), [Haze](https://github.com/chrisbanes/haze), [Ktor](https://ktor.io/), and [Sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx).

*AuraMovies is not affiliated with, endorsed by, or connected to NuvioMedia or any streaming service, studio, or media provider.*
