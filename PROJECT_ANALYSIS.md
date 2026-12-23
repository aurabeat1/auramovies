# PROJECT ANALYSIS — AuraMovies

Generated 2026-12-22 from a full scan of the repository and the live Supabase database. No estimates; every figure below is verified.

## 1. Repository layout

| Tree | Tech | Role |
|---|---|---|
| `composeApp/` | Kotlin Multiplatform + Compose (Android full/playstore, iOS full/appstore) | Primary mobile app (user's "app") |
| `dasktop/composeApp/` | KMP + Compose Desktop (Windows/msi, Linux/deb, macOS/dmg) | Desktop app — **parallel source copies** (every app-code change must land in both) |
| `NuvioTV-dev/` | Plain Android/Gradle (TV, `full` + `playstore` flavors) | TV app; has its own `AddonManager` + `PluginManager` (QuickJS) |
| `web/` | React + Vite, deployed on Vercel (`auramovies-umber.vercel.app`) | Web app; reads `user_addons` directly via Supabase JS (no local execution of scrapers) |

Native engine: `NuvioMedia/NuvioEngine` + `MPVKit` (iOS) — `libmpv`/`libnuvio` LFS binaries. Naming constraint: keep `nuvio`/`NuvioMedia` engine symbols intact.

## 2. Extension-system architecture (the thing we are transforming)

**Two parallel systems coexist today:**

1. **Stremio add-on system** — `features/addons/`
   - `AddonManifest` / `ManagedAddon` / `AddonsUiState` models, `AddonRepository` (install/remove/move/enable/refresh + Supabase `addons`/`user_addons` sync via `sync_push_addons` RPC), `AddonHttpClient`, `AddonTransportUrls`, `AddonManifestParser`, `AddonSubtitleLoader`, `HomeCatalogAddonsOrder`.
   - Execution: **remote HTTP only** (`manifest.json` + `/stream/...`, `/catalog/...`). `StreamSearchSessions` fans out to every enabled stream addon (semaphore 16, 8 s timeout), plus built-in **media server sources** (`ServerStreamSource`) and **Usenet** source.
   - UI: `AddonsScreen` (all platforms), `AddonsSettingsPage`, TV `AddonManagerScreen`.

2. **JS plugin system** — `features/plugins/` (full builds only)
   - `PluginManifest` / `PluginScraper` models, `PluginRepository` (repo install/refresh + Supabase `plugins` via `sync_push_plugins`), QuickJS runtime (`JsRuntime`, `FetchBridge`, `UrlBridge`, `CryptoBridge`, `WasmBridge`, `DomBridge`, `HostApiRegistry`) with semaphore 10 + 60 s timeout, `PluginStorage` file cache for scraper code.
   - Live repos: **Yoru**, **Phisher** (`nuvio-providers` orgs).
   - No-op stubs exist for PlayStore iOS/Android variants (`PluginManagerStub`, `PluginRepository.android/ios` variants).
   - UI: `PluginsSettingsScreen` (full), TV `PluginScreen`.

**Key incompatibility (drives the design):** Stremio add-ons are remote services with no code; JS plugins are local executable code in a sandbox. A unified plugin model must therefore be **record + adapter**, not code conversion: `kind=stremio-addon` (HTTP adapter) and `kind=js-scraper` (QuickJS adapter).

## 3. Data & sync (live Supabase `drmrhbtdsbhydzjcbgja`)

| Table | Live state |
|---|---|
| `user_addons` | 1,106 enabled rows / 554 distinct manifest URLs (2 registered users) |
| `addons` | 2,212 rows (per-profile mirror; pinned sort bands: 0 Cinemeta, 1–10 verified stream, 20–24 secondary, 100 general, 500 subs/meta) |
| `plugins` | 8 rows / 2 distinct repos (Yoru, Phisher) |
| `user_addons_backup` / `plugins_backup` | 1,088 / 36 rows (RLS-enabled backups) |
| RPCs | `sync_push_addons`, `sync_push_plugins`, profile activity sync incl. `pullAddons`/`pullPlugins` |

Web consumes `user_addons` directly (`AccountDashboard.tsx`, `AuraWebPage.tsx`).

## 4. Settings architecture (Phase 3 target)

- Root list built in `SettingsScreen.kt` (both trees) via `SettingsPage` enum + `settingsRootContent`/`settingsSearchEntries`; content routing at `SettingsPage.Plugins -> pluginsSettingsContent()` when `AppFeaturePolicy.pluginsEnabled`, else the addons content.
- `AppFeaturePolicy` per-variant: `pluginsEnabled` true in full builds, false in PlayStore builds; `p2pEnabled` true (android-full/desktop-full/ios-full).
- **Plan:** introduce a single `SettingsPage.Plugins` as **row 1** of the root list (before all existing groups) pointing at the new unified `PluginManagerScreen`; keep every existing row reachable (existing `Addons`/`Plugins` entries redirect to the unified screen, preserving `onAddonsClick`/`onPluginsClick` behavior and `SettingsSearch` targets).

## 5. Access-code design (Phase 4)

- **Access code set to `aura-web`** (superseding the earlier proposed `AURAMOVIES_001`). Backend is **provisioned & verified live** in Supabase: `public.plugin_access_codes` stores a salted MD5 hash of `aura-web` (no plaintext in DB; pgcrypto is unavailable on this instance, so `md5('auramovies-plugin-access-v1:' || code)` with the fixed application salt is used — brute-force resistance is provided by the per-IP rate limit + lockout instead of hash cost). `public.verify_access_code(p_code, p_device_hint)` is a SECURITY DEFINER RPC: constant-time hash comparison against the active code set, per-IP attempt counter in `public.access_code_attempts` (5 failures → 15-minute lock), grant written to `public.access_grants` on success. Helper RPCs: `has_access_grant()`, `revoke_access_grant()`. Verified: `aura-web` → `{"ok":true,"reason":"granted"}`, wrong code → `{"ok":false,"reason":"invalid_code"}`. The client stores the grant (via `has_access_grant()`), never the code — no hardcoded secret in the APK.
- Gating: code verification unlocks the **Add** action in the plugin manager; management (enable/disable/remove/configure) of *already installed* plugins is **not** gated. Failures: `Invalid code`, `Verification failed` (network), `Rate limited` (locked out). Statuses: Enter → Verify → Access Granted → Add → Added / Invalid Code / Verification Failed.

## 6. Performance constraints at 500+ sources

- Manifest fetch already semaphore-limited (12) with per-addon 8 s stream timeout; discovery (`HomeCatalogAddonsOrder`) follows addon order and pins Cinemeta.
- `plugins.properties` bloat (3.8 MB) was caused by unfiltered `pullFromServer` — fixed (`eq("enabled", true)`); new `plugin_records` table stores **URLs + settings only** (scraper code stays in the existing file cache).
- Lazy init: only pinned/enabled plugins load at startup; UI uses `LazyColumn` + search/filter; no full-config loading per row (numbered list renders name/status/error only, config loads on open).

## 7. Testing surface

- Existing suites: `AddonEventsTest`, `AddonListRowsTest`, `AddonModelsTest`, `AddonRefreshJobsTest`, `AddonSyncEligibilityTest`, `AddonTransportUrlsTest`, `HomeCatalogAddonsOrderTest`, `PluginContentIdsTest`, `PluginMediaTypeTest`, `PluginPersistenceTest`, `PluginRuntimeDesktopTest`, TV `AddonManagerViewModelReorderTest`, `StreamRepositoryPluginIsolationTest` — all must stay green during migration.
- New: migration report (counts: discovered / migrated / failed / duplicates), per-plugin matrix (install, init, enable, disable, update, uninstall, API ping, stream lookup), Android/iOS/web compatibility runs. No source is reported working without a passing check.

## 8. Risks (top)

1. Parallel trees (`composeApp/` + `dasktop/` + TV + web) — drift causes CI breakage; edits must be mirrored.
2. Tracking-addon consent (`player`/`library` resources, `TrackingAddonConsentDialog`) must survive migration.
3. Cinemeta pinning (`sort_order=0`) — un-pinning breaks Discover/posters.
4. No-op plugin variants (PlayStore/AppStore) must stay no-op cleanly.
5. Web cannot run QuickJS scrapers — must show them as declared-only, never mock streams.
6. Legacy tables kept until migration verified; migration is append-only.
