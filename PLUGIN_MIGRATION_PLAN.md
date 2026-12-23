# PLUGIN_MIGRATION_PLAN.md

Plan: convert both extension systems into one Plugin architecture. **Execution order is gated by `START` from the user — nothing in this plan is implemented yet.** Baseline facts below were verified live (Supabase export + code scan + stream probe), so every number in the inventories is real, not estimated.

## 0. Verified baseline (2026-12-22)

- `user_addons` 1,106 enabled / **554 distinct manifest URLs** (2 users) — exported into `EXISTING_SOURCES_INVENTORY.md` (numbered `001…554`) and `EXISTING_ADDONS_INVENTORY.md` (same 554, `001 — Name — Installed` + probe stats).
- `plugins` 8 rows / 2 repos (Yoru, Phisher). Backups: `user_addons_backup` 1,088, `plugins_backup` 36.
- Two coexisting extension systems, **not interchangeable**: Stremio add-ons = remote HTTP services (manifest.json + `/stream/…`); JS plugins = local QuickJS sandbox code. Hence the design is **record + provider adapters**, not code conversion of add-ons.
- Pinned sort bands: 0 = Cinemeta (must stay 0 or Discover/posters break), 1 = PenguPlay, 2 = Torrentio, 3 = PlavioHD, 4–10 = Meteor/TorrentsDB/Peerflix/TorrentClaw/Showbox/Torrin/BXStream, 20–24 secondary, 100 general, 500 subs/meta/ratings.
- 8 live stream providers measured against *The Matrix* (tt0133093, no debrid) — recorded in the add-ons inventory.
- Web (React) reads `user_addons` directly; **cannot** execute QuickJS scrapers → js-scraper kind is "declared-only, honestly badged" there.
- Two KMP source trees (`composeApp/`, `dasktop/composeApp/`) must stay mirrored; `NuvioTV-dev/` and `web/` where relevant. No APK/IPA builds, no GitHub pushes without explicit permission.

## 1. Target shape (single model, adapter providers)

```
PluginRecord {
  id: "stremio:<manifest_url>" | "js:<repo_url>#<scraper_key>"
  kind: stremio-addon | js-scraper
  name, manifestUrl, author, version, capabilities, permissions, dependencies, configSchema
  settings: Map<String,String>      // preserves addons.data (incl. debrid keys) verbatim
  enabled, sortOrder, pinned
  health, lastChecked, lastError
}
```

- `PluginManager` (new, commonMain `expect`/`actual`) owns records + lifecycle (install/uninstall/enable/disable/configure/update).
- Adapters: `StremioAddonProvider` (delegates to existing `AddonRepository` / `AddonHttpClient` — no behavior change), `JsScraperProvider` (delegates to existing `PluginRepository` / QuickJS runtime).
- Stream/catalog pipeline (`StreamSearchSessions`, `StreamsRepository`, `PluginProviderGroup`) switches to the unified target list behind a `unified_plugin_system` flag; default OFF until Phase 12 tests pass.
- `plugin_records` table + RPCs `sync_push_plugin_records` / `sync_pull_plugin_records` for sync v2.

Versioned manifest: `auramovies.plugin/v1` (fields: id, name, version, description, author, manifestUrl, supportedPlatforms, compatibilityVersion, capabilities, permissions, dependencies, configurationSchema).

## 2. Data migration (Phases 5/11)

- New table `plugin_records` + RPCs `sync_push_plugin_records` / `sync_pull_plugin_records`.
- **Backup first** (already exist: `user_addons_backup` 1,088; `plugins_backup` 36 — refresh before migration).
- Idempotent script: `addons` → `kind=stremio-addon` rows (dedupe by URL, preserve `name/enabled/sort_order/data→settings`), `plugins` → `kind=js-scraper` rows. Legacy tables **untouched** until Phase 12 passes; rollback = delete `plugin_records` + flip `use_unified_plugin_table` flag back.
- Migration report (`PLUGIN_MIGRATION_REPORT.md`): discovered / migrated / failed / pending / duplicates / compatibility issues.

## 3. Settings row 1 (Phase 3)

- `SettingsPage.Plugins` moved to **first row** of the root settings list in `SettingsScreen.kt` (both trees), icon `Icons.Default.Power` already assigned; existing Addons/Plugins rows become redirects into the unified screen so all current navigation + `SettingsSearch` targets keep working.
- Opening Plugins goes **directly** to the unified Plugin Manager (no intro screens).

## 4. Access code (Phase 4)

**User-selected code: `aura-web` (2026-12-22). `AURAMOVIES_001` is retired.** Server side is live and tested on Supabase:

- `public.plugin_access_codes` — code stored as **salted MD5 only (`md5('auramovies-plugin-access-v1:' || code)`); plaintext never stored**.
- `public.access_code_attempts` — per-IP counter; **5 failures → 15-minute lock** (`lock_until`).
- `public.access_grants` — grant row per authenticated user; RLS: user reads own grants.
- RPCs: `verify_access_code(p_code, p_device_hint)` → `{ok:true,reason:"granted"}` / `{ok:false,reason:"invalid_code"}` / `rate_limited` (+`retry_after_seconds`) / `missing_code`; `has_access_grant()`; `revoke_access_grant()`.
- Verified: valid `aura-web` → granted (and cleaned up); wrong code → `invalid_code` (no grant).

Client flow: Settings → Plugins → enter code → Verify (RPC) → on success the grant lands in `access_grants` → poll `has_access_grant()`. The client stores the **grant receipt, not the code**. **Only the Add action is gated; management of installed plugins is never gated.** Statuses, exactly per spec §5: Enter Access Code / Verify / Access Granted / Add / Added / Invalid Code / Verification Failed (rate-limit message with retry countdown). Web manager reads the grant via `has_access_grant()`.

## 5. UI (Phases 3/10)

- Single unified **Plugin Manager** (Premium dark, Liquid Glass, Aura branding, responsive): Installed / Available / Details / Settings / Updates / Permissions / Logs / Add-by-URL / Import / Remove.
- **Dynamic numbered lazy list** `001 — Name — Status` (Status: Installed / Added / Enabled / Disabled / Updated / Outdated / Update Available / Unhealthy / Incompatible / Declared-only). No 500 cap; loads every record on demand.
- Per-plugin health chip + one-click **Diagnostics** (live ping to source, last error, last checked).

## 6. Gate order (each phase needs user `START` + test evidence)

| Gate | Deliverable | Test evidence required | Rollback |
|---|---|---|---|
| 1 | `plugin_records` + migration script + refreshed backups | 554 stremio + 2 js rows, dry-run→run→verify counts, rollback drill | drop table + flag |
| 2 | `PluginRecord` model + `PluginManager` + adapters | existing unit tests green in both trees; zero behavior diff in stream counts | flag off |
| 3 | Settings row-1 + unified Plugin Manager UI | navigation audit (all old targets still resolve); Android/iOS/Web screenshot pass | UI-only, revert |
| 4 | Client access-code UI (Settings > Plugins, Add-gated, rate-limit aware, grant polling) — code `aura-web` live server-side; web manager reads `has_access_grant()` | Phase-4 test report | No hardcoded secret in client; wrong-code lockout honored; UI shows exact statuses from spec §5 |
| 5 | Numbered dynamic source list everywhere (app + web) | list shows all 554 installed with no cap; search + filter pass | — |
| 6 | Pipeline behind `unified_plugin_system` flag | *The Matrix* stream count ≥ per-provider baseline; Cinemeta Discover/posters still OK (sort band 0 intact); both users' sync round-trip passes | flag off → legacy pipeline |
| 7 | Web plugin manager + diagnostics | web shows records; js-scraper honestly badged; Add-by-URL works | — |
| 8 | Full test matrix + 6 docs (`PLUGIN_ARCHITECTURE/DEVELOPMENT/MIGRATION_REPORT/API_REFERENCE/SECURITY/COMPATIBILITY.md`) | per-platform reports; no mock-claimed-as-real | — |

## 7. Risks & compatibility notes

Dual-tree mirroring · tracking-addon consent preservation · Cinemeta pinning (Discover/posters) · no-op PlayStore/AppStore plugin variants · web cannot execute JS scrapers (declared-only, never mocked) · payload bloat prevented (URLs+settings only) · legacy rollback path · out-of-scope pre-existing iOS `ThemeSettingsStorage.ios.kt` compile error unless it blocks Phase 8.

**Stopped — waiting for `START`.** Created so far: this plan (updated) + `PROJECT_ANALYSIS.md`, `EXISTING_ADDONS_INVENTORY.md` (554 real rows), `EXISTING_SOURCES_INVENTORY.md` (554 real rows). Zero modifications to app code.
