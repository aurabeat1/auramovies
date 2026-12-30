import { resolvePosterFallback, type GlassMediaItem } from './GlassComponents';

export interface CatalogItemExtended extends GlassMediaItem {
  releaseDate?: string;
  releaseKind?: 'theatrical' | 'streaming' | 'unknown';
  streamingStatus?: string;
  cast?: string[];
  director?: string;
}

export interface DiscoveryCacheSnapshot {
  lastSuccessfulRefreshAt: number;
  popularMovies: CatalogItemExtended[];
  popularSeries: CatalogItemExtended[];
  topMovies: CatalogItemExtended[];
  topSeries: CatalogItemExtended[];
  recentMovies: CatalogItemExtended[];
  recentSeries: CatalogItemExtended[];
  upcomingMovies: CatalogItemExtended[];
  upcomingSeries: CatalogItemExtended[];
  genreBuckets: Record<string, CatalogItemExtended[]>;
}

export const DAILY_REFRESH_INTERVAL_MS = 24 * 60 * 60 * 1000;
export const DAILY_DISCOVERY_CACHE_KEY = 'auramovies-daily-discovery-v2';
export const CINEMETA_BASE = 'https://v3-cinemeta.strem.io';

/**
 * Honest capability flag: Aura Web does not ship with a private Google Search API key.
 * Daily discovery refresh therefore uses authorized Cinemeta catalog endpoints directly
 * without scraping Google Search pages or bypassing access controls.
 */
export const GOOGLE_SEARCH_DISCOVERY_ACTIVE = false;

export const MOVIE_DISCOVERY_GENRES = [
  'Action',
  'Sci-Fi',
  'Comedy',
  'Thriller',
  'Horror',
  'Adventure',
  'Fantasy',
  'Animation',
  'Drama',
  'Mystery',
  'Crime',
] as const;

export const SERIES_DISCOVERY_GENRES = [
  'Drama',
  'Sci-Fi',
  'Comedy',
  'Crime',
  'Action',
  'Animation',
  'Mystery',
] as const;

export function parseValidReleaseDate(rawDate: unknown): string | undefined {
  if (typeof rawDate !== 'string' || !rawDate.trim()) return undefined;
  const parsed = Date.parse(rawDate);
  if (!Number.isFinite(parsed)) return undefined;
  return new Date(parsed).toISOString().slice(0, 10);
}

/**
 * Maps a raw Cinemeta catalog entry into a validated item while keeping
 * theatrical release dates distinct from confirmed streaming availability.
 */
export function mapCatalogMeta(
  raw: Record<string, unknown>,
  mediaType: 'movie' | 'series',
  nowMs: number = Date.now(),
): CatalogItemExtended | null {
  const id = String(raw.id ?? '').trim();
  const title = String(raw.name ?? '').trim();
  if (!id || !title) return null;

  const yearStr = String(raw.releaseInfo ?? '').slice(0, 4);
  const parsedReleaseDate = parseValidReleaseDate(raw.released);
  const isFuture = parsedReleaseDate ? Date.parse(parsedReleaseDate) > nowMs : Number(yearStr) > new Date(nowMs).getFullYear();

  const genres = Array.isArray(raw.genres)
    ? raw.genres.map((g) => String(g).trim()).filter(Boolean)
    : [];

  return {
    id,
    title,
    year: /^\d{4}$/.test(yearStr) ? yearStr : '—',
    mediaType,
    rating: raw.imdbRating ? String(raw.imdbRating) : '—',
    description: typeof raw.description === 'string' ? raw.description : '',
    poster: resolvePosterFallback(raw.poster, id),
    background: typeof raw.background === 'string' ? raw.background.replace(/^http:\/\//i, 'https://') : undefined,
    genres,
    cast: Array.isArray(raw.cast) ? raw.cast.map(String).filter(Boolean) : undefined,
    director: Array.isArray(raw.director) && raw.director.length > 0 ? String(raw.director[0]) : undefined,
    source: 'Cinemeta',
    releaseDate: parsedReleaseDate,
    releaseKind: isFuture ? 'theatrical' : 'unknown',
    streamingStatus: isFuture ? 'Release date not announced' : undefined,
  };
}

export function dedupeCatalogItems(items: CatalogItemExtended[]): CatalogItemExtended[] {
  const seen = new Set<string>();
  const out: CatalogItemExtended[] = [];
  for (const item of items) {
    const key = `${item.mediaType}:${item.id}`;
    if (seen.has(key)) continue;
    seen.add(key);
    out.push(item);
  }
  return out;
}

export function readDailyDiscoveryCache(): DiscoveryCacheSnapshot | null {
  try {
    const raw = window.localStorage.getItem(DAILY_DISCOVERY_CACHE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as DiscoveryCacheSnapshot;
    if (!parsed || typeof parsed.lastSuccessfulRefreshAt !== 'number') return null;
    return parsed;
  } catch {
    return null;
  }
}

export function isDailyCacheFresh(snapshot: DiscoveryCacheSnapshot | null, nowMs: number = Date.now()): boolean {
  if (!snapshot) return false;
  return nowMs - snapshot.lastSuccessfulRefreshAt < DAILY_REFRESH_INTERVAL_MS;
}

function writeDailyDiscoveryCache(snapshot: DiscoveryCacheSnapshot): void {
  try {
    window.localStorage.setItem(DAILY_DISCOVERY_CACHE_KEY, JSON.stringify(snapshot));
  } catch {
    // ignore storage quota errors
  }
}

/**
 * Fetches one real paginated catalog page from Cinemeta (`skip=0, 100, 200, ...`).
 */
export async function fetchCatalogPage(params: {
  mediaType: 'movie' | 'series';
  catalogId: 'top' | 'imdbRating' | 'year';
  genre?: string;
  skip?: number;
  signal?: AbortSignal;
}): Promise<CatalogItemExtended[]> {
  const extraParts: string[] = [];
  if (params.genre) extraParts.push(`genre=${encodeURIComponent(params.genre)}`);
  if (params.skip && params.skip > 0) extraParts.push(`skip=${params.skip}`);
  const extraPath = extraParts.length > 0 ? `/${extraParts.join('&')}` : '';
  const url = `${CINEMETA_BASE}/catalog/${params.mediaType}/${params.catalogId}${extraPath}.json`;

  const response = await fetch(url, { signal: params.signal });
  if (!response.ok) return [];
  const data = await response.json();
  if (!Array.isArray(data?.metas)) return [];
  const nowMs = Date.now();
  const mapped: CatalogItemExtended[] = [];
  for (const raw of data.metas) {
    const item = mapCatalogMeta(raw as Record<string, unknown>, params.mediaType, nowMs);
    if (item) mapped.push(item);
  }
  return dedupeCatalogItems(mapped);
}

/**
 * Daily 24-hour refresh loader: returns cached snapshot when fresh; on refresh failure
 * preserves the previous valid cached snapshot instead of emptying Home.
 */
export async function loadDailyDiscoverySnapshot(options?: {
  forceRefresh?: boolean;
  signal?: AbortSignal;
}): Promise<DiscoveryCacheSnapshot> {
  const existing = readDailyDiscoveryCache();
  if (!options?.forceRefresh && isDailyCacheFresh(existing)) {
    return existing!;
  }

  const currentYearNum = new Date().getFullYear();
  const currentYear = String(currentYearNum);
  const nextYear = String(currentYearNum + 1);
  const nowMs = Date.now();

  const sortNewestFirst = (list: CatalogItemExtended[]): CatalogItemExtended[] =>
    [...list].sort((a, b) => {
      const da = a.releaseDate ? Date.parse(a.releaseDate) : 0;
      const db = b.releaseDate ? Date.parse(b.releaseDate) : 0;
      return db - da;
    });

  const pickUpcomingHonest = (
    nextYearList: CatalogItemExtended[],
    currentYearList: CatalogItemExtended[],
  ): CatalogItemExtended[] => {
    const confirmedFuture = [...nextYearList, ...currentYearList].filter(
      (item) => item.releaseDate && Date.parse(item.releaseDate) > nowMs,
    );
    // Unannounced titles from the current release year (real catalog items with no release date yet)
    const dateTba = currentYearList.filter((item) => !item.releaseDate);
    return dedupeCatalogItems([...sortNewestFirst(confirmedFuture), ...dateTba]).map((item) => ({
      ...item,
      releaseKind: 'theatrical',
      streamingStatus: 'Release date not announced',
    }));
  };

  try {
    const [
      popularMovies,
      popularSeries,
      topMovies,
      topSeries,
      yearMovies,
      yearSeries,
      nextYearMovies,
      nextYearSeries,
    ] = await Promise.all([
      fetchCatalogPage({ mediaType: 'movie', catalogId: 'top', signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'series', catalogId: 'top', signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'movie', catalogId: 'imdbRating', signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'series', catalogId: 'imdbRating', signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'movie', catalogId: 'year', genre: currentYear, signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'series', catalogId: 'year', genre: currentYear, signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'movie', catalogId: 'year', genre: nextYear, signal: options?.signal }),
      fetchCatalogPage({ mediaType: 'series', catalogId: 'year', genre: nextYear, signal: options?.signal }),
    ]);

    const sortedLatestMovies = sortNewestFirst(
      yearMovies.filter((m) => !m.releaseDate || Date.parse(m.releaseDate) <= nowMs),
    );
    const sortedLatestSeries = sortNewestFirst(
      yearSeries.filter((s) => !s.releaseDate || Date.parse(s.releaseDate) <= nowMs),
    );
    const upcomingMovies = pickUpcomingHonest(nextYearMovies, yearMovies);
    const upcomingSeries = pickUpcomingHonest(nextYearSeries, yearSeries);

    const snapshot: DiscoveryCacheSnapshot = {
      lastSuccessfulRefreshAt: Date.now(),
      popularMovies: popularMovies.slice(0, 60),
      popularSeries: popularSeries.slice(0, 60),
      topMovies: topMovies.slice(0, 48),
      topSeries: topSeries.slice(0, 48),
      recentMovies: (sortedLatestMovies.length > 0 ? sortedLatestMovies : yearMovies).slice(0, 48),
      recentSeries: (sortedLatestSeries.length > 0 ? sortedLatestSeries : yearSeries).slice(0, 48),
      upcomingMovies: upcomingMovies.slice(0, 36),
      upcomingSeries: upcomingSeries.slice(0, 36),
      genreBuckets: existing?.genreBuckets ?? {},
    };

    // Only replace cache if we received real catalog data
    if (snapshot.popularMovies.length > 0 || snapshot.popularSeries.length > 0) {
      writeDailyDiscoveryCache(snapshot);
      return snapshot;
    }
    return existing ?? snapshot;
  } catch {
    if (existing) return existing;
    return {
      lastSuccessfulRefreshAt: 0,
      popularMovies: [],
      popularSeries: [],
      topMovies: [],
      topSeries: [],
      recentMovies: [],
      recentSeries: [],
      upcomingMovies: [],
      upcomingSeries: [],
      genreBuckets: {},
    };
  }
}

/**
 * Fetches rich metadata (cast, director, genres, description, release date) from Cinemeta
 * to enrich watch history entries for better multi-signal recommendations.
 */
export async function fetchItemMetadata(
  mediaType: 'movie' | 'series',
  id: string,
): Promise<Partial<CatalogItemExtended> | null> {
  try {
    const res = await fetch(`${CINEMETA_BASE}/meta/${mediaType}/${encodeURIComponent(id)}.json`);
    if (!res.ok) return null;
    const data = await res.json();
    const meta = data?.meta;
    if (!meta) return null;
    return {
      title: String(meta.name ?? ''),
      year: String(meta.releaseInfo ?? '').slice(0, 4) || undefined,
      genres: Array.isArray(meta.genres) ? meta.genres.map(String) : [],
      cast: Array.isArray(meta.cast) ? meta.cast.map(String) : [],
      director: Array.isArray(meta.director) && meta.director.length > 0 ? String(meta.director[0]) : undefined,
      description: typeof meta.description === 'string' ? meta.description : undefined,
      rating: meta.imdbRating ? String(meta.imdbRating) : undefined,
      poster: resolvePosterFallback(meta.poster, id),
      background: typeof meta.background === 'string' ? meta.background.replace(/^http:\/\//i, 'https://') : undefined,
      releaseDate: parseValidReleaseDate(meta.released),
    };
  } catch {
    return null;
  }
}
