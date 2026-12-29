import React, { useState } from 'react';
import {
  AudioLines,
  Compass,
  Cpu,
  Film,
  Layers,
  RefreshCw,
  Subtitles,
  ArrowUpRight,
  type LucideIcon,
} from 'lucide-react';
import { GITHUB_URL } from './data';

type TourKey = 'video' | 'audio' | 'subtitles' | 'sources' | 'sync' | 'speed';

interface TourItem {
  key: TourKey;
  label: string;
  headline: string;
  summary: string;
  specs: string[];
  metrics: { label: string; value: string }[];
}

const TOUR_ITEMS: TourItem[] = [
  {
    key: 'video',
    label: 'Video',
    headline: 'Dual native engines built for 4K HDR smoothness.',
    summary:
      'Switch seamlessly between ExoPlayer (Media3) on Android/TV and libmpv/MPVKit on Android, iOS, and Desktop — with hardware decoding, async MediaCodec queueing, video-sync=audio, and HTTP auto-reconnect.',
    specs: ['ExoPlayer Media3', 'libmpv / MPVKit', '4K HDR10+ / DV', 'D3D11VA & VideoToolbox'],
    metrics: [
      { label: 'Startup buffer', value: '1.5s' },
      { label: 'Frame pacing', value: 'video-sync=audio' },
      { label: 'HTTP reconnect', value: '408 / 429 / 5xx' },
    ],
  },
  {
    key: 'audio',
    label: 'Audio',
    headline: 'Precision audio controls & Spatial Audio Engine.',
    summary:
      'Unified Standard, OpenJOC (E-AC-3 JOC Dolby Atmos object decoder), and AetherEngine (Apple) preferences alongside amplification, night mode, downmix channels, LFE control, and per-device delay memory.',
    specs: ['Standard (Default)', 'OpenJOC (Atmos)', 'AetherEngine (Apple)', 'Sherpa-onnx Sync'],
    metrics: [
      { label: 'Per-device delay', value: 'Bluetooth & HDMI' },
      { label: 'API ≤28 offload', value: 'Bypassed (Stable)' },
      { label: 'Downmix', value: 'Stereo / 5.1 / LFE' },
    ],
  },
  {
    key: 'subtitles',
    label: 'Subtitles',
    headline: 'Full ASS / SSA styling with crisp RTL shaping.',
    summary:
      'Atlas-based libass subtitle rendering, custom font sizes, bold/offset controls, HDR text color, OpenSubtitles hash matching, sidecar caching, and drag-and-drop .srt/.vtt uploads on AuraWeb.',
    specs: ['ASS / SSA libass', 'RTL Shaping', 'OpenSubtitles Hash', 'Web SRT / VTT'],
    metrics: [
      { label: 'Rendering', value: 'Atlas GPU' },
      { label: 'External cache', value: 'Enabled' },
      { label: 'Languages', value: 'Primary + Forced' },
    ],
  },
  {
    key: 'sources',
    label: 'Sources',
    headline: 'Every addon, server, and engine in one queue.',
    summary:
      'Connect Stremio-compatible addons, unified plugin scrapers, direct Debrid links, P2P torrent (nuvio-engine), Usenet (nuvio-usenet-engine), and Plex/Silo media servers with smart auto-play and parallel probing.',
    specs: ['Stremio Addons', 'Direct Debrid', 'P2P & Usenet', 'Plex & Silo'],
    metrics: [
      { label: 'Speed probe', value: '256 KB parallel' },
      { label: 'Probe timeout', value: '4s hard cap' },
      { label: 'Dead-addon guard', value: '15m cooldown' },
    ],
  },
  {
    key: 'sync',
    label: 'Sync',
    headline: 'Every screen, every profile, always in step.',
    summary:
      'Supabase cloud sync, PIN-protected profiles, two-way Trakt / SIMKL / MDBList scrobbling, Watch Party rooms, QR & code TV pairing, Discord Rich Presence, and iOS Live Activity downloads.',
    specs: ['Supabase Sync', 'Trakt / SIMKL', 'MDBList', 'Watch Party'],
    metrics: [
      { label: 'TV pairing', value: 'QR / Code' },
      { label: 'Profiles', value: 'PIN Protected' },
      { label: 'Desktop status', value: 'Discord RPC' },
    ],
  },
  {
    key: 'speed',
    label: 'Speed',
    headline: 'Benchmarked live on a 922 MB Fire TV Stick.',
    summary:
      'Throttled addon manifest sweeps, RAM-aware BitmapFactory decoding, CacheStrategy.DEFAULT poster caching, lowered full-screen blur radii, and code-split web bundles keep every device snappy.',
    specs: ['Semaphore(2) Guard', 'CacheStrategy.DEFAULT', '60fps Tuned Blur', 'Code-Split Web'],
    metrics: [
      { label: 'Java heap (TV)', value: '-79%' },
      { label: 'Median frame (TV)', value: '14.3× faster' },
      { label: 'Web shell JS', value: '98 KB' },
    ],
  },
];

interface FeatureBlock {
  num: string;
  tag: string;
  title: string;
  description: string;
  icon: LucideIcon;
  items: string[];
}

const FEATURE_BLOCKS: FeatureBlock[] = [
  {
    num: '01',
    tag: 'Play',
    title: 'Dual-Engine Playback',
    description:
      'Hardware-accelerated playback tuned for instant startup, steady frame pacing, and resilient streaming across every operating system.',
    icon: Film,
    items: [
      'ExoPlayer (Media3) on Android & Android TV with async MediaCodec queueing',
      'libmpv / MPVKit across Android, iOS, Windows, macOS, and Linux',
      '4K HDR, HDR10+, Dolby Vision & DV7→HEVC mapping support',
      'Fast-start 1.5s buffer, seekable RAM cache & framedrop=vo protection',
      'Auto-reconnect for HTTP 408, 429, 500, 502, 503, and 504 errors',
      'HLS.js web player with auto-recovery & offline downloads / PiP',
    ],
  },
  {
    num: '02',
    tag: 'Audio',
    title: 'Spatial & Synced Audio',
    description:
      'Unified audio engine preferences and studio-grade tuning so dialogue stays clear on TV speakers, soundbars, and Bluetooth headphones.',
    icon: AudioLines,
    items: [
      'Spatial Audio Engine setting: Standard, OpenJOC & AetherEngine',
      'Volume amplification boost, night mode & skip silence',
      'Multi-channel downmix (Stereo / 5.1) with configurable LFE level',
      'Per-device audio delay memory across speakers and Bluetooth',
      'Automatic audio-to-subtitle alignment powered by Sherpa-onnx',
      'Stable MIXER path on Android 9 TV devices to eliminate 200ms jumps',
    ],
  },
  {
    num: '03',
    tag: 'Subs',
    title: 'Rich Subtitles & Styling',
    description:
      'Sharp, customizable subtitle rendering for anime, foreign cinema, and HDR displays without sacrificing playback smoothness.',
    icon: Subtitles,
    items: [
      'Styled ASS / SSA rendering via atlas-based libass',
      'Full RTL shaping, custom font sizes, bold & vertical offsets',
      'Dedicated HDR text color to prevent blinding white captions',
      'OpenSubtitles hash matching & cached sidecar subtitle loading',
      'Preferred, secondary, and forced subtitle track automation',
      'Drag-and-drop .srt and .vtt subtitle uploads on AuraWeb',
    ],
  },
  {
    num: '04',
    tag: 'Sources',
    title: 'Addons, Plugins & Engines',
    description:
      'Bring your own addons, scrapers, debrid providers, and personal servers into one unified, filterable stream picker.',
    icon: Layers,
    items: [
      'Stremio-compatible stream, catalog, metadata & subtitle addons',
      'Unified plugin system with grouped scraper results',
      'Direct Debrid resolution, link caching & rich stream badges',
      'Built-in P2P torrent (nuvio-engine) & Usenet (nuvio-usenet-engine)',
      'Plex and Silo media server streaming & artwork integration',
      'Smart auto-play with binge-group, regex presets & parallel probing',
    ],
  },
  {
    num: '05',
    tag: 'Browse',
    title: 'Discovery & Library',
    description:
      'Explore movies and shows with crisp TMDB metadata, custom collections, release calendars, and zero-lag poster grids.',
    icon: Compass,
    items: [
      'Dynamic Hero carousel with ratings badges, logos & trailer previews',
      'Custom collections, catalog ordering & virtualized "See All" grids',
      'Release Calendar for upcoming episodes and theatrical drops',
      'Global search, cast filmographies & "More Like This" picks',
      'Episode Shuffle & smart Continue Watching / Skip Intro overlays',
      'Custom poster overrides with fast fallback & w342 TV optimization',
    ],
  },
  {
    num: '06',
    tag: 'Sync',
    title: 'Profiles, Party & Tracking',
    description:
      'Pick up exactly where you left off on any screen, share rooms with friends, and keep every tracker updated automatically.',
    icon: RefreshCw,
    items: [
      'Watch Party with synchronized playback & in-player chat panel',
      'Multi-profile switching with avatars, colors & PIN protection',
      'Supabase cloud sync for settings, addons, library & watch progress',
      'Two-way Trakt, SIMKL & MDBList scrobbling, ratings & comments',
      'QR & code pairing for Android TV, Fire TV, and LG webOS',
      'Discord Rich Presence on Desktop & iOS Live Activity downloads',
    ],
  },
  {
    num: '07',
    tag: 'Perf',
    title: 'Engineered for Speed & Openness',
    description:
      'Tuned against real hardware benchmarks from 922 MB Fire TV Sticks to Apple Silicon Macs — open-source under GPL-3.0.',
    icon: Cpu,
    items: [
      '15-min failed-addon cooldown eliminates background CPU retry storms',
      'RAM-aware Coil decoding & CacheStrategy.DEFAULT poster caching',
      'Tuned 60fps Haze & CSS backdrop-filter blur across all screens',
      '7 polished themes: Original, Gold, Jade, Rose Gold, Arctic, Graphite, AMOLED',
      'Unified GitHub Actions CI building Android, TV, iOS, Desktop & webOS',
      'Code-split React + Vite web companion with JSON-LD & sitemap SEO',
    ],
  },
];

const UPSTREAM_CREDITS = [
  { name: 'NuvioMobile', url: 'https://github.com/NuvioMedia/NuvioMobile', role: 'Android & iOS base' },
  { name: 'NuvioTV', url: 'https://github.com/NuvioMedia/NuvioTV', role: 'Android TV / Fire TV base' },
  { name: 'NuvioDesktop', url: 'https://github.com/NuvioMedia/NuvioDesktop', role: 'Desktop base' },
  { name: 'NuvioTVSmart', url: 'https://github.com/NuvioMedia/NuvioTVSmart', role: 'LG webOS / Tizen base' },
  { name: 'MPVKit', url: 'https://github.com/NuvioMedia/MPVKit', role: 'Apple libmpv' },
  { name: 'OpenJOC', url: 'https://github.com/chyinan/OpenJOC', role: 'Atmos JOC reference' },
  { name: 'AetherEngine', url: 'https://github.com/superuser404notfound/AetherEngine', role: 'Apple media engine ref' },
];

export default function FeaturesShowcase() {
  const [activeTour, setActiveTour] = useState<TourKey>('video');
  const currentTour = TOUR_ITEMS.find((t) => t.key === activeTour) ?? TOUR_ITEMS[0];

  return (
    <>
      {/* Interactive Product Tour (amdl.dev-inspired) */}
      <section id="tour" className="am-light am-section amdl-tour-section">
        <div className="am-shell">
          <div className="amdl-section-head">
            <span className="amdl-eyebrow mono">PRODUCT TOUR</span>
            <h2 className="am-h2">Built for every frame, every screen.</h2>
            <p className="am-section-sub">
              Explore the engines, audio controls, subtitle pipeline, sources, and real-hardware
              optimizations inside AuraMovies.
            </p>
          </div>

          <div className="amdl-tour-tabs" role="tablist" aria-label="AuraMovies product tour">
            {TOUR_ITEMS.map((item) => (
              <button
                key={item.key}
                type="button"
                role="tab"
                aria-selected={activeTour === item.key}
                className={`amdl-tour-tab ${activeTour === item.key ? 'is-active' : ''}`}
                onClick={() => setActiveTour(item.key)}
              >
                {item.label}
              </button>
            ))}
          </div>

          <div className="amdl-tour-card" role="tabpanel">
            <div className="amdl-tour-copy">
              <span className="amdl-tour-kicker mono">{currentTour.label.toUpperCase()}</span>
              <h3 className="amdl-tour-title">{currentTour.headline}</h3>
              <p className="amdl-tour-summary">{currentTour.summary}</p>
              <div className="amdl-spec-row">
                {currentTour.specs.map((spec) => (
                  <span key={spec} className="amdl-spec-pill mono">
                    {spec}
                  </span>
                ))}
              </div>
            </div>

            <div className="amdl-tour-metrics">
              {currentTour.metrics.map((m) => (
                <div key={m.label} className="amdl-metric">
                  <span className="amdl-metric-value mono">{m.value}</span>
                  <span className="amdl-metric-label">{m.label}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Numbered 01–07 Feature Breakdown (amdl.dev-inspired) */}
      <section id="features" className="am-light am-section amdl-features-section">
        <div className="am-shell">
          <div className="amdl-section-head">
            <span className="amdl-eyebrow mono">FEATURES</span>
            <h2 className="am-h2">Everything you expect. Tuned further.</h2>
            <p className="am-section-sub">
              Seven tightly integrated pillars covering playback, spatial audio, subtitles, addons,
              discovery, sync, and low-RAM speed.
            </p>
          </div>

          <div className="amdl-grid">
            {FEATURE_BLOCKS.map((block) => {
              const Icon = block.icon;
              return (
                <article key={block.num} className="amdl-card">
                  <div className="amdl-card-top">
                    <span className="amdl-card-num mono">
                      {block.num} · {block.tag.toUpperCase()}
                    </span>
                    <span className="amdl-card-icon" aria-hidden="true">
                      <Icon size={18} />
                    </span>
                  </div>
                  <h3 className="amdl-card-title">{block.title}</h3>
                  <p className="amdl-card-desc">{block.description}</p>
                  <ul className="amdl-card-list">
                    {block.items.map((item) => (
                      <li key={item}>{item}</li>
                    ))}
                  </ul>
                </article>
              );
            })}
          </div>

          {/* Fork Attribution & Upstream Ecosystem */}
          <div className="amdl-credits-bar">
            <div className="amdl-credits-head">
              <div>
                <span className="amdl-eyebrow mono">OPEN-SOURCE ECOSYSTEM</span>
                <h3 className="amdl-credits-title">Forked from NuvioMedia. Built in the open.</h3>
              </div>
              <a
                href={GITHUB_URL}
                target="_blank"
                rel="noreferrer"
                className="am-btn am-btn-primary"
                style={{ minHeight: '2.5rem', paddingInline: '1.15rem', fontSize: '0.88rem' }}
              >
                View on GitHub <ArrowUpRight size={15} />
              </a>
            </div>
            <div className="amdl-credits-pills">
              {UPSTREAM_CREDITS.map((credit) => (
                <a
                  key={credit.name}
                  href={credit.url}
                  target="_blank"
                  rel="noreferrer"
                  className="amdl-credit-pill"
                >
                  <strong>{credit.name}</strong>
                  <span>{credit.role}</span>
                </a>
              ))}
            </div>
          </div>
        </div>
      </section>
    </>
  );
}
