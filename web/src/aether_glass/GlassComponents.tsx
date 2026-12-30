import React, { useEffect, useMemo, useState } from 'react';
import {
  Bookmark,
  BookmarkCheck,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Eye,
  Film,
  Info,
  Layers,
  Play,
  Sparkles,
  Star,
  X,
} from 'lucide-react';
import { INTERFACE_MODES, type InterfaceModeId, type InterfaceModeOption } from './interfaceMode';

export interface GlassMediaItem {
  id: string;
  title: string;
  year: string;
  mediaType: 'movie' | 'series';
  rating: string;
  description: string;
  poster?: string;
  background?: string;
  genres?: string[];
  source?: string;
}

export function resolvePosterFallback(rawPoster: unknown, id: string): string | undefined {
  if (typeof rawPoster === 'string' && rawPoster.trim()) {
    return rawPoster.trim().replace(/^http:\/\//i, 'https://');
  }
  if (/^tt\d+/i.test(id)) {
    return `https://images.metahub.space/poster/small/${encodeURIComponent(id)}/img`;
  }
  return undefined;
}

export function buildPosterCandidates(item: Pick<GlassMediaItem, 'id' | 'poster' | 'background'>): string[] {
  const candidates: string[] = [];
  const push = (url?: string | null) => {
    if (typeof url !== 'string') return;
    const normalized = url.trim().replace(/^http:\/\//i, 'https://');
    if (normalized && !candidates.includes(normalized)) {
      candidates.push(normalized);
    }
  };
  push(item.poster);
  if (/^tt\d+/i.test(item.id)) {
    const encoded = encodeURIComponent(item.id);
    push(`https://images.metahub.space/poster/small/${encoded}/img`);
    push(`https://images.metahub.space/poster/medium/${encoded}/img`);
    push(`https://live.metahub.space/poster/small/${encoded}/img`);
  }
  push(item.background);
  return candidates;
}

export function GlassSectionHeader({
  title,
  subtitle,
  actionLabel,
  onAction,
}: {
  title: string;
  subtitle?: string;
  actionLabel?: string;
  onAction?: () => void;
}) {
  return (
    <div className="ag-section-head">
      <div>
        <h2 className="ag-section-title">{title}</h2>
        {subtitle && <div className="ag-section-sub">{subtitle}</div>}
      </div>
      {actionLabel && onAction && (
        <button type="button" className="ag-btn" onClick={onAction}>
          {actionLabel}
          <ChevronRight size={15} />
        </button>
      )}
    </div>
  );
}

export function GlassMovieCard({
  item,
  inWatchlist,
  eager = false,
  onOpen,
  onToggleWatchlist,
  onFocusMedia,
  onBlurMedia,
}: {
  item: GlassMediaItem;
  inWatchlist: boolean;
  eager?: boolean;
  onOpen: (item: GlassMediaItem) => void;
  onToggleWatchlist: (item: GlassMediaItem) => void;
  onFocusMedia?: (item: GlassMediaItem) => void;
  onBlurMedia?: () => void;
}) {
  const candidates = useMemo(
    () => buildPosterCandidates({ id: item.id, poster: item.poster, background: item.background }),
    [item.id, item.poster, item.background],
  );
  const candidateKey = candidates.join('|');
  const [attemptIdx, setAttemptIdx] = useState(0);
  const [imgLoaded, setImgLoaded] = useState(false);

  useEffect(() => {
    setAttemptIdx(0);
    setImgLoaded(false);
  }, [candidateKey]);

  const activeSrc = candidates[attemptIdx];
  const allFailed = !activeSrc;

  return (
    <article
      className="ag-card"
      onMouseEnter={() => onFocusMedia?.(item)}
      onMouseLeave={() => onBlurMedia?.()}
    >
      <div
        className="ag-card-art ag-surface-card"
        role="button"
        tabIndex={0}
        onFocus={() => onFocusMedia?.(item)}
        onBlur={() => onBlurMedia?.()}
        onClick={() => onOpen(item)}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onOpen(item);
          }
        }}
        style={{
          background: 'linear-gradient(155deg, #1d2c4d 0%, #0d1220 100%)',
        }}
      >
        {!allFailed && !imgLoaded && (
          <div className="ag-card-skeleton" aria-hidden="true" />
        )}
        {!allFailed && (
          <img
            key={activeSrc}
            src={activeSrc}
            alt={item.title}
            loading={eager ? 'eager' : 'lazy'}
            decoding="async"
            className={`ag-card-img${imgLoaded ? ' loaded' : ''}`}
            onLoad={() => setImgLoaded(true)}
            onError={() => {
              setImgLoaded(false);
              setAttemptIdx((prev) => prev + 1);
            }}
          />
        )}
        {allFailed && (
          <div className="ag-card-fallback" aria-hidden="true">
            <Film size={26} />
            <span>{item.title}</span>
            {item.year && item.year !== '—' && <small>{item.year}</small>}
          </div>
        )}
        <button
          type="button"
          className="ag-card-bookmark"
          aria-label={inWatchlist ? 'Remove from Watchlist' : 'Add to Watchlist'}
          onClick={(e) => {
            e.stopPropagation();
            onToggleWatchlist(item);
          }}
        >
          {inWatchlist ? <BookmarkCheck size={14} color="#8aa8ff" /> : <Bookmark size={14} />}
        </button>
        {item.rating && item.rating !== '—' && (
          <span className="ag-card-rating">
            <Star size={10} fill="currentColor" />
            {item.rating}
          </span>
        )}
      </div>
      <div className="ag-card-title" onClick={() => onOpen(item)}>{item.title}</div>
      <div className="ag-card-meta">
        {item.year} · {item.mediaType === 'series' ? 'TV Series' : 'Movie'}
      </div>
    </article>
  );
}

export function GlassHeroCarousel({
  items,
  onWatch,
  onDetails,
  onActiveSlideChange,
  heroBadge,
  heroReason,
}: {
  items: GlassMediaItem[];
  onWatch: (item: GlassMediaItem) => void;
  onDetails: (item: GlassMediaItem) => void;
  onActiveSlideChange?: (item: GlassMediaItem) => void;
  heroBadge?: string;
  heroReason?: string;
}) {
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);

  useEffect(() => {
    if (items.length <= 1 || paused) return;
    const prefersReduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    if (prefersReduced) return;
    const id = window.setInterval(() => {
      setIndex((prev) => (prev + 1) % items.length);
    }, 3600);
    return () => window.clearInterval(id);
  }, [items.length, paused]);

  const safeIdx = items.length > 0 ? index % items.length : 0;
  const activeHero = items[safeIdx];

  useEffect(() => {
    if (activeHero) onActiveSlideChange?.(activeHero);
  }, [activeHero?.id, activeHero?.background, activeHero?.poster]);

  if (!activeHero) return null;
  const current = activeHero;
  const artwork =
    current.background ||
    (/^tt\d+/i.test(current.id)
      ? `https://images.metahub.space/background/medium/${encodeURIComponent(current.id)}/img`
      : current.poster);

  return (
    <section
      className="ag-hero"
      aria-label="Featured titles"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
    >
      {artwork && <img src={artwork} alt={current.title} className="ag-hero-img" />}
      <div className="ag-hero-scrim" />
      <div className="ag-hero-body">
        <div className="ag-meta-row">
          {heroBadge && (
            <span
              className="ag-pill-badge"
              style={{
                background: 'rgba(var(--ag-dyn-1-rgb, 59, 102, 245), 0.34)',
                borderColor: 'rgba(var(--ag-dyn-accent-rgb, 138, 168, 255), 0.55)',
              }}
            >
              <Sparkles size={11} />
              {heroBadge}
            </span>
          )}
          <span className="ag-pill-badge">{current.mediaType === 'series' ? 'TV Series' : 'Movie'}</span>
          {current.year && <span>{current.year}</span>}
          {current.rating && current.rating !== '—' && (
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, color: '#f5c451', fontWeight: 600 }}>
              <Star size={13} fill="currentColor" />
              {current.rating}
            </span>
          )}
          {current.genres && current.genres.length > 0 && <span>{current.genres.slice(0, 3).join(' · ')}</span>}
        </div>
        {heroReason && (
          <div style={{ fontSize: '0.78rem', color: 'var(--ag-accent)', fontWeight: 600 }}>
            {heroReason}
          </div>
        )}
        <h1 className="ag-hero-title">{current.title}</h1>
        {current.description && <p className="ag-hero-desc">{current.description}</p>}
        <div className="ag-btn-row">
          <button type="button" className="ag-btn ag-btn-primary" onClick={() => onWatch(current)}>
            <Play size={16} fill="currentColor" />
            Watch Now
          </button>
          <button type="button" className="ag-btn" onClick={() => onDetails(current)}>
            <Info size={16} />
            More Details
          </button>
        </div>
      </div>
      {items.length > 1 && (
        <div className="ag-hero-controls">
          <button
            type="button"
            className="ag-icon-btn"
            aria-label="Previous featured title"
            onClick={() => {
              setPaused(true);
              setIndex((safeIdx - 1 + items.length) % items.length);
            }}
          >
            <ChevronLeft size={16} />
          </button>
          <div className="ag-dots">
            {items.map((item, i) => (
              <button
                key={item.id}
                type="button"
                aria-label={`Slide ${i + 1}`}
                className={`ag-dot${i === safeIdx ? ' active' : ''}`}
                onClick={() => {
                  setPaused(true);
                  setIndex(i);
                }}
              />
            ))}
          </div>
          <button
            type="button"
            className="ag-icon-btn"
            aria-label="Next featured title"
            onClick={() => {
              setPaused(true);
              setIndex((safeIdx + 1) % items.length);
            }}
          >
            <ChevronRight size={16} />
          </button>
        </div>
      )}
    </section>
  );
}

export function InterfaceSelectorCards({
  selectedMode,
  onSelectMode,
}: {
  selectedMode: InterfaceModeId;
  onSelectMode: (mode: InterfaceModeId) => void;
}) {
  const [preview, setPreview] = useState<InterfaceModeOption | null>(null);

  return (
    <>
      <div className="ag-selector-grid">
        {INTERFACE_MODES.map((option) => {
          const isSelected = option.id === selectedMode;
          const isGlass = option.id === 'aether_glass';
          return (
            <div key={option.id} className={`ag-selector-card${isSelected ? ' selected' : ''}`}>
              <div className={`ag-preview-box ${isGlass ? 'glass' : 'default'}`}>
                {isGlass && <div className="ag-preview-sidebar" />}
                <div className="ag-preview-content">
                  <div className="ag-preview-hero" />
                  <div className="ag-preview-row">
                    <div className="ag-preview-tile" />
                    <div className="ag-preview-tile" />
                    <div className="ag-preview-tile" />
                    <div className="ag-preview-tile" />
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, fontSize: '0.98rem' }}>
                  {isGlass ? <Sparkles size={16} color="#8aa8ff" /> : <Layers size={16} />}
                  {option.displayName}
                </div>
                {isSelected && (
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, fontSize: '0.76rem', color: '#8aa8ff', fontWeight: 600 }}>
                    <CheckCircle2 size={14} />
                    Selected
                  </span>
                )}
              </div>

              <p style={{ margin: 0, fontSize: '0.82rem', color: 'rgba(220,226,240,0.75)', lineHeight: 1.45 }}>
                {option.description}
              </p>

              <div className="ag-btn-row" style={{ marginTop: 'auto' }}>
                <button type="button" className="ag-btn" onClick={() => setPreview(option)}>
                  <Eye size={14} />
                  Preview
                </button>
                <button
                  type="button"
                  className={`ag-btn${isSelected ? '' : ' ag-btn-primary'}`}
                  onClick={() => onSelectMode(option.id)}
                >
                  {isSelected ? 'Selected' : 'Select Interface'}
                </button>
              </div>
            </div>
          );
        })}
      </div>

      {preview && (
        <div
          className="am-modal-backdrop"
          style={{ zIndex: 90 }}
          onClick={() => setPreview(null)}
        >
          <div
            className="ag-surface-modal"
            style={{ width: 'min(480px, 92vw)', borderRadius: 24, padding: '1.35rem', color: '#f5f7fc' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.85rem' }}>
              <h3 style={{ margin: 0 }}>{preview.displayName} Preview</h3>
              <button type="button" className="ag-icon-btn" onClick={() => setPreview(null)} aria-label="Close preview">
                <X size={16} />
              </button>
            </div>
            <div className={`ag-preview-box ${preview.id === 'aether_glass' ? 'glass' : 'default'}`} style={{ height: 140, marginBottom: '0.9rem' }}>
              {preview.id === 'aether_glass' && <div className="ag-preview-sidebar" />}
              <div className="ag-preview-content">
                <div className="ag-preview-hero" style={{ height: 64 }} />
                <div className="ag-preview-row">
                  <div className="ag-preview-tile" />
                  <div className="ag-preview-tile" />
                  <div className="ag-preview-tile" />
                  <div className="ag-preview-tile" />
                </div>
              </div>
            </div>
            <p style={{ margin: '0 0 1rem', fontSize: '0.88rem', color: 'rgba(220,226,240,0.8)', lineHeight: 1.5 }}>
              {preview.description}
            </p>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="ag-btn" onClick={() => setPreview(null)}>Close</button>
              <button
                type="button"
                className="ag-btn ag-btn-primary"
                onClick={() => {
                  onSelectMode(preview.id);
                  setPreview(null);
                }}
              >
                Use {preview.displayName}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
