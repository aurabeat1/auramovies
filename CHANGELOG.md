# Changelog

All notable changes to **AuraMovies** are documented in this file.

## [1.0.0] — 2026-12-31

**Initial Multi-Platform Release (`AuraMovies — Premium Multi-Platform Movie Experience`)**

### Added
- **Multi-Platform Release Automation** (`.github/workflows/release-multi-platform.yml`) supporting version tags (`v*`) and manual dispatches for Android Mobile, Android TV / Fire TV, Windows Desktop, iOS, LG webOS TV, and Web build verification (Linux & macOS intentionally excluded).
- **Recommendation-First Home** across Android TV and LG webOS with `Latest Releases`, `Upcoming (Theatrical / TBA)`, and dynamic hero artwork.
- **Smart Speed Diagnostic** ported from Android TV to LG webOS (`Playback → Stream Selection → Smart Speed Diagnostic`) with live bandwidth/latency checks, recommended quality tiers (`4K UHD` / `1080p` / `720p` / `480p`), and server latency ranking.
- **Cloudflare speed-test fallback** for **Advanced → Run Speed Test** when `fast.com` or the webOS plugin service is unavailable.
- **Aether Glass / GlassOS** interface option alongside the Original AuraMovies interface and 7 themes.
- **Branded Assets** — crisp zero-halo horizontal `app_logo_wordmark*.png`, seamless `#0d0d0d` `ic_splash_logo*.webp` and `splash.png`, and 72-frame animated WebP startup intro with GPU-accelerated CSS launch animations.
- Repository documentation upgrade: upgraded `README.md`, `SECURITY.md`, `CHANGELOG.md`, and updated issue templates for all supported platforms.

### Fixed
- **LG webOS version alignment:** Synced `lg tv/package.json` from `1.8.2` → `1.0.0` matching `appinfo.json` and the rest of the monorepo.
- **LG webOS QR login:** Added publishable-key fallback and `/auth/v1/settings` pre-check to eliminate redundant `422`/`400` errors when Supabase anonymous auth is disabled.
- **LG webOS playback & black-screen prevention:**
  - Skip HEVC/H.265/x265 streams automatically in `FIRST_STREAM` and `REGEX_MATCH` auto-play when the runtime cannot decode HEVC (fixing black-screen auto-play on PC simulators & non-HEVC browsers).
  - Match underscore-delimited release names (`_HEVC_`, `_x265_`) in stream codec detection.
  - One-shot `http://` → `https://` retry on startup media code 4 errors.
- **LG webOS Continue Watching default:** Changed default `continueWatchingClickAction` from `STREAM` → `DETAILS` so clicking cards opens the full movie/series Details screen.
- **LG webOS Home & Discover:** Reduced Home lag, fixed edge-to-edge layout scaling, eliminated hero logo flash, synced Discover `#discoverContextLabel` immediately on filter changes, and improved plugin diagnostic error readability (no bare `[object Object]`).
- **Cross-platform artwork loading:** Improved Home and Search poster resolution, HTTPS upgrade, and fallback chains.

### Known Limitations
- `AuraMovies-iOS.ipa` is **unsigned** and requires sideloading (AltStore, SideStore, or Sideloadly).
- CI Android APKs use debug/CI signing keys until dedicated release signing secrets are configured.
- Linux and macOS desktop builds are intentionally omitted from this release.
