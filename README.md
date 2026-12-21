# Auramovies → Auramovies Rebrand

This directory contains a **rebranded copy** of the Auramovies media app (Kotlin Multiplatform Compose project originally at C:\Users\amardeep\Desktop\Auramovies-cmp-rewrite).

## What changed

### App-owned identifiers → `auramovies` / `Auramovies`
- Package: `com.auramovies.app` → `com.auramovies.app`
- All `Auramovies*` class names → `Auramovies*` (where app-owned)
- Directories/files renamed: `com/auramovies/...` → `com/auramovies/...`
- `AuramoviesApplication.kt`, `AuramoviesNavigator.kt`, `AuramoviesTheme.kt`, etc.
- iOS resources and asset imagesets renamed accordingly

### Binary-coupled references → kept as `auramovies`/`Auramovies` (must match unmodified AARs)
- `com.nuvio.engine.*` classes from `lib-auramovies-engine-android-0.1.8.aar`
- `com.nuvio.tv.libass.*` classes from `nuvio-libass-release.aar`
- `androidx.media3.common.NuvioEngineConfig` + `nuvioMode()` method (binary baked-in)
- C cinterop-generated symbols: `NUVIO_ENGINE_*`, `nuvio_engine_*`, `nuvio_usenet_*`
- AAR filenames in `composeApp/libs/`

### External references → kept verbatim (unchanged)
- `auramovies.tv` domain and `api.auramovies.tv`
- `Auramovies` GitHub organization
- `AuramoviesTV` / `Auramovies` product names
- Release catalogs: `store.json`, `store-beta.json`
- Generated baseline-profile `.txt` files (restored verbatim from reference)

## Folder structure
- `auramovies/` — rebranded copy of the Auramovies media app
- `auramovies/AuramoviesTV-dev/` — added as requested (independent Auramovies TV client project)

## Build note
Generated baseline-profile files are restored verbatim from the reference; they regenerate on build (`./gradlew :androidApp:assembleFullDebug`). The binary AAR references remain intact so the build resolves correctly.
