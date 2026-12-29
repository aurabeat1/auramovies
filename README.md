<div align="center">

<br/>

<img src="auramovies-logo.png" alt="Aura Movies app icon" width="180" />

# AuraMovies (Aura Movies)

### Official AuraMovies GitHub Repository — Open Source Movie and TV Discovery App

*The **AuraMovies Open Source Project** unites cross-platform movie and TV discovery, TMDB metadata, addons, and 4K HDR playback across **AuraMovies Android and iOS**, Android TV / Fire TV, Desktop, LG webOS, and Web.*

**Official Website:** https://auramovies.xo.je/ · **GitHub:** https://github.com/aurabeat1/auramovies

<br/>

[![Latest release](https://img.shields.io/github/v/release/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/releases)
[![Stars](https://img.shields.io/github/stars/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/stargazers)
[![Forks](https://img.shields.io/github/forks/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/network/members)
[![Issues](https://img.shields.io/github/issues/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/issues)
[![CI](https://img.shields.io/github/actions/workflow/status/aurabeat1/auramovies/build-all-platforms.yml?style=for-the-badge&labelColor=0d1117&label=CI)](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml)
[![License](https://img.shields.io/github/license/aurabeat1/auramovies?style=for-the-badge&labelColor=0d1117)](https://github.com/aurabeat1/auramovies/blob/main/LICENSE)

<br/>

[**Download**](#download) · [**Features**](#features) · [**Endpoints**](#endpoints) · [**Architecture**](#architecture) · [**Building**](#building) · [**Fork & Credits**](#fork--upstream-credits) · [**Disclaimer**](#disclaimer)

</div>

<br/>

> [!IMPORTANT]
> **Aura Movies** is an independent open-source fork based on the [**NuvioMedia**](https://github.com/NuvioMedia) projects (`NuvioMobile`, `NuvioTV`, `NuvioDesktop`, and `NuvioTVSmart`). Aura Movies is **not** affiliated with, endorsed by, or connected to NuvioMedia or any streaming service, and does **not** host, provide, or distribute media content.

---

<div align="center">

<img src="auramovies-banner.png" alt="Aura Movies banner" width="100%" />

<h1><a id="features"></a>Features</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback & Video Engines
- **Dual native playback** — **ExoPlayer (Media3)** on Android/TV and **libmpv / MPVKit** on Android, iOS, and Desktop.
- **4K HDR, HDR10+ & Dolby Vision** — hardware decoding via VideoToolbox, D3D11VA, NVDEC/VAAPI, and MediaCodec, with DV7→HEVC mapping option.
- **Fast-start caching & recovery** — low-latency startup, seekable RAM cache, `framedrop=vo`, auto-threaded decoding, and HTTP 408/429/5xx auto-reconnect.
- **Tunable buffer engine** — custom min/max buffer, initial playback wait, rebuffer threshold, and back-buffer limits.
- **VOD cache & offline downloads** — save media for offline viewing with Live Activity / Downloads Widget support on iOS.
- **Picture-in-Picture & background audio** — system Now Playing, lock-screen controls, and foreground media sessions.
- **Frame-rate matching & aspect ratio** — smooth cinema cadence and flexible zoom/crop modes.
- **External player launch** — hand off streams to third-party players anytime.

#### Audio & Subtitles
- **Styled ASS / SSA subtitles** — atlas-based **libass** rendering, custom fonts, size/offset/bold styling, HDR text color, and RTL shaping.
- **External & sidecar subtitles** — OpenSubtitles hash matching, cached subtitle loading, and web `.srt`/`.vtt` upload.
- **Audio controls** — volume amplification boost, night mode, skip silence, stereo/surround downmix, LFE level, and tunneled playback.
- **Per-device audio delay** — remembers sync offsets separately per speaker or Bluetooth device.
- **Audio auto-sync** — powered by **Sherpa-onnx** for automatic subtitle & audio alignment.
- **Spatial Audio Engine setting** — unified **Standard**, **OpenJOC (Atmos Spatial)**, and **AetherEngine (Apple)** option across all platforms.
- **Preferred & secondary languages** — smart audio and subtitle track selection (including forced subtitles).

#### Sources, Addons & Streaming
- **Stremio-compatible addons** — stream, catalog, metadata, and subtitle addons with custom ordering and enable/disable toggles.
- **Unified plugin system** — extensible scraper repositories and grouped stream presentation.
- **Direct Debrid integration** — instant debrid resolution, link caching, and stream badge formatting.
- **Built-in P2P & Usenet engines** — cross-platform torrent (`nuvio-engine`) and Usenet (`nuvio-usenet-engine`) streaming with live stats.
- **Media servers** — **Plex** and **Silo** artwork, streaming, and user-state integration.
- **Smart auto-play & fallback** — binge-group matching, filename/infoHash matching, regex presets, parallel server probing with hang protection, and automatic source fallback.
- **Stream badges & filtering** — filter by addon, quality (`4K`, `1080p`, `720p`, `480p`), HDR/DV, codec, and audio format.

    </td>
    <td width="50%" valign="top">

#### Discovery, Library & Experience
- **Rich Home & Hero carousel** — dynamic artwork backdrops, ratings badges, inline logos, and trailer previews.
- **Custom Collections & Catalogs** — reorder catalogs, browse folders, discover filters, and "See All" virtualized grids.
- **Release Calendar** — track upcoming episodes and movie releases.
- **Global Search & Cast Details** — search across addons/TMDB, explore actor filmographies, and "More Like This" recommendations.
- **Episode Shuffle** — instant random episode picker for series.
- **Continue Watching & Next Episode** — smart resume prompts, up-next overlay, skip intro/recap, and post-play recommendations.
- **Custom Posters & Artwork** — user-configured custom poster overrides with automatic fallback.
- **Modern frosted-glass UI** — tuned Haze blur, AMOLED mode, and 7 themes (`Original`, `Gold`, `Jade`, `Rose Gold`, `Arctic Blue`, `Graphite`, `AMOLED`).
- **Full-width TV & Controller UI** — D-pad / remote navigation on Android TV, Fire TV, LG webOS, and gamepad support on Desktop.
- **Notifications** — new episode and release reminders.

#### Accounts, Sync & Social
- **Watch Party** — synchronized group watching with in-player party panel and chat.
- **Multi-profile support** — switchable profiles with custom avatars, colors, and PIN protection.
- **Cloud sync & Auth** — Supabase-backed account sync across settings, addons, library, and watch progress.
- **Trakt, SIMKL & MDBList** — two-way scrobbling, watched history, library sync, ratings, and comments.
- **TMDB enrichment** — localized metadata, credits, logos, stills, and trailers.
- **QR & code device pairing** — fast sign-in for Android TV, Fire TV, and LG webOS via web companion pages.
- **Discord Rich Presence** — live watching status on Desktop.
- **Membership & in-app updater** — supporter badges/wordmarks and built-in release update checker (Android/TV/webOS).

#### Aura Movies Performance & Platform Polish
- **Low-RAM Fire TV Stick tuned** — `Semaphore(4)` addon manifest throttling and RAM-aware image concurrency/decoding (measured **-79% Java heap**, **8.8× faster** median frame time on a 922 MB Fire TV Stick).
- **High-speed poster loading** — `CacheStrategy.DEFAULT` disk caching, raised OkHttp concurrency (`48`/`24`), fast-fail timeouts, `Precision.INEXACT`, and `w342` TMDB poster sizing on webOS.
- **60fps blur optimization** — lowered full-screen Haze and CSS `backdrop-filter` overhead across Android, iOS, Desktop, TV, and LG webOS.
- **Full-width transparent branding** — crisp neon TV+play wordmark and theme-matched splash animations.
- **Web companion player** — React + Vite browser player powered by **HLS.js** with auto-recovery and `.srt`/`.vtt` subtitle upload.

    </td>
  </tr>
</table>

</div>

---

<div align="center">

<h1><a id="download"></a>Download</h1>

Download prebuilt packages from [**Releases**](https://github.com/aurabeat1/auramovies/releases) or [**GitHub Actions Artifacts**](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml):

<table>
  <tr>
    <th align="left">Platform</th>
    <th align="left">Artifact</th>
    <th align="left">Playback Engine</th>
    <th align="left">Status</th>
  </tr>
  <tr>
    <td><strong>Android Mobile</strong></td>
    <td><code>.apk</code> (Full)</td>
    <td>ExoPlayer (Media3) &amp; libmpv</td>
    <td>Active</td>
  </tr>
  <tr>
    <td><strong>Android TV / Fire TV</strong></td>
    <td><code>.apk</code> (<code>armeabi-v7a</code>, <code>arm64-v8a</code>)</td>
    <td>ExoPlayer (Media3) &amp; libmpv</td>
    <td>Active (R8 Release)</td>
  </tr>
  <tr>
    <td><strong>iOS</strong></td>
    <td>Unsigned <code>.ipa</code></td>
    <td>MPVKit (MoltenVK + VideoToolbox)</td>
    <td>Active</td>
  </tr>
  <tr>
    <td><strong>Windows</strong></td>
    <td><code>.msi</code></td>
    <td>libmpv (D3D11VA) + WebView2</td>
    <td>Active</td>
  </tr>
  <tr>
    <td><strong>macOS</strong></td>
    <td><code>.dmg</code> (arm64)</td>
    <td>libmpv (VideoToolbox) + WKWebView</td>
    <td>Active</td>
  </tr>
  <tr>
    <td><strong>Linux</strong></td>
    <td><code>.deb</code></td>
    <td>libmpv (EGL / Vulkan) + WebKitGTK</td>
    <td>Active</td>
  </tr>
  <tr>
    <td><strong>LG webOS TV</strong></td>
    <td><code>.ipk</code></td>
    <td>AVPlay &amp; HLS.js</td>
    <td>Active</td>
  </tr>
  <tr>
    <td><strong>Web</strong></td>
    <td>Vite / React SPA</td>
    <td>HTML5 Video &amp; HLS.js</td>
    <td>Active</td>
  </tr>
</table>

<p><em>Android / Fire TV sideloading requires enabling "Install unknown apps" or installing via <code>adb install</code>.</em></p>

</div>

---

## <a id="endpoints"></a>Endpoints & Companion Links

| Service | Endpoint / URL | Purpose |
|---|---|---|
| **Web App & Player** | https://auramovies.xo.je/ | Official AuraWeb streaming & account portal |
| **TV Login Pairing** | https://auramovies.xo.je/tv-login | Pair Android TV / Fire TV / LG webOS |
| **Device Link** | https://auramovies.xo.je/link | Link mobile & desktop devices |
| **Supporters** | https://auramovies.xo.je/#supporters | Support & project updates |
| **Vercel Mirror** | https://auramovies-umber.vercel.app/ | Secondary hosting mirror |
| **GitHub Releases** | https://github.com/aurabeat1/auramovies/releases | Official release downloads |
| **GitHub Actions CI** | https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml | All-platform build artifacts |
| **Issue Tracker** | https://github.com/aurabeat1/auramovies/issues | Bug reports & feature requests |

---

## <a id="architecture"></a>Project Structure

```text
auramovies/
├── androidApp/        # Android mobile application entry point
├── composeApp/        # Shared Kotlin Multiplatform UI & core (Android + iOS)
├── iosApp/            # SwiftUI host, PiP, Now Playing & MPVKit bridge
├── dasktop/           # Desktop Compose Multiplatform app (Windows, macOS, Linux)
├── NuvioTV-dev/       # Android TV & Fire TV application (R8-optimized)
├── lg tv/             # LG webOS TV app & local playback buffer service
├── web/               # React + Vite web player & device pairing companion
├── baselineprofile/   # Startup/runtime baseline profile generation
└── .github/workflows/ # Unified multi-platform CI/CD pipelines
```

## <a id="building"></a>Building

### Android Mobile
```bash
./gradlew :androidApp:assembleFullDebug
```

### Android TV / Fire TV (Release)
```bash
cd NuvioTV-dev
./gradlew :app:assembleFullRelease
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

### All Platforms via GitHub Actions
Run **Build All Platforms (Mobile, TV, Desktop, iOS)** in the [**Actions**](https://github.com/aurabeat1/auramovies/actions/workflows/build-all-platforms.yml) tab and choose `all`, `android-mobile`, `android-tv`, `desktop-windows`, `desktop-linux`, `desktop-macos`, `ios`, or `webos`.

---

## <a id="fork--upstream-credits"></a>Fork & Upstream Credits

Aura Movies is proudly forked from and built on the work of the [**NuvioMedia**](https://github.com/NuvioMedia) open-source ecosystem and upstream contributors:

| Upstream Project | Repository | Role in Aura Movies |
|---|---|---|
| **NuvioMobile** | [NuvioMedia/NuvioMobile](https://github.com/NuvioMedia/NuvioMobile) | Base for Android & iOS Compose Multiplatform app |
| **NuvioTV** | [NuvioMedia/NuvioTV](https://github.com/NuvioMedia/NuvioTV) | Base for Android TV & Fire TV app |
| **NuvioDesktop** | [NuvioMedia/NuvioDesktop](https://github.com/NuvioMedia/NuvioDesktop) | Base for Windows, macOS & Linux desktop app |
| **NuvioTVSmart** | [NuvioMedia/NuvioTVSmart](https://github.com/NuvioMedia/NuvioTVSmart) | Base for LG webOS & Samsung Tizen TV app |
| **MPVKit** | [NuvioMedia/MPVKit](https://github.com/NuvioMedia/MPVKit) | `libmpv` framework for Apple platforms |
| **nuvio-libass** | [NuvioMedia/nuvio-libass](https://github.com/NuvioMedia/nuvio-libass) | Atlas-based libass subtitle rendering for ExoPlayer |
| **nuvio-engine** | [NuvioMedia/nuvio-engine](https://github.com/NuvioMedia/nuvio-engine) | Cross-platform torrent streaming engine |
| **nuvio-usenet-engine** | [NuvioMedia/nuvio-usenet-engine](https://github.com/NuvioMedia/nuvio-usenet-engine) | Cross-platform Usenet streaming engine |

### Additional Open-Source Technologies
- **Playback & Media:** [mpv](https://mpv.io/), [FFmpeg](https://ffmpeg.org/), [AndroidX Media3 / ExoPlayer](https://developer.android.com/media/media3), [HLS.js](https://github.com/video-dev/hls.js/), [dash.js](https://github.com/Dash-Industry-Forum/dash.js)
- **Spatial Audio References:** [OpenJOC](https://github.com/chyinan/OpenJOC) (E-AC-3 JOC Atmos decoder), [AetherEngine](https://github.com/superuser404notfound/AetherEngine) (Apple media engine)
- **UI, Networking & ML:** [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/), [Coil 3](https://coil-kt.github.io/coil/), [Haze](https://github.com/chrisbanes/haze), [Ktor](https://ktor.io/), [Sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)

---

<div align="center">

<h1><a id="contributing"></a>Contributing</h1>

Contributions, bug reports, and performance PRs are welcome! Please read [**CONTRIBUTING.md**](CONTRIBUTING.md) before opening a pull request.

<br/>

## <a id="disclaimer"></a>License & Disclaimer

This project is open-source software licensed under the [**GPL-3.0 License**](LICENSE), preserving upstream open-source attribution and licensing.

Aura Movies is **not** affiliated with, endorsed by, or connected to NuvioMedia, any streaming service, studio, addon developer, or media provider. Users are solely responsible for the sources and addons they configure.

</div>
