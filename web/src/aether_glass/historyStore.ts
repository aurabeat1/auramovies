/**
 * Unlimited Viewing History Store for Aura Web.
 *
 * - Reads existing `am-prog-{mediaId}-{epId|movie}` progress records written by WatchPage/AuraWebPage.
 * - Stores rich watch history entries without any fixed count or time cutoff (no 10/20/50/30-day limit).
 * - Uses IndexedDB when available so large histories never exhaust localStorage quota,
 *   with a safe localStorage mirror/fallback.
 */

export interface WatchHistoryRecord {
  id: string;
  mediaType: 'movie' | 'series';
  title: string;
  year?: string;
  poster?: string;
  background?: string;
  genres: string[];
  cast: string[];
  director?: string;
  description?: string;
  rating?: string;
  firstWatchedAt: number;
  lastWatchedAt: number;
  watchCount: number;
  lastPositionSec: number;
  durationSec: number;
  completionRatio: number;
  completed: boolean;
  episodeId?: string;
}

const HISTORY_STORAGE_KEY = 'auramovies-watch-history-v1';
const DB_NAME = 'auramovies_history_db';
const STORE_NAME = 'watch_history';

function recordKey(id: string, mediaType: 'movie' | 'series'): string {
  return `${mediaType}:${id}`;
}

function readLocalHistory(): WatchHistoryRecord[] {
  try {
    const raw = window.localStorage.getItem(HISTORY_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function writeLocalHistory(records: WatchHistoryRecord[]): void {
  try {
    window.localStorage.setItem(HISTORY_STORAGE_KEY, JSON.stringify(records));
  } catch {
    // Quota reached: IndexedDB holds the unlimited authoritative copy.
  }
}

function openHistoryDb(): Promise<IDBDatabase | null> {
  if (typeof indexedDB === 'undefined') return Promise.resolve(null);
  return new Promise((resolve) => {
    try {
      const req = indexedDB.open(DB_NAME, 1);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME, { keyPath: 'storageKey' });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => resolve(null);
    } catch {
      resolve(null);
    }
  });
}

/**
 * Loads the ENTIRE available viewing history with no record-count or age cutoff.
 * Also merges any legacy `am-prog-*` progress keys found in localStorage.
 */
export async function loadAllWatchHistory(): Promise<WatchHistoryRecord[]> {
  const byKey = new Map<string, WatchHistoryRecord>();

  // 1. Load IndexedDB unlimited records if available
  const db = await openHistoryDb();
  if (db) {
    try {
      const idbRows = await new Promise<Array<WatchHistoryRecord & { storageKey?: string }>>((resolve) => {
        const tx = db.transaction(STORE_NAME, 'readonly');
        const store = tx.objectStore(STORE_NAME);
        const req = store.getAll();
        req.onsuccess = () => resolve(Array.isArray(req.result) ? req.result : []);
        req.onerror = () => resolve([]);
      });
      for (const row of idbRows) {
        if (!row?.id) continue;
        byKey.set(recordKey(row.id, row.mediaType), row);
      }
    } catch {
      // Fall back to localStorage copy
    } finally {
      db.close();
    }
  }

  // 2. Merge localStorage records (never overwriting newer IDB entries)
  for (const rec of readLocalHistory()) {
    if (!rec?.id) continue;
    const key = recordKey(rec.id, rec.mediaType);
    const existing = byKey.get(key);
    if (!existing || rec.lastWatchedAt > existing.lastWatchedAt) {
      byKey.set(key, rec);
    }
  }

  // 3. Read existing WatchPage / AuraWebPage progress keys (`am-prog-{id}-{ep|movie}`)
  try {
    for (let i = 0; i < window.localStorage.length; i += 1) {
      const k = window.localStorage.key(i);
      if (!k || !k.startsWith('am-prog-')) continue;
      const rest = k.slice('am-prog-'.length);
      const isMovie = rest.endsWith('-movie');
      const mediaId = isMovie ? rest.slice(0, -'-movie'.length) : rest.split(':')[0];
      if (!mediaId) continue;
      const sec = Number(window.localStorage.getItem(k) || '0');
      if (!Number.isFinite(sec) || sec <= 5) continue;
      const mediaType: 'movie' | 'series' = isMovie ? 'movie' : 'series';
      const key = recordKey(mediaId, mediaType);
      const existing = byKey.get(key);
      if (existing) {
        if (sec > existing.lastPositionSec) {
          byKey.set(key, { ...existing, lastPositionSec: sec });
        }
      } else {
        byKey.set(key, {
          id: mediaId,
          mediaType,
          title: mediaId,
          genres: [],
          cast: [],
          firstWatchedAt: Date.now(),
          lastWatchedAt: Date.now(),
          watchCount: 1,
          lastPositionSec: sec,
          durationSec: 0,
          completionRatio: 0,
          completed: false,
          episodeId: isMovie ? undefined : rest.slice(mediaId.length + 1),
        });
      }
    }
  } catch {
    // ignore storage access issues
  }

  return Array.from(byKey.values()).sort((a, b) => b.lastWatchedAt - a.lastWatchedAt);
}

/**
 * Records or updates a viewing event without deleting older records.
 * Preserves `firstWatchedAt` and increments `watchCount` on repeat watches.
 */
export async function recordWatchHistory(input: {
  id: string;
  mediaType: 'movie' | 'series';
  title: string;
  year?: string;
  poster?: string;
  background?: string;
  genres?: string[];
  cast?: string[];
  director?: string;
  description?: string;
  rating?: string;
  lastPositionSec?: number;
  durationSec?: number;
  episodeId?: string;
  incrementWatchCount?: boolean;
}): Promise<void> {
  const now = Date.now();
  const key = recordKey(input.id, input.mediaType);
  const existingAll = await loadAllWatchHistory();
  const existing = existingAll.find((r) => recordKey(r.id, r.mediaType) === key);

  const lastPositionSec = input.lastPositionSec ?? existing?.lastPositionSec ?? 0;
  const durationSec = input.durationSec ?? existing?.durationSec ?? 0;
  const completionRatio =
    durationSec > 0 ? Math.min(1, Math.max(0, lastPositionSec / durationSec)) : existing?.completionRatio ?? 0;
  const completed = completionRatio >= 0.9 || Boolean(existing?.completed && input.incrementWatchCount === false);

  const merged: WatchHistoryRecord = {
    id: input.id,
    mediaType: input.mediaType,
    title: input.title || existing?.title || input.id,
    year: input.year ?? existing?.year,
    poster: input.poster ?? existing?.poster,
    background: input.background ?? existing?.background,
    genres: input.genres && input.genres.length > 0 ? input.genres : existing?.genres ?? [],
    cast: input.cast && input.cast.length > 0 ? input.cast : existing?.cast ?? [],
    director: input.director ?? existing?.director,
    description: input.description ?? existing?.description,
    rating: input.rating ?? existing?.rating,
    firstWatchedAt: existing?.firstWatchedAt ?? now,
    lastWatchedAt: now,
    watchCount: existing
      ? existing.watchCount + (input.incrementWatchCount ? 1 : 0)
      : 1,
    lastPositionSec,
    durationSec,
    completionRatio,
    completed,
    episodeId: input.episodeId ?? existing?.episodeId,
  };

  const nextAll = [
    merged,
    ...existingAll.filter((r) => recordKey(r.id, r.mediaType) !== key),
  ];

  // Mirror full list to localStorage (fails silently if quota is exceeded; IndexedDB stays authoritative)
  writeLocalHistory(nextAll);

  const db = await openHistoryDb();
  if (db) {
    try {
      await new Promise<void>((resolve) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).put({ ...merged, storageKey: key });
        tx.oncomplete = () => resolve();
        tx.onerror = () => resolve();
      });
    } catch {
      // ignore IndexedDB errors
    } finally {
      db.close();
    }
  }
}

/**
 * Returns ONLY genuinely unfinished titles with real playback progress.
 * Completed titles are excluded; zero progress is never fabricated.
 */
export function selectContinueWatching(history: WatchHistoryRecord[]): WatchHistoryRecord[] {
  return history
    .filter((rec) => {
      if (rec.completed) return false;
      if (rec.durationSec > 0) {
        return rec.completionRatio > 0.02 && rec.completionRatio < 0.9;
      }
      return rec.lastPositionSec >= 10;
    })
    .sort((a, b) => b.lastWatchedAt - a.lastWatchedAt);
}
