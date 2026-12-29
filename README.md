<div align="center">

<br/>
<br/>

<img src="auramovies-logo.png" alt="Aura Movies app icon" width="180" />

# Aura Movies

### Aesthetic Cross-Platform Streaming & Media Player

<br/>

[![Latest release](https://img.shields.io/github/v/release/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/releases)
[![License](https://img.shields.io/github/license/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/blob/main/LICENSE)
[![Downloads](https://img.shields.io/github/downloads/aurabeat1/auramovies/total?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/aurabeat1/auramovies/build-all-platforms.yml?style=for-the-badge&labelColor=0d1117&label=CI)](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml)

<br/>

[**Download**](#download) · [**Features**](#features) · [**Platforms**](#platforms) · [**Building**](#building) · [**Contributing**](#contributing) · [**Disclaimer**](#disclaimer)

</div>

<br/>

> [!IMPORTANT]
> Aura Movies does not host, provide, or distribute any media content. Users connect their own addons, media servers, and playback sources. Use it at your own discretion.

---

<div align="center">

<img src="auramovies-banner.png" alt="Aura Movies banner" width="100%" />

<h1><a id="features"></a>Features</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback
- **Dual native engines** — **ExoPlayer (Media3)** on Android/TV and **libmpv / MPVKit** across Android, iOS, and Desktop.
- **4K HDR & Dolby Vision** — hardware-accelerated decoding via VideoToolbox, D3D11VA, NVDEC/VAAPI, and MediaCodec.
- **Fast-start caching** — low-latency startup, seekable RAM buffer, frame drop protection, and automatic HTTP reconnect.
- **Styled ASS / SSA subtitles** — built-in libass rendering with custom font sizing, RTL support, and external subtitle sync.
- **Smart auto-play & fallback** — binge-group matching, parallel server probing, and automatic stream switching.
- **Audio options** — amplification boost, night mode, downmix controls, and a new **Spatial Audio Engine** setting (`Standard`, `OpenJOC`, `AetherEngine`).
- **Offline downloads & VOD cache** — play local files and cached streams smoothly.
- **Picture-in-Picture & background sessions** — system Now Playing integration on mobile and desktop.

#### Connectivity & Sync
- **Addon & plugin support** — connect stream, metadata, and subtitle addons across devices.
- **Media server integration** — Plex and Silo artwork/library support.
- **Cloud sync & profiles** — multi-profile switching with PIN protection and synced settings/history.
- **Watch progress & tracking** — Trakt, SIMKL, and MDBList integration with resume prompts.
- **TV & device pairing** — fast QR / code login via web companion pages.

    </td>
    <td width="50%" valign="top">

#### Experience
- **Modern frosted-glass UI** — tuned translucent Haze surfaces, smooth 60fps scrolling, and custom themes (`Gold`, `Jade`, `Rose Gold`, `Arctic Blue`, `Graphite`, `AMOLED`).
- **Full-width TV interface** — D-pad / remote-optimized layouts for Android TV, Fire TV, and LG webOS TV.
- **Fast poster loading** — aggressive disk & memory caching, high-concurrency image fetching, and right-sized TMDB artwork.
- **Low-RAM tuned** — throttled background manifest fetching and RAM-aware image decoding for 1 GB TV sticks.
- **Animated splash & branding** — crisp theme-matched neon wordmarks and launch animations.
- **Web companion** — browse and stream browser-ready sources via **HLS.js** directly in the browser.

#### Controls & Tweaks
- **Custom buffer settings** — tune min/max buffer, initial playback wait, and back-buffer limits.
- **Playback speed & chapters** — adjustable playback rate, skip intro/recap, and next-episode prompts.
- **Per-device audio delay** — remembers sync offsets across speakers and Bluetooth headphones.
- **Auto-sync audio tools** — powered by Sherpa-onnx for accurate subtitle/audio alignment.
- **Decoder priority controls** — switch between hardware-only, prefer-device, and software fallback.
- **External player launch** — hand off streams to third-party players whenever you prefer.

    </td>
  </tr>
</table>

</div>

---

<div align="center">

<h1><a id="download"></a>Download</h1>

Grab the latest builds from the [**Releases**](https://github.com/aurabeat1/auramovies/releases) page or the [**Build All Platforms**](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml) workflow artifacts:

<table>
  <tr>
    <th align="left">Platform</th>
    <th align="left">Package</th>
    <th align="left">Engine</th>
  </tr>
  <tr>
    <td><strong>Android Mobile</strong></td>
    <td><code>.apk</code> (Full Debug / Release)</td>
    <td>ExoPlayer (Media3) &amp; libmpv</td>
  </tr>
  <tr>
    <td><strong>Android TV / Fire TV</strong></td>
    <td><code>.apk</code> (<code>armeabi-v7a</code>, <code>arm64-v8a</code>)</td>
    <td>ExoPlayer (Media3) &amp; libmpv</td>
  </tr>
  <tr>
    <td><strong>iOS</strong></td>
    <td>Unsigned <code>.ipa</code> (Debug / Release)</td>
    <td>MPVKit (MoltenVK + VideoToolbox)</td>
  </tr>
  <tr>
    <td><strong>Windows</strong></td>
    <td><code>.msi</code> installer</td>
    <td>libmpv (D3D11VA) + WebView2</td>
  </tr>
  <tr>
    <td><strong>macOS</strong></td>
    <td><code>.dmg</code> (Apple Silicon)</td>
    <td>libmpv (VideoToolbox) + WKWebView</td>
  </tr>
  <tr>
    <td><strong>Linux</strong></td>
    <td><code>.deb</code> package</td>
    <td>libmpv (EGL / Vulkan) + WebKitGTK</td>
  </tr>
  <tr>
    <td><strong>LG webOS TV</strong></td>
    <td><code>.ipk</code> package</td>
    <td>AVPlay &amp; HLS.js</td>
  </tr>
  <tr>
    <td><strong>Web</strong></td>
    <td>Vite / React app (<code>web/</code>)</td>
    <td>HTML5 Video &amp; HLS.js</td>
  </tr>
</table>

<p><em>Sideloading on Android / Fire TV requires enabling "Install unknown apps" or installing via <code>adb install</code>.</em></p>

</div>

---

## <a id="platforms"></a>Project Structure

```text
auramovies/
├── androidApp/     # Android mobile entry point
├── composeApp/     # Shared Kotlin Multiplatform UI & core (Android + iOS)
├── iosApp/         # SwiftUI wrapper & MPVKit player bridge
├── dasktop/        # Desktop Compose Multiplatform app (Windows, macOS, Linux)
├── NuvioTV-dev/    # Android TV / Fire TV app
├── lg tv/          # LG webOS TV app
└── web/            # React + Vite web player & device-link companion
```

## <a id="building"></a>Building

### Android Mobile
```bash
./gradlew :androidApp:assembleFullDebug
```

### Web Player
```bash
cd web
npm install
npm run build
```

### LG webOS TV
```bash
cd "lg tv"
npm ci
npm run package:webos
```

### All Platforms (GitHub Actions)
Trigger **Build All Platforms (Mobile, TV, Desktop, iOS)** from the [**Actions**](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml) tab and choose `all` or any individual target.

---

<div align="center">

<h1><a id="contributing"></a>Contributing</h1>

Contributions, bug reports, and performance PRs are always welcome! Please review our [**Contributing Guide**](CONTRIBUTING.md) before opening a pull request.

### Built With

Jetpack Compose Multiplatform · Media3 / ExoPlayer · MPVKit / libmpv · Sherpa-onnx · HLS.js · Coil 3 · Haze · Ktor

<br/>

## <a id="disclaimer"></a>License & Disclaimer

Aura Movies is open-source software licensed under the [**GPL-3.0 License**](LICENSE).

Aura Movies is **not** affiliated with, endorsed by, or connected to any streaming service, studio, addon provider, or media platform. Users are solely responsible for the sources and addons they configure.

</div>
