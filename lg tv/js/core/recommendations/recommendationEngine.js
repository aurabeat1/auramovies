/**
 * Always-enabled, multi-signal Recommendation Engine for LG webOS & Tizen TV.
 * Zero arbitrary history cutoff — processes the full viewing history array.
 */

const STOP_WORDS = new Set([
  "the", "and", "for", "with", "from", "into", "that", "this", "their", "about",
  "part", "movie", "series", "story", "world", "after", "before", "over", "under"
]);

function tokenize(text) {
  const out = new Set();
  if (!text) return out;
  for (const raw of String(text).toLowerCase().split(/[^a-z0-9]+/)) {
    if (raw.length >= 4 && !STOP_WORDS.has(raw)) out.add(raw);
  }
  return out;
}

function franchiseRoot(title) {
  return String(title || "")
    .toLowerCase()
    .split(/[:\-–—]/)[0]
    .replace(/\b(part|chapter|volume|vol|season|ii|iii|iv|v|\d+)\b/g, "")
    .trim();
}

function releaseKey(item) {
  const raw = String(item?.released || "").trim().slice(0, 10);
  if (/^\d{4}/.test(raw)) return raw;
  const yr = String(item?.releaseInfo || "").trim().slice(0, 4);
  return /^\d{4}$/.test(yr) ? yr : "";
}

function buildDiscoveryFreshnessRows(pool = []) {
  const out = [];
  const dated = pool
    .map((item) => ({ item, key: releaseKey(item) }))
    .filter((x) => x.key.length >= 4)
    .sort((a, b) => b.key.localeCompare(a.key));
  const latestYear = dated[0] ? dated[0].key.slice(0, 4) : "";
  if (latestYear) {
    const latestItems = dated.filter((x) => x.key.startsWith(latestYear)).map((x) => x.item).slice(0, 24);
    if (latestItems.length > 0) {
      out.push({
        id: "latest-releases",
        title: `Latest Releases (${latestYear})`,
        type: "discovery",
        items: latestItems
      });
    }
    const upcomingTba = pool
      .filter((i) => !String(i?.released || "").trim() && String(i?.releaseInfo || "").trim().slice(0, 4) === latestYear)
      .slice(0, 24);
    if (upcomingTba.length > 0) {
      out.push({
        id: "upcoming-tba",
        title: "Upcoming (Theatrical / TBA)",
        type: "upcoming",
        subtitle: "Date TBA · Streaming release date not announced",
        items: upcomingTba
      });
    }
  }
  return out;
}

export function buildTvRecommendationPlan(history = [], catalogRows = [], nowMs = Date.now()) {
  const safeHistory = Array.isArray(history) ? history : [];
  const poolMap = new Map();
  const poolById = new Map();
  for (const row of catalogRows) {
    for (const item of row?.items || []) {
      if (item?.id) {
        const key = `${item.type || "movie"}:${item.id}`;
        if (!poolMap.has(key)) poolMap.set(key, item);
        if (!poolById.has(item.id)) poolById.set(item.id, item);
      }
    }
  }
  const pool = Array.from(poolMap.values());
  const nonEmptyCatalogs = catalogRows.filter((r) => Array.isArray(r?.items) && r.items.length > 0);
  const freshnessRows = buildDiscoveryFreshnessRows(pool);

  if (safeHistory.length === 0 || pool.length === 0) {
    return {
      mode: "discovery",
      rows: [...freshnessRows, ...nonEmptyCatalogs]
    };
  }

  const normalizedHistory = safeHistory
    .map((entry) => {
      const id = String(entry?.id || entry?.contentId || "").trim();
      if (!id) return null;
      const meta = poolById.get(id);
      const genres = Array.isArray(entry?.genres) && entry.genres.length > 0 ? entry.genres : meta?.genres || [];
      return {
        id,
        type: entry?.type || entry?.contentType || entry?.mediaType || meta?.type || "movie",
        title: entry?.title || entry?.name || meta?.name || "",
        genres,
        description: entry?.description || entry?.episodeDescription || meta?.description || "",
        lastWatchedAt: Number(entry?.lastWatchedAt || entry?.lastWatched || nowMs),
        watchCount: Number(entry?.watchCount || 1)
      };
    })
    .filter(Boolean);

  if (normalizedHistory.length === 0) {
    return {
      mode: "discovery",
      rows: [...freshnessRows, ...nonEmptyCatalogs]
    };
  }

  const watchedIds = new Set(normalizedHistory.map((h) => `${h.type}:${h.id}`));
  const genreScores = new Map();
  const franchiseScores = new Map();
  const keywordScores = new Map();

  for (const entry of normalizedHistory) {
    const ageDays = Math.max(0, (nowMs - entry.lastWatchedAt) / 86400000);
    const recency = Math.max(0.65, 1 - ageDays / 1800);
    const repeats = 1 + Math.log2(1 + Math.max(0, entry.watchCount - 1)) * 0.85;
    const weight = recency * repeats;
    for (const g of entry.genres || []) {
      const k = String(g).toLowerCase();
      genreScores.set(k, (genreScores.get(k) || 0) + weight);
    }
    const f = franchiseRoot(entry.title);
    if (f.length >= 3) franchiseScores.set(f, (franchiseScores.get(f) || 0) + weight);
    for (const kw of tokenize(`${entry.title} ${entry.description}`)) {
      keywordScores.set(kw, (keywordScores.get(kw) || 0) + weight * 0.45);
    }
  }

  const franchiseCount = new Map();
  const recommended = pool
    .filter((item) => !watchedIds.has(`${item.type || "movie"}:${item.id}`))
    .map((item) => {
      let score = 0;
      for (const g of item.genres || []) {
        score += (genreScores.get(String(g).toLowerCase()) || 0) * 3.0;
      }
      const f = franchiseRoot(item.name || item.title);
      if (f.length >= 3) score += Math.min(franchiseScores.get(f) || 0, 2.5) * 1.8;
      for (const kw of tokenize(`${item.name || item.title || ""} ${item.description || ""}`)) {
        score += Math.min(keywordScores.get(kw) || 0, 1.5) * 1.4;
      }
      const rating = Number(item.imdbRating || item.rating || 0);
      if (Number.isFinite(rating) && rating > 0) score += (rating / 10) * 1.1;
      return { item, score };
    })
    .filter((x) => x.score > 0.25)
    .sort((a, b) => b.score - a.score)
    .map((x) => x.item)
    .filter((item) => {
      const f = franchiseRoot(item.name || item.title);
      const count = franchiseCount.get(f) || 0;
      if (f.length >= 3 && count >= 3) return false;
      franchiseCount.set(f, count + 1);
      return true;
    })
    .slice(0, 24);

  const outRows = [];
  if (recommended.length > 0) {
    outRows.push({
      id: "recommended-for-you",
      title: "Recommended For You",
      type: "personalized",
      items: recommended
    });
  }
  const anchor = normalizedHistory.reduce((best, cur) => (cur.lastWatchedAt >= best.lastWatchedAt ? cur : best), normalizedHistory[0]);
  if (anchor && anchor.title) {
    const anchorGenres = new Set((anchor.genres || []).map((g) => String(g).toLowerCase()));
    const anchorRoot = franchiseRoot(anchor.title);
    const anchorKeywords = tokenize(`${anchor.title} ${anchor.description}`);
    const similar = pool
      .filter((item) => item.id !== anchor.id && !watchedIds.has(`${item.type || "movie"}:${item.id}`))
      .map((item) => {
        let score = 0;
        for (const g of item.genres || []) {
          if (anchorGenres.has(String(g).toLowerCase())) score += 3.0;
        }
        if (anchorRoot.length >= 3 && franchiseRoot(item.name || item.title) === anchorRoot) score += 2.5;
        let kwMatches = 0;
        for (const kw of tokenize(`${item.name || item.title || ""} ${item.description || ""}`)) {
          if (anchorKeywords.has(kw)) kwMatches += 1;
        }
        score += Math.min(kwMatches, 4) * 1.1;
        if (score <= 0) return null;
        return { item, score: score + (Number(item.imdbRating || 0) || 0) * 0.08 };
      })
      .filter(Boolean)
      .sort((a, b) => b.score - a.score)
      .map((x) => x.item)
      .slice(0, 24);
    if (similar.length >= 3) {
      outRows.push({
        id: "because-you-watched",
        title: `Because You Watched ${anchor.title}`,
        type: "personalized",
        items: similar
      });
    }
  }
  outRows.push(...freshnessRows, ...nonEmptyCatalogs);
  return { mode: "personalized", rows: outRows };
}
