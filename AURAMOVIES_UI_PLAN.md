# AuraMovies — Premium UI Master Plan (Compose Multiplatform)

> Platform note: this repository is **Kotlin Multiplatform + Compose Multiplatform**
> (922 source files in `commonMain`), not Flutter. The original prompt's Flutter stack
> (Riverpod, GoRouter, Dio, cached_network_image) is translated as follows:

| Prompt asked for | This repo already uses |
|---|---|
| Riverpod | Kotlin `StateFlow` + `ViewModel`/repository pattern (`collectAsStateWithLifecycle`) |
| GoRouter | `androidx-navigation3` (`AuramoviesNavigator`, `Routes`) |
| Dio | Ktor client |
| cached_network_image | Coil 3 (`AsyncImage`) |
| flutter_animate | Compose animations + Haze (blur) |
| shared_preferences | `core/storage` platform storage + `core/sync` |

All 45 screens map onto existing feature modules; new work is design-system and
restyle work, not a greenfield rewrite.

---

## 1. Design System

### 1.1 Colour palette (spec → implementation)

Spec targets a deep cinematic dark scheme. The repo's default theme is a purple
gradient (`0xB75AFF → 0xEC70A9 → 0xFFB37A`, `CustomThemeColors.kt`). We extend,
not replace, the existing 13-theme system (`AppTheme.kt`):

```
Base surfaces (always dark, independent of accent):
  background        #08090D   (spec deep black)
  backgroundElevated #10121B  (spec dark navy)
  surfaceCard       #181B27   (spec secondary surface)

Accent set (spec):
  electricPurple    #8957FF   ← becomes new "VIOLET" accent default
  violet            #A16BFF
  blue              #448AFF
  cyan              #55D6FF

Text:
  primary   #FFFFFF
  secondary #A7A9B5
  muted     #747987
```

The six requested accent themes (Purple, Blue, Red, Emerald, Orange, Pink) map onto
the existing `AppTheme` enum (add `ORANGE`, keep existing ROSE/CRIMSON/EMERALD/OCEAN
as the Red/Pink/Orange/Emerald analogues — no duplicates; the Appearance page exposes
the spec's six names). `ThemeColorPalette` (via `CustomThemeColors.toColorPalette()`)
derives tints from the accent, so new accents need only hex entries +
`values/*.xml` string resources.

### 1.2 Typography

- One typeface family throughout (existing Google Fonts / system font in
  `composeResources/font`), three weights: 500 (UI labels), 600 (titles), 700 (hero).
- Scale (sp, phone): Hero title 28–32 / Section title 17–18 medium / Card title 13 /
  Meta 12 / Muted caption 11. Tablet: 110% on `large` window class.
- Letter-spacing: 0 on titles, +2% on section headers (uppercase, `#A7A9B5`).

### 1.3 Spacing & shape

- Base unit 4dp. Section vertical gap 20dp, row content horizontal padding 16dp.
- Card corner radius: existing `rememberPosterCardStyleUiState` already drives
  poster radius — extend the style enum with `LiquidGlass` appearance.
- Elevation: shadow-free "depth" via the existing `CardDepthEffect`/`CardDepthStyle`
  system (edge highlight `SurfaceEdge` in `Gradients.kt`), not Material elevation.

### 1.4 Motion

- Hero image / shared poster transitions already exist
  (`PosterNavigationTransition`, `CastSharedTransition`, `HeroStretchOverscroll`)
  — keep, and add `Haze` fade on glass surfaces.
- Press: 16ms scale 0.98 on cards via `posterCardClickable` (already present).
- Shimmer: reuse `HomeSkeletonLoading`/`SkeletonPoster` pattern across all
  data-driven screens.

---

## 2. Liquid Glass Component Library

Haze (`dev.chrisbanes.haze`) is already a dependency and drives
`FloatingNavigationBar`. We formalize it into a `core/ui/glass/` package:

| Spec component | Compose implementation |
|---|---|
| GlassContainer | `HazeContainer` + `hazeState` + 12–16% white border + corner radius 24 |
| GlassNavigationBar | existing `FloatingNavigationBar` (extend w/ transparency/size settings) |
| GlassButton | `AuramoviesCardDepthSurface` + haze tint, 2 variants (primary/accent, ghost) |
| GlassCard | GlassContainer + `AsyncImage` background + gradient scrim (`auramoviesOverlayGradientBrush`) |
| GlassBottomSheet | `BottomSheet.kt` / `NativeBottomSheet` restyled with glass container |
| GlassDialog | `Dialog.kt` restyled (glass container, 20dp radius) |
| GlassTabBar | `NavigationBarPreview`-style segmented capsule (for player/season tabs) |
| GlassSearchBar | `SearchScreen` input restyled: capsule glass, 40dp height |
| GlassIconButton | circle 40dp, 10% white fill on press, glass on scroll |
| GlassPlayerControls | top/bottom control bars in `PlayerScreenRuntimeUi` with Haze scrim |
| GlassSlider | custom `Slider` w/ accent thumb glow + Haze track (video quality/audio pickers) |

Three appearance styles, one `GlassAppearance` setting (new, in
`AppearanceSettingsPage` + `LayoutSettingsPage` storage):

1. **Premium Liquid Glass** — full Haze blur (blur radius 40), 14% white border,
   animated edge highlight (1% sine shimmer on the `SurfaceEdge` brush).
2. **Clean Modern** — Haze blur 24, no border shimmer, solid 8% white fill.
3. **Classic Solid** — Haze disabled, `surfaceCard` solid fill.

Perf guard: single shared `HazeState` per screen (one blur source), Haze target =
content behind the glass only, disabled on devices with `lowEnd` flag
(platform capability check in `Platform.kt`). Blur radius scales: Premium 40 /
Clean 24 / Solid 0.

---

## 3. Navigation

`AppScreenTab` = Home, Search, Library, Settings. Spec asks Home, Trending, Search,
Library, Settings.

- **Trending** becomes a first-class tab backed by an existing catalog definition
  (`HomeCatalogDefinitions` — "trending" rows already render on Home). Implementation:
  add `Trending` to `AppScreenTab`, `NativeNavigationTab`, and
  `MainTabsDestination`; Trending tab shows the `CatalogScreen` pre-scoped to
  trending/top-10 sections instead of Home's mixed dashboard.
- Customization (new `NavigationBarSettingsSheet` extension + storage in
  `LibraryDisplaySettingsStorage` pattern):
  - show/hide floating nav → `NavigationBarStyle` (existing `NavBarStyle.kt`)
  - item add/remove/reorder → `AuramoviesReorderableList` (exists) driven by a
    persisted `List<NavItem>` (Ktor-independent, plain storage key)
  - icon style, labels on/off, floating vs. docked, transparency %, size —
    new keys in settings storage, applied in `FloatingNavigationBar`
    (`compactSize`, `glowEnabled` already exist; add `transparency`, `labelVisible`)
  - when hidden: drawer handle (swipe from edge) opens the same nav items as a
    `GlassBottomSheet` menu.
- All nav prefs persisted with the existing storage abstraction; no new deps.

---

## 4. Screen Map — all 45 screens

Legend: **R** = restyle existing (target files named), **N** = new screen file,
**M** = mostly done, small polish.

### Discovery
| # | Screen | Status | Target file |
|---|---|---|---|
| 1 | Splash | M | `LaunchScreen.kt`, `LaunchAnimation.kt` |
| 2 | Onboarding | N | new `features/onboarding/OnboardingScreen.kt` (first-run flag) |
| 3 | Home | R | `HomeScreen.kt` + `home/components/*` |
| 4 | Trending | R/N | new tab + `CatalogScreen` pre-scoped |
| 5 | Top 10 | R | `CatalogScreen` section "Top 10" w/ rank-numbered cards |
| 6 | Movies | R | `CatalogScreen` (catalog target filter) |
| 7 | TV Shows | R | `CatalogScreen` |
| 8 | Anime | R | `CatalogScreen` (addon-driven rows already exist) |
| 9 | Search | R | `SearchScreen.kt` + glass search bar |
| 10 | Search Results | M | results grid inside `SearchScreen` |
| 11 | Search Filters | N | new `SearchFiltersSheet.kt` (genre/year/rating chips) |
| 12 | Genre Selection | N | chip sheet feeding filters |
| 13 | Language Selection | N | language chip sheet (TMDB language param) |
| 14 | Country Selection | N | country sheet (TMDB country param) |

### Content
| # | Screen | Status | Target |
|---|---|---|---|
| 15 | Movie Details | R | `MetaDetailsScreen.kt` + `details/DetailHero`, `DetailMetaInfo`, `DetailSection*` |
| 16 | TV Show Details | R | same screen, `DetailSeriesContent.kt` (season/episode picker) |
| 17 | Cast & Crew | M | `DetailCastSection.kt` + `DetailProductionSection.kt` |
| 18 | Actor Details | M | `PersonDetailScreen.kt` |
| 19 | Similar Movies | M | `DetailPosterRailSection.kt` + `CastSharedTransition` |
| 20 | Related TV Shows | R | poster rail section re-scoped by network/country |
| 21 | Collection Details | M | `FolderDetailScreen.kt` / `CollectionManagementScreen` |

### Player
| # | Screen | Status | Target |
|---|---|---|---|
| 22 | Full-screen Player | R | `PlayerScreen.kt` / `PlayerScreenContent.kt` |
| 23 | Player Controls | R | `PlayerScreenRuntimeUi.kt` → glass control bars |
| 24 | Episode Selector | M | `PlayerScreenRuntimeState` + `DetailSeriesContent` |
| 25 | Season Selector | M | season picker in details + player |
| 26 | Subtitle Selection | M | `PlayerScreenRuntimeSubtitleActions` |
| 27 | Audio Track Selection | M | `PlayerScreenRuntimeTrackActions` / `RuntimeServerTracks` |
| 28 | Video Quality Selection | M | source/quality picker in `PlayerScreenRuntimeSourceActions` |
| 29 | Playback Settings | M | `PlaybackSettingsPage.kt` (speed, night mode, audio delay already exist) |

Rule: player UI displays only real, provider-reported state (stream labels come
from the active source; no fabricated quality badges).

### Library
| # | Screen | Status | Target |
|---|---|---|---|
| 30 | Continue Watching | M | `HomeContinueWatchingSection` + `ContinueWatchingSettingsPage` |
| 31 | Watchlist | M | library lists (`LibraryListRows`, `LibraryListManagementDialog`) |
| 32 | Favorites | M | library membership (favorites list in `LibraryScreen`) |
| 33 | Recently Watched | M | `watched` / `watchprogress` modules surfaced in Library tab |
| 34 | Watch History | M | `tracking` / `mdblist` (MdbListHistoryService) |
| 35 | Downloads | R | `DownloadsScreen.kt` restyled |
| 36 | Collections | M | `collection/CollectionManagementScreen` |

### Settings
| # | Screen | Status | Target |
|---|---|---|---|
| 37 | Settings | R | `SettingsScreen.kt` / `SettingsRootPage.kt` |
| 38 | Appearance | R | `AppearanceSettingsPage.kt` + `AppearanceThemePicker` + **new GlassAppearance + blur intensity/transparency/accent controls** |
| 39 | App Language | M | `AppLanguage.kt` + `settings` language row |
| 40 | Notifications | M | `NotificationsSettingsPage.kt` |
| 41 | About | M | `AboutSettingsPage.kt` |
| 42 | Privacy Policy | N | static page (text resource) in settings |
| 43 | Terms of Service | N | static page |
| 44 | Loading/Empty/Error/Offline | M | `HomeSkeletonLoading`, `NetworkOfflineCard`, `HomeStateCards` — propagate glass-styled empty states to all data screens |
| 45 | Help & Support | M | `SupportersContributorsPage.kt` + `LicensesAttributionsPage` reorganized under a "Help" group |

---

## 5. Home Dashboard (spec §5)

Restyle `HomeScreen` to the spec's section order using the existing catalog
engine (`HomeCatalogDefinitions`, `HomeCatalogSection`):

1. Greeting header (reuse `Greeting.kt`) + search icon (→ Search tab) +
   notification icon (`notifications` module, toggleable).
2. **Hero carousel** — `HomeHeroSection` restyled: full-bleed backdrop, gradient
   scrim (existing `auramoviesOverlayGradientBrush`), title + genre chips +
   year + rating row (`HomeHeroMetaRows`), glass Play/Watchlist buttons, page
   dots. Backdrop + palette via existing `ArtworkBackdrop`/`BackdropPalette`.
3. Row order: Continue Watching → Latest Releases → Trending Movies →
   Popular TV Shows → **Top 10 (ranked cards)** → Top Rated → Recommended →
   Popular Anime → Upcoming (`CachedNextUpRelease`/calendar module) →
   Popular Genres (genre chip row → CatalogScreen scoped).
4. All rows: horizontal `HomePosterCard` carousels w/ glass premium card option
   (spec §7C) selectable in `PosterCustomizationSettingsPage`.

---

## 6. Theme Customization (spec §11)

`AppearanceSettingsPage` gets:

- Theme mode: Dark / Light / System (Material 3 `dynamicDarkTheme` off; light
  mode = same glass system on light surfaces — surfaces invert to
  `#F5F6FA`-class values, glass stays).
- Glass appearance (Premium / Clean / Solid) + blur intensity + transparency
  sliders (live preview panel reusing `CustomThemePreview.kt`).
- Accent colour picker: 6 spec accents + existing 13 `AppTheme` entries + custom
  gradient editor (`CustomThemeEditor.kt` already exists).
- Card style, poster corner radius, nav style/visibility/size/transparency
  (from §3), animation intensity (0–100% multiplier applied via
  `animate*AsState` duration wrapper).

Every preference persists through existing storage; all apply live (composition
level, no restart).

---

## 7. Responsive Strategy

- Breakpoints via `BoxWithConstraints` (already used in `CatalogScreen`):
  compact <600dp, medium 600–839, large ≥840.
- Tablet: poster grid 4→6 columns (`PosterGrid` param), home rows show 8–10
  posters, details page two-column (backdrop left, scroll right) on large.
- Desktop (Compose desktop target) & TV: nav becomes left rail when width ≥1000dp;
  player controls keyboard-focusable (existing focus infra in `RootTabHost`).
- Safe areas: existing `PlatformInsets`/`auramoviesSafeBottomPadding` retained.

---

## 8. File Organization (new/changed files only)

```
core/ui/glass/
  GlassContainer.kt   GlassAppearance.kt   GlassSettings.kt
features/onboarding/  OnboardingScreen.kt
features/search/      SearchFiltersSheet.kt  GenreLanguageCountrySheets.kt
app/                  AppScreenTab.kt (edit: +Trending)
                      MainTabsDestination.kt (edit: Trending tab)
features/settings/    PrivacyPolicyPage.kt, TermsPage.kt (new static pages)
                      AppearanceSettingsPage.kt (edit: glass controls)
```

No new Gradle dependencies: Haze, Coil, Material3, navigation3 all present.

---

## 9. Implementation Waves

**Wave A — Foundation + core surfaces**
1. `core/ui/glass/` component library + `GlassAppearance` setting
2. Palette: base surfaces + 6 spec accents (values resources + `AppTheme` mapping)
3. `FloatingNavigationBar` customization (items, order, labels, transparency, size, hide+drawer)
4. Home dashboard restyle (hero + row order + ranked Top-10)

**Wave B — Content + Player**
5. Details restyle (hero, glass meta chips, rails)
6. Trending tab + catalog scopes (Movies/TV/Anime/Top 10)
7. Search glass bar + filter/genre/language/country sheets
8. Player glass controls + picker sheets (subtitle/audio/quality)

**Wave C — Library + Settings + states**
9. Library tab restyle (watchlist, recently watched, history, downloads, collections)
10. Appearance page full glass controls + live preview
11. Onboarding, Privacy/Terms, Help & Support reorg, offline/empty states propagation

**Wave D — Polish + responsive**
12. Tablet/desktop/Tv breakpoints, motion pass, accessibility (focus, min 44dp targets),
    performance pass (single HazeState per screen, low-end device fallback)

Each wave ends with `./gradlew :androidApp:assembleFullDebug` green. No APK/IPA
is produced or distributed without explicit permission.

---

## 10. Quality Rules (from spec §15)

- No dead buttons: every control in the redesign maps to an existing repository
  call or a new one named in this plan.
- No fake streaming data: player/provider metadata is only what the active source
  reports.
- All 34 existing settings pages keep working after restyle (settings infra is
  shared chrome).
- Design tokens only — no ad-hoc hex values outside `ThemeColorPalette`/glass
  settings.
