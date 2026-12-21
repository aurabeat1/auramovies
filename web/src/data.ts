export const GITHUB_URL = 'https://github.com/aurabeat1/auramovies';

export type PlatformKey = 'phone' | 'tv' | 'desktop' | 'smarttv';

export interface PlatformTab {
  key: PlatformKey;
  label: string;
  title: string;
  description: string;
  marks: string[];
  actions: {
    label: string;
    href: string;
    disabled?: boolean;
    primary?: boolean;
    sublabel?: string;
  }[];
}

export const PLATFORM_TABS: PlatformTab[] = [
  {
    key: 'phone',
    label: 'Phone',
    title: 'AuraMovies for Android and iPhone',
    description:
      'Browse, search and play on Android and iPhone. Sign in to sync your library and watch progress across devices.',
    marks: ['Android', 'Apple'],
    actions: [
      { label: 'Get AuraMovies on Google Play', href: '#get', sublabel: 'GET IT ON', primary: true },
      { label: 'Android APK', href: `${GITHUB_URL}/releases` },
      { label: 'TestFlight unavailable right now', href: '#get', disabled: true },
    ],
  },
  {
    key: 'tv',
    label: 'TV',
    title: 'AuraMovies for Android TV and Google TV',
    description:
      'Browse and play using an interface designed for D-pad navigation and television screens.',
    marks: ['Android TV', 'Google TV'],
    actions: [
      { label: 'Get AuraMovies on Google Play', href: '#get', sublabel: 'GET IT ON', primary: true },
      { label: 'Android TV APK', href: `${GITHUB_URL}/releases` },
    ],
  },
  {
    key: 'desktop',
    label: 'Desktop',
    title: 'AuraMovies for Windows, macOS and Linux',
    description:
      'The desktop app is currently in alpha and is intended for testing, not daily use.',
    marks: ['Windows', 'macOS', 'Linux'],
    actions: [
      { label: 'Download for Windows', href: `${GITHUB_URL}/releases`, primary: true },
      { label: 'Download for macOS', href: `${GITHUB_URL}/releases` },
      { label: 'Download for Linux', href: `${GITHUB_URL}/releases` },
    ],
  },
  {
    key: 'smarttv',
    label: 'Smart TV',
    title: 'AuraMovies for Samsung and LG TVs',
    description:
      'Install AuraMovies straight onto a Samsung Tizen or LG webOS set, so the television you already own becomes an AuraMovies screen with nothing extra plugged in behind it.',
    marks: ['Tizen', 'webOS'],
    actions: [
      { label: 'Tizen package', href: `${GITHUB_URL}/releases`, primary: true },
      { label: 'webOS package', href: `${GITHUB_URL}/releases` },
      { label: 'Install guide', href: `${GITHUB_URL}#readme` },
    ],
  },
];

export const METADATA_INTEGRATIONS = [
  { name: 'IntroDB', url: 'https://introdb.app/', desc: 'Intro & outro markers' },
  { name: 'Trakt', url: 'https://trakt.tv/', desc: 'Watch history & sync' },
  { name: 'Simkl', url: 'https://simkl.com/', desc: 'TV, anime & movie lists' },
  { name: 'MDBList', url: 'https://mdblist.com/', desc: 'Aggregated ratings' },
  { name: 'TMDB', url: 'https://www.themoviedb.org/', desc: 'Artwork & metadata' },
];

export const SERVER_INTEGRATIONS = [
  { name: 'Jellyfin', url: 'https://jellyfin.org/', beta: false },
  { name: 'Emby', url: 'https://emby.media/', beta: false },
  { name: 'Plex', url: 'https://www.plex.tv/', beta: true },
  { name: 'Silo', url: 'https://siloserver.org/', beta: true },
];

export interface Contributor {
  username: string;
  role: string;
  repos: string[];
  color: string;
  initials: string;
}

export const CONTRIBUTORS: Contributor[] = [
  { username: 'aurabeat1', role: 'Creator / Lead Developer', repos: ['auramovies', 'AuraMoviesTV', 'AuraMoviesDesktop', 'AuraMoviesWeb'], color: '#4f46e5', initials: 'AB' },
  { username: 'skoruppa', role: 'Core Contributor', repos: ['auramovies', 'AuraMoviesTV'], color: '#0ea5e9', initials: 'SK' },
  { username: 'WhiteGiso', role: 'iOS & mpv Maintainer', repos: ['auramovies'], color: '#8b5cf6', initials: 'WG' },
  { username: 'kernexshadow', role: 'Android & Usenet', repos: ['auramovies', 'AuraMoviesTV'], color: '#ec4899', initials: 'KS' },
  { username: 'DavidVamaiotu', role: 'AutoSync & Player', repos: ['auramovies'], color: '#14b8a6', initials: 'DV' },
  { username: 'Laskco', role: 'libass Subtitles', repos: ['auramovies', 'AuraMoviesTV'], color: '#f59e0b', initials: 'LK' },
  { username: 'SK-Gits', role: 'Localization (FR)', repos: ['auramovies'], color: '#6366f1', initials: 'SG' },
  { username: 'emgeje', role: 'Localization (HU)', repos: ['auramovies'], color: '#10b981', initials: 'EG' },
  { username: 'nosvasedis', role: 'Localization (EL)', repos: ['auramovies'], color: '#3b82f6', initials: 'NV' },
  { username: 'blueocean2308', role: 'Localization (VI)', repos: ['auramovies'], color: '#06b6d4', initials: 'BO' },
  { username: 'ofers', role: 'Debrid Matching', repos: ['auramovies'], color: '#a855f7', initials: 'OF' },
  { username: 'tapframe', role: 'Profiles & Core', repos: ['auramovies', 'AuraMoviesTV'], color: '#e11d48', initials: 'TF' },
];

export const SUPPORTERS = [
  { initials: 'MK', color: '#4f46e5' },
  { initials: 'SR', color: '#0ea5e9' },
  { initials: 'AL', color: '#8b5cf6' },
  { initials: 'JD', color: '#ec4899' },
  { initials: 'RN', color: '#14b8a6' },
  { initials: 'KP', color: '#f59e0b' },
  { initials: 'EM', color: '#10b981' },
  { initials: 'TC', color: '#3b82f6' },
];

export interface Release {
  app: string;
  title: string;
  meta: string;
  notes: string[];
  url: string;
}

export const LATEST_RELEASES: Release[] = [
  {
    app: 'AURAMOVIES MOBILE',
    title: 'Beta 1.1.0 (10)',
    meta: '1.1.0-beta.10 · Dec 21, 2026',
    notes: [
      'Audio night mode on Android player',
      'Built-in Usenet source support and profile sync',
      'Faster embedded-subtitle sync across mobile',
      'Memory-only torrent cache option',
      'Improved ASS styling and scaling via libass',
    ],
    url: `${GITHUB_URL}/releases`,
  },
  {
    app: 'AURAMOVIES WEB',
    title: '1.7.0',
    meta: '1.7.0 · Dec 21, 2026',
    notes: [
      'Full AuraMovies rebrand and updated glass pill navigation',
      'Interactive screen selector for Phone, TV, Desktop and Smart TV',
      'Optimized Vercel static production build',
    ],
    url: `${GITHUB_URL}/releases`,
  },
  {
    app: 'AURAMOVIES TV',
    title: 'Beta 1.2.0 (9)',
    meta: '1.2.0-beta.9 · Dec 20, 2026',
    notes: [
      'Updated DoviBridge JNI symbols for com.auramovies.tv',
      'Tuned ExoPlayer buffering and audio decoder fallback',
      'Refreshed D-pad focus animations on profile picker',
    ],
    url: `${GITHUB_URL}/releases`,
  },
];

export const HERO_POSTERS = [
  { title: 'The Crimson Skull', year: '1922', gradient: 'linear-gradient(155deg, #5c2a1e 0%, #24100b 100%)', tag: 'WESTERN' },
  { title: 'The Flying Ace', year: '1926', gradient: 'linear-gradient(155deg, #1d4e68 0%, #0e2130 100%)', tag: 'ADVENTURE' },
  { title: 'Gang Smashers', year: '1938', gradient: 'linear-gradient(155deg, #7c2d12 0%, #1c1917 100%)', tag: 'DRAMA' },
  { title: 'Black Gold', year: '1928', gradient: 'linear-gradient(155deg, #713f12 0%, #1e1b18 100%)', tag: 'THRILLER' },
  { title: 'Space Is the Place', year: '1974', gradient: 'linear-gradient(155deg, #312e81 0%, #0f172a 100%)', tag: 'SCI-FI' },
];
