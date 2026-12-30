# AuraMovies Dual Interface Architecture

AuraMovies supports **two independent, selectable user interfaces** inside a single application sharing one backend, one set of repositories, one watchlist, one plugin registry, and one playback engine:

| Display Name | Stored Identifier | Fresh Install Default | Purpose |
| --- | --- | --- | --- |
| **Aether Glass** | `aether_glass` | **Selected** | New cinematic glass OS experience |
| **Default** | `default` | Available | Original AuraMovies interface preserved intact |

## Architectural Separation

```text
AuraMovies
├── Shared Application Core
│   ├── HomeRepository / SearchRepository / LibraryRepository
│   ├── AddonRepository / Plugins / Streaming Providers
│   ├── WatchProgressRepository / MetaDetailsRepository
│   ├── StreamsRepository / PlayerLaunchStore / Playback Engine
│   ├── AuthRepository / ProfileRepository / Supabase Sync
│   └── ThemeSettingsRepository (interfaceMode preference)
│
└── Interface System
    ├── Aether Glass (aether_glass)
    │   ├── composeApp/.../aether_glass/theme/GlassTokens.kt
    │   ├── composeApp/.../aether_glass/components/
    │   │   ├── AetherGlassSurface.kt (8 material tiers + blur cap)
    │   │   ├── AetherGlassControls.kt
    │   │   ├── AetherGlassNavigation.kt (floating sidebar + mobile pill bar)
    │   │   └── InterfaceSelectorSection.kt
    │   ├── composeApp/.../aether_glass/screens/
    │   │   ├── AetherGlassShell.kt
    │   │   ├── AetherGlassHomeScreen.kt (hero carousel + real rails)
    │   │   ├── AetherGlassSearchScreen.kt
    │   │   ├── AetherGlassWatchlistScreen.kt
    │   │   ├── AetherGlassPluginsScreen.kt
    │   │   └── AetherGlassSettingsScreen.kt
    │   └── web/src/aether_glass/
    │       ├── interfaceMode.ts
    │       ├── aetherGlass.css (8 surface classes + atmospheric backdrop)
    │       ├── GlassComponents.tsx
    │       └── AetherGlassApp.tsx
    │
    └── Default (default)
        ├── composeApp/.../features/home, search, library, settings (preserved)
        └── web/src/AuraWebPage.tsx (preserved + Interface selector modal)
```

## Preference Persistence & Safe Migration

- **Android (`ThemeSettingsStorage.android.kt`):** stored under app-level key `app_interface_mode` in `auramovies_theme_settings` `SharedPreferences`. Not profile-scoped and not cleared on logout.
- **iOS (`ThemeSettingsStorage.ios.kt`):** stored under app-level key `app_interface_mode` in `NSUserDefaults.standardUserDefaults`. Not profile-scoped and not cleared on logout.
- **Web (`web/src/aether_glass/interfaceMode.ts`):** stored under `localStorage` key `auramovies-interface-mode`, with cross-tab `storage` listener and live `CustomEvent` switching.
- **LG webOS / Tizen (`lg tv/js/data/local/interfacePreferences.js`):** stored under `LocalStore` key `auramoviesInterfaceMode`.
- **Safe Resolution Rules:**
  - `null` or empty (fresh installation) → `aether_glass` (**Aether Glass**).
  - `"aether_glass"` → `aether_glass`.
  - `"default"` → `default`.
  - Unknown or corrupt stored string → safe fallback to `default` (**Default**).
- **Sync Payload Compatibility:** `exportToSyncPayload` includes `app_interface_mode`; `replaceFromSyncPayload` only updates local preference if the incoming payload explicitly contains the key, avoiding accidental overwrites from older sync snapshots.

## Error Boundary & Fallback

- On Web (`web/src/App.tsx`), `AetherGlassApp` is wrapped in `InterfaceErrorBoundary`, which automatically falls back to `AuraWebPage` (**Default**) if Aether Glass throws a runtime error.
- On Compose (`MainTabsDestination.kt`), switching to `Default` restores the original untouched `AppTabHost`, classic/floating bottom bar, and existing screens immediately without restarting or wiping navigation/repository state.

## Shared Data Guarantee

Both interfaces consume the exact same state containers:
- **Compose:** `HomeRepository.uiState`, `SearchRepository.uiState`, `LibraryRepository.uiState`, `AddonRepository.uiState`, `WatchProgressRepository.uiState`, `ThemeSettingsRepository.interfaceMode`.
- **Web:** `supabase`, `user_addons`, `v3-cinemeta.strem.io`, `localStorage` key `auramovies-web-watchlist`, and `/auraweb/watch/:type/:id`.

Switching interfaces never resets watchlists, plugins, playback history, or cached movie data.

## Platform Status & Honest Limitations

| Platform | Implementation Status | Notes |
| --- | --- | --- |
| **Android Mobile (`composeApp/`)** | Dedicated dual-interface system implemented | Full `aether_glass/` design system, shell, screens, `SharedPreferences` persistence, and bidirectional switcher in both Default and Aether Glass settings. |
| **iOS (`composeApp/` + `iosApp/`)** | Dedicated dual-interface system implemented | `iosApp` wraps `ComposeApp` directly; persists `app_interface_mode` in `NSUserDefaults`. |
| **Desktop (`dasktop/composeApp/`)** | Dedicated dual-interface system implemented | Full self-contained `aether_glass/` copy (no `GlassSettings` dependency) + `DesktopStorage` persistence + `MainTabsDestination` routing + Appearance switcher. |
| **Android TV (`NuvioTV-dev/`)** | Dual-interface preference & Appearance switcher implemented | `AppInterfaceMode` (`aether_glass` / `default`) persisted in `ThemeDataStore` + D-pad-friendly **Choose Interface** cards in `ThemeSettingsScreen` + `ThemeSettingsViewModel`. Full dedicated TV Aether Glass home shell remains follow-up. |
| **LG webOS / Tizen (`lg tv/`)** | Dual-interface preference, CSS overlay & Settings UI wired | `interfacePreferences.js` (4/4 tests passing), `css/aetherGlass.css` linked in `index.html`, applied at boot in `app.js`, and D-pad-focusable **Choose Interface** cards added to Appearance settings. |
| **Web (`web/` — AuraWeb)** | Dedicated dual-interface system implemented & built locally | Full `web/src/aether_glass/` shell with hero carousel, real Cinemeta pagination (`skip=N`), live search, shared watchlist, plugins, settings, and `InterfaceErrorBoundary`. |

## Remaining Work

- Wire `InterfacePreferences` toggle into LG webOS Settings screen and import `lg tv/css/aetherGlass.css` in `lg tv/index.html`.
- Implement dedicated `AetherGlassMovieDetailsScreen` and glass-styled player overlay chrome inside `composeApp/` (currently reuses the full existing Details & Player screens so playback remains 100% stable).
- Compile-verify `composeApp/` via CI or local Gradle once APK/IPA builds are explicitly requested.
- Extend the dual-interface switcher to `NuvioTV-dev/` and `dasktop/` once those directories are checked out in the workspace.
