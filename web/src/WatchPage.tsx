import React, { useEffect, useMemo, useRef, useState } from 'react';
import Hls from 'hls.js';
import type { User } from '@supabase/supabase-js';
import {
  ArrowLeft,
  Copy,
  ExternalLink,
  FastForward,
  Maximize,
  PictureInPicture2,
  Play,
  Rewind,
  Subtitles,
  X,
} from 'lucide-react';
import { supabase } from './supabase';
import type { InterfaceModeId } from './aether_glass/interfaceMode';
import {
  applyGlobalPaletteVars,
  clearGlobalPaletteVars,
  DEFAULT_DYNAMIC_PALETTE,
  extractArtworkPalette,
  resolveCorsArtworkUrl,
  type DynamicPalette,
} from './aether_glass/dynamicColor';
import { recordWatchHistory } from './aether_glass/historyStore';
import './aether_glass/aetherGlass.css';

interface WatchPageProps {
  user: User | null;
  mediaType: 'movie' | 'series';
  mediaId: string;
  onNavigate: (path: string) => void;
  interfaceMode?: InterfaceModeId;
}

interface MetaDetails {
  id: string;
  name: string;
  year: string;
  description: string;
  poster?: string;
  background?: string;
  imdbRating?: string;
  runtime?: string;
  genres: string[];
  cast: string[];
}

interface EpisodeItem {
  id: string;
  title: string;
  season: number;
  episode: number;
  overview?: string;
}

interface StreamOption {
  title: string;
  source: string;
  url: string;
  quality: '4K' | '1080p' | '720p' | '480p' | 'HLS' | 'HD';
  browserReady: boolean;
}

interface StreamAddon {
  name: string;
  baseUrl: string;
  types: string[];
}

const CINEMETA_BASE = 'https://v3-cinemeta.strem.io';

function detectQuality(text: string, url: string): StreamOption['quality'] {
  const s = `${text} ${url}`.toLowerCase();
  if (/(2160p|4k|uhd|1600p)/.test(s)) return '4K';
  if (/(1080p|fhd|full\s*hd)/.test(s)) return '1080p';
  if (/(720p|\bhd\b)/.test(s)) return '720p';
  if (/(540p|480p|360p|\bsd\b)/.test(s)) return '480p';
  if (/\.m3u8/.test(s)) return 'HLS';
  return 'HD';
}

const QUALITY_RANK: Record<StreamOption['quality'], number> = {
  '4K': 0,
  '1080p': 1,
  '720p': 2,
  '480p': 3,
  HLS: 4,
  HD: 5,
};

function isBrowserReady(text: string, url: string): boolean {
  const s = `${text} ${url}`.toLowerCase();
  if (/(\.mkv\b|hevc|x265|h\.?265|ac3|eac3|e-ac-3|dd5\.1|dts|truehd|atmos)/.test(s)) {
    return false;
  }
  if (/(\.mp4\b|\.webm\b|\.m3u8\b|\/hls\b|h\.?264|x264|avc)/.test(s)) {
    return true;
  }
  return false;
}

export default function WatchPage({
  user,
  mediaType,
  mediaId,
  onNavigate,
  interfaceMode = 'default',
}: WatchPageProps) {
  const [meta, setMeta] = useState<MetaDetails | null>(null);
  const [loadingMeta, setLoadingMeta] = useState(true);
  const [episodes, setEpisodes] = useState<EpisodeItem[]>([]);
  const [selectedSeason, setSelectedSeason] = useState<number>(1);
  const [selectedEpId, setSelectedEpId] = useState<string | null>(null);

  const [streamAddons, setStreamAddons] = useState<StreamAddon[]>([]);
  const [streams, setStreams] = useState<StreamOption[]>([]);
  const [loadingStreams, setLoadingStreams] = useState(false);
  const [qualityFilter, setQualityFilter] = useState<string>('All');
  const [copiedUrl, setCopiedUrl] = useState<string | null>(null);

  const [activeStream, setActiveStream] = useState<StreamOption | null>(null);
  const [playError, setPlayError] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [palette, setPalette] = useState<DynamicPalette>(DEFAULT_DYNAMIC_PALETTE);
  const [activeSubtitle, setActiveSubtitle] = useState<string>('');
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const lastHistorySaveRef = useRef(0);

  const progressKey = `am-prog-${mediaId}-${selectedEpId ?? 'movie'}`;

  // Load metadata & episodes from Cinemeta
  useEffect(() => {
    let active = true;
    const loadMeta = async () => {
      setLoadingMeta(true);
      try {
        const res = await fetch(
          `${CINEMETA_BASE}/meta/${encodeURIComponent(mediaType)}/${encodeURIComponent(mediaId)}.json`,
        );
        if (!res.ok) throw new Error('Failed to load title metadata.');
        const data = await res.json();
        const m = data?.meta;
        if (!active || !m) return;
        setMeta({
          id: String(m.id ?? mediaId),
          name: String(m.name ?? 'Untitled'),
          year: String(m.releaseInfo ?? m.year ?? '').slice(0, 4) || '—',
          description: String(m.description ?? 'No description available.'),
          poster: typeof m.poster === 'string' ? m.poster : undefined,
          background: typeof m.background === 'string' ? m.background : undefined,
          imdbRating: m.imdbRating ? String(m.imdbRating) : undefined,
          runtime: m.runtime ? String(m.runtime) : undefined,
          genres: Array.isArray(m.genres) ? m.genres.map(String) : [],
          cast: Array.isArray(m.cast) ? m.cast.slice(0, 6).map(String) : [],
        });

        if (mediaType === 'series' && Array.isArray(m.videos)) {
          const vids: EpisodeItem[] = m.videos
            .filter((v: Record<string, unknown>) => Number(v.season) > 0)
            .map((v: Record<string, unknown>) => ({
              id: String(v.id),
              title: String(v.title ?? v.name ?? `Episode ${v.episode}`),
              season: Number(v.season ?? 1),
              episode: Number(v.episode ?? 1),
              overview: typeof v.overview === 'string' ? v.overview : undefined,
            }));
          setEpisodes(vids);
          if (vids.length > 0) {
            setSelectedSeason(vids[0].season);
            setSelectedEpId(vids[0].id);
          }
        }
      } catch {
        if (active) {
          setMeta({
            id: mediaId,
            name: mediaId,
            year: '—',
            description: 'Metadata unavailable — checking your connected stream addons.',
            genres: [],
            cast: [],
          });
        }
      } finally {
        if (active) setLoadingMeta(false);
      }
    };
    loadMeta();
    return () => {
      active = false;
    };
  }, [mediaType, mediaId]);

  // Load user's stream addons from Supabase (cached for instant startup)
  useEffect(() => {
    const client = supabase;
    if (!user || !client) {
      setStreamAddons([]);
      return;
    }
    const cacheKey = `am-stream-addons-${user.id}`;
    try {
      const cached = localStorage.getItem(cacheKey);
      if (cached) {
        const parsed = JSON.parse(cached) as StreamAddon[];
        if (Array.isArray(parsed) && parsed.length > 0) {
          setStreamAddons(parsed);
        }
      }
    } catch {
      // ignore cache error
    }

    let active = true;
    const loadAddons = async () => {
      const { data: rows } = await client
        .from('user_addons')
        .select('name, manifest_url, enabled, created_at')
        .eq('enabled', true)
        .order('created_at', { ascending: true });
      if (!active || !rows) return;

      // Filter strictly to potential stream addons (skip subtitle/metadata/ratings/list packs)
      const candidates = rows
        .map((r) => ({ name: String(r.name), url: String(r.manifest_url || '').trim() }))
        .filter((r) => r.url.endsWith('.json'))
        .filter((r) => {
          const s = `${r.name} ${r.url}`.toLowerCase();
          return !/(sub|subtitle|rating|imdb|tmdb|mdblist|trakt|simkl|letterbox|serializd|radio|catalog|list|order|stinger|clockrr|cinemeta|recommendation|watched|spoiler|wiki|news|blog)/.test(s);
        });

      const settled = await Promise.allSettled(
        candidates.map(async (r) => {
          const controller = new AbortController();
          const timer = setTimeout(() => controller.abort(), 8000);
          try {
            const res = await fetch(r.url, { signal: controller.signal });
            if (!res.ok) throw new Error();
            const manifest = await res.json();
            const resources: string[] = Array.isArray(manifest?.resources)
              ? manifest.resources.map((x: unknown) =>
                  typeof x === 'string' ? x : String((x as { name?: string })?.name ?? ''),
                )
              : [];
            if (!resources.includes('stream')) return null;
            const types: string[] = Array.isArray(manifest?.types)
              ? manifest.types.map(String)
              : ['movie', 'series'];
            return {
              name: String(manifest?.name ?? r.name),
              baseUrl: r.url.replace(/\/manifest\.json$/i, ''),
              types,
            };
          } finally {
            clearTimeout(timer);
          }
        }),
      );

      if (!active) return;
      const seenBase = new Set<string>();
      const list: StreamAddon[] = [];
      for (const s of settled) {
        if (s.status === 'fulfilled' && s.value && !seenBase.has(s.value.baseUrl)) {
          seenBase.add(s.value.baseUrl);
          list.push(s.value);
        }
      }
      setStreamAddons(list);
      try {
        localStorage.setItem(cacheKey, JSON.stringify(list));
      } catch {
        // ignore quota error
      }
    };
    loadAddons();
    return () => {
      active = false;
    };
  }, [user]);

  // Fetch all streams progressively (show each addon's results immediately!)
  const streamTargetId = mediaType === 'series' ? selectedEpId : mediaId;
  useEffect(() => {
    setQualityFilter('All');
    if (!streamTargetId || streamAddons.length === 0) {
      setStreams([]);
      return;
    }
    let active = true;
    setLoadingStreams(true);
    setStreams([]);

    const matching = streamAddons.filter((sa) => sa.types.includes(mediaType));
    if (matching.length === 0) {
      setLoadingStreams(false);
      return;
    }

    let remaining = matching.length;
    matching.forEach(async (sa) => {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 15000);
      try {
        const res = await fetch(
          `${sa.baseUrl}/stream/${encodeURIComponent(mediaType)}/${encodeURIComponent(streamTargetId)}.json`,
          { signal: controller.signal },
        );
        if (!res.ok) return;
        const data = await res.json();
        const found: StreamOption[] = Array.isArray(data?.streams)
          ? data.streams
              .filter((s: Record<string, unknown>) => typeof s?.url === 'string')
              .map((s: Record<string, unknown>, i: number) => {
                const source = String(s.name ?? sa.name).replace(/\n/g, ' ');
                const title = String(s.title ?? s.description ?? s.name ?? `Stream ${i + 1}`).replace(/\n/g, ' · ');
                const url = String(s.url);
                return {
                  source,
                  title,
                  url,
                  quality: detectQuality(`${source} ${title}`, url),
                  browserReady: isBrowserReady(`${source} ${title}`, url),
                };
              })
          : [];
        if (active && found.length > 0) {
          setStreams((prev) => {
            const seen = new Set(prev.map((x) => x.url));
            const next = [...prev, ...found.filter((f) => !seen.has(f.url))];
            next.sort((a, b) => {
              const readyDiff = Number(b.browserReady) - Number(a.browserReady);
              if (readyDiff !== 0) return readyDiff;
              return QUALITY_RANK[a.quality] - QUALITY_RANK[b.quality];
            });
            return next;
          });
        }
      } catch {
        // skip slow/unreachable stream addon
      } finally {
        clearTimeout(timer);
        remaining -= 1;
        if (active && remaining <= 0) setLoadingStreams(false);
      }
    });

    return () => {
      active = false;
    };
  }, [mediaType, streamTargetId, streamAddons]);

  // Attach video player + hls.js
  useEffect(() => {
    const video = videoRef.current;
    const url = activeStream?.url;
    if (!video || !url) return;

    setPlayError(false);
    const isHls = /\.m3u8(\?|$)/i.test(url) || /\/hls\b/i.test(url);

    const restoreProgress = () => {
      const saved = Number(localStorage.getItem(progressKey) || '0');
      if (saved > 10 && Number.isFinite(saved)) {
        try {
          video.currentTime = saved;
        } catch {
          // ignore
        }
      }
    };

    if (isHls && Hls.isSupported()) {
      const hls = new Hls({
        enableWorker: true,
        lowLatencyMode: false,
        maxBufferLength: 15,
        maxMaxBufferLength: 30,
        backBufferLength: 10,
        maxBufferHole: 0.5,
        startFragPrefetch: true,
        fragLoadingMaxRetry: 6,
        manifestLoadingMaxRetry: 3,
        nudgeMaxRetry: 5,
        startLevel: -1,
      });
      hls.loadSource(url);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        restoreProgress();
        video.playbackRate = speed;
        video.play().catch(() => {});
      });
      let networkRetries = 0;
      let mediaRetries = 0;
      hls.on(Hls.Events.ERROR, (_e, data) => {
        if (!data.fatal) return;
        if (data.type === Hls.ErrorTypes.NETWORK_ERROR && networkRetries < 3) {
          networkRetries += 1;
          hls.startLoad();
          return;
        }
        if (data.type === Hls.ErrorTypes.MEDIA_ERROR && mediaRetries < 2) {
          mediaRetries += 1;
          hls.recoverMediaError();
          return;
        }
        setPlayError(true);
      });
      return () => hls.destroy();
    }

    video.src = url;
    const onLoaded = () => {
      restoreProgress();
      video.playbackRate = speed;
      video.play().catch(() => {});
    };
    video.addEventListener('loadedmetadata', onLoaded);
    return () => {
      video.removeEventListener('loadedmetadata', onLoaded);
      video.removeAttribute('src');
    };
  }, [activeStream, progressKey]);

  useEffect(() => {
    if (videoRef.current) videoRef.current.playbackRate = speed;
  }, [speed, activeStream]);

  const seasons = useMemo(
    () => Array.from(new Set(episodes.map((e) => e.season))).sort((a, b) => a - b),
    [episodes],
  );
  const seasonEpisodes = useMemo(
    () => episodes.filter((e) => e.season === selectedSeason),
    [episodes, selectedSeason],
  );

  const qualityTabs = useMemo(() => {
    const order = ['All', 'Web Ready', '4K', '1080p', '720p', '480p', 'HLS'];
    return order.map((key) => {
      const count =
        key === 'All'
          ? streams.length
          : key === 'Web Ready'
            ? streams.filter((s) => s.browserReady).length
            : streams.filter((s) => s.quality === key).length;
      return { key, count };
    }).filter((t) => t.key === 'All' || t.key === 'Web Ready' || t.count > 0 || ['4K', '1080p', '720p', '480p'].includes(t.key));
  }, [streams]);

  const filteredStreams = useMemo(() => {
    if (qualityFilter === 'All') return streams;
    if (qualityFilter === 'Web Ready') return streams.filter((s) => s.browserReady);
    return streams.filter((s) => s.quality === qualityFilter);
  }, [streams, qualityFilter]);

  const copyUrl = async (url: string) => {
    try {
      await navigator.clipboard.writeText(url);
      setCopiedUrl(url);
      setTimeout(() => setCopiedUrl(null), 1800);
    } catch {
      // ignore
    }
  };

  const handleSubtitleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    let text = await file.text();
    if (file.name.toLowerCase().endsWith('.srt')) {
      text = 'WEBVTT\n\n' + text.replace(/\r/g, '').replace(/(\d{2}:\d{2}:\d{2}),(\d{3})/g, '$1.$2');
    }
    setActiveSubtitle(URL.createObjectURL(new Blob([text], { type: 'text/vtt' })));
  };

  const seekBy = (delta: number) => {
    const v = videoRef.current;
    if (!v) return;
    v.currentTime = Math.max(0, Math.min(v.duration || Infinity, v.currentTime + delta));
  };

  useEffect(() => {
    if (interfaceMode !== 'aether_glass' || !meta) return;
    const controller = new AbortController();
    let active = true;
    const artworkUrl = resolveCorsArtworkUrl(meta.id, meta.background, meta.poster);
    extractArtworkPalette(artworkUrl, `${mediaType}:${mediaId}`, controller.signal)
      .then((next) => {
        if (!active || controller.signal.aborted) return;
        setPalette(next);
        applyGlobalPaletteVars(next);
      })
      .catch(() => {});
    return () => {
      active = false;
      controller.abort();
      clearGlobalPaletteVars();
    };
  }, [interfaceMode, meta?.id, meta?.background, meta?.poster, mediaType, mediaId]);

  return (
    <main
      className={`am-web-page${interfaceMode === 'aether_glass' ? ' ag-watch-root' : ''}`}
      style={
        interfaceMode === 'aether_glass'
          ? ({
              '--ag-dyn-1': palette.primary,
              '--ag-dyn-2': palette.secondary,
              '--ag-dyn-accent': palette.accent,
              '--ag-dyn-1-rgb': palette.primaryRgb,
              '--ag-dyn-2-rgb': palette.secondaryRgb,
              '--ag-dyn-accent-rgb': palette.accentRgb,
            } as React.CSSProperties)
          : undefined
      }
    >
      {/* Backdrop Hero */}
      <section
        className="am-web-hero"
        style={{
          background: meta?.background || meta?.poster
            ? `url(${meta.background || meta.poster}) center/cover no-repeat`
            : 'linear-gradient(155deg, #1e1b4b 0%, #07080b 100%)',
        }}
      >
        <div className="am-web-hero-scrim" />
        <div className="am-shell am-web-hero-inner">
          <button
            type="button"
            className="am-btn am-btn-dark-ghost"
            style={{ minHeight: '2.2rem', paddingInline: '0.9rem', fontSize: '0.8rem', marginBottom: '1.25rem' }}
            onClick={() => onNavigate('/auraweb')}
          >
            <ArrowLeft size={14} /> Back to AuraWeb
          </button>

          <div
            className={interfaceMode === 'aether_glass' ? 'ag-detail-shell' : undefined}
            style={{ display: 'flex', flexWrap: 'wrap', gap: '2rem', alignItems: 'flex-end' }}
          >
            {meta?.poster && (
              <img
                src={meta.poster}
                alt={meta.name}
                className={interfaceMode === 'aether_glass' ? 'ag-detail-poster' : undefined}
                style={{ width: '11rem', borderRadius: '1rem', border: '1px solid rgba(255,255,255,0.18)', boxShadow: '0 24px 48px rgba(0,0,0,0.65)' }}
              />
            )}
            <div style={{ flex: '1 1 20rem', minWidth: 0 }}>
              <div className="am-chip mono" style={{ marginBottom: '0.75rem' }}>
                {mediaType.toUpperCase()} · {meta?.year ?? '—'}
              </div>
              <h1 className="am-web-hero-title">
                {loadingMeta ? 'Loading…' : meta?.name}
              </h1>
              <div className="am-web-meta mono">
                {meta?.imdbRating && <span>★ {meta.imdbRating}</span>}
                {meta?.runtime && <span>· {meta.runtime}</span>}
                {meta?.genres.length ? <span>· {meta.genres.join(', ')}</span> : null}
              </div>
              <p className="am-web-hero-desc">{meta?.description}</p>
              {meta?.cast.length ? (
                <p className="mono" style={{ marginTop: '0.75rem', fontSize: '0.76rem', color: 'rgba(246,247,249,0.58)' }}>
                  Cast: {meta.cast.join(' · ')}
                </p>
              ) : null}
            </div>
          </div>
        </div>
      </section>

      <section className="am-shell am-web-content">
        {/* Embedded Player */}
        {activeStream && (
          <div className="am-web-player-modal" style={{ maxWidth: '100%', marginBottom: '2.25rem' }}>
            <div className="am-web-player-head">
              <div style={{ minWidth: 0 }}>
                <strong>{meta?.name}</strong>
                <span className="mono"> · {activeStream.quality} · {activeStream.source}</span>
              </div>
              <div style={{ display: 'flex', gap: '0.4rem', alignItems: 'center' }}>
                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.75rem' }} onClick={() => copyUrl(activeStream.url)}>
                  <Copy size={13} /> {copiedUrl === activeStream.url ? 'Copied' : 'Copy'}
                </button>
                <a href={`vlc://${activeStream.url}`} className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.75rem' }}>
                  <Play size={12} fill="currentColor" /> VLC
                </a>
                <a href={activeStream.url} target="_blank" rel="noreferrer" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.75rem' }}>
                  <ExternalLink size={13} /> Open
                </a>
                <button type="button" className="am-modal-close" onClick={() => setActiveStream(null)} aria-label="Close player">
                  <X size={16} />
                </button>
              </div>
            </div>

            <video
              ref={videoRef}
              controls
              autoPlay
              playsInline
              preload="auto"
              className="am-web-video"
              onError={() => setPlayError(true)}
              onTimeUpdate={(e) => {
                const current = e.currentTarget.currentTime;
                const duration = Number.isFinite(e.currentTarget.duration) ? e.currentTarget.duration : 0;
                if (current > 5) {
                  localStorage.setItem(progressKey, String(Math.floor(current)));
                  const now = Date.now();
                  if (now - lastHistorySaveRef.current > 15_000 && meta) {
                    lastHistorySaveRef.current = now;
                    void recordWatchHistory({
                      id: mediaId,
                      mediaType,
                      title: meta.name,
                      year: meta.year,
                      poster: meta.poster,
                      background: meta.background,
                      genres: meta.genres,
                      cast: meta.cast,
                      description: meta.description,
                      rating: meta.imdbRating,
                      lastPositionSec: Math.floor(current),
                      durationSec: Math.floor(duration),
                      episodeId: selectedEpId ?? undefined,
                      incrementWatchCount: false,
                    });
                  }
                }
              }}
            >
              {activeSubtitle && <track kind="subtitles" src={activeSubtitle} label="Subtitles" default />}
            </video>

            <div style={{ padding: '0.75rem 1rem', display: 'flex', flexWrap: 'wrap', gap: '0.45rem', alignItems: 'center', justifyContent: 'space-between', borderTop: '1px solid rgba(255,255,255,0.1)', background: '#0b0d12' }}>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.35rem', alignItems: 'center' }}>
                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.65rem', fontSize: '0.74rem' }} onClick={() => seekBy(-10)}>
                  <Rewind size={13} /> -10s
                </button>
                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.65rem', fontSize: '0.74rem' }} onClick={() => seekBy(10)}>
                  <FastForward size={13} /> +10s
                </button>
                <button type="button" className="am-btn am-btn-light" style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.74rem' }} onClick={() => seekBy(85)}>
                  Skip Intro
                </button>
              </div>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem', alignItems: 'center' }}>
                <select className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.55rem', fontSize: '0.74rem' }} value={speed} onChange={(e) => setSpeed(Number(e.target.value))}>
                  {[0.5, 0.75, 1, 1.25, 1.5, 2].map((r) => (
                    <option key={r} value={r} style={{ color: '#000' }}>{r}x</option>
                  ))}
                </select>
                <label className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.65rem', fontSize: '0.74rem', cursor: 'pointer' }}>
                  <Subtitles size={13} /> Subtitles
                  <input type="file" accept=".srt,.vtt" onChange={handleSubtitleUpload} style={{ display: 'none' }} />
                </label>
                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.6rem' }} onClick={() => videoRef.current?.requestPictureInPicture?.().catch(() => {})}>
                  <PictureInPicture2 size={14} />
                </button>
                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.6rem' }} onClick={() => videoRef.current?.requestFullscreen?.().catch(() => {})}>
                  <Maximize size={14} />
                </button>
              </div>
            </div>

            {playError && (
              <div style={{ padding: '1rem 1.25rem', fontSize: '0.84rem', color: '#fca5a5', borderTop: '1px solid rgba(255,255,255,0.1)', display: 'flex', flexWrap: 'wrap', gap: '0.75rem', alignItems: 'center', justifyContent: 'space-between' }}>
                <span>
                  This stream uses a codec/container browsers can&apos;t decode (MKV/HEVC/AC3) or blocks CORS.
                </span>
                <div style={{ display: 'flex', gap: '0.45rem' }}>
                  <a href={`vlc://${activeStream.url}`} className="am-btn am-btn-light" style={{ minHeight: '2.1rem', paddingInline: '0.85rem', fontSize: '0.78rem' }}>
                    <Play size={12} fill="currentColor" /> Open in VLC
                  </a>
                  <a href={activeStream.url} target="_blank" rel="noreferrer" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2.1rem', paddingInline: '0.85rem', fontSize: '0.78rem' }}>
                    <ExternalLink size={12} /> Open Stream
                  </a>
                </div>
              </div>
            )}
          </div>
        )}

        {/* Season & Episode Picker (Series only) */}
        {mediaType === 'series' && episodes.length > 0 && (
          <section style={{ marginBottom: '2.5rem' }}>
            <div className="am-web-grid-head" style={{ marginTop: 0 }}>
              <h2>Episodes</h2>
              <select
                className="am-btn am-btn-dark-ghost"
                style={{ minHeight: '2.25rem', paddingInline: '0.85rem', fontSize: '0.82rem' }}
                value={selectedSeason}
                onChange={(e) => {
                  const s = Number(e.target.value);
                  setSelectedSeason(s);
                  const first = episodes.find((ep) => ep.season === s);
                  if (first) setSelectedEpId(first.id);
                }}
              >
                {seasons.map((s) => (
                  <option key={s} value={s} style={{ color: '#000' }}>Season {s}</option>
                ))}
              </select>
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(15rem, 1fr))', gap: '0.7rem' }}>
              {seasonEpisodes.map((ep) => {
                const active = ep.id === selectedEpId;
                return (
                  <button
                    key={ep.id}
                    type="button"
                    className={interfaceMode === 'aether_glass' ? `ag-detail-episode${active ? ' active' : ''}` : undefined}
                    onClick={() => {
                      setSelectedEpId(ep.id);
                      setActiveStream(null);
                    }}
                    style={{
                      textAlign: 'left',
                      padding: '0.9rem 1rem',
                      borderRadius: '0.9rem',
                      border: `1px solid ${active ? '#f6f7f9' : 'rgba(255,255,255,0.12)'}`,
                      background: active ? '#f6f7f9' : '#0e1015',
                      color: active ? '#090a0e' : '#f6f7f9',
                    }}
                  >
                    <div className="mono" style={{ fontSize: '0.7rem', opacity: 0.7 }}>
                      S{ep.season} · E{ep.episode}
                    </div>
                    <div style={{ fontWeight: 600, fontSize: '0.88rem', marginTop: '0.2rem' }}>
                      {ep.title}
                    </div>
                  </button>
                );
              })}
            </div>
          </section>
        )}

        {/* All Available Qualities & Streams */}
        <section>
          <div className="am-web-grid-head" style={{ marginTop: 0, flexWrap: 'wrap', gap: '0.75rem' }}>
            <h2>Available Qualities &amp; Streams ({filteredStreams.length})</h2>
            <div className="am-web-cats">
              {qualityTabs.map((t) => (
                <button
                  key={t.key}
                  type="button"
                  className={`am-web-cat${qualityFilter === t.key ? ' active' : ''}`}
                  onClick={() => setQualityFilter(t.key)}
                >
                  {t.key} ({t.count})
                </button>
              ))}
            </div>
          </div>

          {!user && (
            <div className="am-web-custom" style={{ justifyContent: 'space-between', alignItems: 'center' }}>
              <span style={{ fontSize: '0.88rem', color: 'var(--am-stage-muted)' }}>
                Sign in to fetch all qualities from your connected Supabase addons.
              </span>
              <button type="button" className="am-btn am-btn-light" style={{ minHeight: '2.25rem', fontSize: '0.8rem' }} onClick={() => onNavigate('/account/login')}>
                Log in
              </button>
            </div>
          )}

          {loadingStreams && (
            <div style={{ padding: '1.5rem', borderRadius: '1rem', border: '1px solid var(--am-stage-line)', color: 'var(--am-stage-muted)' }}>
              Searching {streamAddons.length} connected stream addon{streamAddons.length === 1 ? '' : 's'} for all qualities…
            </div>
          )}

          {!loadingStreams && user && filteredStreams.length === 0 && (
            <div style={{ padding: '1.5rem', borderRadius: '1rem', border: '1px solid var(--am-stage-line)', color: 'var(--am-stage-muted)' }}>
              No streams returned for this selection.
            </div>
          )}

          <div style={{ display: 'grid', gap: '0.7rem' }}>
            {filteredStreams.map((s, idx) => (
              <div
                key={`${s.url}-${idx}`}
                className={interfaceMode === 'aether_glass' ? `ag-detail-stream${activeStream?.url === s.url ? ' active' : ''}` : undefined}
                style={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  alignItems: 'center',
                  gap: '0.85rem',
                  padding: '1rem 1.2rem',
                  borderRadius: '1rem',
                  background: '#0e1015',
                  border: activeStream?.url === s.url ? '1px solid #f6f7f9' : '1px solid rgba(255,255,255,0.1)',
                }}
              >
                <span className="am-chip mono" style={{ minWidth: '3.6rem', justifyContent: 'center' }}>
                  {s.quality}
                </span>
                <span
                  className="am-chip mono"
                  style={{
                    fontSize: '0.66rem',
                    borderColor: s.browserReady ? 'rgba(16,185,129,0.5)' : 'rgba(245,158,11,0.4)',
                    color: s.browserReady ? '#6ee7b7' : '#fcd34d',
                  }}
                >
                  {s.browserReady ? 'WEB OK' : 'VLC / APP'}
                </span>
                <div style={{ flex: '1 1 16rem', minWidth: 0 }}>
                  <div style={{ fontWeight: 700, fontSize: '0.9rem' }}>{s.source}</div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--am-stage-muted)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {s.title}
                  </div>
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
                  <button
                    type="button"
                    className="am-btn am-btn-light"
                    style={{ minHeight: '2.2rem', paddingInline: '0.85rem', fontSize: '0.78rem' }}
                    onClick={() => {
                      setActiveStream(s);
                      window.scrollTo({ top: 320, behavior: 'smooth' });
                    }}
                  >
                    <Play size={13} fill="currentColor" /> Play
                  </button>
                  <a href={`vlc://${s.url}`} className="am-btn am-btn-dark-ghost" style={{ minHeight: '2.2rem', paddingInline: '0.75rem', fontSize: '0.78rem' }}>
                    VLC
                  </a>
                  <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2.2rem', paddingInline: '0.75rem', fontSize: '0.78rem' }} onClick={() => copyUrl(s.url)}>
                    <Copy size={12} /> {copiedUrl === s.url ? 'Copied' : 'Copy'}
                  </button>
                  <a href={s.url} target="_blank" rel="noreferrer" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2.2rem', paddingInline: '0.75rem', fontSize: '0.78rem' }}>
                    <ExternalLink size={12} />
                  </a>
                </div>
              </div>
            ))}
          </div>
        </section>
      </section>
    </main>
  );
}
