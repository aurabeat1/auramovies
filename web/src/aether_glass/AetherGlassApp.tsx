import React, { useEffect, useMemo, useRef, useState } from 'react';
import type { User } from '@supabase/supabase-js';
import {
  Bookmark,
  ChevronLeft,
  ChevronRight,
  Compass,
  Film,
  Home,
  Puzzle,
  Search,
  Settings,
  Sparkles,
  Tv,
  X,
} from 'lucide-react';
import { supabase } from '../supabase';
import {
  GlassHeroCarousel,
  GlassMovieCard,
  GlassSectionHeader,
  InterfaceSelectorCards,
  resolvePosterFallback,
  type GlassMediaItem,
} from './GlassComponents';
import type { InterfaceModeId } from './interfaceMode';
import {
  applyGlobalPaletteVars,
  clearGlobalPaletteVars,
  DEFAULT_DYNAMIC_PALETTE,
  extractArtworkPalette,
  resolveCorsArtworkUrl,
  type DynamicPalette,
} from './dynamicColor';
import {
  loadAllWatchHistory,
  recordWatchHistory,
  type WatchHistoryRecord,
} from './historyStore';
import {
  fetchCatalogPage,
  fetchItemMetadata,
  GOOGLE_SEARCH_DISCOVERY_ACTIVE,
  loadDailyDiscoverySnapshot,
  type CatalogItemExtended,
  type DiscoveryCacheSnapshot,
} from './dailyDiscovery';
import {
  buildHomeRecommendationPlan,
  type RecommendationCategory,
} from './recommendationEngine';
import './aetherGlass.css';

type NavKey = 'home' | 'discover' | 'movies' | 'tv' | 'search' | 'watchlist' | 'plugins' | 'settings';

const CINEMETA_BASE = 'https://v3-cinemeta.strem.io';
const WATCHLIST_KEY = 'auramovies-web-watchlist';

interface SavedAddon {
  id: string;
  name?: string | null;
  manifest_url: string;
  enabled: boolean;
}

function mapCinemeta(raw: Record<string, unknown>, mediaType: 'movie' | 'series'): GlassMediaItem {
  const id = String(raw.id ?? '');
  return {
    id,
    title: String(raw.name ?? 'Untitled'),
    year: String(raw.releaseInfo ?? '').slice(0, 4) || '—',
    mediaType,
    rating: String(raw.imdbRating ?? '—'),
    description: String(raw.description ?? ''),
    poster: resolvePosterFallback(raw.poster, id),
    background: typeof raw.background === 'string' ? raw.background.replace(/^http:\/\//i, 'https://') : undefined,
    genres: Array.isArray(raw.genres) ? raw.genres.map(String) : [],
    source: 'Cinemeta',
  };
}

function loadWatchlist(): GlassMediaItem[] {
  try {
    const raw = window.localStorage.getItem(WATCHLIST_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

const NAV_KEYS: readonly NavKey[] = ['home', 'discover', 'movies', 'tv', 'search', 'watchlist', 'plugins', 'settings'];

function readInitialNav(): NavKey {
  try {
    const param = new URLSearchParams(window.location.search).get('section');
    if (param && (NAV_KEYS as readonly string[]).includes(param)) {
      return param as NavKey;
    }
  } catch {
    // ignore URL errors
  }
  return 'home';
}

export default function AetherGlassApp({
  user,
  interfaceMode,
  onSelectInterfaceMode,
  onNavigate,
}: {
  user: User | null;
  interfaceMode: InterfaceModeId;
  onSelectInterfaceMode: (mode: InterfaceModeId) => void;
  onNavigate: (path: string) => void;
}) {
  const [nav, setNavState] = useState<NavKey>(() => readInitialNav());
  const [manualCompact, setManualCompact] = useState<boolean | null>(null);
  const compact = manualCompact ?? nav !== 'home';

  const setNav = (next: NavKey) => {
    setNavState((prev) => {
      if (prev === next) return prev;
      try {
        const url = new URL(window.location.href);
        if (next === 'home') {
          url.searchParams.delete('section');
        } else {
          url.searchParams.set('section', next);
        }
        window.history.pushState({ agSection: next }, '', url.toString());
      } catch {
        // ignore history errors
      }
      return next;
    });
  };

  useEffect(() => {
    const onPopState = () => {
      setNavState(readInitialNav());
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const [popularMovies, setPopularMovies] = useState<GlassMediaItem[]>([]);
  const [popularSeries, setPopularSeries] = useState<GlassMediaItem[]>([]);
  const [discoverySnapshot, setDiscoverySnapshot] = useState<DiscoveryCacheSnapshot | null>(null);
  const [watchHistory, setWatchHistory] = useState<WatchHistoryRecord[]>([]);
  const [rowExtraItems, setRowExtraItems] = useState<Record<string, CatalogItemExtended[]>>({});
  const [rowLoadingMore, setRowLoadingMore] = useState<Record<string, boolean>>({});
  const [rowNextSkip, setRowNextSkip] = useState<Record<string, number>>({});
  const [rowHasMore, setRowHasMore] = useState<Record<string, boolean>>({});
  const [loadingHome, setLoadingHome] = useState(true);
  const [moviesSkip, setMoviesSkip] = useState(0);
  const [loadingMore, setLoadingMore] = useState(false);

  const [query, setQuery] = useState('');
  const [searchType, setSearchType] = useState<'all' | 'movie' | 'series'>('all');
  const [searchResults, setSearchResults] = useState<GlassMediaItem[]>([]);
  const [searching, setSearching] = useState(false);
  const searchCacheRef = useRef<Map<string, GlassMediaItem[]>>(new Map());

  const [watchlist, setWatchlist] = useState<GlassMediaItem[]>(() => loadWatchlist());
  const [detailsItem, setDetailsItem] = useState<GlassMediaItem | null>(null);
  const [addons, setAddons] = useState<SavedAddon[]>([]);
  const [focusedMedia, setFocusedMedia] = useState<GlassMediaItem | null>(null);
  const [heroActiveMedia, setHeroActiveMedia] = useState<GlassMediaItem | null>(null);
  const [paletteLayers, setPaletteLayers] = useState<{
    active: 0 | 1;
    palettes: [DynamicPalette, DynamicPalette];
  }>({
    active: 0,
    palettes: [DEFAULT_DYNAMIC_PALETTE, DEFAULT_DYNAMIC_PALETTE],
  });
  const activePalette = paletteLayers.palettes[paletteLayers.active];
  const blurClearTimerRef = useRef<number | null>(null);
  const requestSeqRef = useRef(0);
  const abortRef = useRef<AbortController | null>(null);

  const handleFocusMedia = (item: GlassMediaItem) => {
    if (blurClearTimerRef.current !== null) {
      window.clearTimeout(blurClearTimerRef.current);
      blurClearTimerRef.current = null;
    }
    setFocusedMedia(item);
  };

  const handleBlurMedia = () => {
    if (blurClearTimerRef.current !== null) {
      window.clearTimeout(blurClearTimerRef.current);
    }
    blurClearTimerRef.current = window.setTimeout(() => {
      setFocusedMedia(null);
      blurClearTimerRef.current = null;
    }, 200);
  };

  // Arrow-key / TV remote D-pad navigation across cards in a rail or grid
  const handleCardCollectionKeyDown = (e: React.KeyboardEvent<HTMLDivElement>) => {
    if (e.key !== 'ArrowRight' && e.key !== 'ArrowLeft') return;
    const target = e.target as HTMLElement | null;
    const cards = Array.from(e.currentTarget.querySelectorAll<HTMLElement>('.ag-card-art'));
    const idx = target ? cards.indexOf(target) : -1;
    if (idx === -1) return;
    const nextIdx = e.key === 'ArrowRight' ? idx + 1 : idx - 1;
    if (nextIdx >= 0 && nextIdx < cards.length) {
      e.preventDefault();
      cards[nextIdx].focus();
    }
  };

  const paletteTarget = detailsItem ?? focusedMedia ?? heroActiveMedia;

  const commitPalette = (next: DynamicPalette) => {
    applyGlobalPaletteVars(next);
    setPaletteLayers((prev) => {
      const current = prev.palettes[prev.active];
      if (
        current.primary === next.primary &&
        current.secondary === next.secondary &&
        current.sourceUrl === next.sourceUrl
      ) {
        return prev;
      }
      const nextSlot: 0 | 1 = prev.active === 0 ? 1 : 0;
      const nextPalettes: [DynamicPalette, DynamicPalette] = [prev.palettes[0], prev.palettes[1]];
      nextPalettes[nextSlot] = next;
      return { active: nextSlot, palettes: nextPalettes };
    });
  };

  useEffect(() => {
    applyGlobalPaletteVars(DEFAULT_DYNAMIC_PALETTE);
    return () => {
      abortRef.current?.abort();
      clearGlobalPaletteVars();
    };
  }, []);

  useEffect(() => {
    if (!paletteTarget) {
      requestSeqRef.current += 1;
      abortRef.current?.abort();
      commitPalette(DEFAULT_DYNAMIC_PALETTE);
      return;
    }

    const seq = ++requestSeqRef.current;
    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;

    const artworkUrl = resolveCorsArtworkUrl(
      paletteTarget.id,
      paletteTarget.background,
      paletteTarget.poster,
    );
    const seedKey = `${paletteTarget.mediaType}:${paletteTarget.id}`;

    extractArtworkPalette(artworkUrl, seedKey, controller.signal)
      .then((next) => {
        if (seq !== requestSeqRef.current || controller.signal.aborted) return;
        commitPalette(next);
      })
      .catch(() => {
        // Ignored when aborted by a newer movie focus event
      });

    return () => {
      controller.abort();
    };
  }, [paletteTarget?.id, paletteTarget?.mediaType, paletteTarget?.background, paletteTarget?.poster]);

  useEffect(() => {
    try {
      window.localStorage.setItem(WATCHLIST_KEY, JSON.stringify(watchlist));
    } catch {
      // ignore storage errors
    }
  }, [watchlist]);

  useEffect(() => {
    let cancelled = false;
    setLoadingHome(true);
    Promise.all([
      loadAllWatchHistory(),
      loadDailyDiscoverySnapshot(),
    ]).then(([history, snapshot]) => {
      if (cancelled) return;
      setWatchHistory(history);
      setDiscoverySnapshot(snapshot);
      setPopularMovies(snapshot.popularMovies);
      setPopularSeries(snapshot.popularSeries);
      setLoadingHome(false);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const homePlan = useMemo(() => {
    if (!discoverySnapshot) return null;
    return buildHomeRecommendationPlan(watchHistory, discoverySnapshot);
  }, [watchHistory, discoverySnapshot]);

  const loadMoreForCategory = async (category: RecommendationCategory) => {
    const pg = category.pagination;
    if (!pg) return;
    if (rowLoadingMore[category.id] || rowHasMore[category.id] === false) return;
    const skip = rowNextSkip[category.id] ?? pg.nextSkip;
    setRowLoadingMore((prev) => ({ ...prev, [category.id]: true }));
    try {
      const nextItems = await fetchCatalogPage({
        mediaType: pg.mediaType,
        catalogId: pg.catalogId,
        genre: pg.genre,
        skip,
      });
      if (nextItems.length === 0) {
        setRowHasMore((prev) => ({ ...prev, [category.id]: false }));
      } else {
        setRowExtraItems((prev) => {
          const existing = prev[category.id] ?? [];
          const seen = new Set([
            ...category.items.map((i) => `${i.mediaType}:${i.id}`),
            ...existing.map((i) => `${i.mediaType}:${i.id}`),
          ]);
          return {
            ...prev,
            [category.id]: [...existing, ...nextItems.filter((i) => !seen.has(`${i.mediaType}:${i.id}`))],
          };
        });
        setRowNextSkip((prev) => ({ ...prev, [category.id]: skip + 100 }));
        if (nextItems.length < 20) {
          setRowHasMore((prev) => ({ ...prev, [category.id]: false }));
        }
      }
    } catch {
      // Keep existing valid items visible on transient error
    } finally {
      setRowLoadingMore((prev) => ({ ...prev, [category.id]: false }));
    }
  };

  const handleRailScroll = (category: RecommendationCategory) => (e: React.UIEvent<HTMLDivElement>) => {
    if (!category.pagination) return;
    const el = e.currentTarget;
    if (el.scrollWidth - el.scrollLeft - el.clientWidth < 320) {
      void loadMoreForCategory(category);
    }
  };

  const openItemWithHistory = async (item: GlassMediaItem) => {
    setDetailsItem(item);
    // Record interaction & enrich metadata in background for recommendations
    void (async () => {
      const rich = await fetchItemMetadata(item.mediaType, item.id);
      await recordWatchHistory({
        id: item.id,
        mediaType: item.mediaType,
        title: rich?.title || item.title,
        year: rich?.year ?? item.year,
        poster: rich?.poster ?? item.poster,
        background: rich?.background ?? item.background,
        genres: rich?.genres ?? item.genres ?? [],
        cast: rich?.cast ?? [],
        director: rich?.director,
        description: rich?.description ?? item.description,
        rating: rich?.rating ?? item.rating,
        incrementWatchCount: false,
      });
      const updated = await loadAllWatchHistory();
      setWatchHistory(updated);
    })();
  };

  useEffect(() => {
    if (!user || !supabase) {
      setAddons([]);
      return;
    }
    supabase
      .from('user_addons')
      .select('id, name, manifest_url, enabled')
      .order('created_at', { ascending: true })
      .then(({ data }) => {
        if (Array.isArray(data)) setAddons(data as SavedAddon[]);
      });
  }, [user]);

  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 2) {
      setSearchResults([]);
      setSearching(false);
      return;
    }
    const cacheKey = trimmed.toLowerCase();
    const cached = searchCacheRef.current.get(cacheKey);
    if (cached) {
      setSearchResults(cached);
      setSearching(false);
      return;
    }

    const controller = new AbortController();
    let cancelled = false;
    const timer = window.setTimeout(async () => {
      const abortTimer = window.setTimeout(() => controller.abort(), 4000);
      setSearching(true);
      try {
        const [mRes, sRes] = await Promise.allSettled([
          fetch(`${CINEMETA_BASE}/catalog/movie/top/search=${encodeURIComponent(trimmed)}.json`, { signal: controller.signal }).then((r) => r.json()),
          fetch(`${CINEMETA_BASE}/catalog/series/top/search=${encodeURIComponent(trimmed)}.json`, { signal: controller.signal }).then((r) => r.json()),
        ]);
        window.clearTimeout(abortTimer);
        if (cancelled) return;
        const merged: GlassMediaItem[] = [];
        if (mRes.status === 'fulfilled' && Array.isArray(mRes.value?.metas)) {
          mRes.value.metas.forEach((m: Record<string, unknown>) => merged.push(mapCinemeta(m, 'movie')));
        }
        if (sRes.status === 'fulfilled' && Array.isArray(sRes.value?.metas)) {
          sRes.value.metas.forEach((m: Record<string, unknown>) => merged.push(mapCinemeta(m, 'series')));
        }
        searchCacheRef.current.set(cacheKey, merged);
        setSearchResults(merged);
      } catch {
        window.clearTimeout(abortTimer);
        if (!cancelled) setSearchResults([]);
      } finally {
        if (!cancelled) setSearching(false);
      }
    }, 100);

    return () => {
      cancelled = true;
      controller.abort();
      window.clearTimeout(timer);
    };
  }, [query]);

  const loadMoreMovies = async () => {
    if (loadingMore) return;
    setLoadingMore(true);
    const nextSkip = moviesSkip + 100;
    try {
      const res = await fetch(`${CINEMETA_BASE}/catalog/movie/top/skip=${nextSkip}.json`);
      const data = await res.json();
      if (Array.isArray(data?.metas) && data.metas.length > 0) {
        const incoming = data.metas.map((m: Record<string, unknown>) => mapCinemeta(m, 'movie'));
        setPopularMovies((prev) => {
          const seen = new Set(prev.map((i) => `${i.mediaType}:${i.id}`));
          return [...prev, ...incoming.filter((i: GlassMediaItem) => !seen.has(`${i.mediaType}:${i.id}`))];
        });
        setMoviesSkip(nextSkip);
      }
    } catch {
      // ignore transient pagination error
    } finally {
      setLoadingMore(false);
    }
  };

  const watchlistIds = useMemo(() => new Set(watchlist.map((w) => `${w.mediaType}:${w.id}`)), [watchlist]);

  const toggleWatchlist = (item: GlassMediaItem) => {
    const key = `${item.mediaType}:${item.id}`;
    setWatchlist((prev) =>
      prev.some((w) => `${w.mediaType}:${w.id}` === key)
        ? prev.filter((w) => `${w.mediaType}:${w.id}` !== key)
        : [item, ...prev],
    );
  };

  const openWatch = (item: GlassMediaItem) => {
    onNavigate(`/auraweb/watch/${item.mediaType}/${encodeURIComponent(item.id)}`);
  };

  const heroItems = useMemo(() => {
    const pool = [...popularMovies.slice(0, 4), ...popularSeries.slice(0, 4)];
    return pool.slice(0, 8);
  }, [popularMovies, popularSeries]);

  const filteredSearch = useMemo(
    () => (searchType === 'all' ? searchResults : searchResults.filter((r) => r.mediaType === searchType)),
    [searchResults, searchType],
  );

  const navItems: Array<{ key: NavKey; label: string; icon: React.ReactNode }> = [
    { key: 'home', label: 'Home', icon: <Home size={18} /> },
    { key: 'discover', label: 'Discover', icon: <Compass size={18} /> },
    { key: 'movies', label: 'Movies', icon: <Film size={18} /> },
    { key: 'tv', label: 'TV Shows', icon: <Tv size={18} /> },
    { key: 'search', label: 'Search', icon: <Search size={18} /> },
    { key: 'watchlist', label: 'Watchlist', icon: <Bookmark size={18} /> },
    { key: 'plugins', label: 'Plugins', icon: <Puzzle size={18} /> },
    { key: 'settings', label: 'Settings', icon: <Settings size={18} /> },
  ];

  const renderRail = (title: string, subtitle: string, items: GlassMediaItem[], actionLabel?: string, onAction?: () => void) => {
    if (loadingHome && items.length === 0) {
      return (
        <section className="ag-section">
          <GlassSectionHeader title={title} subtitle={subtitle} />
          <div className="ag-rail">
            {Array.from({ length: 6 }).map((_, i) => <div key={i} className="ag-skeleton" />)}
          </div>
        </section>
      );
    }
    if (items.length === 0) return null;
    return (
      <section className="ag-section">
        <GlassSectionHeader title={title} subtitle={subtitle} actionLabel={actionLabel} onAction={onAction} />
        <div className="ag-rail" onKeyDown={handleCardCollectionKeyDown}>
          {items.map((item) => (
            <GlassMovieCard
              key={`${title}-${item.mediaType}-${item.id}`}
              item={item}
              inWatchlist={watchlistIds.has(`${item.mediaType}:${item.id}`)}
              onOpen={(it) => setDetailsItem(it)}
              onToggleWatchlist={toggleWatchlist}
              onFocusMedia={handleFocusMedia}
              onBlurMedia={handleBlurMedia}
            />
          ))}
        </div>
      </section>
    );
  };

  const buildWashBackground = (p: DynamicPalette): string =>
    `radial-gradient(ellipse 72% 58% at 14% 12%, rgba(${p.primaryRgb}, 0.42), transparent 68%),` +
    `radial-gradient(ellipse 64% 52% at 88% 20%, rgba(${p.secondaryRgb}, 0.36), transparent 68%),` +
    `radial-gradient(ellipse 56% 46% at 50% 94%, rgba(${p.primaryRgb}, 0.22), transparent 72%)`;

  return (
    <div
      className="ag-root"
      style={
        {
          '--ag-dyn-1': activePalette.primary,
          '--ag-dyn-2': activePalette.secondary,
          '--ag-dyn-accent': activePalette.accent,
          '--ag-dyn-1-rgb': activePalette.primaryRgb,
          '--ag-dyn-2-rgb': activePalette.secondaryRgb,
          '--ag-dyn-accent-rgb': activePalette.accentRgb,
        } as React.CSSProperties
      }
    >
      <div className="ag-ambient-layer" aria-hidden="true">
        {([0, 1] as const).map((slot) => {
          const p = paletteLayers.palettes[slot];
          const isVisible = paletteLayers.active === slot;
          return (
            <React.Fragment key={slot}>
              <div
                className={`ag-ambient-backdrop${isVisible && p.sourceUrl ? ' visible' : ''}`}
                style={p.sourceUrl ? { backgroundImage: `url("${p.sourceUrl}")` } : undefined}
              />
              <div
                className={`ag-ambient-wash${isVisible ? ' visible' : ''}`}
                style={{ background: buildWashBackground(p) }}
              />
            </React.Fragment>
          );
        })}
        <div className="ag-ambient-orb ag-ambient-orb-primary" />
        <div className="ag-ambient-orb ag-ambient-orb-secondary" />
        <div className="ag-ambient-scrim" />
      </div>
      <div className={`ag-shell${compact ? ' compact' : ''}`} data-nav={nav} data-compact={compact ? 'true' : 'false'}>
        <aside className="ag-sidebar ag-surface-nav" aria-label="Aether Glass navigation">
          <div className="ag-brand-row">
            <div className="ag-brand-mark"><Sparkles size={17} /></div>
            <div className="ag-brand-text" aria-hidden={compact}>
              <div className="ag-brand-title">AuraMovies</div>
              <div className="ag-brand-sub">Aether Glass</div>
            </div>
          </div>

          {navItems.map((item) => (
            <button
              key={item.key}
              type="button"
              className={`ag-nav-item${nav === item.key ? ' active' : ''}`}
              title={compact ? item.label : undefined}
              aria-label={item.label}
              aria-current={nav === item.key ? 'page' : undefined}
              onClick={() => setNav(item.key)}
            >
              <span className="ag-nav-icon">{item.icon}</span>
              <span className="ag-nav-label" aria-hidden={compact}>{item.label}</span>
            </button>
          ))}

          <div className="ag-sidebar-spacer" />

          <button
            type="button"
            className="ag-nav-item"
            title={compact ? 'Expand sidebar' : 'Compact sidebar'}
            aria-label={compact ? 'Expand sidebar' : 'Compact sidebar'}
            aria-pressed={compact}
            onClick={() => setManualCompact((prev) => !(prev ?? nav !== 'home'))}
          >
            <span className="ag-nav-icon">{compact ? <ChevronRight size={18} /> : <ChevronLeft size={18} />}</span>
            <span className="ag-nav-label" aria-hidden={compact}>Compact</span>
          </button>
        </aside>

        <main className="ag-main">
          {nav === 'home' && (
            <>
              <GlassHeroCarousel
                items={homePlan?.hero ? [homePlan.hero.item, ...heroItems.filter((h) => h.id !== homePlan.hero!.item.id)] : heroItems}
                heroBadge={homePlan?.hero?.badge}
                heroReason={homePlan?.hero?.reason}
                onWatch={openWatch}
                onDetails={(it) => void openItemWithHistory(it)}
                onActiveSlideChange={(it) => setHeroActiveMedia(it)}
              />
              {loadingHome && (!homePlan || homePlan.categories.length === 0) ? (
                renderRail('Loading recommendations', 'Preparing your discovery feed', [])
              ) : (
                (homePlan?.categories ?? []).map((category) => {
                  const extra = rowExtraItems[category.id] ?? [];
                  const combined = [...category.items, ...extra];
                  const loadingThisRow = Boolean(rowLoadingMore[category.id]);
                  const hasMore = category.pagination && rowHasMore[category.id] !== false;
                  return (
                    <section key={category.id} className="ag-section">
                      <GlassSectionHeader
                        title={category.title}
                        subtitle={category.reason}
                        actionLabel={hasMore ? (loadingThisRow ? 'Loading…' : 'Load More') : undefined}
                        onAction={hasMore ? () => void loadMoreForCategory(category) : undefined}
                      />
                      <div
                        className="ag-rail"
                        onScroll={handleRailScroll(category)}
                        onKeyDown={handleCardCollectionKeyDown}
                      >
                        {combined.map((item, cardIdx) => (
                          <div key={`${category.id}-${item.mediaType}-${item.id}`} className="ag-rail-card-wrap">
                            <GlassMovieCard
                              item={item}
                              eager={cardIdx < 8}
                              inWatchlist={watchlistIds.has(`${item.mediaType}:${item.id}`)}
                              onOpen={(it) => void openItemWithHistory(it)}
                              onToggleWatchlist={toggleWatchlist}
                              onFocusMedia={handleFocusMedia}
                              onBlurMedia={handleBlurMedia}
                            />
                            {(category.type === 'upcoming' || category.id === 'latest-movies' || category.id === 'latest-series') && (
                              <div className="ag-upcoming-meta">
                                {category.type === 'upcoming'
                                  ? `${item.releaseDate ? `Theatrical: ${item.releaseDate}` : 'Date TBA'} · ${item.streamingStatus ?? 'Release date not announced'}`
                                  : item.releaseDate
                                    ? `Released: ${item.releaseDate}`
                                    : `${item.year} · Date TBA`}
                              </div>
                            )}
                          </div>
                        ))}
                        {loadingThisRow && (
                          <div className="ag-skeleton" aria-label="Loading more titles" />
                        )}
                      </div>
                    </section>
                  );
                })
              )}
              {discoverySnapshot && (
                <div style={{ fontSize: '0.72rem', color: 'var(--ag-text-muted)', paddingTop: '0.5rem' }}>
                  Mode: {homePlan?.mode === 'personalized' ? `Personalized Recommendations (${homePlan.historyCount} watched)` : 'Discovery Mode (start watching to personalize)'}
                  {' · '}Last daily refresh: {discoverySnapshot.lastSuccessfulRefreshAt > 0 ? new Date(discoverySnapshot.lastSuccessfulRefreshAt).toLocaleString() : 'Pending'}
                  {!GOOGLE_SEARCH_DISCOVERY_ACTIVE ? ' · Source: Cinemeta catalogs (no Google Search API key configured)' : ''}
                </div>
              )}
            </>
          )}

          {(nav === 'discover' || nav === 'movies' || nav === 'tv') && (
            <section className="ag-section">
              <GlassSectionHeader
                title={nav === 'discover' ? 'Discover' : nav === 'movies' ? 'Movies' : 'TV Shows'}
                subtitle={nav === 'tv' ? `${popularSeries.length} series loaded` : `${popularMovies.length} movies loaded`}
              />
              <div className="ag-grid" onKeyDown={handleCardCollectionKeyDown}>
                {(nav === 'tv' ? popularSeries : popularMovies).map((item) => (
                  <GlassMovieCard
                    key={`${nav}-${item.mediaType}-${item.id}`}
                    item={item}
                    inWatchlist={watchlistIds.has(`${item.mediaType}:${item.id}`)}
                    onOpen={(it) => setDetailsItem(it)}
                    onToggleWatchlist={toggleWatchlist}
                    onFocusMedia={handleFocusMedia}
                    onBlurMedia={handleBlurMedia}
                  />
                ))}
              </div>
              {nav !== 'tv' && (
                <div style={{ display: 'flex', justifyContent: 'center', marginTop: '1rem' }}>
                  <button type="button" className="ag-btn ag-btn-primary" onClick={loadMoreMovies} disabled={loadingMore}>
                    {loadingMore ? 'Loading more…' : 'Load More Movies'}
                  </button>
                </div>
              )}
            </section>
          )}

          {nav === 'search' && (
            <section className="ag-section">
              <GlassSectionHeader title="Search" subtitle="Instant live catalog search with poster fallback" />
              <div className="ag-search-wrap ag-surface-toolbar">
                <Search size={18} color="rgba(220,226,240,0.7)" />
                <input
                  type="text"
                  placeholder="Search movies, series, and more…"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  autoFocus
                />
                {query && (
                  <button type="button" className="ag-icon-btn" onClick={() => setQuery('')} aria-label="Clear search">
                    <X size={14} />
                  </button>
                )}
              </div>
              <div className="ag-chips">
                {(['all', 'movie', 'series'] as const).map((t) => (
                  <button
                    key={t}
                    type="button"
                    className={`ag-chip${searchType === t ? ' active' : ''}`}
                    onClick={() => setSearchType(t)}
                  >
                    {t === 'all' ? 'All' : t === 'movie' ? 'Movies' : 'TV Shows'}
                  </button>
                ))}
              </div>
              {query.trim().length < 2 ? (
                <div className="ag-empty ag-surface-secondary">
                  <Search size={28} color="#8aa8ff" />
                  <h3 style={{ margin: 0 }}>Start typing to discover</h3>
                  <p style={{ margin: 0, color: 'var(--ag-text-secondary)' }}>Search across movies and TV series instantly.</p>
                </div>
              ) : searching ? (
                <div className="ag-grid">
                  {Array.from({ length: 8 }).map((_, i) => <div key={i} className="ag-skeleton" />)}
                </div>
              ) : filteredSearch.length === 0 ? (
                <div className="ag-empty ag-surface-secondary">
                  <h3 style={{ margin: 0 }}>No results for “{query}”</h3>
                  <p style={{ margin: 0, color: 'var(--ag-text-secondary)' }}>Try another title or switch filters.</p>
                </div>
              ) : (
                <div className="ag-grid">
                  {filteredSearch.map((item, idx) => (
                    <GlassMovieCard
                      key={`search-${item.mediaType}-${item.id}`}
                      item={item}
                      eager={idx < 12}
                      inWatchlist={watchlistIds.has(`${item.mediaType}:${item.id}`)}
                      onOpen={(it) => setDetailsItem(it)}
                      onToggleWatchlist={toggleWatchlist}
                      onFocusMedia={handleFocusMedia}
                      onBlurMedia={handleBlurMedia}
                    />
                  ))}
                </div>
              )}
            </section>
          )}

          {nav === 'watchlist' && (
            <section className="ag-section">
              <GlassSectionHeader title="Watchlist" subtitle={`${watchlist.length} saved items · shared with Default`} />
              {watchlist.length === 0 ? (
                <div className="ag-empty ag-surface-secondary">
                  <Bookmark size={28} color="#8aa8ff" />
                  <h3 style={{ margin: 0 }}>Your Watchlist is empty</h3>
                  <p style={{ margin: 0, color: 'var(--ag-text-secondary)' }}>Tap the bookmark icon on any movie or TV series to save it here.</p>
                  <button type="button" className="ag-btn ag-btn-primary" onClick={() => setNav('discover')}>Browse Discover</button>
                </div>
              ) : (
                <div className="ag-grid">
                  {watchlist.map((item) => (
                    <GlassMovieCard
                      key={`wl-${item.mediaType}-${item.id}`}
                      item={item}
                      inWatchlist
                      onOpen={(it) => setDetailsItem(it)}
                      onToggleWatchlist={toggleWatchlist}
                      onFocusMedia={handleFocusMedia}
                      onBlurMedia={handleBlurMedia}
                    />
                  ))}
                </div>
              )}
            </section>
          )}

          {nav === 'plugins' && (
            <section className="ag-section">
              <GlassSectionHeader
                title="Plugins & Providers"
                subtitle="Synced directly with your private AuraMovies account"
                actionLabel={user ? 'Manage Addons' : 'Log in'}
                onAction={() => onNavigate(user ? '/account' : '/account/login')}
              />
              <div className="ag-panel ag-surface-secondary">
                {!user ? (
                  <p style={{ margin: 0, color: 'var(--ag-text-secondary)' }}>
                    Sign in to view and manage your synced addons and streaming providers.
                  </p>
                ) : addons.length === 0 ? (
                  <p style={{ margin: 0, color: 'var(--ag-text-secondary)' }}>
                    No custom addons synced yet. Open Manage Addons to connect your sources.
                  </p>
                ) : (
                  <div className="ag-settings-list">
                    {addons.map((a) => (
                      <div key={a.id} className="ag-settings-row">
                        <div style={{ minWidth: 0, flex: 1 }}>
                          <div style={{ fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                            {a.name || a.manifest_url}
                          </div>
                          <div style={{ fontSize: '0.76rem', color: 'var(--ag-text-muted)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                            {a.manifest_url}
                          </div>
                        </div>
                        <span
                          style={{
                            color: a.enabled ? 'var(--ag-success)' : 'var(--ag-text-muted)',
                            fontSize: '0.78rem',
                            fontWeight: 600,
                            flexShrink: 0,
                          }}
                        >
                          {a.enabled ? 'Active' : 'Disabled'}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </section>
          )}

          {nav === 'settings' && (
            <section className="ag-section">
              <GlassSectionHeader title="Settings" subtitle="Appearance, playback, plugins, library, and account" />
              <div className="ag-panel ag-surface-primary">
                <div style={{ fontSize: '0.72rem', fontWeight: 700, letterSpacing: '0.06em', color: 'var(--ag-accent)' }}>
                  APPEARANCE · CHOOSE INTERFACE
                </div>
                <p style={{ margin: 0, fontSize: '0.86rem', color: 'var(--ag-text-secondary)' }}>
                  Switch instantly between Aether Glass and the original Default AuraWeb interface. Your watchlist, account, and addons are preserved.
                </p>
                <InterfaceSelectorCards selectedMode={interfaceMode} onSelectMode={onSelectInterfaceMode} />
              </div>

              <div className="ag-panel ag-surface-secondary">
                <div className="ag-settings-list">
                  <div className="ag-settings-row">
                    <div>
                      <div style={{ fontWeight: 600 }}>Playback</div>
                      <div style={{ fontSize: '0.78rem', color: 'var(--ag-text-muted)' }}>HLS.js adaptive player with resume progress & subtitle support</div>
                    </div>
                  </div>
                  <div className="ag-settings-row">
                    <div>
                      <div style={{ fontWeight: 600 }}>Streaming & Plugins</div>
                      <div style={{ fontSize: '0.78rem', color: 'var(--ag-text-muted)' }}>Connected addons shared across both interfaces</div>
                    </div>
                    <button type="button" className="ag-btn" onClick={() => setNav('plugins')}>Open</button>
                  </div>
                  <div className="ag-settings-row">
                    <div>
                      <div style={{ fontWeight: 600 }}>Library & Watchlist</div>
                      <div style={{ fontSize: '0.78rem', color: 'var(--ag-text-muted)' }}>{watchlist.length} saved item{watchlist.length === 1 ? '' : 's'}</div>
                    </div>
                    <button type="button" className="ag-btn" onClick={() => setNav('watchlist')}>Open</button>
                  </div>
                  <div className="ag-settings-row">
                    <div>
                      <div style={{ fontWeight: 600 }}>Privacy & Account</div>
                      <div style={{ fontSize: '0.78rem', color: 'var(--ag-text-muted)' }}>{user ? user.email : 'Not signed in'}</div>
                    </div>
                    <button type="button" className="ag-btn" onClick={() => onNavigate(user ? '/account' : '/account/login')}>
                      {user ? 'Account' : 'Log in'}
                    </button>
                  </div>
                  <div className="ag-settings-row">
                    <div>
                      <div style={{ fontWeight: 600 }}>About AuraMovies</div>
                      <div style={{ fontSize: '0.78rem', color: 'var(--ag-text-muted)' }}>Active Interface: {interfaceMode} · Dual Interface System</div>
                    </div>
                  </div>
                </div>
              </div>
            </section>
          )}
        </main>
      </div>

      {/* Mobile Bottom Navigation */}
      <nav className="ag-mobile-bar ag-surface-nav" aria-label="Mobile navigation">
        {([
          ['home', 'Home', <Home key="h" size={18} />],
          ['discover', 'Discover', <Compass key="d" size={18} />],
          ['search', 'Search', <Search key="s" size={18} />],
          ['watchlist', 'Watchlist', <Bookmark key="w" size={18} />],
          ['settings', 'Settings', <Settings key="st" size={18} />],
        ] as Array<[NavKey, string, React.ReactNode]>).map(([k, label, icon]) => (
          <button
            key={k}
            type="button"
            className={`ag-mobile-item${nav === k ? ' active' : ''}`}
            onClick={() => setNav(k)}
          >
            {icon}
            <span>{label}</span>
          </button>
        ))}
      </nav>

      {/* Details Modal */}
      {detailsItem && (
        <div className="am-modal-backdrop" style={{ zIndex: 80 }} onClick={() => setDetailsItem(null)}>
          <div
            className="ag-surface-modal"
            style={{ width: 'min(620px, 92vw)', borderRadius: 24, overflow: 'hidden', color: '#f5f7fc' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div style={{ position: 'relative', height: 220, background: '#0a0f1d' }}>
              {(detailsItem.background || detailsItem.poster) && (
                <img
                  src={detailsItem.background || detailsItem.poster}
                  alt={detailsItem.title}
                  style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                />
              )}
              <div style={{ position: 'absolute', inset: 0, background: 'linear-gradient(180deg, rgba(5,7,11,0.15) 0%, rgba(12,16,26,0.96) 100%)' }} />
              <button
                type="button"
                className="ag-icon-btn"
                style={{ position: 'absolute', top: 14, right: 14 }}
                onClick={() => setDetailsItem(null)}
                aria-label="Close details"
              >
                <X size={16} />
              </button>
            </div>
            <div style={{ padding: '1.25rem 1.4rem 1.5rem', display: 'grid', gap: '0.8rem' }}>
              <div className="ag-meta-row">
                <span className="ag-pill-badge">{detailsItem.mediaType === 'series' ? 'TV Series' : 'Movie'}</span>
                <span>{detailsItem.year}</span>
                <span>★ {detailsItem.rating}</span>
              </div>
              <h2 style={{ margin: 0, fontSize: '1.6rem' }}>{detailsItem.title}</h2>
              <p style={{ margin: 0, color: 'rgba(220,226,240,0.8)', fontSize: '0.9rem', lineHeight: 1.55 }}>
                {detailsItem.description || 'Open playback to check streams available from your connected addons.'}
              </p>
              <div className="ag-btn-row">
                <button type="button" className="ag-btn ag-btn-primary" onClick={() => openWatch(detailsItem)}>
                  Watch Now
                </button>
                <button type="button" className="ag-btn" onClick={() => toggleWatchlist(detailsItem)}>
                  {watchlistIds.has(`${detailsItem.mediaType}:${detailsItem.id}`) ? 'Remove from Watchlist' : 'Add to Watchlist'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
