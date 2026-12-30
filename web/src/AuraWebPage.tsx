import React, { useEffect, useMemo, useRef, useState } from 'react';
import Hls from 'hls.js';
import type { User } from '@supabase/supabase-js';
import {
  Copy,
  Download,
  ExternalLink,
  FastForward,
  Info,
  Maximize,
  PictureInPicture2,
  Play,
  Puzzle,
  Rewind,
  Search,
  SkipBack,
  SkipForward,
  Sparkles,
  Subtitles,
  X,
} from 'lucide-react';
import { supabase } from './supabase';
import { InterfaceSelectorCards } from './aether_glass/GlassComponents';
import type { InterfaceModeId } from './aether_glass/interfaceMode';
import './aether_glass/aetherGlass.css';

export interface CatalogItem {
  id: string;
  title: string;
  year: string;
  category: string;
  rating: string;
  duration: string;
  quality: string;
  description: string;
  gradient: string;
  poster?: string;
  videoUrl?: string;
  mediaType?: 'movie' | 'series';
  catalogBaseUrl?: string;
  license: string;
}

interface EpisodeItem {
  id: string;
  title: string;
  season: number;
  episode: number;
}

interface StreamOption {
  title: string;
  source: string;
  url: string;
}

interface StreamAddon {
  name: string;
  baseUrl: string;
  types: string[];
}

interface AuraWebPageProps {
  user: User | null;
  onNavigate: (path: string) => void;
  interfaceMode?: InterfaceModeId;
  onSelectInterfaceMode?: (mode: InterfaceModeId) => void;
}

const DEMO_CATALOG: CatalogItem[] = [
  {
    id: 'big-buck-bunny',
    title: 'Big Buck Bunny',
    year: '2008',
    category: 'Animation',
    rating: '8.2',
    duration: '9m 56s',
    quality: '1080p HD',
    description:
      'A giant rabbit with a heart bigger than himself takes a stand against three bullying rodents in this open-source animated classic by the Blender Foundation.',
    gradient: 'linear-gradient(155deg, #1d4e68 0%, #0f2938 55%, #071117 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4',
    license: 'CC BY 3.0 · Blender Foundation',
  },
  {
    id: 'sintel',
    title: 'Sintel',
    year: '2010',
    category: 'Animation',
    rating: '8.5',
    duration: '14m 48s',
    quality: '1080p HD',
    description:
      'A lonely young woman helps and befriends a young dragon. When it is kidnapped by an adult dragon, she embarks on a perilous quest to find it.',
    gradient: 'linear-gradient(155deg, #7c2d12 0%, #3b1208 55%, #120704 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4',
    license: 'CC BY 3.0 · Blender Foundation',
  },
  {
    id: 'tears-of-steel',
    title: 'Tears of Steel',
    year: '2012',
    category: 'Sci-Fi',
    rating: '7.9',
    duration: '12m 14s',
    quality: '1080p HD',
    description:
      'In a dystopian Amsterdam, a group of warriors and scientists gather at the Oude Kerk to stage a crucial event from the past and save the world from robots.',
    gradient: 'linear-gradient(155deg, #312e81 0%, #1e1b4b 55%, #09081c 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4',
    license: 'CC BY 3.0 · Blender Foundation',
  },
  {
    id: 'elephants-dream',
    title: 'Elephants Dream',
    year: '2006',
    category: 'Sci-Fi',
    rating: '7.6',
    duration: '10m 53s',
    quality: '1080p HD',
    description:
      'Two strange characters explore a surreal, infinite industrial machine in the world’s first open-movie project created entirely with open-source tools.',
    gradient: 'linear-gradient(155deg, #4c1d95 0%, #2e1065 55%, #0f071f 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4',
    license: 'CC BY 2.5 · Orange Open Movie',
  },
];

const CARD_GRADIENTS = [
  'linear-gradient(155deg, #1d4e68 0%, #0f2938 55%, #071117 100%)',
  'linear-gradient(155deg, #7c2d12 0%, #3b1208 55%, #120704 100%)',
  'linear-gradient(155deg, #312e81 0%, #1e1b4b 55%, #09081c 100%)',
  'linear-gradient(155deg, #065f46 0%, #022c22 55%, #011410 100%)',
  'linear-gradient(155deg, #4c1d95 0%, #2e1065 55%, #0f071f 100%)',
];

const CINEMETA_BASE = 'https://v3-cinemeta.strem.io';

export default function AuraWebPage({
  user,
  onNavigate,
  interfaceMode = 'default',
  onSelectInterfaceMode,
}: AuraWebPageProps) {
  const [showInterfaceModal, setShowInterfaceModal] = useState(false);
  const [query, setQuery] = useState('');
  const [activeCategory, setActiveCategory] = useState('All');
  const [addonItems, setAddonItems] = useState<CatalogItem[]>([]);
  const [searchResults, setSearchResults] = useState<CatalogItem[]>([]);
  const [searching, setSearching] = useState(false);
  const [streamAddons, setStreamAddons] = useState<StreamAddon[]>([]);
  const [addonStatus, setAddonStatus] = useState<string | null>(null);
  const [loadingAddons, setLoadingAddons] = useState(false);

  const [details, setDetails] = useState<CatalogItem | null>(null);
  const [episodes, setEpisodes] = useState<EpisodeItem[]>([]);
  const [selectedEp, setSelectedEp] = useState<string | null>(null);
  const [streams, setStreams] = useState<StreamOption[]>([]);
  const [streamsLoading, setStreamsLoading] = useState(false);
  const [customUrl, setCustomUrl] = useState('');

  const [playing, setPlaying] = useState<CatalogItem | null>(null);
  const [playError, setPlayError] = useState(false);
  const [copied, setCopied] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [subtitleTracks, setSubtitleTracks] = useState<Array<{ label: string; src: string }>>([]);
  const [activeSubtitle, setActiveSubtitle] = useState<string>('');
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const searchCacheRef = useRef<Map<string, CatalogItem[]>>(new Map());

  const progressKey = playing ? `am-prog-${playing.id}-${selectedEp ?? 'movie'}` : null;

  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;
    video.playbackRate = speed;
  }, [speed, playing]);

  useEffect(() => {
    const video = videoRef.current;
    const url = playing?.videoUrl;
    if (!video || !url) return;

    setPlayError(false);
    const isHls = /\.m3u8(\?|$)/i.test(url) || /\/hls\b/i.test(url);

    const restoreProgress = () => {
      if (!progressKey) return;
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
      const hls = new Hls({ enableWorker: true });
      hls.loadSource(url);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        restoreProgress();
        video.playbackRate = speed;
        video.play().catch(() => {});
      });
      hls.on(Hls.Events.ERROR, (_event, data) => {
        if (data.fatal) {
          setPlayError(true);
        }
      });
      return () => {
        hls.destroy();
      };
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
  }, [playing, progressKey]);

  const seekBy = (delta: number) => {
    const v = videoRef.current;
    if (!v) return;
    v.currentTime = Math.max(0, Math.min(v.duration || Infinity, v.currentTime + delta));
  };

  const togglePiP = async () => {
    const v = videoRef.current;
    if (!v || !('pictureInPictureEnabled' in document)) return;
    try {
      if (document.pictureInPictureElement) {
        await document.exitPictureInPicture();
      } else {
        await v.requestPictureInPicture();
      }
    } catch {
      // ignore
    }
  };

  const toggleFullscreen = () => {
    const v = videoRef.current;
    if (!v) return;
    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {});
    } else {
      v.requestFullscreen?.().catch(() => {});
    }
  };

  const handleSubtitleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    let text = await file.text();
    if (file.name.toLowerCase().endsWith('.srt')) {
      text =
        'WEBVTT\n\n' +
        text.replace(/\r/g, '').replace(/(\d{2}:\d{2}:\d{2}),(\d{3})/g, '$1.$2');
    }
    const blobUrl = URL.createObjectURL(new Blob([text], { type: 'text/vtt' }));
    setSubtitleTracks((prev) => [...prev, { label: file.name, src: blobUrl }]);
    setActiveSubtitle(blobUrl);
  };

  const playAdjacentEpisode = (dir: -1 | 1) => {
    if (!selectedEp || episodes.length === 0 || !playing) return;
    const idx = episodes.findIndex((ep) => ep.id === selectedEp);
    const nextEp = episodes[idx + dir];
    if (!nextEp) return;
    setSelectedEp(nextEp.id);
    fetchStreamsForId('series', nextEp.id);
    setPlaying(null);
    setDetails(playing);
  };

  // Instant cached Movies & Series catalog from Cinemeta (0ms repeat load)
  useEffect(() => {
    const cacheKey = 'am-cinemeta-top-v1';
    try {
      const cached = localStorage.getItem(cacheKey);
      if (cached) {
        const parsed = JSON.parse(cached) as CatalogItem[];
        if (Array.isArray(parsed) && parsed.length > 0) {
          setAddonItems(parsed);
        }
      }
    } catch {
      // ignore cache read error
    }

    let active = true;
    const loadDefaultCatalogs = async () => {
      try {
        const [moviesRes, seriesRes] = await Promise.allSettled([
          fetch(`${CINEMETA_BASE}/catalog/movie/top.json`).then((r) => r.json()),
          fetch(`${CINEMETA_BASE}/catalog/series/top.json`).then((r) => r.json()),
        ]);
        if (!active) return;

        const resolveCatalogPoster = (rawPoster: unknown, id: string): string | undefined => {
          if (typeof rawPoster === 'string' && rawPoster.trim()) {
            return rawPoster.trim().replace(/^http:\/\//i, 'https://');
          }
          if (/^tt\d+/i.test(id)) {
            return `https://images.metahub.space/poster/small/${encodeURIComponent(id)}/img`;
          }
          return undefined;
        };

        const baseItems: CatalogItem[] = [];
        if (moviesRes.status === 'fulfilled' && Array.isArray(moviesRes.value?.metas)) {
          moviesRes.value.metas.forEach((m: Record<string, unknown>, idx: number) => {
            const id = String(m.id ?? `m-${idx}`);
            baseItems.push({
              id,
              title: String(m.name ?? m.title ?? 'Untitled'),
              year: String(m.releaseInfo ?? m.year ?? '').slice(0, 4) || '—',
              category: 'Movies',
              rating: m.imdbRating ? String(m.imdbRating) : '—',
              duration: 'Popular',
              quality: 'HD',
              description: String(m.description ?? 'Click Play to load all available qualities and streams.'),
              gradient: CARD_GRADIENTS[idx % CARD_GRADIENTS.length],
              poster: resolveCatalogPoster(m.poster, id),
              mediaType: 'movie',
              catalogBaseUrl: CINEMETA_BASE,
              license: 'Cinemeta',
            });
          });
        }
        if (seriesRes.status === 'fulfilled' && Array.isArray(seriesRes.value?.metas)) {
          seriesRes.value.metas.forEach((m: Record<string, unknown>, idx: number) => {
            const id = String(m.id ?? `s-${idx}`);
            baseItems.push({
              id,
              title: String(m.name ?? m.title ?? 'Untitled'),
              year: String(m.releaseInfo ?? m.year ?? '').slice(0, 4) || '—',
              category: 'Series',
              rating: m.imdbRating ? String(m.imdbRating) : '—',
              duration: 'Popular',
              quality: 'HD',
              description: String(m.description ?? 'Click Play to choose an episode and view all qualities.'),
              gradient: CARD_GRADIENTS[(idx + 2) % CARD_GRADIENTS.length],
              poster: resolveCatalogPoster(m.poster, id),
              mediaType: 'series',
              catalogBaseUrl: CINEMETA_BASE,
              license: 'Cinemeta',
            });
          });
        }
        if (baseItems.length > 0) {
          setAddonItems(baseItems);
          try {
            localStorage.setItem(cacheKey, JSON.stringify(baseItems));
          } catch {
            // ignore quota error
          }
        }
      } catch {
        // fallback stays DEMO_CATALOG
      }
    };
    loadDefaultCatalogs();
    return () => {
      active = false;
    };
  }, []);

  // Lightweight addon count check (no 140+ manifest storm on the catalog grid!)
  useEffect(() => {
    const client = supabase;
    if (!user || !client) {
      setStreamAddons([]);
      setAddonStatus(null);
      return;
    }

    let active = true;
    const loadCount = async () => {
      const { count } = await client
        .from('user_addons')
        .select('id', { count: 'exact', head: true })
        .eq('enabled', true);
      if (!active) return;
      if (count && count > 0) {
        setAddonStatus(`${count} addons synced · click any movie to load all streams fast.`);
      } else {
        setAddonStatus('No enabled addons yet. Add one in Account → Addons.');
      }
    };
    loadCount();
    return () => {
      active = false;
    };
  }, [user]);

  // Ultra-fast cached live search via Cinemeta with AbortController
  useEffect(() => {
    const q = query.trim();
    const key = q.toLowerCase();
    if (q.length < 2) {
      setSearchResults([]);
      setSearching(false);
      return;
    }

    const cached = searchCacheRef.current.get(key);
    if (cached) {
      setSearchResults(cached);
      setSearching(false);
      return;
    }

    const controller = new AbortController();
    let cancelled = false;
    const resolvePosterUrl = (rawPoster: unknown, id: string): string | undefined => {
      if (typeof rawPoster === 'string' && rawPoster.trim()) {
        return rawPoster.trim().replace(/^http:\/\//i, 'https://');
      }
      if (/^tt\d+/i.test(id)) {
        return `https://images.metahub.space/poster/small/${encodeURIComponent(id)}/img`;
      }
      return undefined;
    };
    const timer = setTimeout(async () => {
      const timeoutTimer = setTimeout(() => controller.abort(), 4000);
      setSearching(true);
      try {
        const [moviesRes, seriesRes] = await Promise.allSettled([
          fetch(`${CINEMETA_BASE}/catalog/movie/top/search=${encodeURIComponent(q)}.json`, {
            signal: controller.signal,
          }).then((r) => r.json()),
          fetch(`${CINEMETA_BASE}/catalog/series/top/search=${encodeURIComponent(q)}.json`, {
            signal: controller.signal,
          }).then((r) => r.json()),
        ]);
        clearTimeout(timeoutTimer);
        if (cancelled) return;
        const out: CatalogItem[] = [];
        if (moviesRes.status === 'fulfilled' && Array.isArray(moviesRes.value?.metas)) {
          moviesRes.value.metas.forEach((m: Record<string, unknown>, idx: number) => {
            const id = String(m.id);
            out.push({
              id,
              title: String(m.name ?? 'Untitled'),
              year: String(m.releaseInfo ?? '').slice(0, 4) || '—',
              category: 'Movies',
              rating: m.imdbRating ? String(m.imdbRating) : '—',
              duration: 'Search Result',
              quality: 'HD',
              description: String(m.description ?? 'Select Play to search your connected stream addons.'),
              gradient: CARD_GRADIENTS[idx % CARD_GRADIENTS.length],
              poster: resolvePosterUrl(m.poster, id),
              mediaType: 'movie',
              catalogBaseUrl: CINEMETA_BASE,
              license: 'Cinemeta',
            });
          });
        }
        if (seriesRes.status === 'fulfilled' && Array.isArray(seriesRes.value?.metas)) {
          seriesRes.value.metas.forEach((m: Record<string, unknown>, idx: number) => {
            const id = String(m.id);
            out.push({
              id,
              title: String(m.name ?? 'Untitled'),
              year: String(m.releaseInfo ?? '').slice(0, 4) || '—',
              category: 'Series',
              rating: m.imdbRating ? String(m.imdbRating) : '—',
              duration: 'Search Result',
              quality: 'HD',
              description: String(m.description ?? 'Select an episode to search your connected stream addons.'),
              gradient: CARD_GRADIENTS[(idx + 2) % CARD_GRADIENTS.length],
              poster: resolvePosterUrl(m.poster, id),
              mediaType: 'series',
              catalogBaseUrl: CINEMETA_BASE,
              license: 'Cinemeta',
            });
          });
        }
        searchCacheRef.current.set(key, out);
        setSearchResults(out);
      } catch {
        clearTimeout(timeoutTimer);
        if (!cancelled) setSearchResults([]);
      } finally {
        if (!cancelled) setSearching(false);
      }
    }, 80);

    return () => {
      cancelled = true;
      controller.abort();
      clearTimeout(timer);
    };
  }, [query]);

  const allItems = useMemo(() => {
    if (query.trim().length >= 2 && searchResults.length > 0) {
      return searchResults;
    }
    return [...addonItems, ...DEMO_CATALOG];
  }, [query, searchResults, addonItems]);

  const categories = useMemo(() => {
    const set = new Set<string>(['All']);
    allItems.forEach((i) => set.add(i.category));
    return Array.from(set);
  }, [allItems]);

  const featured = addonItems[0] ?? DEMO_CATALOG[1];

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return allItems.filter((item) => {
      const catMatch = activeCategory === 'All' || item.category === activeCategory;
      if (q.length >= 2 && searchResults.length > 0) return catMatch;
      const queryMatch =
        !q ||
        item.title.toLowerCase().includes(q) ||
        item.category.toLowerCase().includes(q) ||
        item.year.includes(q);
      return catMatch && queryMatch;
    });
  }, [allItems, query, activeCategory, searchResults.length]);

  const fetchStreamsForId = async (mediaType: 'movie' | 'series', streamId: string) => {
    setStreams([]);
    if (streamAddons.length === 0) return;
    setStreamsLoading(true);
    try {
      const matching = streamAddons.filter((sa) => sa.types.includes(mediaType));
      const settled = await Promise.allSettled(
        matching.map(async (sa) => {
          const sUrl = `${sa.baseUrl}/stream/${encodeURIComponent(mediaType)}/${encodeURIComponent(streamId)}.json`;
          const res = await fetch(sUrl);
          if (!res.ok) return [];
          const data = await res.json();
          const list: StreamOption[] = Array.isArray(data?.streams)
            ? data.streams
                .filter((s: Record<string, unknown>) => typeof s?.url === 'string')
                .map((s: Record<string, unknown>, i: number) => ({
                  title: String(s.title ?? s.name ?? `Stream ${i + 1}`).replace(/\n/g, ' · '),
                  source: String(s.name ?? sa.name).replace(/\n/g, ' '),
                  url: String(s.url),
                }))
            : [];
          return list;
        }),
      );
      const merged: StreamOption[] = [];
      for (const r of settled) {
        if (r.status === 'fulfilled') merged.push(...r.value);
      }
      setStreams(merged);
    } catch {
      setStreams([]);
    } finally {
      setStreamsLoading(false);
    }
  };

  const openItem = async (item: CatalogItem) => {
    if (item.videoUrl) {
      setPlayError(false);
      setPlaying(item);
      return;
    }
    if (item.mediaType) {
      onNavigate(`/auraweb/watch/${item.mediaType}/${encodeURIComponent(item.id)}`);
      return;
    }
    setDetails(item);
  };

  const handlePlayCustomUrl = (e: React.FormEvent) => {
    e.preventDefault();
    const url = customUrl.trim();
    if (!url) return;
    setPlayError(false);
    setPlaying({
      id: 'custom-stream',
      title: url.split('/').pop() || 'Custom Authorized Stream',
      year: 'LIVE',
      category: 'Movies',
      rating: '—',
      duration: 'Stream',
      quality: 'HTML5',
      description: 'Playing user-provided stream URL directly in AuraWeb.',
      gradient: 'linear-gradient(155deg, #334155 0%, #0f172a 100%)',
      videoUrl: url,
      license: 'User-provided source',
    });
  };

  const copyStreamUrl = async (url: string) => {
    try {
      await navigator.clipboard.writeText(url);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // ignore
    }
  };

  const downloadVideo = async (url: string, title: string) => {
    try {
      const link = document.createElement('a');
      link.href = url;
      link.download = `${title.replace(/[^a-z0-9]/gi, '_').toLowerCase()}.mp4`;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      // Clean up the URL object if it was created via createObjectURL
      if (link.dataset && link.dataset.objectUrl) {
        URL.revokeObjectURL(link.dataset.objectUrl);
      }
    } catch (error) {
      console.error('Failed to download video:', error);
      // Fallback: copy URL to clipboard and inform user
      try {
        await navigator.clipboard.writeText(url);
        alert('Could not auto-download. Video URL copied to clipboard.');
      } catch {
        // ignore
      }
    }
  };

  return (
    <main className="am-web-page">
      <section
        className="am-web-hero"
        style={{
          background: featured.poster
            ? `url(${featured.poster}) center/cover no-repeat`
            : featured.gradient,
        }}
      >
        <div className="am-web-hero-scrim" />
        <div className="am-shell am-web-hero-inner">
          <div className="am-chip mono" style={{ marginBottom: '0.9rem' }}>
            <Sparkles size={13} /> AURAWEB · {addonItems.length > 0 ? 'CATALOG & STREAM ADDONS ACTIVE' : 'OPEN CINEMA PLAYER'}
          </div>
          <h1 className="am-web-hero-title">{featured.title}</h1>
          <div className="am-web-meta mono">
            <span>{featured.year}</span>
            <span>·</span>
            <span>{featured.duration}</span>
            <span>·</span>
            <span>{featured.quality}</span>
            <span>·</span>
            <span>★ {featured.rating}</span>
          </div>
          <p className="am-web-hero-desc">{featured.description}</p>
          <div className="am-hero-ctas" style={{ justifyContent: 'flex-start', marginTop: '1.5rem' }}>
            <button type="button" className="am-btn am-btn-light" onClick={() => openItem(featured)}>
              <Play size={16} fill="currentColor" />
              Watch Now
            </button>
            <button type="button" className="am-btn am-btn-dark-ghost" onClick={() => openItem(featured)}>
              <Info size={16} />
              More Info
            </button>
          </div>
        </div>
      </section>

      <section className="am-shell am-web-content">
        <div className="am-web-custom" style={{ justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.25rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', fontSize: '0.88rem', color: 'var(--am-stage-muted)' }}>
            <Puzzle size={16} />
            <span>
              {!user
                ? 'Sign in to load catalogs and streams from your synced Supabase addons.'
                : loadingAddons
                  ? 'Loading catalogs in parallel from your connected addons...'
                  : addonStatus || 'Connected to your AuraMovies account.'}
            </span>
          </div>
          <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            {onSelectInterfaceMode && (
              <button
                type="button"
                className="am-btn am-btn-dark-ghost"
                style={{ minHeight: '2.25rem', paddingInline: '0.95rem', fontSize: '0.8rem' }}
                onClick={() => setShowInterfaceModal(true)}
              >
                <Sparkles size={14} />
                Interface: Default
              </button>
            )}
            <button
              type="button"
              className="am-btn am-btn-dark-ghost"
              style={{ minHeight: '2.25rem', paddingInline: '0.95rem', fontSize: '0.8rem' }}
              onClick={() => onNavigate(user ? '/account' : '/account/login')}
            >
              {user ? 'Manage Addons' : 'Log in'}
            </button>
          </div>
        </div>

        <div className="am-web-toolbar">
          <div className="am-web-search">
            <Search size={17} />
            <input
              type="text"
              placeholder="Search any movie or series..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>

          <div className="am-web-cats" role="tablist" aria-label="Categories">
            {categories.map((cat) => (
              <button
                key={cat}
                type="button"
                role="tab"
                aria-selected={activeCategory === cat}
                className={`am-web-cat${activeCategory === cat ? ' active' : ''}`}
                onClick={() => setActiveCategory(cat)}
              >
                {cat}
              </button>
            ))}
          </div>
        </div>

        <form className="am-web-custom" onSubmit={handlePlayCustomUrl}>
          <input
            type="url"
            placeholder="Paste a direct video URL (.mp4 / .webm) to play in AuraWeb..."
            value={customUrl}
            onChange={(e) => setCustomUrl(e.target.value)}
          />
          <button type="submit" className="am-btn am-btn-light" style={{ minHeight: '2.65rem', paddingInline: '1.15rem', fontSize: '0.85rem' }}>
            <Play size={15} />
            Play URL
          </button>
        </form>

        <div className="am-web-grid-head">
          <h2>
            {searching
              ? `Searching “${query}”…`
              : query.trim().length >= 2 && searchResults.length > 0
                ? `Search results for “${query}”`
                : activeCategory === 'All'
                  ? addonItems.length > 0
                    ? 'Movies, Series & Open Films'
                    : 'Trending Open Films'
                  : activeCategory}
          </h2>
          <span className="mono">{filtered.length} titles</span>
        </div>

        <div className="am-web-grid">
          {filtered.map((item) => (
            <article key={`${item.category}-${item.id}`} className="am-web-card">
              <button
                type="button"
                className="am-web-poster"
                style={{ background: item.gradient }}
                onClick={() => openItem(item)}
              >
                {item.poster && (
                  <img
                    key={`${item.id}-${item.poster}`}
                    src={item.poster}
                    alt={item.title}
                    loading="eager"
                    decoding="async"
                    style={{
                      position: 'absolute',
                      inset: 0,
                      width: '100%',
                      height: '100%',
                      objectFit: 'cover',
                      zIndex: 0,
                    }}
                    onError={(e) => {
                      const img = e.currentTarget;
                      if (!/^tt\d+/i.test(item.id)) {
                        img.style.display = 'none';
                        return;
                      }
                      const enc = encodeURIComponent(item.id);
                      const fallbacks = [
                        `https://images.metahub.space/poster/small/${enc}/img`,
                        `https://images.metahub.space/poster/medium/${enc}/img`,
                        `https://live.metahub.space/poster/small/${enc}/img`,
                      ];
                      let idx = Number(img.dataset.fallbackIdx || '0');
                      while (idx < fallbacks.length && img.src === fallbacks[idx]) {
                        idx += 1;
                      }
                      if (idx < fallbacks.length) {
                        img.dataset.fallbackIdx = String(idx + 1);
                        img.src = fallbacks[idx];
                      } else {
                        img.style.display = 'none';
                      }
                    }}
                  />
                )}
                {item.poster && (
                  <div
                    aria-hidden="true"
                    style={{
                      position: 'absolute',
                      inset: 0,
                      background: 'linear-gradient(180deg, rgba(7,8,11,0.12) 0%, rgba(7,8,11,0.88) 100%)',
                      zIndex: 0,
                    }}
                  />
                )}
                <span className="am-web-badge mono" style={{ zIndex: 1 }}>{item.category}</span>
                <span className="am-web-rating mono" style={{ zIndex: 1 }}>★ {item.rating}</span>
                <div className="am-web-play-overlay" style={{ zIndex: 2 }}>
                  <Play size={22} fill="currentColor" />
                </div>
                <div className="am-web-poster-text" style={{ position: 'relative', zIndex: 1 }}>
                  <span className="mono">{item.year}</span>
                  <strong>{item.title}</strong>
                </div>
              </button>
              <div className="am-web-card-foot">
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div className="am-web-card-title" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {item.title}
                  </div>
                  <div className="am-web-card-sub mono">{item.year} · ★ {item.rating}</div>
                </div>
                <button
                  type="button"
                  className="am-btn am-btn-light"
                  style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.76rem', gap: '0.3rem', flexShrink: 0 }}
                  onClick={() => openItem(item)}
                >
                  <Play size={12} fill="currentColor" />
                  Play
                </button>
              </div>
            </article>
          ))}
        </div>

        <p className="am-hero-note" style={{ marginTop: '3rem', textAlign: 'center' }}>
          AuraWeb loads catalogs and stream links dynamically from addons saved in your private
          Supabase account. AuraMovies does not host or distribute media.
        </p>
      </section>

      {/* Video Player Modal */}
      {playing && (
        <div className="am-modal-backdrop" onClick={() => setPlaying(null)}>
          <div className="am-web-player-modal" onClick={(e) => e.stopPropagation()}>
            <div className="am-web-player-head">
              <div style={{ minWidth: 0 }}>
                <strong>{playing.title}</strong>
                <span className="mono"> · {playing.license}</span>
              </div>
              <div style={{ display: 'flex', gap: '0.45rem', alignItems: 'center' }}>
                {playing.videoUrl && (
                  <>
                    <button
                      type="button"
                      className="am-btn am-btn-dark-ghost"
                      style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.76rem' }}
                      onClick={() => copyStreamUrl(playing.videoUrl!)}
                    >
                      <Copy size={13} />
                      {copied ? 'Copied' : 'Copy URL'}
                    </button>
                    <a
                      href={`vlc://${playing.videoUrl}`}
                      className="am-btn am-btn-dark-ghost"
                      style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.76rem' }}
                    >
                      <Play size={12} fill="currentColor" />
                      VLC
                    </a>
                    <a
                      href={playing.videoUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="am-btn am-btn-dark-ghost"
                      style={{ minHeight: '2rem', paddingInline: '0.7rem', fontSize: '0.76rem' }}
                    >
                      <ExternalLink size={13} />
                      Open
                    </a>
                  </>
                )}
                <button type="button" className="am-modal-close" onClick={() => setPlaying(null)} aria-label="Close player">
                  <X size={16} />
                </button>
              </div>
            </div>
            <video
              ref={videoRef}
              controls
              autoPlay
              playsInline
              className="am-web-video"
              onError={() => setPlayError(true)}
              onTimeUpdate={(e) => {
                if (progressKey && e.currentTarget.currentTime > 5) {
                  localStorage.setItem(progressKey, String(Math.floor(e.currentTarget.currentTime)));
                }
              }}
            >
              {activeSubtitle && (
                <track kind="subtitles" src={activeSubtitle} label="Subtitles" default />
              )}
            </video>

            {/* App-style Player Controls Bar */}
            <div style={{ padding: '0.75rem 1rem', display: 'flex', flexWrap: 'wrap', gap: '0.45rem', alignItems: 'center', justifyContent: 'space-between', borderTop: '1px solid rgba(255,255,255,0.1)', background: '#0b0d12' }}>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.35rem', alignItems: 'center' }}>
                {episodes.length > 0 && (
                  <>
                    <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.6rem', fontSize: '0.75rem' }} onClick={() => playAdjacentEpisode(-1)} title="Previous episode">
                      <SkipBack size={13} />
                    </button>
                    <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.6rem', fontSize: '0.75rem' }} onClick={() => playAdjacentEpisode(1)} title="Next episode">
                      <SkipForward size={13} />
                    </button>
                  </>
                )}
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
                {streams.length > 1 && (
                  <select
                    className="am-btn am-btn-dark-ghost"
                    style={{ minHeight: '2rem', paddingInline: '0.6rem', fontSize: '0.74rem', maxWidth: '11rem' }}
                    value={playing.videoUrl}
                    onChange={(e) => {
                      const chosen = streams.find((s) => s.url === e.target.value);
                      if (chosen) setPlaying({ ...playing, videoUrl: chosen.url, license: chosen.source });
                    }}
                    aria-label="Switch stream quality"
                  >
                    {streams.map((s, idx) => (
                      <option key={`${s.url}-${idx}`} value={s.url} style={{ color: '#000' }}>
                        {s.source}: {s.title.slice(0, 32)}
                      </option>
                    ))}
                  </select>
                )}

                <select
                  className="am-btn am-btn-dark-ghost"
                  style={{ minHeight: '2rem', paddingInline: '0.55rem', fontSize: '0.74rem' }}
                  value={speed}
                  onChange={(e) => setSpeed(Number(e.target.value))}
                  aria-label="Playback speed"
                >
                  {[0.5, 0.75, 1, 1.25, 1.5, 2].map((r) => (
                    <option key={r} value={r} style={{ color: '#000' }}>
                      {r}x
                    </option>
                  ))}
                </select>

                <label className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.65rem', fontSize: '0.74rem', cursor: 'pointer' }}>
                  <Subtitles size={13} />
                  {subtitleTracks.length > 0 ? 'Subs +' : 'Subtitles'}
                  <input type="file" accept=".srt,.vtt" onChange={handleSubtitleUpload} style={{ display: 'none' }} />
                </label>
                {playing?.videoUrl && (
                  <button
                    type="button"
                    className="am-btn am-btn-dark-ghost"
                    style={{ minHeight: '2rem', paddingInline: '0.6rem', fontSize: '0.74rem' }}
                    onClick={() => downloadVideo(playing.videoUrl!, playing.title)}
                  >
                    <Download size={13} />
                    Download
                  </button>
                )}

                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.6rem' }} onClick={togglePiP} title="Picture in Picture">
                  <PictureInPicture2 size={14} />
                </button>
                <button type="button" className="am-btn am-btn-dark-ghost" style={{ minHeight: '2rem', paddingInline: '0.6rem' }} onClick={toggleFullscreen} title="Fullscreen">
                  <Maximize size={14} />
                </button>
              </div>
            </div>
            {playError && (
              <div style={{ padding: '0.9rem 1.25rem', fontSize: '0.84rem', color: '#fca5a5', borderTop: '1px solid rgba(255,255,255,0.1)' }}>
                Browser couldn&apos;t decode this stream directly (e.g. MKV/HEVC or CORS block). Use{' '}
                <strong>Copy URL</strong> or <strong>Open</strong> above to play in VLC / AuraMovies App.
              </div>
            )}
          </div>
        </div>
      )}

      {/* Details, Episodes & Streams Modal */}
      {details && (
        <div className="am-modal-backdrop" onClick={() => setDetails(null)}>
          <div className="am-modal" style={{ maxWidth: '34rem' }} onClick={(e) => e.stopPropagation()}>
            <div className="am-modal-head">
              <div>
                <div className="am-release-app mono">{details.category.toUpperCase()} · {details.year}</div>
                <h3 style={{ margin: '0.2rem 0 0', fontSize: '1.3rem' }}>{details.title}</h3>
              </div>
              <button type="button" className="am-modal-close" onClick={() => setDetails(null)} aria-label="Close">
                <X size={16} />
              </button>
            </div>
            <p style={{ marginTop: '0.85rem', fontSize: '0.9rem', lineHeight: 1.58, color: 'var(--am-fg-muted)' }}>
              {details.description}
            </p>
            <div className="mono" style={{ fontSize: '0.75rem', color: 'var(--am-fg-quiet)', marginTop: '0.5rem' }}>
              ★ {details.rating} · {details.license}
            </div>

            {episodes.length > 0 && (
              <div style={{ marginTop: '1rem' }}>
                <div className="am-eyebrow mono" style={{ marginBottom: '0.4rem' }}>EPISODES</div>
                <select
                  className="am-input"
                  value={selectedEp ?? ''}
                  onChange={(e) => {
                    const epId = e.target.value;
                    setSelectedEp(epId);
                    fetchStreamsForId('series', epId);
                  }}
                >
                  {episodes.map((ep) => (
                    <option key={ep.id} value={ep.id}>
                      S{ep.season} · E{ep.episode} — {ep.title}
                    </option>
                  ))}
                </select>
              </div>
            )}

            {streamsLoading && (
              <div className="am-auth-notice" style={{ marginTop: '1rem' }}>
                Searching {streamAddons.length} connected stream addon{streamAddons.length === 1 ? '' : 's'}…
              </div>
            )}

            {!streamsLoading && !details.videoUrl && streamAddons.length > 0 && streams.length === 0 && (
              <div className="am-auth-notice" style={{ marginTop: '1rem' }}>
                No direct streams returned for this title from your connected stream addons.
              </div>
            )}

            {streams.length > 0 && (
              <div style={{ marginTop: '1rem', display: 'grid', gap: '0.5rem', maxHeight: '22rem', overflowY: 'auto' }}>
                <div className="am-eyebrow mono" style={{ marginBottom: '0.2rem' }}>
                  ALL STREAMS ({streams.length})
                </div>
                {streams.map((s, idx) => (
                  <button
                    key={`${s.url}-${idx}`}
                    type="button"
                    className="am-btn am-btn-primary"
                    style={{ width: '100%', justifyContent: 'flex-start', minHeight: '2.85rem', paddingBlock: '0.55rem', fontSize: '0.8rem', textAlign: 'left', flexDirection: 'row' }}
                    onClick={() => {
                      const target = details;
                      setDetails(null);
                      setPlayError(false);
                      setPlaying({ ...target, videoUrl: s.url, license: s.source });
                    }}
                  >
                    <Play size={14} fill="currentColor" style={{ flexShrink: 0 }} />
                    <div style={{ minWidth: 0, flex: 1 }}>
                      <div style={{ fontWeight: 700, fontSize: '0.78rem', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                        {s.source}
                      </div>
                      <div style={{ opacity: 0.8, fontWeight: 400, fontSize: '0.73rem', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                        {s.title}
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            )}

            <div style={{ marginTop: '1.25rem', display: 'flex', gap: '0.6rem', justifyContent: 'flex-end' }}>
              {details.videoUrl && (
                <button
                  type="button"
                  className="am-btn am-btn-primary"
                  style={{ minHeight: '2.5rem', paddingInline: '1.1rem', fontSize: '0.85rem' }}
                  onClick={() => {
                    const target = details;
                    setDetails(null);
                    setPlayError(false);
                    setPlaying(target);
                  }}
                >
                  <Play size={15} fill="currentColor" />
                  Watch Now
                </button>
              )}
              <button
                type="button"
                className="am-btn am-btn-secondary"
                style={{ minHeight: '2.5rem', paddingInline: '1rem', fontSize: '0.85rem' }}
                onClick={() => setDetails(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {showInterfaceModal && onSelectInterfaceMode && (
        <div
          className="am-modal-backdrop"
          style={{ zIndex: 85 }}
          onClick={() => setShowInterfaceModal(false)}
        >
          <div
            className="ag-surface-modal"
            style={{ width: 'min(680px, 94vw)', borderRadius: 24, padding: '1.5rem', color: '#f5f7fc' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.9rem' }}>
              <div>
                <div style={{ fontSize: '0.72rem', fontWeight: 700, letterSpacing: '0.06em', color: '#8aa8ff' }}>
                  SETTINGS · APPEARANCE
                </div>
                <h3 style={{ margin: '0.2rem 0 0' }}>Choose Interface</h3>
              </div>
              <button
                type="button"
                className="am-modal-close"
                onClick={() => setShowInterfaceModal(false)}
                aria-label="Close"
              >
                <X size={16} />
              </button>
            </div>
            <InterfaceSelectorCards
              selectedMode={interfaceMode}
              onSelectMode={(mode) => {
                onSelectInterfaceMode(mode);
                setShowInterfaceModal(false);
              }}
            />
          </div>
        </div>
      )}
    </main>
  );
}
