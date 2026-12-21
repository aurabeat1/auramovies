import React, { useEffect, useState } from 'react';
import type { User } from '@supabase/supabase-js';
import {
  Bookmark,
  CheckCircle2,
  FolderPlus,
  LayoutDashboard,
  Layers,
  LogOut,
  Play,
  Plug,
  Plus,
  Puzzle,
  Settings,
  Trash2,
  Users,
} from 'lucide-react';
import { GITHUB_URL, METADATA_INTEGRATIONS, SERVER_INTEGRATIONS } from './data';
import { supabase } from './supabase';

type DashTab =
  | 'overview'
  | 'profiles'
  | 'addons'
  | 'collections'
  | 'integrations'
  | 'library'
  | 'settings';

interface ProfileItem {
  id: string;
  name: string;
  color: string;
  primary: boolean;
}

interface AddonItem {
  id: string;
  name: string;
  url: string;
  enabled: boolean;
}

interface CollectionItem {
  id: string;
  name: string;
  category: string;
  itemsCount: number;
}

interface AccountDashboardProps {
  user: User;
  onNavigate: (path: string) => void;
}

const PROFILE_COLORS = [
  'linear-gradient(135deg,#0d9488,#0f766e)',
  'linear-gradient(135deg,#4f46e5,#3730a3)',
  'linear-gradient(135deg,#ec4899,#9d174d)',
  'linear-gradient(135deg,#f59e0b,#b45309)',
  'linear-gradient(135deg,#3b82f6,#1d4ed8)',
];

function loadState<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

export default function AccountDashboard({ user, onNavigate }: AccountDashboardProps) {
  const storagePrefix = `am-acct-${user.id}`;
  const [tab, setTab] = useState<DashTab>('overview');
  const [signingOut, setSigningOut] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const [profiles, setProfiles] = useState<ProfileItem[]>(() =>
    loadState(`${storagePrefix}-profiles`, [
      {
        id: 'p-1',
        name: user.email?.split('@')[0] || 'Primary',
        color: PROFILE_COLORS[0],
        primary: true,
      },
    ]),
  );
  const [newProfileName, setNewProfileName] = useState('');

  const [addons, setAddons] = useState<AddonItem[]>(() =>
    loadState(`${storagePrefix}-addons`, [
      {
        id: 'a-1',
        name: 'Cinemeta (Demo Catalog)',
        url: 'https://v3-cinemeta.strem.io/manifest.json',
        enabled: true,
      },
    ]),
  );
  const [newAddonUrl, setNewAddonUrl] = useState('');

  const [collections, setCollections] = useState<CollectionItem[]>(() =>
    loadState(`${storagePrefix}-collections`, [
      { id: 'c-1', name: 'Continue Watching', category: 'Home Row', itemsCount: 0 },
      { id: 'c-2', name: 'Watchlist', category: 'Library', itemsCount: 0 },
    ]),
  );
  const [newCollectionName, setNewCollectionName] = useState('');

  const [connectedServices, setConnectedServices] = useState<Record<string, boolean>>(() =>
    loadState(`${storagePrefix}-services`, {}),
  );

  useEffect(() => {
    localStorage.setItem(`${storagePrefix}-profiles`, JSON.stringify(profiles));
  }, [storagePrefix, profiles]);

  useEffect(() => {
    localStorage.setItem(`${storagePrefix}-addons`, JSON.stringify(addons));
  }, [storagePrefix, addons]);

  useEffect(() => {
    localStorage.setItem(`${storagePrefix}-collections`, JSON.stringify(collections));
  }, [storagePrefix, collections]);

  useEffect(() => {
    localStorage.setItem(`${storagePrefix}-services`, JSON.stringify(connectedServices));
  }, [storagePrefix, connectedServices]);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 2600);
  };

  const handleSignOut = async () => {
    if (!supabase) return;
    setSigningOut(true);
    setError(null);
    const { error: signOutError } = await supabase.auth.signOut();
    setSigningOut(false);
    if (signOutError) {
      setError(signOutError.message);
      return;
    }
    onNavigate('/account/login');
  };

  const addProfile = (e: React.FormEvent) => {
    e.preventDefault();
    const name = newProfileName.trim();
    if (!name) return;
    setProfiles((prev) => [
      ...prev,
      {
        id: `p-${Date.now()}`,
        name,
        color: PROFILE_COLORS[prev.length % PROFILE_COLORS.length],
        primary: false,
      },
    ]);
    setNewProfileName('');
    showToast(`Profile "${name}" created.`);
  };

  const addAddon = (e: React.FormEvent) => {
    e.preventDefault();
    const url = newAddonUrl.trim();
    if (!url) return;
    const label = url.replace(/^https?:\/\//, '').split('/')[0] || 'Custom Addon';
    setAddons((prev) => [
      ...prev,
      { id: `a-${Date.now()}`, name: label, url, enabled: true },
    ]);
    setNewAddonUrl('');
    showToast(`Addon "${label}" added.`);
  };

  const addCollection = (e: React.FormEvent) => {
    e.preventDefault();
    const name = newCollectionName.trim();
    if (!name) return;
    setCollections((prev) => [
      ...prev,
      { id: `c-${Date.now()}`, name, category: 'Custom Row', itemsCount: 0 },
    ]);
    setNewCollectionName('');
    showToast(`Collection "${name}" added.`);
  };

  const toggleService = (name: string) => {
    setConnectedServices((prev) => {
      const next = { ...prev, [name]: !prev[name] };
      showToast(next[name] ? `${name} marked connected.` : `${name} disconnected.`);
      return next;
    });
  };

  const navItems: { key: DashTab; label: string; icon: React.ReactNode }[] = [
    { key: 'overview', label: 'Overview', icon: <LayoutDashboard size={17} /> },
    { key: 'profiles', label: 'Profiles', icon: <Users size={17} /> },
    { key: 'addons', label: 'Addons', icon: <Puzzle size={17} /> },
    { key: 'collections', label: 'Collections', icon: <Layers size={17} /> },
    { key: 'integrations', label: 'Integrations', icon: <Plug size={17} /> },
    { key: 'library', label: 'Library', icon: <Bookmark size={17} /> },
    { key: 'settings', label: 'Settings', icon: <Settings size={17} /> },
  ];

  const createdDate = user.created_at
    ? new Date(user.created_at).toLocaleDateString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
      })
    : 'Just now';

  const activeIntegrationsCount = Object.values(connectedServices).filter(Boolean).length;

  return (
    <main className="am-dash-page">
      <div className="am-shell">
        <div className="am-hub-layout">
          {/* Sidebar Navigation */}
          <aside className="am-hub-sidebar" aria-label="Account sections">
            <div className="am-hub-user">
              <div className="am-dash-avatar" style={{ width: '2.75rem', height: '2.75rem', fontSize: '1.1rem' }}>
                {(user.email?.[0] ?? 'A').toUpperCase()}
              </div>
              <div style={{ minWidth: 0 }}>
                <div className="am-hub-user-name">Account</div>
                <div className="am-hub-user-email">{user.email}</div>
              </div>
            </div>

            <nav className="am-hub-nav">
              {navItems.map((item) => (
                <button
                  key={item.key}
                  type="button"
                  className={`am-hub-nav-btn${tab === item.key ? ' active' : ''}`}
                  onClick={() => setTab(item.key)}
                >
                  {item.icon}
                  <span>{item.label}</span>
                </button>
              ))}
            </nav>

            <div className="am-hub-sidebar-foot">
              <a
                href="auramovies://open"
                className="am-btn am-btn-primary"
                style={{ width: '100%', minHeight: '2.5rem', fontSize: '0.85rem' }}
              >
                <Play size={15} />
                Open in App
              </a>
              <button
                type="button"
                className="am-btn am-btn-secondary"
                style={{ width: '100%', minHeight: '2.5rem', fontSize: '0.85rem' }}
                disabled={signingOut}
                onClick={handleSignOut}
              >
                <LogOut size={15} />
                {signingOut ? 'Logging out...' : 'Log out'}
              </button>
            </div>
          </aside>

          {/* Main Content Area */}
          <div className="am-hub-main">
            {toast && (
              <div className="am-auth-notice am-auth-success" style={{ marginTop: 0, marginBottom: '1rem' }} role="status">
                {toast}
              </div>
            )}
            {error && (
              <div className="am-auth-notice am-auth-error" style={{ marginTop: 0, marginBottom: '1rem' }} role="alert">
                {error}
              </div>
            )}

            {tab === 'overview' && (
              <section>
                <div className="am-eyebrow mono">ACCOUNT DASHBOARD</div>
                <h1 className="am-dash-title">Welcome back.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Manage your synced profiles, addons, collections, integrations, and watch progress
                  across every AuraMovies screen.
                </p>

                <div className="am-dash-stats" style={{ marginTop: '1.75rem' }}>
                  <div className="am-dash-card">
                    <div className="am-dash-card-head">
                      <Users size={16} />
                      <span className="mono">PROFILES</span>
                    </div>
                    <div className="am-dash-card-val">{profiles.length}</div>
                    <div className="am-dash-card-meta">Household profiles</div>
                  </div>
                  <div className="am-dash-card">
                    <div className="am-dash-card-head">
                      <Puzzle size={16} />
                      <span className="mono">ADDONS</span>
                    </div>
                    <div className="am-dash-card-val">{addons.filter((a) => a.enabled).length}</div>
                    <div className="am-dash-card-meta">Active manifests</div>
                  </div>
                  <div className="am-dash-card">
                    <div className="am-dash-card-head">
                      <Plug size={16} />
                      <span className="mono">INTEGRATIONS</span>
                    </div>
                    <div className="am-dash-card-val">{activeIntegrationsCount}</div>
                    <div className="am-dash-card-meta">Connected services</div>
                  </div>
                </div>

                <div className="am-dash-panel" style={{ marginTop: '1.25rem' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontWeight: 600 }}>
                    <CheckCircle2 size={18} />
                    <span>Sync account active</span>
                  </div>
                  <p className="am-dash-panel-sub">
                    Signed in as <strong>{user.email}</strong> · Member since {createdDate}. Changes
                    you make here are saved automatically for this account.
                  </p>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.6rem', marginTop: '1.15rem' }}>
                    <button type="button" className="am-btn am-btn-primary" style={{ minHeight: '2.5rem', fontSize: '0.85rem' }} onClick={() => setTab('addons')}>
                      Manage Addons
                    </button>
                    <button type="button" className="am-btn am-btn-secondary" style={{ minHeight: '2.5rem', fontSize: '0.85rem' }} onClick={() => setTab('profiles')}>
                      Manage Profiles
                    </button>
                    <button type="button" className="am-btn am-btn-secondary" style={{ minHeight: '2.5rem', fontSize: '0.85rem' }} onClick={() => onNavigate('#get')}>
                      Download Apps
                    </button>
                  </div>
                </div>
              </section>
            )}

            {tab === 'profiles' && (
              <section>
                <div className="am-eyebrow mono">PROFILES</div>
                <h1 className="am-dash-title">Who&apos;s watching?</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Keep watch history, collections, and progress separate for everyone in your home.
                </p>

                <div className="am-hub-list">
                  {profiles.map((p) => (
                    <div key={p.id} className="am-hub-row">
                      <div className="am-profile-mini" style={{ background: p.color }}>
                        {p.name[0]?.toUpperCase()}
                      </div>
                      <div style={{ flex: 1 }}>
                        <strong>{p.name}</strong>
                        <span className="mono">{p.primary ? 'PRIMARY PROFILE' : 'MEMBER'}</span>
                      </div>
                      {!p.primary && (
                        <button
                          type="button"
                          className="am-hub-icon-del"
                          aria-label={`Delete ${p.name}`}
                          onClick={() => setProfiles((prev) => prev.filter((x) => x.id !== p.id))}
                        >
                          <Trash2 size={16} />
                        </button>
                      )}
                    </div>
                  ))}
                </div>

                <form className="am-hub-form" onSubmit={addProfile}>
                  <input
                    type="text"
                    placeholder="New profile name (e.g. Kids, Alex)"
                    className="am-input"
                    value={newProfileName}
                    onChange={(e) => setNewProfileName(e.target.value)}
                  />
                  <button type="submit" className="am-btn am-btn-primary">
                    <Plus size={16} />
                    Add profile
                  </button>
                </form>
              </section>
            )}

            {tab === 'addons' && (
              <section>
                <div className="am-eyebrow mono">ADDONS &amp; MANIFESTS</div>
                <h1 className="am-dash-title">Your addons.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Install catalog and stream addon manifest URLs to sync across your screens.
                </p>

                <form className="am-hub-form" onSubmit={addAddon} style={{ marginTop: '1.5rem' }}>
                  <input
                    type="url"
                    required
                    placeholder="https://example.com/manifest.json"
                    className="am-input"
                    value={newAddonUrl}
                    onChange={(e) => setNewAddonUrl(e.target.value)}
                  />
                  <button type="submit" className="am-btn am-btn-primary">
                    <Plus size={16} />
                    Install addon
                  </button>
                </form>

                <div className="am-hub-list">
                  {addons.map((a) => (
                    <div key={a.id} className="am-hub-row">
                      <Puzzle size={18} style={{ opacity: a.enabled ? 1 : 0.35 }} />
                      <div style={{ flex: 1, minWidth: 0 }}>
                        <strong>{a.name}</strong>
                        <span className="mono" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', display: 'block' }}>
                          {a.url}
                        </span>
                      </div>
                      <button
                        type="button"
                        className="am-btn am-btn-secondary"
                        style={{ minHeight: '2.1rem', paddingInline: '0.8rem', fontSize: '0.78rem' }}
                        onClick={() =>
                          setAddons((prev) =>
                            prev.map((x) => (x.id === a.id ? { ...x, enabled: !x.enabled } : x)),
                          )
                        }
                      >
                        {a.enabled ? 'Enabled' : 'Disabled'}
                      </button>
                      <button
                        type="button"
                        className="am-hub-icon-del"
                        aria-label={`Remove ${a.name}`}
                        onClick={() => setAddons((prev) => prev.filter((x) => x.id !== a.id))}
                      >
                        <Trash2 size={16} />
                      </button>
                    </div>
                  ))}
                </div>
              </section>
            )}

            {tab === 'collections' && (
              <section>
                <div className="am-eyebrow mono">HOME SCREEN</div>
                <h1 className="am-dash-title">Collections.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Organize custom rows and catalog shelves that appear on your AuraMovies home screen.
                </p>

                <form className="am-hub-form" onSubmit={addCollection} style={{ marginTop: '1.5rem' }}>
                  <input
                    type="text"
                    required
                    placeholder="Collection name (e.g. Sci-Fi Favorites)"
                    className="am-input"
                    value={newCollectionName}
                    onChange={(e) => setNewCollectionName(e.target.value)}
                  />
                  <button type="submit" className="am-btn am-btn-primary">
                    <FolderPlus size={16} />
                    Add row
                  </button>
                </form>

                <div className="am-hub-list">
                  {collections.map((c) => (
                    <div key={c.id} className="am-hub-row">
                      <Layers size={18} />
                      <div style={{ flex: 1 }}>
                        <strong>{c.name}</strong>
                        <span className="mono">{c.category} · {c.itemsCount} items</span>
                      </div>
                      <button
                        type="button"
                        className="am-hub-icon-del"
                        aria-label={`Remove ${c.name}`}
                        onClick={() => setCollections((prev) => prev.filter((x) => x.id !== c.id))}
                      >
                        <Trash2 size={16} />
                      </button>
                    </div>
                  ))}
                </div>
              </section>
            )}

            {tab === 'integrations' && (
              <section>
                <div className="am-eyebrow mono">SERVICES &amp; SERVERS</div>
                <h1 className="am-dash-title">Integrations.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Toggle the tracking services, metadata providers, and media servers you use.
                </p>

                <div className="am-hub-list">
                  {[...METADATA_INTEGRATIONS.map((m) => ({ name: m.name, sub: m.desc, url: m.url })), ...SERVER_INTEGRATIONS.map((s) => ({ name: s.name, sub: 'Media server', url: s.url }))].map((svc) => {
                    const on = Boolean(connectedServices[svc.name]);
                    return (
                      <div key={svc.name} className="am-hub-row">
                        <Plug size={18} style={{ opacity: on ? 1 : 0.4 }} />
                        <div style={{ flex: 1 }}>
                          <strong>{svc.name}</strong>
                          <span>{svc.sub}</span>
                        </div>
                        <button
                          type="button"
                          className={`am-btn ${on ? 'am-btn-primary' : 'am-btn-secondary'}`}
                          style={{ minHeight: '2.15rem', paddingInline: '0.9rem', fontSize: '0.8rem' }}
                          onClick={() => toggleService(svc.name)}
                        >
                          {on ? 'Connected' : 'Connect'}
                        </button>
                      </div>
                    );
                  })}
                </div>
              </section>
            )}

            {tab === 'library' && (
              <section>
                <div className="am-eyebrow mono">LIBRARY &amp; PROGRESS</div>
                <h1 className="am-dash-title">Your library.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Movies, shows, and watch progress synced from your AuraMovies apps will appear here.
                </p>
                <div className="am-dash-panel" style={{ marginTop: '1.5rem', textAlign: 'center', paddingBlock: '3rem' }}>
                  <Bookmark size={28} style={{ opacity: 0.45 }} />
                  <h2 className="am-dash-panel-title" style={{ marginTop: '0.75rem' }}>No titles synced yet</h2>
                  <p className="am-dash-panel-sub" style={{ maxWidth: '42ch', marginInline: 'auto' }}>
                    Open AuraMovies on your phone, desktop, or TV and sign in with{' '}
                    <strong>{user.email}</strong> to start syncing your library.
                  </p>
                  <div style={{ marginTop: '1.25rem' }}>
                    <a href="auramovies://open" className="am-btn am-btn-primary">
                      <Play size={16} />
                      Open AuraMovies App
                    </a>
                  </div>
                </div>
              </section>
            )}

            {tab === 'settings' && (
              <section>
                <div className="am-eyebrow mono">SETTINGS</div>
                <h1 className="am-dash-title">Account settings.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Manage your account details and app connection.
                </p>

                <div className="am-hub-list">
                  <div className="am-hub-row">
                    <div style={{ flex: 1 }}>
                      <strong>Email address</strong>
                      <span>{user.email}</span>
                    </div>
                    <span className="am-beta-badge mono">
                      {user.email_confirmed_at ? 'VERIFIED' : 'PENDING'}
                    </span>
                  </div>
                  <div className="am-hub-row">
                    <div style={{ flex: 1 }}>
                      <strong>User ID</strong>
                      <span className="mono">{user.id}</span>
                    </div>
                  </div>
                  <div className="am-hub-row">
                    <div style={{ flex: 1 }}>
                      <strong>Source code</strong>
                      <span>GNU GPLv3 open-source repository</span>
                    </div>
                    <a href={GITHUB_URL} target="_blank" rel="noreferrer" className="am-text-link" style={{ fontSize: '0.85rem' }}>
                      Open GitHub
                    </a>
                  </div>
                </div>

                <div style={{ marginTop: '1.5rem' }}>
                  <button
                    type="button"
                    className="am-btn am-btn-secondary"
                    disabled={signingOut}
                    onClick={handleSignOut}
                  >
                    <LogOut size={16} />
                    {signingOut ? 'Logging out...' : 'Log out'}
                  </button>
                </div>
              </section>
            )}
          </div>
        </div>
      </div>
    </main>
  );
}
