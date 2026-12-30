import React, { useEffect, useState } from 'react';
import {
  Check,
  Download,
  ExternalLink,
  Github,
  Menu,
  Monitor,
  Moon,
  Play,
  Smartphone,
  Sun,
  Tv,
  X,
} from 'lucide-react';
import AuthPage, { type AuthMode } from './AuthPage';
import AuraWebPage from './AuraWebPage';
import AetherGlassApp from './aether_glass/AetherGlassApp';
import { useInterfaceMode } from './aether_glass/interfaceMode';
import FeaturesShowcase from './FeaturesShowcase';
import LinkDevicePage from './LinkDevicePage';
import WatchPage from './WatchPage';
import type { User } from '@supabase/supabase-js';
import { supabase } from './supabase';
import {
  CONTRIBUTORS,
  GITHUB_URL,
  HERO_POSTERS,
  LATEST_RELEASES,
  METADATA_INTEGRATIONS,
  PLATFORM_TABS,
  SERVER_INTEGRATIONS,
  SUPPORTERS,
  type Contributor,
  type PlatformKey,
  type Release,
} from './data';

function AuraLogo({ size = 32 }: { size?: number }) {
  return (
    <span
      style={{
        width: size,
        height: size,
        borderRadius: '999px',
        overflow: 'hidden',
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        flexShrink: 0,
      }}
    >
      <img
        src="/auramovies-logo.jpg"
        alt="AuraMovies"
        width={size}
        height={size}
        style={{
          width: '100%',
          height: '100%',
          objectFit: 'cover',
          transform: 'scale(1.65)',
          display: 'block',
        }}
      />
    </span>
  );
}

class InterfaceErrorBoundary extends React.Component<
  { fallback: React.ReactNode; children: React.ReactNode },
  { hasError: boolean }
> {
  state = { hasError: false };
  static getDerivedStateFromError() {
    return { hasError: true };
  }
  render() {
    if (this.state.hasError) return this.props.fallback;
    return this.props.children;
  }
}

export default function App() {
  const [pathname, setPathname] = useState(() => window.location.pathname);
  const [interfaceMode, setInterfaceMode] = useInterfaceMode();
  const [user, setUser] = useState<User | null>(null);
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem('am-theme') === 'dark');
  const [activeTab, setActiveTab] = useState<PlatformKey>('phone');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [selectedContributor, setSelectedContributor] = useState<Contributor | null>(null);
  const [selectedRelease, setSelectedRelease] = useState<Release | null>(null);

  useEffect(() => {
    if (!supabase) return;
    supabase.auth.getSession().then(({ data }) => {
      setUser(data.session?.user ?? null);
    });
    const { data: listener } = supabase.auth.onAuthStateChange((event, session) => {
      setUser(session?.user ?? null);
      if (
        event === 'SIGNED_IN' &&
        (window.location.pathname === '/account/login' ||
          window.location.pathname === '/account/signup' ||
          window.location.pathname === '/login' ||
          window.location.pathname === '/signup' ||
          window.location.pathname === '/auth/callback')
      ) {
        const params = new URLSearchParams(window.location.search);
        const rawTarget = params.get('redirect') ?? params.get('next');
        if (rawTarget && rawTarget.startsWith('auramovies://')) {
          window.location.href = rawTarget;
          return;
        }
        const safeNext =
          rawTarget && rawTarget.startsWith('/') && !rawTarget.startsWith('//')
            ? rawTarget
            : '/account';
        window.history.replaceState({}, '', safeNext);
        setPathname(safeNext.split('?')[0]);
      }
    });
    return () => {
      listener.subscription.unsubscribe();
    };
  }, []);

  useEffect(() => {
    const onPopState = () => setPathname(window.location.pathname);
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkMode);
    localStorage.setItem('am-theme', darkMode ? 'dark' : 'light');
  }, [darkMode]);

  const navigate = (to: string) => {
    if (to.startsWith('#')) {
      if (pathname !== '/') {
        window.history.pushState({}, '', '/');
        setPathname('/');
        setTimeout(() => {
          document.getElementById(to.slice(1))?.scrollIntoView({ behavior: 'smooth' });
        }, 40);
      } else {
        document.getElementById(to.slice(1))?.scrollIntoView({ behavior: 'smooth' });
      }
      setMobileMenuOpen(false);
      return;
    }
    window.history.pushState({}, '', to);
    setPathname(to);
    setMobileMenuOpen(false);
    window.scrollTo({ top: 0 });
  };

  const watchMatch = pathname.match(/^\/auraweb\/watch\/(movie|series)\/(.+)$/);
  const watchTarget = watchMatch
    ? { type: watchMatch[1] as 'movie' | 'series', id: decodeURIComponent(watchMatch[2]) }
    : null;
  const isAuraWeb = pathname === '/auraweb';
  const isLinkDevice = pathname === '/link' || pathname === '/tv-login';

  const authMode: AuthMode | null =
    pathname === '/account/signup' || pathname === '/signup'
      ? 'signup'
      : pathname === '/account/reset-password' || pathname === '/reset-password'
        ? 'reset'
        : pathname === '/account' ||
            pathname === '/account/login' ||
            pathname === '/login' ||
            pathname === '/auth/callback'
          ? 'login'
          : null;

  useEffect(() => {
    if (watchTarget) {
      document.title = 'Watch | AuraWeb';
    } else if (isAuraWeb) {
      document.title = 'AuraWeb | AuraMovies';
    } else if (isLinkDevice) {
      document.title = 'Link Device | AuraMovies';
    } else if (authMode === 'login') {
      document.title = 'Log in | AuraMovies';
    } else if (authMode === 'signup') {
      document.title = 'Create account | AuraMovies';
    } else if (authMode === 'reset') {
      document.title = 'Reset password | AuraMovies';
    } else {
      document.title = 'AuraMovies - Watch your library, anywhere';
    }
  }, [authMode, isAuraWeb, isLinkDevice]);

  const currentTab = PLATFORM_TABS.find((t) => t.key === activeTab) ?? PLATFORM_TABS[0];

  const tabIcon = (key: PlatformKey) => {
    switch (key) {
      case 'phone':
        return <Smartphone size={18} />;
      case 'tv':
        return <Tv size={18} />;
      case 'desktop':
        return <Monitor size={18} />;
      case 'smarttv':
        return <Play size={18} />;
    }
  };

  return (
    <div>
      {/* Floating Glass Pill Header */}
      <header className="am-header-wrap">
        <div className="am-header-pill">
          <a
            href="/"
            className="am-brand"
            onClick={(e) => {
              e.preventDefault();
              navigate('/');
            }}
          >
            <AuraLogo size={32} />
            <span>auramovies</span>
          </a>

          <nav className="am-nav-links" aria-label="Primary">
            <a
              href="/"
              className={`am-nav-link${!authMode && !isAuraWeb ? ' active' : ''}`}
              onClick={(e) => {
                e.preventDefault();
                navigate('/');
              }}
            >
              Home
            </a>
            <a
              href="/auraweb"
              className={`am-nav-link${isAuraWeb || watchTarget ? ' active' : ''}`}
              onClick={(e) => {
                e.preventDefault();
                navigate('/auraweb');
              }}
            >
              AuraWeb
            </a>
            <a
              href="/#features"
              className="am-nav-link"
              onClick={(e) => {
                e.preventDefault();
                navigate('#features');
              }}
            >
              Features
            </a>
            <a
              href="/#tour"
              className="am-nav-link"
              onClick={(e) => {
                e.preventDefault();
                navigate('#tour');
              }}
            >
              Tour
            </a>
            <a
              href="/#supporters"
              className="am-nav-link"
              onClick={(e) => {
                e.preventDefault();
                navigate('#supporters');
              }}
            >
              Supporter
            </a>
            <a
              href="/#open"
              className="am-nav-link"
              onClick={(e) => {
                e.preventDefault();
                navigate('#open');
              }}
            >
              News
            </a>
          </nav>

          <div className="am-nav-actions">
            <a
              href={GITHUB_URL}
              target="_blank"
              rel="noreferrer"
              className="am-icon-btn"
              aria-label="Open AuraMovies on GitHub"
            >
              <Github size={18} />
            </a>
            <button
              type="button"
              className="am-icon-btn"
              style={{ border: 0, background: 'transparent' }}
              aria-label={darkMode ? 'Switch to light mode' : 'Switch to dark mode'}
              onClick={() => setDarkMode((v) => !v)}
            >
              {darkMode ? <Sun size={18} /> : <Moon size={18} />}
            </button>
            <a
              href={user ? '/account' : '/account/login'}
              className="am-login-btn"
              onClick={(e) => {
                e.preventDefault();
                navigate(user ? '/account' : '/account/login');
              }}
            >
              {user ? 'Account' : 'Log in'}
            </a>
          </div>

          <button
            type="button"
            className="am-mobile-toggle"
            aria-label="Toggle menu"
            onClick={() => setMobileMenuOpen((v) => !v)}
          >
            {mobileMenuOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
        </div>
      </header>

      {mobileMenuOpen && (
        <div className="am-mobile-drawer">
          <a href="/" onClick={(e) => { e.preventDefault(); navigate('/'); }}>Home</a>
          <a href="/auraweb" onClick={(e) => { e.preventDefault(); navigate('/auraweb'); }}>AuraWeb</a>
          <a href="#get" onClick={(e) => { e.preventDefault(); navigate('#get'); }}>Downloads</a>
          <a href="#supporters" onClick={(e) => { e.preventDefault(); navigate('#supporters'); }}>Supporter</a>
          <a href="#open" onClick={(e) => { e.preventDefault(); navigate('#open'); }}>News</a>
          <a href={user ? '/account' : '/account/login'} onClick={(e) => { e.preventDefault(); navigate(user ? '/account' : '/account/login'); }}>
            {user ? 'Account' : 'Log in'}
          </a>
          <a href={GITHUB_URL} target="_blank" rel="noreferrer" onClick={() => setMobileMenuOpen(false)}>
            GitHub
          </a>
        </div>
      )}

      {watchTarget ? (
        <WatchPage
          user={user}
          mediaType={watchTarget.type}
          mediaId={watchTarget.id}
          onNavigate={navigate}
          interfaceMode={interfaceMode}
        />
      ) : isAuraWeb ? (
        interfaceMode === 'aether_glass' ? (
          <InterfaceErrorBoundary
            fallback={
              <AuraWebPage
                user={user}
                onNavigate={navigate}
                interfaceMode={interfaceMode}
                onSelectInterfaceMode={setInterfaceMode}
              />
            }
          >
            <AetherGlassApp
              user={user}
              interfaceMode={interfaceMode}
              onSelectInterfaceMode={setInterfaceMode}
              onNavigate={navigate}
            />
          </InterfaceErrorBoundary>
        ) : (
          <AuraWebPage
            user={user}
            onNavigate={navigate}
            interfaceMode={interfaceMode}
            onSelectInterfaceMode={setInterfaceMode}
          />
        )
      ) : isLinkDevice ? (
        <LinkDevicePage user={user} onNavigate={navigate} />
      ) : authMode ? (
        <AuthPage mode={authMode} user={user} onNavigate={navigate} />
      ) : (
      /* Hero Stage */
      <main id="top">
        <section className="am-stage am-hero">
          <div className="am-shell">
            <h1 className="am-display">Built for every screen you watch on.</h1>
            <p className="am-lead">
              A free, open-source media player for your phone, your desktop, and the TV you already
              own. Play the media you already have, and AuraMovies turns it into a library with
              artwork, ratings, subtitles, and your place saved on every screen.
            </p>

            <div className="am-hero-ctas">
              <a href="#get" className="am-btn am-btn-light">
                <Download size={17} />
                Get AuraMovies
              </a>
              <a href={GITHUB_URL} target="_blank" rel="noreferrer" className="am-btn am-btn-dark-ghost">
                <Github size={17} />
                Read the source
              </a>
            </div>

            <p className="am-hero-note">
              Free and open source under GNU GPLv3. AuraMovies does not host, store or provide any media.
            </p>

            {/* Layered TV + Phone Mockup */}
            <div className="am-mockup-wrap">
              <div className="am-tv-frame">
                <div className="am-tv-header">
                  <div>
                    <h3>Featured</h3>
                    <span>from Demo Catalog</span>
                  </div>
                  <AuraLogo size={22} />
                </div>
                <div className="am-poster-row">
                  {HERO_POSTERS.map((poster, i) => (
                    <div
                      key={poster.title}
                      className={`am-poster-card${i === 0 ? ' focused' : ''}`}
                      style={{ background: poster.gradient }}
                    >
                      <span className="am-poster-tag mono">{poster.tag}</span>
                      <div className="am-poster-title">{poster.title}</div>
                      <div className="am-poster-year mono">{poster.year}</div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="am-phone-float" aria-hidden="true">
                <div className="am-phone-screen">
                  <div className="am-phone-status">
                    <span>1:40</span>
                    <span>5G · 100%</span>
                  </div>
                  <div>
                    <span className="am-poster-tag mono">CONTINUE WATCHING</span>
                    <div className="am-phone-hero-title">The Crimson Skull</div>
                    <div className="am-phone-meta">1922 · Western · 42m left</div>
                    <div className="am-phone-mini-row">
                      <div className="am-phone-mini-card" style={{ background: HERO_POSTERS[1].gradient }} />
                      <div className="am-phone-mini-card" style={{ background: HERO_POSTERS[2].gradient }} />
                      <div className="am-phone-mini-card" style={{ background: HERO_POSTERS[4].gradient }} />
                    </div>
                  </div>
                </div>
              </div>

              <p className="am-mockup-caption">These film posters represent a public-domain demo catalog.</p>
            </div>

            <div className="am-platform-strip mono">
              <span>Android</span>
              <span>iOS</span>
              <span>Android TV</span>
              <span>Windows</span>
              <span>macOS</span>
              <span>Linux</span>
              <span>Samsung Tizen</span>
              <span>LG webOS</span>
            </div>
          </div>
        </section>

        {/* Interactive Product Tour & 01–07 Feature Showcase */}
        <FeaturesShowcase />

        {/* Pick your screen */}
        <section id="get" className="am-light am-section">
          <div className="am-shell">
            <h2 className="am-h2">Pick your screen.</h2>
            <p className="am-section-sub">
              Every version is built for the screen it runs on, not one layout stretched to fit them
              all. Choose yours and the download is right there.
            </p>

            <div className="am-tablist" role="tablist" aria-label="Choose your screen">
              {PLATFORM_TABS.map((tab) => (
                <button
                  key={tab.key}
                  type="button"
                  role="tab"
                  aria-selected={activeTab === tab.key}
                  className={`am-tab${activeTab === tab.key ? ' active' : ''}`}
                  onClick={() => setActiveTab(tab.key)}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <div className="am-screen-card" role="tabpanel">
              <div>
                <div className="am-screen-marks">
                  {currentTab.marks.map((mark) => (
                    <span key={mark} className="am-chip mono">{mark}</span>
                  ))}
                </div>
                <h3 className="am-h3">{currentTab.title}</h3>
                <p style={{ marginTop: '0.9rem', color: 'var(--am-stage-muted)', lineHeight: 1.6 }}>
                  {currentTab.description}
                </p>

                <div className="am-screen-actions">
                  {currentTab.actions.map((action) => (
                    <a
                      key={action.label}
                      href={action.href}
                      target={action.href.startsWith('http') ? '_blank' : undefined}
                      rel={action.href.startsWith('http') ? 'noreferrer' : undefined}
                      className={`am-btn ${action.primary ? 'am-btn-light' : 'am-btn-dark-ghost'}${action.disabled ? ' disabled' : ''}`}
                    >
                      {!action.disabled && <Download size={16} />}
                      {action.label}
                    </a>
                  ))}
                </div>
              </div>

              <div className="am-screen-visual">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span className="am-chip mono">{tabIcon(currentTab.key)} {currentTab.label}</span>
                  <AuraLogo size={22} />
                </div>
                <div>
                  <div className="mono" style={{ fontSize: '0.72rem', color: 'var(--am-stage-muted)' }}>
                    OPEN SOURCE · GNU GPLv3
                  </div>
                  <div style={{ fontSize: '1.15rem', fontWeight: 700, marginTop: '0.35rem' }}>
                    {currentTab.title}
                  </div>
                  <div style={{ fontSize: '0.84rem', color: 'var(--am-stage-muted)', marginTop: '0.25rem' }}>
                    Synced profiles, progress and subtitles across every screen.
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <hr className="am-divider" />

        {/* What it is like to use */}
        <section className="am-light am-section">
          <div className="am-shell">
            <h2 className="am-h2">What it is like to use.</h2>
            <p className="am-section-sub">
              AuraMovies does not come with a catalogue. It plays the media you already have, and adds
              everything around it: the artwork, the numbers, the subtitles, and the memory of where
              you stopped.
            </p>

            {/* Article 1: Profiles */}
            <div className="am-split">
              <div>
                <h3 className="am-h3">Everyone gets their own AuraMovies</h3>
                <p className="am-section-sub">
                  Choose who is watching before you continue. Each person gets their own profile, so
                  the library and progress on a shared TV stay personal instead of being mixed
                  together.
                </p>
              </div>
              <div className="am-profiles-stage">
                <div style={{ fontSize: '1.1rem', fontWeight: 600 }}>Who&apos;s watching?</div>
                <div className="am-profiles-grid">
                  {[
                    { name: 'Sara', bg: 'linear-gradient(135deg,#0d9488,#0f766e)', primary: true },
                    { name: 'Mathew', bg: 'linear-gradient(135deg,#4f46e5,#3730a3)', primary: false },
                    { name: 'Aeeha', bg: 'linear-gradient(135deg,#ec4899,#9d174d)', primary: false },
                    { name: 'Add', bg: 'rgba(255,255,255,0.08)', primary: false },
                  ].map((p) => (
                    <div key={p.name}>
                      <div className={`am-profile-avatar${p.primary ? ' primary' : ''}`} style={{ background: p.bg }}>
                        {p.name === 'Add' ? '+' : p.name[0]}
                      </div>
                      <div className="am-profile-name">{p.name}</div>
                      {p.primary && <div className="am-profile-badge mono">PRIMARY</div>}
                    </div>
                  ))}
                </div>
              </div>
            </div>

            {/* Article 2: Engines */}
            <div className="am-split">
              <div className="am-engines-grid">
                <div className="am-engine-box">
                  <div className="mono" style={{ fontSize: '0.72rem', color: 'var(--am-fg-quiet)' }}>
                    MEDIA3
                  </div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 700, marginTop: '0.35rem' }}>
                    ExoPlayer
                  </div>
                  <div style={{ fontSize: '0.82rem', color: 'var(--am-fg-muted)', marginTop: '0.35rem' }}>
                    Custom buffering &amp; decoders
                  </div>
                </div>
                <div className="am-engine-box">
                  <div className="mono" style={{ fontSize: '0.72rem', color: 'var(--am-fg-quiet)' }}>
                    CROSS-PLATFORM
                  </div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 700, marginTop: '0.35rem' }}>
                    mpv
                  </div>
                  <div style={{ fontSize: '0.82rem', color: 'var(--am-fg-muted)', marginTop: '0.35rem' }}>
                    Styled ASS via libass
                  </div>
                </div>
              </div>
              <div>
                <h3 className="am-h3">Powered by ExoPlayer and mpv</h3>
                <p className="am-section-sub">
                  AuraMovies TV uses our own custom build of ExoPlayer, with tuned buffering, extra
                  audio decoders and support for styled subtitles. You can also choose mpv.
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* Article 3: Full-bleed Dark Playback Band */}
        <section className="am-stage am-section">
          <div className="am-shell">
            <div className="am-split" style={{ paddingBlock: 0 }}>
              <div>
                <h3 className="am-h3">Playback that gets out of the way</h3>
                <p style={{ marginTop: '1rem', color: 'var(--am-stage-muted)', lineHeight: 1.6 }}>
                  Press play and it plays. AuraMovies finds the subtitles for you, and skips the
                  intro, the recap and the outro when it knows where they are. A six-episode night
                  does not need six trips to the scrub bar.
                </p>
                <ul className="am-checklist">
                  <li><Check size={16} /> Skips intros, recaps and outros via IntroDB</li>
                  <li><Check size={16} /> Subtitle search built into the player</li>
                  <li><Check size={16} /> Your progress written back to Trakt or Simkl</li>
                </ul>
              </div>

              <div className="am-player-mockup" aria-label="Animated playback preview">
                <div className="am-player-scrim" />
                <div className="am-player-skip mono">Skip Intro</div>
                <div className="am-player-bar">
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.78rem', marginBottom: '0.5rem' }}>
                    <span style={{ fontWeight: 600 }}>Big Buck Bunny · Demo Stream</span>
                    <span className="mono" style={{ opacity: 0.78 }}>04:12 / 09:56</span>
                  </div>
                  <div className="am-player-track">
                    <div className="am-player-progress" />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Article 4: Library */}
        <section className="am-light am-section">
          <div className="am-shell">
            <div className="am-split" style={{ paddingBlock: 0 }}>
              <div className="am-visual-card">
                <div className="am-eyebrow mono">SIMKL WATCHLIST</div>
                <div style={{ fontWeight: 700, marginBottom: '0.75rem' }}>Watching</div>
                <div className="am-poster-row" style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))' }}>
                  {HERO_POSTERS.slice(0, 3).map((p) => (
                    <div key={p.title} className="am-poster-card" style={{ background: p.gradient, color: '#fff' }}>
                      <div className="am-poster-title" style={{ fontSize: '0.8rem' }}>{p.title}</div>
                      <div className="am-poster-year mono">{p.year}</div>
                    </div>
                  ))}
                </div>
              </div>
              <div>
                <h3 className="am-h3">One library, on whatever you picked up</h3>
                <p className="am-section-sub">
                  Sign in once and your library and watch progress travel with you. Connect Trakt
                  and your collection comes along too. You can manage all of it from the web
                  dashboard.
                </p>
              </div>
            </div>
          </div>
        </section>

        <hr className="am-divider" />

        {/* Integrations */}
        <section className="am-light am-section">
          <div className="am-shell">
            <h2 className="am-h2">It plugs into what you already use.</h2>
            <p className="am-section-sub">
              AuraMovies plays from your own media server or from the addons you install. Tracking,
              ratings, artwork and skip markers come from the services you already use.
            </p>

            <div className="am-integrations-row">
              {METADATA_INTEGRATIONS.map((item) => (
                <a key={item.name} href={item.url} target="_blank" rel="noreferrer" className="am-integration-card">
                  <div className="am-integration-name">
                    <span>{item.name}</span>
                    <ExternalLink size={14} style={{ opacity: 0.45 }} />
                  </div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--am-fg-muted)' }}>{item.desc}</div>
                </a>
              ))}
            </div>

            <div className="am-integrations-row" style={{ marginTop: '1rem' }}>
              {SERVER_INTEGRATIONS.map((item) => (
                <a key={item.name} href={item.url} target="_blank" rel="noreferrer" className="am-integration-card">
                  <div className="am-integration-name">
                    <span>{item.name}</span>
                    {item.beta && <span className="am-beta-badge mono">BETA</span>}
                  </div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--am-fg-muted)' }}>Media server</div>
                </a>
              ))}
            </div>
          </div>
        </section>

        <hr className="am-divider" />

        {/* Made in the open */}
        <section id="open" className="am-light am-section">
          <div className="am-shell">
            <div className="am-open-grid">
              <div>
                <h2 className="am-h2">Made in the open.</h2>
                <p className="am-section-sub">
                  Every AuraMovies app is public on GitHub under GNU GPLv3. Read it, build it
                  yourself, or send a patch.
                </p>

                <div className="am-stats-row">
                  <div>
                    <div className="am-stat-val mono">12.6k</div>
                    <div className="am-stat-label">Stars across repos</div>
                  </div>
                  <div>
                    <div className="am-stat-val mono">304</div>
                    <div className="am-stat-label">People who have contributed</div>
                  </div>
                </div>

                <div style={{ marginTop: '2rem' }}>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer" className="am-btn am-btn-primary">
                    <Github size={17} />
                    Open on GitHub
                  </a>
                </div>
              </div>

              <div style={{ display: 'grid', gap: '2.5rem' }}>
                <div>
                  <div className="am-eyebrow mono">CONTRIBUTORS</div>
                  <div className="am-avatar-grid">
                    {CONTRIBUTORS.map((c) => (
                      <button
                        key={c.username}
                        type="button"
                        className="am-avatar-btn"
                        style={{ background: c.color }}
                        aria-label={`About ${c.username}`}
                        onClick={() => setSelectedContributor(c)}
                      >
                        {c.initials}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <div className="am-eyebrow mono">LATEST RELEASES</div>
                  <div className="am-releases-grid">
                    {LATEST_RELEASES.map((rel) => (
                      <button
                        key={rel.app}
                        type="button"
                        className="am-release-card"
                        onClick={() => setSelectedRelease(rel)}
                      >
                        <div className="am-release-app mono">{rel.app}</div>
                        <div className="am-release-title">{rel.title}</div>
                        <div className="am-release-meta mono">{rel.meta}</div>
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            </div>

            <hr className="am-divider" style={{ marginBlock: '3.5rem' }} />

            <div id="supporters" className="am-open-grid" style={{ alignItems: 'center' }}>
              <div>
                <h3 className="am-h3">Free, and kept going by its supporters.</h3>
                <p className="am-section-sub">
                  The core app is free and stays that way. People who want to back its development
                  can become supporters, and The Wall is where we thank them.
                </p>
              </div>
              <div>
                <div className="am-eyebrow mono">SUPPORTERS</div>
                <div className="am-avatar-grid">
                  {SUPPORTERS.map((s) => (
                    <div
                      key={s.initials}
                      className="am-avatar-btn"
                      style={{ background: s.color }}
                      aria-hidden="true"
                    >
                      {s.initials}
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Pre-footer Dark CTA */}
        <section className="am-stage am-prefooter">
          <div className="am-shell">
            <h2 className="am-h2" style={{ maxWidth: '18ch', marginInline: 'auto' }}>
              Put it on the screen you are sitting in front of.
            </h2>
            <p className="am-lead">
              Install takes a minute. Sign in once and every other screen you add comes back to the
              same library.
            </p>
            <div className="am-hero-ctas">
              <a href="#get" className="am-btn am-btn-light">
                <Download size={17} />
                Get AuraMovies
              </a>
              <a href={GITHUB_URL} target="_blank" rel="noreferrer" className="am-btn am-btn-dark-ghost">
                Read the FAQ
              </a>
            </div>
          </div>
        </section>

        {/* Legal Disclaimer & Footer */}
        <footer className="am-stage">
          <div className="am-shell">
            <div className="am-disclaimer">
              <div style={{ fontWeight: 700, color: 'var(--am-stage-fg)', fontSize: '0.95rem' }}>
                What AuraMovies is not.
              </div>
              <div>
                AuraMovies is a client-side media player that connects to media servers, cloud
                accounts, or addons you configure yourself. It is intended solely for authorized
                content and does not host, store, or distribute any media. Big Buck Bunny is
                licensed CC BY 3.0 by the Blender Foundation. Metadata and rating aggregation
                powered by TMDB and MDBList.
              </div>
            </div>

            <div className="am-footer">
              <div>
                <a href="#top" className="am-brand">
                  <AuraLogo size={24} />
                  <span>auramovies</span>
                </a>
                <div style={{ marginTop: '0.75rem', fontSize: '0.82rem', color: 'var(--am-stage-muted)' }}>
                  © 2025-2026 AuraMovies
                </div>
                <div className="mono" style={{ marginTop: '0.25rem', fontSize: '0.75rem', color: 'rgba(246,247,249,0.45)' }}>
                  v1.5.72 | GNU GPLv3
                </div>
              </div>

              <div className="am-footer-cols">
                <div className="am-footer-col">
                  <a href="#supporters">Supporter</a>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Business</a>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Account deletion</a>
                </div>
                <div className="am-footer-col">
                  <a href="#open">News</a>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Contact</a>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Terms</a>
                </div>
                <div className="am-footer-col">
                  <a href={`${GITHUB_URL}#readme`} target="_blank" rel="noreferrer">Docs</a>
                  <a href={`${GITHUB_URL}#readme`} target="_blank" rel="noreferrer">FAQ</a>
                </div>
                <div className="am-footer-col">
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">GitHub</a>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Privacy</a>
                </div>
                <div className="am-footer-col">
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Status</a>
                  <a href={GITHUB_URL} target="_blank" rel="noreferrer">Refund policy</a>
                </div>
              </div>
            </div>
          </div>
        </footer>
      </main>
      )}

      {/* Contributor Modal */}
      {selectedContributor && (
        <div className="am-modal-backdrop" onClick={() => setSelectedContributor(null)}>
          <div className="am-modal" onClick={(e) => e.stopPropagation()}>
            <div className="am-modal-head">
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.85rem' }}>
                <div className="am-avatar-btn" style={{ background: selectedContributor.color, width: '3rem', height: '3rem' }}>
                  {selectedContributor.initials}
                </div>
                <div>
                  <div style={{ fontWeight: 700 }}>@{selectedContributor.username}</div>
                  <div style={{ fontSize: '0.84rem', color: 'var(--am-fg-muted)' }}>
                    {selectedContributor.role}
                  </div>
                </div>
              </div>
              <button type="button" className="am-modal-close" onClick={() => setSelectedContributor(null)} aria-label="Close">
                <X size={16} />
              </button>
            </div>

            <div className="am-eyebrow mono" style={{ marginTop: '1.25rem' }}>ACTIVE REPOS</div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
              {selectedContributor.repos.map((r) => (
                <span key={r} className="am-beta-badge mono">{r}</span>
              ))}
            </div>

            <div style={{ marginTop: '1.5rem', display: 'flex', gap: '0.6rem', justifyContent: 'flex-end' }}>
              <a
                href={`https://github.com/${selectedContributor.username}`}
                target="_blank"
                rel="noreferrer"
                className="am-btn am-btn-primary"
                style={{ minHeight: '2.5rem', paddingInline: '1rem', fontSize: '0.85rem' }}
              >
                Open GitHub
              </a>
              <button
                type="button"
                className="am-btn am-btn-secondary"
                style={{ minHeight: '2.5rem', paddingInline: '1rem', fontSize: '0.85rem' }}
                onClick={() => setSelectedContributor(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Release Modal */}
      {selectedRelease && (
        <div className="am-modal-backdrop" onClick={() => setSelectedRelease(null)}>
          <div className="am-modal" onClick={(e) => e.stopPropagation()}>
            <div className="am-modal-head">
              <div>
                <div className="am-release-app mono">{selectedRelease.app}</div>
                <h3 style={{ margin: '0.2rem 0 0', fontSize: '1.25rem' }}>{selectedRelease.title}</h3>
                <div className="am-release-meta mono">{selectedRelease.meta}</div>
              </div>
              <button type="button" className="am-modal-close" onClick={() => setSelectedRelease(null)} aria-label="Close">
                <X size={16} />
              </button>
            </div>

            <ul style={{ marginTop: '1.25rem', paddingLeft: '1.2rem', display: 'grid', gap: '0.45rem', fontSize: '0.9rem', color: 'var(--am-fg-muted)' }}>
              {selectedRelease.notes.map((n) => (
                <li key={n}>{n}</li>
              ))}
            </ul>

            <div style={{ marginTop: '1.5rem', display: 'flex', gap: '0.6rem', justifyContent: 'flex-end' }}>
              <a
                href={selectedRelease.url}
                target="_blank"
                rel="noreferrer"
                className="am-btn am-btn-primary"
                style={{ minHeight: '2.5rem', paddingInline: '1rem', fontSize: '0.85rem' }}
              >
                View on GitHub
              </a>
              <button
                type="button"
                className="am-btn am-btn-secondary"
                style={{ minHeight: '2.5rem', paddingInline: '1rem', fontSize: '0.85rem' }}
                onClick={() => setSelectedRelease(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
