import React, { useMemo, useState } from 'react';
import {
  Info,
  Play,
  Search,
  Sparkles,
  X,
} from 'lucide-react';

export interface CatalogItem {
  id: string;
  title: string;
  year: string;
  category: 'Movies' | 'Animation' | 'Sci-Fi' | 'Classics';
  rating: string;
  duration: string;
  quality: string;
  description: string;
  gradient: string;
  videoUrl: string;
  license: string;
}

const CATALOG: CatalogItem[] = [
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
  {
    id: 'for-bigger-blazes',
    title: 'For Bigger Blazes',
    year: '2013',
    category: 'Movies',
    rating: '7.1',
    duration: '0m 15s',
    quality: '720p HD',
    description:
      'Short cinematic showcase clip designed for instant playback testing across desktop, mobile, and smart TV browsers.',
    gradient: 'linear-gradient(155deg, #9a3412 0%, #451a03 55%, #120802 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4',
    license: 'Open Sample Stream',
  },
  {
    id: 'for-bigger-escapes',
    title: 'For Bigger Escapes',
    year: '2013',
    category: 'Movies',
    rating: '7.3',
    duration: '0m 15s',
    quality: '720p HD',
    description:
      'Scenic open-road sample clip ideal for verifying HTML5 buffering, seeking, and adaptive aspect-ratio playback.',
    gradient: 'linear-gradient(155deg, #065f46 0%, #022c22 55%, #011410 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4',
    license: 'Open Sample Stream',
  },
  {
    id: 'subaru-outback',
    title: 'On Street & Dirt',
    year: '2014',
    category: 'Classics',
    rating: '7.0',
    duration: '9m 54s',
    quality: '720p HD',
    description:
      'Long-form documentary-style open test stream suitable for checking sustained playback and scrubber responsiveness.',
    gradient: 'linear-gradient(155deg, #1e3a8a 0%, #0f172a 55%, #060911 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4',
    license: 'Open Sample Stream',
  },
  {
    id: 'we-are-going-on-bullrun',
    title: 'Bullrun Road Trip',
    year: '2013',
    category: 'Classics',
    rating: '7.2',
    duration: '0m 47s',
    quality: '720p HD',
    description:
      'High-motion automotive sample stream to benchmark frame pacing and fullscreen HTML5 video playback in AuraWeb.',
    gradient: 'linear-gradient(155deg, #713f12 0%, #271705 55%, #0c0802 100%)',
    videoUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4',
    license: 'Open Sample Stream',
  },
];

const CATEGORIES = ['All', 'Movies', 'Animation', 'Sci-Fi', 'Classics'] as const;

export default function AuraWebPage() {
  const [query, setQuery] = useState('');
  const [activeCategory, setActiveCategory] = useState<(typeof CATEGORIES)[number]>('All');
  const [playing, setPlaying] = useState<CatalogItem | null>(null);
  const [details, setDetails] = useState<CatalogItem | null>(null);
  const [customUrl, setCustomUrl] = useState('');

  const featured = CATALOG[1]; // Sintel

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return CATALOG.filter((item) => {
      const catMatch = activeCategory === 'All' || item.category === activeCategory;
      const queryMatch =
        !q ||
        item.title.toLowerCase().includes(q) ||
        item.category.toLowerCase().includes(q) ||
        item.year.includes(q);
      return catMatch && queryMatch;
    });
  }, [query, activeCategory]);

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
      description: 'Playing user-provided authorized stream URL directly in AuraWeb.',
      gradient: 'linear-gradient(155deg, #334155 0%, #0f172a 100%)',
      videoUrl: url,
      license: 'User-provided source',
    });
  };

  return (
    <main className="am-web-page">
      {/* Spotlight Hero */}
      <section className="am-web-hero" style={{ background: featured.gradient }}>
        <div className="am-web-hero-scrim" />
        <div className="am-shell am-web-hero-inner">
          <div className="am-chip mono" style={{ marginBottom: '0.9rem' }}>
            <Sparkles size={13} /> AURAWEB · OPEN CINEMA PLAYER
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
            <button type="button" className="am-btn am-btn-light" onClick={() => setPlaying(featured)}>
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

      {/* Search, Filter & Custom Stream Bar */}
      <section className="am-shell am-web-content">
        <div className="am-web-toolbar">
          <div className="am-web-search">
            <Search size={17} />
            <input
              type="text"
              placeholder="Search movies, animation, sci-fi, year..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>

          <div className="am-web-cats" role="tablist" aria-label="Categories">
            {CATEGORIES.map((cat) => (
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

        {/* Play Your Own Authorized Stream URL */}
        <form className="am-web-custom" onSubmit={handlePlayCustomUrl}>
          <input
            type="url"
            placeholder="Paste your own authorized video URL (.mp4 / .webm) to play in AuraWeb..."
            value={customUrl}
            onChange={(e) => setCustomUrl(e.target.value)}
          />
          <button type="submit" className="am-btn am-btn-light" style={{ minHeight: '2.65rem', paddingInline: '1.15rem', fontSize: '0.85rem' }}>
            <Play size={15} />
            Play URL
          </button>
        </form>

        {/* Catalog Grid */}
        <div className="am-web-grid-head">
          <h2>{activeCategory === 'All' ? 'Trending Open Films' : activeCategory}</h2>
          <span className="mono">{filtered.length} titles</span>
        </div>

        <div className="am-web-grid">
          {filtered.map((item) => (
            <article key={item.id} className="am-web-card">
              <button
                type="button"
                className="am-web-poster"
                style={{ background: item.gradient }}
                onClick={() => setPlaying(item)}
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
                <div>
                  <div className="am-web-card-title">{item.title}</div>
                  <div className="am-web-card-sub mono">{item.duration} · {item.year}</div>
                </div>
                <button
                  type="button"
                  className="am-web-info-btn"
                  aria-label={`Details for ${item.title}`}
                  onClick={() => setDetails(item)}
                >
                  <Info size={16} />
                </button>
              </div>
            </article>
          ))}
        </div>

        {filtered.length === 0 && (
          <div style={{ textAlign: 'center', paddingBlock: '3rem', color: 'var(--am-stage-muted)' }}>
            No matching titles found for &ldquo;{query}&rdquo;.
          </div>
        )}

        <p className="am-hero-note" style={{ marginTop: '3rem', textAlign: 'center' }}>
          AuraWeb plays open-license/public-domain sample films and user-provided authorized URLs.
          AuraMovies does not host or distribute copyrighted media.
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

      {/* Details Modal */}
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
            <div style={{ marginTop: '1.4rem', display: 'flex', gap: '0.6rem', justifyContent: 'flex-end' }}>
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
