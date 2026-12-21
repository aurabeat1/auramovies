import React, { useEffect, useMemo, useState } from 'react';
import type { User } from '@supabase/supabase-js';
import {
  Info,
  Play,
  Puzzle,
  Search,
  Sparkles,
  X,
} from 'lucide-react';
import { supabase } from './supabase';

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
  addonBaseUrl?: string;
  addonType?: string;
  license: string;
}

interface StreamOption {
  title: string;
  url: string;
}

interface AuraWebPageProps {
  user: User | null;
  onNavigate: (path: string) => void;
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

export default function AuraWebPage({ user, onNavigate }: AuraWebPageProps) {
  const [query, setQuery] = useState('');
  const [activeCategory, setActiveCategory] = useState('All');
  const [addonItems, setAddonItems] = useState<CatalogItem[]>([]);
  const [addonStatus, setAddonStatus] = useState<string | null>(null);
  const [loadingAddons, setLoadingAddons] = useState(false);

  const [playing, setPlaying] = useState<CatalogItem | null>(null);
  const [details, setDetails] = useState<CatalogItem | null>(null);
  const [streams, setStreams] = useState<StreamOption[]>([]);
  const [streamsLoading, setStreamsLoading] = useState(false);
  const [customUrl, setCustomUrl] = useState('');

  useEffect(() => {
    const client = supabase;
    if (!user || !client) {
      setAddonItems([]);
      setAddonStatus(null);
      return;
    }

    let active = true;
    const loadFromUserAddons = async () => {
      setLoadingAddons(true);
      setAddonStatus(null);
      try {
        const { data: rows, error } = await client
          .from('user_addons')
          .select('name, manifest_url, enabled')
          .eq('enabled', true);

        if (error) throw error;
        if (!active) return;

        if (!rows || rows.length === 0) {
          setAddonItems([]);
          setAddonStatus('No enabled addons yet. Add one in Account → Addons.');
          return;
        }

        const collected: CatalogItem[] = [];
        let loadedCount = 0;

        for (const row of rows) {
          const manifestUrl = String(row.manifest_url || '').trim();
          if (!manifestUrl.endsWith('.json')) continue;
          const baseUrl = manifestUrl.replace(/\/manifest\.json$/i, '');
          try {
            const mRes = await fetch(manifestUrl);
            if (!mRes.ok) continue;
            const manifest = await mRes.json();
            const catalogs: Array<{ type: string; id: string; name?: string }> = Array.isArray(
              manifest?.catalogs,
            )
              ? manifest.catalogs.slice(0, 3)
              : [];

            for (const cat of catalogs) {
              const catUrl = `${baseUrl}/catalog/${encodeURIComponent(cat.type)}/${encodeURIComponent(cat.id)}.json`;
              const cRes = await fetch(catUrl);
              if (!cRes.ok) continue;
              const cData = await cRes.json();
              const metas: Array<Record<string, unknown>> = Array.isArray(cData?.metas)
                ? cData.metas.slice(0, 20)
                : [];
              metas.forEach((m, idx) => {
                const id = String(m.id ?? `${cat.id}-${idx}`);
                const title = String(m.name ?? m.title ?? 'Untitled');
                if (collected.some((x) => x.id === id && x.title === title)) return;
                collected.push({
                  id,
                  title,
                  year: String(m.releaseInfo ?? m.year ?? '').slice(0, 4) || '—',
                  category: cat.type === 'series' ? 'Series' : 'Movies',
                  rating: m.imdbRating ? String(m.imdbRating) : '—',
                  duration: cat.name || manifest?.name || row.name,
                  quality: 'HD',
                  description: String(m.description ?? 'Loaded from your connected AuraMovies addon.'),
                  gradient: CARD_GRADIENTS[idx % CARD_GRADIENTS.length],
                  poster: typeof m.poster === 'string' ? m.poster : undefined,
                  addonBaseUrl: baseUrl,
                  addonType: cat.type,
                  license: String(manifest?.name ?? row.name),
                });
              });
              if (metas.length > 0) loadedCount += 1;
            }
          } catch {
            // Skip unreachable or CORS-blocked addon gracefully
          }
        }

        if (!active) return;
        setAddonItems(collected);
        if (collected.length > 0) {
          setAddonStatus(`Loaded ${collected.length} titles from your connected addons (${loadedCount} catalogs).`);
        } else {
          setAddonStatus('Your addon is saved, but returned no browser-accessible catalogs (CORS or empty catalog).');
        }
      } catch (err) {
        if (active) {
          setAddonStatus(err instanceof Error ? err.message : 'Could not load user addons.');
        }
      } finally {
        if (active) setLoadingAddons(false);
      }
    };

    loadFromUserAddons();
    return () => {
      active = false;
    };
  }, [user]);

  const allItems = useMemo(() => [...addonItems, ...DEMO_CATALOG], [addonItems]);
  const categories = useMemo(() => {
    const set = new Set<string>(['All']);
    allItems.forEach((i) => set.add(i.category));
    return Array.from(set);
  }, [allItems]);

  const featured = allItems[0] ?? DEMO_CATALOG[1];

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return allItems.filter((item) => {
      const catMatch = activeCategory === 'All' || item.category === activeCategory;
      const queryMatch =
        !q ||
        item.title.toLowerCase().includes(q) ||
        item.category.toLowerCase().includes(q) ||
        item.year.includes(q);
      return catMatch && queryMatch;
    });
  }, [allItems, query, activeCategory]);

  const openItem = async (item: CatalogItem) => {
    if (item.videoUrl) {
      setPlaying(item);
      return;
    }
    setDetails(item);
    setStreams([]);
    if (!item.addonBaseUrl || !item.addonType) return;
    setStreamsLoading(true);
    try {
      const sUrl = `${item.addonBaseUrl}/stream/${encodeURIComponent(item.addonType)}/${encodeURIComponent(item.id)}.json`;
      const res = await fetch(sUrl);
      if (res.ok) {
        const data = await res.json();
        const list: StreamOption[] = Array.isArray(data?.streams)
          ? data.streams
              .filter((s: Record<string, unknown>) => typeof s?.url === 'string')
              .slice(0, 8)
              .map((s: Record<string, unknown>, i: number) => ({
                title: String(s.title ?? s.name ?? `Stream ${i + 1}`),
                url: String(s.url),
              }))
          : [];
        setStreams(list);
      }
    } catch {
      setStreams([]);
    } finally {
      setStreamsLoading(false);
    }
  };

  const handlePlayCustomUrl = (e: React.FormEvent) => {
    e.preventDefault();
    const url = customUrl.trim();
    if (!url) return;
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

  return (
    <main className="am-web-page">
      {/* Spotlight Hero */}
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
            <Sparkles size={13} /> AURAWEB · {addonItems.length > 0 ? 'ADDON SYNC ACTIVE' : 'OPEN CINEMA PLAYER'}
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
            <button type="button" className="am-btn am-btn-dark-ghost" onClick={() => setDetails(featured)}>
              <Info size={16} />
              More Info
            </button>
          </div>
        </div>
      </section>

      <section className="am-shell am-web-content">
        {/* Addon status banner */}
        <div className="am-web-custom" style={{ justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.25rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', fontSize: '0.88rem', color: 'var(--am-stage-muted)' }}>
            <Puzzle size={16} />
            <span>
              {!user
                ? 'Sign in to load catalogs from your synced Supabase addons.'
                : loadingAddons
                  ? 'Loading catalogs from your connected addons...'
                  : addonStatus || 'Connected to your AuraMovies account.'}
            </span>
          </div>
          <button
            type="button"
            className="am-btn am-btn-dark-ghost"
            style={{ minHeight: '2.25rem', paddingInline: '0.95rem', fontSize: '0.8rem' }}
            onClick={() => onNavigate(user ? '/account' : '/account/login')}
          >
            {user ? 'Manage Addons' : 'Log in'}
          </button>
        </div>

        <div className="am-web-toolbar">
          <div className="am-web-search">
            <Search size={17} />
            <input
              type="text"
              placeholder="Search titles, category, year..."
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
          <h2>{activeCategory === 'All' ? (addonItems.length > 0 ? 'Your Addon Catalog & Open Films' : 'Trending Open Films') : activeCategory}</h2>
          <span className="mono">{filtered.length} titles</span>
        </div>

        <div className="am-web-grid">
          {filtered.map((item) => (
            <article key={`${item.license}-${item.id}`} className="am-web-card">
              <button
                type="button"
                className="am-web-poster"
                style={{
                  background: item.poster
                    ? `linear-gradient(180deg, rgba(7,8,11,0.12) 0%, rgba(7,8,11,0.9) 100%), url(${item.poster}) center/cover no-repeat`
                    : item.gradient,
                }}
                onClick={() => openItem(item)}
              >
                <span className="am-web-badge mono">{item.quality}</span>
                <span className="am-web-rating mono">★ {item.rating}</span>
                <div className="am-web-play-overlay">
                  <Play size={22} fill="currentColor" />
                </div>
                <div className="am-web-poster-text">
                  <span className="mono">{item.category} · {item.year}</span>
                  <strong>{item.title}</strong>
                </div>
              </button>
              <div className="am-web-card-foot">
                <div style={{ minWidth: 0 }}>
                  <div className="am-web-card-title" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {item.title}
                  </div>
                  <div className="am-web-card-sub mono">{item.duration} · {item.year}</div>
                </div>
                <button
                  type="button"
                  className="am-web-info-btn"
                  aria-label={`Details for ${item.title}`}
                  onClick={() => openItem(item)}
                >
                  <Info size={16} />
                </button>
              </div>
            </article>
          ))}
        </div>

        <p className="am-hero-note" style={{ marginTop: '3rem', textAlign: 'center' }}>
          AuraWeb loads catalogs dynamically from addons saved in your private Supabase account and
          open-license sample films. AuraMovies does not host or distribute media.
        </p>
      </section>

      {/* Video Player Modal */}
      {playing && (
        <div className="am-modal-backdrop" onClick={() => setPlaying(null)}>
          <div className="am-web-player-modal" onClick={(e) => e.stopPropagation()}>
            <div className="am-web-player-head">
              <div>
                <strong>{playing.title}</strong>
                <span className="mono"> · {playing.quality} · {playing.license}</span>
              </div>
              <button type="button" className="am-modal-close" onClick={() => setPlaying(null)} aria-label="Close player">
                <X size={16} />
              </button>
            </div>
            <video
              key={playing.videoUrl}
              src={playing.videoUrl}
              controls
              autoPlay
              playsInline
              className="am-web-video"
            />
          </div>
        </div>
      )}

      {/* Details & Addon Streams Modal */}
      {details && (
        <div className="am-modal-backdrop" onClick={() => setDetails(null)}>
          <div className="am-modal" onClick={(e) => e.stopPropagation()}>
            <div className="am-modal-head">
              <div>
                <div className="am-release-app mono">{details.category.toUpperCase()} · {details.year}</div>
                <h3 style={{ margin: '0.2rem 0 0', fontSize: '1.3rem' }}>{details.title}</h3>
              </div>
              <button type="button" className="am-modal-close" onClick={() => setDetails(null)} aria-label="Close">
                <X size={16} />
              </button>
            </div>
            <p style={{ marginTop: '1rem', fontSize: '0.92rem', lineHeight: 1.6, color: 'var(--am-fg-muted)' }}>
              {details.description}
            </p>
            <div className="mono" style={{ fontSize: '0.76rem', color: 'var(--am-fg-quiet)', marginTop: '0.75rem' }}>
              {details.duration} · {details.quality} · ★ {details.rating} · {details.license}
            </div>

            {streamsLoading && (
              <div className="am-auth-notice" style={{ marginTop: '1rem' }}>
                Checking streams from your addon...
              </div>
            )}

            {streams.length > 0 && (
              <div style={{ marginTop: '1rem', display: 'grid', gap: '0.5rem' }}>
                <div className="am-eyebrow mono" style={{ marginBottom: '0.2rem' }}>AVAILABLE STREAMS</div>
                {streams.map((s) => (
                  <button
                    key={s.url}
                    type="button"
                    className="am-btn am-btn-secondary"
                    style={{ width: '100%', justifyContent: 'flex-start', minHeight: '2.45rem', fontSize: '0.82rem', overflow: 'hidden', textOverflow: 'ellipsis' }}
                    onClick={() => {
                      const target = details;
                      setDetails(null);
                      setPlaying({ ...target, videoUrl: s.url });
                    }}
                  >
                    <Play size={14} />
                    {s.title}
                  </button>
                ))}
              </div>
            )}

            <div style={{ marginTop: '1.4rem', display: 'flex', gap: '0.6rem', justifyContent: 'flex-end' }}>
              {details.videoUrl && (
                <button
                  type="button"
                  className="am-btn am-btn-primary"
                  style={{ minHeight: '2.5rem', paddingInline: '1.1rem', fontSize: '0.85rem' }}
                  onClick={() => {
                    const target = details;
                    setDetails(null);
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
    </main>
  );
}
