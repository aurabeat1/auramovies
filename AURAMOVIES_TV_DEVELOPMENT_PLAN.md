# AURAMOVIES_TV_DEVELOPMENT_PLAN.md

## Overview
This plan outlines the development of **AuraMovies TV**, a premium, remote-friendly streaming application for Android TV/Fire TV, built on the existing Kotlin Multiplatform + Compose Multiplatform codebase.

## 1. TV Architecture
- **Navigation:** Implement `androidx-navigation3` with TV-specific `FocusNode` management.
- **Focus System:** Utilize `FocusRequester`, `FocusProperties`, and custom `onKeyEvent` handlers to ensure robust D-pad navigation.
- **Platform:** Leanback launcher support via `AndroidManifest.xml` modifications and specialized TV activities.

## 2. Design System
- **Liquid Glass:** Integrate `dev.chrisbanes.haze` for blur effects, styled for 4K/1080p television screens.
- **Cinematic Theme:** Deep dark/navy palette with vibrant purple/blue accents, optimized for large-screen contrast.
- **Layout:** Widescreen composition, horizontal scrolling rails, large cinematic cards (16:9), and responsive grid layouts.

## 3. Implementation Roadmap

### Phase 1: Foundation
- Configure `AndroidManifest.xml` for TV (launcher activity, banner, orientation).
- Setup TV-specific `Theme` and `GlassSurface` components.
- Implement robust `FocusNode` navigation logic for the Home dashboard.

### Phase 2: Core Screens
- Build TV-first Home screen with full-width cinematic hero carousel.
- Implement remote-friendly Catalog screens (Movies, TV Shows, Trending).
- Create immersive Movie/TV Details screen.

### Phase 3: Player & Settings
- Develop full-screen TV player interface with remote-controllable focusable glass buttons.
- Create TV-optimized Settings dashboard for appearance, playback, and navigation preferences.

### Phase 4: Performance & Polish
- Optimize image loading and caching for large artwork.
- Fine-tune focus animations and navigation transitions.
- Testing on TV hardware/emulators (Android TV/Fire TV).

## 4. Provider Compatibility
- Integration with Auramovies Plugin Library (https://auramoviesplugin.com/) for provider discovery, ensuring all media sources strictly follow authorization and Android TV compatibility rules.

---
**Next Step:** Awaiting approval to proceed with "Phase 1: Foundation".
