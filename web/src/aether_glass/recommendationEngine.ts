import type { WatchHistoryRecord } from './historyStore';
import { selectContinueWatching } from './historyStore';
import type { CatalogItemExtended, DiscoveryCacheSnapshot } from './dailyDiscovery';
import { MOVIE_DISCOVERY_GENRES, SERIES_DISCOVERY_GENRES } from './dailyDiscovery';

export type RecommendationMode = 'personalized' | 'discovery';

export interface RecommendationCategory {
  id: string;
  title: string;
  type: 'personalized' | 'discovery' | 'continue_watching' | 'upcoming';
  reason: string;
  source: string;
  items: CatalogItemExtended[];
  pagination?: {
    mediaType: 'movie' | 'series';
    catalogId: 'top' | 'imdbRating' | 'year';
    genre?: string;
    nextSkip: number;
    hasMore: boolean;
  };
}

export interface HomeRecommendationPlan {
  mode: RecommendationMode;
  hero: {
    item: CatalogItemExtended;
    badge: string;
    reason: string;
  } | null;
  categories: RecommendationCategory[];
  topGenres: string[];
  historyCount: number;
}

export interface RankingWeights {
  genre: number;
  cast: number;
  director: number;
  franchise: number;
  keyword: number;
  popularity: number;
  rating: number;
  recency: number;
  repeatViewMultiplier: number;
  completionBoost: number;
}

export const DEFAULT_RANKING_WEIGHTS: RankingWeights = {
  genre: 3.0,
  cast: 2.2,
  director: 2.5,
  franchise: 1.8, // intentionally capped below genre so one franchise never dominates
  keyword: 1.4,
  popularity: 0.9,
  rating: 1.1,
  recency: 0.6,
  repeatViewMultiplier: 0.85,
  completionBoost: 0.5,
};

const STOP_WORDS = new Set([
  'the', 'and', 'for', 'with', 'from', 'into', 'that', 'this', 'their', 'about',
  'when', 'will', 'have', 'been', 'part', 'movie', 'series', 'story', 'world',
  'must', 'after', 'before', 'over', 'under', 'back', 'more', 'only',
]);

function tokenize(text: string | undefined): Set<string> {
  const out = new Set<string>();
  if (!text) return out;
  for (const raw of text.toLowerCase().split(/[^a-z0-9]+/)) {
    if (raw.length >= 4 && !STOP_WORDS.has(raw)) {
      out.add(raw);
    }
  }
  return out;
}

function franchiseRoot(title: string): string {
  return title
    .toLowerCase()
    .split(/[:\-–—]/)[0]
    .replace(/\b(part|chapter|volume|vol|season|ii|iii|iv|v|\d+)\b/g, '')
    .trim();
}

export interface TasteProfile {
  genreScores: Map<string, number>;
  castScores: Map<string, number>;
  directorScores: Map<string, number>;
  franchiseScores: Map<string, number>;
  keywordScores: Map<string, number>;
  watchedIds: Set<string>;
}

/**
 * Builds an aggregated taste profile across the ENTIRE viewing history
 * with zero record-count or time-based cutoff. Older records stay influential;
 * recent and repeatedly watched items receive a gentle multiplier boost.
 */
export function buildTasteProfile(
  history: WatchHistoryRecord[],
  weights: RankingWeights = DEFAULT_RANKING_WEIGHTS,
  nowMs: number = Date.now(),
): TasteProfile {
  const genreScores = new Map<string, number>();
  const castScores = new Map<string, number>();
  const directorScores = new Map<string, number>();
  const franchiseScores = new Map<string, number>();
  const keywordScores = new Map<string, number>();
  const watchedIds = new Set<string>();

  const bump = (map: Map<string, number>, key: string, delta: number) => {
    if (!key) return;
    map.set(key, (map.get(key) ?? 0) + delta);
  };

  for (const entry of history) {
    watchedIds.add(`${entry.mediaType}:${entry.id}`);
    const repeatFactor = 1 + Math.log2(1 + Math.max(0, entry.watchCount - 1)) * weights.repeatViewMultiplier;
    const completionFactor = entry.completed ? 1 + weights.completionBoost : 0.75 + 0.5 * entry.completionRatio;
    // Gentle recency factor: floors at 0.65 so years-old favourites NEVER drop out!
    const ageDays = Math.max(0, (nowMs - entry.lastWatchedAt) / (1000 * 60 * 60 * 24));
    const recencyFactor = Math.max(0.65, 1 - ageDays / 1800) * weights.recency + (1 - weights.recency);
    const signal = repeatFactor * completionFactor * recencyFactor;

    for (const g of entry.genres) {
      bump(genreScores, g.toLowerCase(), signal);
    }
    for (const c of entry.cast.slice(0, 8)) {
      bump(castScores, c.toLowerCase(), signal);
    }
    if (entry.director) {
      bump(directorScores, entry.director.toLowerCase(), signal);
    }
    const fRoot = franchiseRoot(entry.title);
    if (fRoot.length >= 3) {
      bump(franchiseScores, fRoot, signal);
    }
    for (const kw of tokenize(`${entry.title} ${entry.description ?? ''}`)) {
      bump(keywordScores, kw, signal * 0.45);
    }
  }

  return { genreScores, castScores, directorScores, franchiseScores, keywordScores, watchedIds };
}

export function scoreCandidate(
  item: CatalogItemExtended,
  profile: TasteProfile,
  weights: RankingWeights = DEFAULT_RANKING_WEIGHTS,
  usedInPreviousRows: Set<string> = new Set(),
  seedFranchiseCounts?: Map<string, number>,
): number {
  const key = `${item.mediaType}:${item.id}`;
  if (profile.watchedIds.has(key)) return -1;

  let score = 0;
  for (const g of item.genres ?? []) {
    score += (profile.genreScores.get(g.toLowerCase()) ?? 0) * weights.genre;
  }
  for (const c of item.cast ?? []) {
    score += (profile.castScores.get(c.toLowerCase()) ?? 0) * weights.cast;
  }
  if (item.director) {
    score += (profile.directorScores.get(item.director.toLowerCase()) ?? 0) * weights.director;
  }
  const fRoot = franchiseRoot(item.title);
  if (fRoot.length >= 3) {
    const fScore = profile.franchiseScores.get(fRoot) ?? 0;
    const franchiseCount = seedFranchiseCounts?.get(fRoot) ?? 0;
    // Cap franchise dominance so diverse similar titles surface too
    const capPenalty = franchiseCount >= 2 ? 0.25 : 1;
    score += Math.min(fScore, 2.5) * weights.franchise * capPenalty;
  }
  for (const kw of tokenize(`${item.title} ${item.description ?? ''}`)) {
    score += Math.min(profile.keywordScores.get(kw) ?? 0, 1.5) * weights.keyword;
  }

  const rating = Number(item.rating);
  if (Number.isFinite(rating) && rating > 0) {
    score += (rating / 10) * weights.rating;
  }
  score += weights.popularity * 0.4;

  if (usedInPreviousRows.has(key)) {
    score *= 0.32;
  }

  return score;
}

export function rankForSeed(
  seed: WatchHistoryRecord,
  candidates: CatalogItemExtended[],
  weights: RankingWeights = DEFAULT_RANKING_WEIGHTS,
): CatalogItemExtended[] {
  const seedProfile = buildTasteProfile([seed], weights);
  const franchiseCounts = new Map<string, number>();

  const scored = candidates
    .filter((c) => c.id !== seed.id)
    .map((item) => ({
      item,
      score: scoreCandidate(item, seedProfile, weights),
    }))
    .filter((s) => s.score > 0.4)
    .sort((a, b) => b.score - a.score);

  // Enforce diversity so a single franchise never occupies all slots
  const out: CatalogItemExtended[] = [];
  for (const { item } of scored) {
    const fRoot = franchiseRoot(item.title);
    const count = franchiseCounts.get(fRoot) ?? 0;
    if (fRoot.length >= 3 && count >= 3) continue;
    franchiseCounts.set(fRoot, count + 1);
    out.push(item);
    if (out.length >= 24) break;
  }
  return out;
}

function uniqueSlug(prefix: string, label: string): string {
  return `${prefix}-${label.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '')}`;
}

function pickUnique(
  items: CatalogItemExtended[],
  usedGlobal: Set<string>,
  limit: number = 24,
): CatalogItemExtended[] {
  const localSeen = new Set<string>();
  const out: CatalogItemExtended[] = [];
  for (const item of items) {
    const key = `${item.mediaType}:${item.id}`;
    if (localSeen.has(key) || usedGlobal.has(key)) continue;
    localSeen.add(key);
    out.push(item);
    if (out.length >= limit) break;
  }
  return out;
}

/**
 * Generates an extensible, recommendation-first Home Screen plan.
 *
 * - Always enabled (zero ON/OFF switch).
 * - Automatically runs in Personalized Mode when history exists, and Discovery Mode for first-time users.
 * - Never emits empty categories or duplicate category IDs.
 */
export function buildHomeRecommendationPlan(
  history: WatchHistoryRecord[],
  snapshot: DiscoveryCacheSnapshot,
  weights: RankingWeights = DEFAULT_RANKING_WEIGHTS,
): HomeRecommendationPlan {
  const isPersonalized = history.length > 0;
  const mode: RecommendationMode = isPersonalized ? 'personalized' : 'discovery';
  const poolMap = new Map<string, CatalogItemExtended>();
  const addPool = (list: CatalogItemExtended[]) => {
    for (const item of list) poolMap.set(`${item.mediaType}:${item.id}`, item);
  };
  addPool(snapshot.popularMovies);
  addPool(snapshot.popularSeries);
  addPool(snapshot.topMovies);
  addPool(snapshot.topSeries);
  addPool(snapshot.recentMovies);
  addPool(snapshot.recentSeries);
  Object.values(snapshot.genreBuckets).forEach(addPool);
  const fullPool = Array.from(poolMap.values());

  const categories: RecommendationCategory[] = [];
  const usedIds = new Set<string>();
  const usedCategoryIds = new Set<string>();

  const pushCategory = (cat: RecommendationCategory) => {
    if (!cat.items || cat.items.length === 0) return;
    if (usedCategoryIds.has(cat.id)) return;
    usedCategoryIds.add(cat.id);
    categories.push(cat);
    for (const it of cat.items) usedIds.add(`${it.mediaType}:${it.id}`);
  };

  let hero: HomeRecommendationPlan['hero'] = null;
  let topGenres: string[] = [];

  if (isPersonalized) {
    const profile = buildTasteProfile(history, weights);
    topGenres = Array.from(profile.genreScores.entries())
      .sort((a, b) => b[1] - a[1])
      .slice(0, 6)
      .map(([g]) => g.replace(/\b\w/g, (ch) => ch.toUpperCase()));

    // 1. Recommended For You (ranked across ALL unlimited history)
    const rankedAll = fullPool
      .map((item) => ({ item, score: scoreCandidate(item, profile, weights, usedIds) }))
      .filter((x) => x.score > 0)
      .sort((a, b) => b.score - a.score)
      .map((x) => x.item);

    const recForYou = rankedAll.slice(0, 24);
    if (recForYou.length > 0) {
      hero = {
        item: recForYou[0],
        badge: 'Recommended For You',
        reason: topGenres.length > 0
          ? `Based on your watch history in ${topGenres.slice(0, 2).join(' & ')}`
          : 'Based on your viewing history',
      };
      pushCategory({
        id: 'recommended-for-you',
        title: 'Recommended For You',
        type: 'personalized',
        reason: hero.reason,
        source: 'AuraMovies Recommendation Engine',
        items: recForYou,
      });
    }

    // 2. Continue Watching (only genuine unfinished records)
    const unfinished = selectContinueWatching(history);
    if (unfinished.length > 0) {
      const cwItems: CatalogItemExtended[] = unfinished.slice(0, 20).map((r) => ({
        id: r.id,
        title: r.title,
        year: r.year ?? '—',
        mediaType: r.mediaType,
        rating: r.rating ?? '—',
        description: r.description ?? '',
        poster: r.poster,
        background: r.background,
        genres: r.genres,
        source: 'Continue Watching',
      }));
      pushCategory({
        id: 'continue-watching',
        title: 'Continue Watching',
        type: 'continue_watching',
        reason: 'Resume where you left off',
        source: 'Local Playback Progress',
        items: cwItems,
      });
    }

    // 3. Because You Watched... (up to 3 diverse seeds across full history including older favourites)
    const seedCandidates: WatchHistoryRecord[] = [];
    const seenSeedGenres = new Set<string>();
    const byRecency = [...history].sort((a, b) => b.lastWatchedAt - a.lastWatchedAt);
    const byRepeats = [...history].sort((a, b) => b.watchCount - a.watchCount);
    for (const candidate of [...byRecency.slice(0, 2), ...byRepeats.slice(0, 2), byRecency[byRecency.length - 1]]) {
      if (!candidate) continue;
      if (seedCandidates.some((s) => s.id === candidate.id && s.mediaType === candidate.mediaType)) continue;
      const gKey = candidate.genres[0]?.toLowerCase() ?? candidate.id;
      if (seedCandidates.length >= 3) break;
      if (!seenSeedGenres.has(gKey) || seedCandidates.length === 0) {
        seenSeedGenres.add(gKey);
        seedCandidates.push(candidate);
      }
    }

    for (const seed of seedCandidates) {
      const similar = rankForSeed(seed, fullPool, weights);
      if (similar.length >= 3) {
        pushCategory({
          id: uniqueSlug('because-you-watched', seed.title || seed.id),
          title: `Because You Watched ${seed.title}`,
          type: 'personalized',
          reason: seed.genres.length > 0
            ? `Similar ${seed.genres.slice(0, 2).join(', ')} titles & themes`
            : 'Similar metadata & popularity',
          source: 'AuraMovies Recommendation Engine',
          items: similar,
        });
      }
    }

    // 4. Genre-specific personalized rows based on user taste
    for (const genre of topGenres.slice(0, 4)) {
      const matching = fullPool.filter((i) =>
        (i.genres ?? []).some((g) => g.toLowerCase() === genre.toLowerCase()),
      );
      if (matching.length >= 4) {
        pushCategory({
          id: uniqueSlug('taste-genre', genre),
          title: `More ${genre} For Your Taste`,
          type: 'personalized',
          reason: `Matches your affinity for ${genre}`,
          source: 'Cinemeta',
          items: pickUnique(matching, new Set(), 24),
          pagination: {
            mediaType: 'movie',
            catalogId: 'top',
            genre,
            nextSkip: 100,
            hasMore: true,
          },
        });
      }
    }
  } else {
    // First-time user: Discovery Mode (NO fake personalized labels!)
    const featured = snapshot.recentMovies[0] ?? snapshot.popularMovies[0] ?? snapshot.popularSeries[0];
    if (featured) {
      hero = {
        item: featured,
        badge: 'Featured Discovery',
        reason: 'Popular right now on AuraMovies',
      };
    }
  }

  // Latest & Upcoming placed right up front (never buried below 20 genre rows)
  const latestYear = String(new Date().getFullYear());
  pushCategory({
    id: 'latest-movies',
    title: `Latest Movies (${latestYear})`,
    type: 'discovery',
    reason: 'Newest releases from Cinemeta year catalog',
    source: 'Cinemeta',
    items: pickUnique(snapshot.recentMovies, new Set(), 24),
    pagination: {
      mediaType: 'movie',
      catalogId: 'year',
      genre: latestYear,
      nextSkip: 100,
      hasMore: true,
    },
  });

  pushCategory({
    id: 'latest-series',
    title: `Latest Series (${latestYear})`,
    type: 'discovery',
    reason: 'Newest TV series releases',
    source: 'Cinemeta',
    items: pickUnique(snapshot.recentSeries, new Set(), 24),
    pagination: {
      mediaType: 'series',
      catalogId: 'year',
      genre: latestYear,
      nextSkip: 100,
      hasMore: true,
    },
  });

  if (snapshot.upcomingMovies.length > 0) {
    pushCategory({
      id: 'upcoming-theatrical-movies',
      title: 'Upcoming Movies (Theatrical / TBA)',
      type: 'upcoming',
      reason: 'Confirmed future dates & unannounced catalog entries',
      source: 'Cinemeta',
      items: snapshot.upcomingMovies.map((m) => ({
        ...m,
        streamingStatus: m.streamingStatus ?? 'Release date not announced',
      })),
      pagination: {
        mediaType: 'movie',
        catalogId: 'year',
        genre: latestYear,
        nextSkip: 100,
        hasMore: true,
      },
    });
  }

  if (snapshot.upcomingSeries.length > 0) {
    pushCategory({
      id: 'upcoming-series',
      title: 'Upcoming Series (TBA)',
      type: 'upcoming',
      reason: 'Verified catalog entries awaiting release dates',
      source: 'Cinemeta',
      items: snapshot.upcomingSeries.map((s) => ({
        ...s,
        streamingStatus: s.streamingStatus ?? 'Release date not announced',
      })),
      pagination: {
        mediaType: 'series',
        catalogId: 'year',
        genre: latestYear,
        nextSkip: 100,
        hasMore: true,
      },
    });
  }

  // Core Discovery & Series rows
  pushCategory({
    id: 'popular-movies',
    title: 'Popular Movies',
    type: 'discovery',
    reason: 'Most popular films right now',
    source: 'Cinemeta',
    items: pickUnique(snapshot.popularMovies, new Set(), 24),
    pagination: { mediaType: 'movie', catalogId: 'top', nextSkip: 100, hasMore: true },
  });

  pushCategory({
    id: 'top-rated-movies',
    title: 'Top Rated Movies',
    type: 'discovery',
    reason: 'Highest IMDb rated films',
    source: 'Cinemeta',
    items: pickUnique(snapshot.topMovies, new Set(), 24),
    pagination: { mediaType: 'movie', catalogId: 'imdbRating', nextSkip: 100, hasMore: true },
  });

  pushCategory({
    id: 'popular-series',
    title: 'Popular Series',
    type: 'discovery',
    reason: 'Trending television series',
    source: 'Cinemeta',
    items: pickUnique(snapshot.popularSeries, new Set(), 24),
    pagination: { mediaType: 'series', catalogId: 'top', nextSkip: 100, hasMore: true },
  });

  pushCategory({
    id: 'top-rated-series',
    title: 'Top Rated Series',
    type: 'discovery',
    reason: 'Critically acclaimed series',
    source: 'Cinemeta',
    items: pickUnique(snapshot.topSeries, new Set(), 24),
    pagination: { mediaType: 'series', catalogId: 'imdbRating', nextSkip: 100, hasMore: true },
  });

  // Dynamic genre discovery rows (extensible, no fixed maximum)
  for (const genre of MOVIE_DISCOVERY_GENRES) {
    const preloaded = snapshot.genreBuckets[`movie:${genre}`];
    const items = preloaded && preloaded.length > 0
      ? preloaded
      : fullPool.filter(
          (i) => i.mediaType === 'movie' && (i.genres ?? []).some((g) => g.toLowerCase() === genre.toLowerCase()),
        );
    if (items.length >= 4) {
      pushCategory({
        id: uniqueSlug('popular-movie-genre', genre),
        title: `Popular ${genre} Movies`,
        type: 'discovery',
        reason: `Top ${genre} titles`,
        source: 'Cinemeta',
        items: pickUnique(items, new Set(), 24),
        pagination: { mediaType: 'movie', catalogId: 'top', genre, nextSkip: 100, hasMore: true },
      });
    }
  }

  for (const genre of SERIES_DISCOVERY_GENRES) {
    const preloaded = snapshot.genreBuckets[`series:${genre}`];
    const items = preloaded && preloaded.length > 0
      ? preloaded
      : fullPool.filter(
          (i) => i.mediaType === 'series' && (i.genres ?? []).some((g) => g.toLowerCase() === genre.toLowerCase()),
        );
    if (items.length >= 4) {
      pushCategory({
        id: uniqueSlug('popular-series-genre', genre),
        title: `Popular ${genre} Series`,
        type: 'discovery',
        reason: `Top ${genre} TV shows`,
        source: 'Cinemeta',
        items: pickUnique(items, new Set(), 24),
        pagination: { mediaType: 'series', catalogId: 'top', genre, nextSkip: 100, hasMore: true },
      });
    }
  }

  return {
    mode,
    hero,
    categories,
    topGenres,
    historyCount: history.length,
  };
}
