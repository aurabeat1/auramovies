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

export function buildTvRecommendationPlan(history = [], catalogRows = [], nowMs = Date.now()) {
  const safeHistory = Array.isArray(history) ? history : [];
  const poolMap = new Map();
  for (const row of catalogRows) {
    for (const item of row?.items || []) {
      if (item?.id) poolMap.set(`${item.type || "movie"}:${item.id}`, item);
    }
  }
  const pool = Array.from(poolMap.values());

  if (safeHistory.length === 0 || pool.length === 0) {
    return {
      mode: "discovery",
      rows: catalogRows.filter((r) => Array.isArray(r?.items) && r.items.length > 0)
    };
  }

  const watchedIds = new Set(safeHistory.map((h) => `${h.type || h.mediaType || "movie"}:${h.id}`));
  const genreScores = new Map();
  const franchiseScores = new Map();
  const keywordScores = new Map();

  for (const entry of safeHistory) {
    const ageDays = Math.max(0, (nowMs - Number(entry.lastWatchedAt || nowMs)) / 86400000);
    const recency = Math.max(0.65, 1 - ageDays / 1800);
    const repeats = 1 + Math.log2(1 + Math.max(0, Number(entry.watchCount || 1) - 1)) * 0.85;
    const weight = recency * repeats;
    for (const g of entry.genres || []) {
      const k = String(g).toLowerCase();
      genreScores.set(k, (genreScores.get(k) || 0) + weight);
    }
    const f = franchiseRoot(entry.title || entry.name);
    if (f.length >= 3) franchiseScores.set(f, (franchiseScores.get(f) || 0) + weight);
    for (const kw of tokenize(`${entry.title || entry.name || ""} ${entry.description || ""}`)) {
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
  // Surface Latest Releases and Upcoming (Theatrical / TBA) prominently from real catalog metadata
  const releaseKey = (item) => {
    const raw = String(item.released || "").slice(0, 10);
    if (raw.length >= 4) return raw;
    const yr = String(item.releaseInfo || "").slice(0, 4);
    return /^\d{4}$/.test(yr) ? yr : "";
  };
  const dated = pool.filter((i) => releaseKey(i)).sort((a, b) => releaseKey(b).localeCompare(releaseKey(a)));
  const latestYear = dated[0] ? releaseKey(dated[0]).slice(0, 4) : "";
  if (latestYear) {
    const latestItems = dated.filter((i) => releaseKey(i).startsWith(latestYear)).slice(0, 24);
    if (latestItems.length > 0) {
      outRows.push({
        id: "latest-releases",
        title: `Latest Releases (${latestYear})`,
        type: "discovery",
        items: latestItems
      });
    }
    const upcomingTba = pool
      .filter((i) => !i.released && String(i.releaseInfo || "").slice(0, 4) === latestYear)
      .slice(0, 24);
    if (upcomingTba.length > 0) {
      outRows.push({
        id: "upcoming-tba",
        title: "Upcoming (Theatrical / TBA)",
        type: "upcoming",
        subtitle: "Date TBA · Streaming release date not announced",
        items: upcomingTba
      });
    }
  }
  for (const row of catalogRows) {
    if (Array.isArray(row?.items) && row.items.length > 0) outRows.push(row);
  }
  return { mode: "personalized", rows: outRows };
}
