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
  is_primary: boolean;
}

interface AddonItem {
  id: string;
  name: string;
  manifest_url: string;
  enabled: boolean;
}

interface CollectionItem {
  id: string;
  name: string;
  category: string;
  items_count: number;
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

export default function AccountDashboard({ user, onNavigate }: AccountDashboardProps) {
  const [tab, setTab] = useState<DashTab>('overview');
  const [loading, setLoading] = useState(true);
  const [signingOut, setSigningOut] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const [appFallback, setAppFallback] = useState(false);

  const handleOpenApp = (e: React.MouseEvent) => {
    e.preventDefault();
    setAppFallback(false);
    const start = Date.now();
    window.location.href = 'auramovies://open';
    window.setTimeout(() => {
      if (!document.hidden && Date.now() - start < 2600) {
        setAppFallback(true);
      }
    }, 1500);
  };

  const [profiles, setProfiles] = useState<ProfileItem[]>([]);
  const [newProfileName, setNewProfileName] = useState('');

  const [addons, setAddons] = useState<AddonItem[]>([]);
  const [newAddonUrl, setNewAddonUrl] = useState('');

  const [collections, setCollections] = useState<CollectionItem[]>([]);
  const [newCollectionName, setNewCollectionName] = useState('');

  const [connectedServices, setConnectedServices] = useState<Record<string, boolean>>({});

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 2600);
  };

  useEffect(() => {
    const client = supabase;
    if (!client) return;
    let active = true;

    const loadAll = async () => {
      setLoading(true);
      setError(null);
      try {
        const [pRes, aRes, cRes, iRes] = await Promise.all([
          client.from('user_profiles').select('id, name, color, is_primary').order('created_at'),
          client.from('user_addons').select('id, name, manifest_url, enabled').order('created_at'),
          client.from('user_collections').select('id, name, category, items_count').order('created_at'),
          client.from('user_integrations').select('service_name, connected'),
        ]);

        if (!active) return;
        if (pRes.error) throw pRes.error;
        if (aRes.error) throw aRes.error;
        if (cRes.error) throw cRes.error;
        if (iRes.error) throw iRes.error;

        if ((pRes.data?.length ?? 0) === 0) {
          const defaultName = user.email?.split('@')[0] || 'Primary';
          const { data: created, error: seedErr } = await client
            .from('user_profiles')
            .insert({
              user_id: user.id,
              name: defaultName,
              color: PROFILE_COLORS[0],
              is_primary: true,
            })
            .select('id, name, color, is_primary')
            .single();
          if (!seedErr && created) {
            setProfiles([created]);
          }
        } else {
          setProfiles(pRes.data ?? []);
        }

        setAddons(aRes.data ?? []);
        setCollections(cRes.data ?? []);

        const map: Record<string, boolean> = {};
        for (const row of iRes.data ?? []) {
          map[row.service_name] = Boolean(row.connected);
        }
        setConnectedServices(map);
      } catch (err) {
        if (active) {
          setError(err instanceof Error ? err.message : 'Failed to load synced account data.');
        }
      } finally {
        if (active) setLoading(false);
      }
    };

    loadAll();
    return () => {
      active = false;
    };
  }, [user.id, user.email]);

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

  const addProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!supabase) return;
    const name = newProfileName.trim();
    if (!name) return;
    setError(null);
    const { data, error: insErr } = await supabase
      .from('user_profiles')
      .insert({
        user_id: user.id,
        name,
        color: PROFILE_COLORS[profiles.length % PROFILE_COLORS.length],
        is_primary: false,
      })
      .select('id, name, color, is_primary')
      .single();
    if (insErr) {
      setError(insErr.message);
      return;
    }
    setProfiles((prev) => [...prev, data]);
    setNewProfileName('');
    showToast(`Profile "${name}" synced to cloud.`);
  };

  const deleteProfile = async (id: string) => {
    if (!supabase) return;
    const { error: delErr } = await supabase.from('user_profiles').delete().eq('id', id);
    if (delErr) {
      setError(delErr.message);
      return;
    }
    setProfiles((prev) => prev.filter((x) => x.id !== id));
    showToast('Profile removed.');
  };

  const addAddon = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!supabase) return;
    const manifestUrl = newAddonUrl.trim();
    if (!manifestUrl) return;
    setError(null);
    const label = manifestUrl.replace(/^https?:\/\//, '').split('/')[0] || 'Custom Addon';
    const { data, error: insErr } = await supabase
      .from('user_addons')
      .insert({
        user_id: user.id,
        name: label,
        manifest_url: manifestUrl,
        enabled: true,
      })
      .select('id, name, manifest_url, enabled')
      .single();
    if (insErr) {
      setError(insErr.message);
      return;
    }
    setAddons((prev) => [...prev, data]);
    setNewAddonUrl('');
    showToast(`Addon "${label}" synced to cloud.`);
  };

  const toggleAddon = async (addon: AddonItem) => {
    if (!supabase) return;
    const next = !addon.enabled;
    const { error: updErr } = await supabase
      .from('user_addons')
      .update({ enabled: next })
      .eq('id', addon.id);
    if (updErr) {
      setError(updErr.message);
      return;
    }
    setAddons((prev) => prev.map((x) => (x.id === addon.id ? { ...x, enabled: next } : x)));
  };

  const deleteAddon = async (id: string) => {
    if (!supabase) return;
    const { error: delErr } = await supabase.from('user_addons').delete().eq('id', id);
    if (delErr) {
      setError(delErr.message);
      return;
    }
    setAddons((prev) => prev.filter((x) => x.id !== id));
    showToast('Addon removed.');
  };

  const addCollection = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!supabase) return;
    const name = newCollectionName.trim();
    if (!name) return;
    setError(null);
    const { data, error: insErr } = await supabase
      .from('user_collections')
      .insert({
        user_id: user.id,
        name,
        category: 'Custom Row',
        items_count: 0,
      })
      .select('id, name, category, items_count')
      .single();
    if (insErr) {
      setError(insErr.message);
      return;
    }
    setCollections((prev) => [...prev, data]);
    setNewCollectionName('');
    showToast(`Collection "${name}" synced to cloud.`);
  };

  const deleteCollection = async (id: string) => {
    if (!supabase) return;
    const { error: delErr } = await supabase.from('user_collections').delete().eq('id', id);
    if (delErr) {
      setError(delErr.message);
      return;
    }
    setCollections((prev) => prev.filter((x) => x.id !== id));
    showToast('Collection removed.');
  };

  const toggleService = async (serviceName: string) => {
    if (!supabase) return;
    const next = !connectedServices[serviceName];
    const { error: upErr } = await supabase.from('user_integrations').upsert(
      {
        user_id: user.id,
        service_name: serviceName,
        connected: next,
        updated_at: new Date().toISOString(),
      },
      { onConflict: 'user_id,service_name' },
    );
    if (upErr) {
      setError(upErr.message);
      return;
    }
    setConnectedServices((prev) => ({ ...prev, [serviceName]: next }));
    showToast(next ? `${serviceName} connected & synced.` : `${serviceName} disconnected.`);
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
                onClick={handleOpenApp}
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
            {appFallback && (
              <div className="am-auth-notice" style={{ marginTop: 0, marginBottom: '1rem', display: 'flex', flexWrap: 'wrap', gap: '0.75rem', alignItems: 'center', justifyContent: 'space-between' }} role="status">
                <span>
                  AuraMovies app wasn&apos;t detected on this device (`auramovies://open`).
                </span>
                <div style={{ display: 'flex', gap: '0.45rem', flexWrap: 'wrap' }}>
                  <button type="button" className="am-btn am-btn-primary" style={{ minHeight: '2.15rem', paddingInline: '0.85rem', fontSize: '0.78rem' }} onClick={() => onNavigate('#get')}>
                    Download App
                  </button>
                  <button type="button" className="am-btn am-btn-secondary" style={{ minHeight: '2.15rem', paddingInline: '0.85rem', fontSize: '0.78rem' }} onClick={() => onNavigate('/auraweb')}>
                    Use AuraWeb
                  </button>
                </div>
              </div>
            )}

            {tab === 'overview' && (
              <section>
                <div className="am-eyebrow mono">
                  {loading ? 'SYNCING WITH SUPABASE…' : 'SUPABASE CLOUD SYNC ACTIVE'}
                </div>
                <h1 className="am-dash-title">Welcome back.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Manage your cloud-synced profiles, addons, collections, integrations, and watch
                  progress across every AuraMovies screen.
                </p>

                <div className="am-dash-stats" style={{ marginTop: '1.75rem' }}>
                  <div className="am-dash-card">
                    <div className="am-dash-card-head">
                      <Users size={16} />
                      <span className="mono">PROFILES</span>
                    </div>
                    <div className="am-dash-card-val">{loading ? '—' : profiles.length}</div>
                    <div className="am-dash-card-meta">Cloud synced</div>
                  </div>
                  <div className="am-dash-card">
                    <div className="am-dash-card-head">
                      <Puzzle size={16} />
                      <span className="mono">ADDONS</span>
                    </div>
                    <div className="am-dash-card-val">
                      {loading ? '—' : addons.filter((a) => a.enabled).length}
                    </div>
                    <div className="am-dash-card-meta">Active manifests</div>
                  </div>
                  <div className="am-dash-card">
                    <div className="am-dash-card-head">
                      <Plug size={16} />
                      <span className="mono">INTEGRATIONS</span>
                    </div>
                    <div className="am-dash-card-val">
                      {loading ? '—' : activeIntegrationsCount}
                    </div>
                    <div className="am-dash-card-meta">Connected services</div>
                  </div>
                </div>

                <div className="am-dash-panel" style={{ marginTop: '1.25rem' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontWeight: 600 }}>
                    <CheckCircle2 size={18} />
                    <span>Connected to Supabase</span>
                  </div>
                  <p className="am-dash-panel-sub">
                    Signed in as <strong>{user.email}</strong> · Member since {createdDate}. All
                    profiles, addons, collections, and integrations are stored securely in Supabase
                    with Row Level Security.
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
                <div className="am-eyebrow mono">PROFILES · CLOUD SYNCED</div>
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
                        <span className="mono">{p.is_primary ? 'PRIMARY PROFILE' : 'MEMBER'}</span>
                      </div>
                      {!p.is_primary && (
                        <button
                          type="button"
                          className="am-hub-icon-del"
                          aria-label={`Delete ${p.name}`}
                          onClick={() => deleteProfile(p.id)}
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
                <div className="am-eyebrow mono">ADDONS &amp; MANIFESTS · CLOUD SYNCED</div>
                <h1 className="am-dash-title">Your addons ({addons.length}).</h1>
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
                  {addons.length === 0 && !loading && (
                    <div className="am-hub-row">
                      <span style={{ color: 'var(--am-fg-muted)' }}>No addons installed yet.</span>
                    </div>
                  )}
                  {addons.map((a) => (
                    <div key={a.id} className="am-hub-row">
                      <Puzzle size={18} style={{ opacity: a.enabled ? 1 : 0.35 }} />
                      <div style={{ flex: 1, minWidth: 0 }}>
                        <strong>{a.name}</strong>
                        <span className="mono" style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', display: 'block' }}>
                          {a.manifest_url}
                        </span>
                      </div>
                      <button
                        type="button"
                        className="am-btn am-btn-secondary"
                        style={{ minHeight: '2.1rem', paddingInline: '0.8rem', fontSize: '0.78rem' }}
                        onClick={() => toggleAddon(a)}
                      >
                        {a.enabled ? 'Enabled' : 'Disabled'}
                      </button>
                      <button
                        type="button"
                        className="am-hub-icon-del"
                        aria-label={`Remove ${a.name}`}
                        onClick={() => deleteAddon(a.id)}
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
                <div className="am-eyebrow mono">HOME SCREEN · CLOUD SYNCED</div>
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
                  {collections.length === 0 && !loading && (
                    <div className="am-hub-row">
                      <span style={{ color: 'var(--am-fg-muted)' }}>No collections created yet.</span>
                    </div>
                  )}
                  {collections.map((c) => (
                    <div key={c.id} className="am-hub-row">
                      <Layers size={18} />
                      <div style={{ flex: 1 }}>
                        <strong>{c.name}</strong>
                        <span className="mono">{c.category} · {c.items_count} items</span>
                      </div>
                      <button
                        type="button"
                        className="am-hub-icon-del"
                        aria-label={`Remove ${c.name}`}
                        onClick={() => deleteCollection(c.id)}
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
                <div className="am-eyebrow mono">SERVICES &amp; SERVERS · CLOUD SYNCED</div>
                <h1 className="am-dash-title">Integrations.</h1>
                <p className="am-dash-email" style={{ marginTop: '0.4rem' }}>
                  Toggle the tracking services, metadata providers, and media servers you use.
                </p>

                <div className="am-hub-list">
                  {[
                    ...METADATA_INTEGRATIONS.map((m) => ({ name: m.name, sub: m.desc })),
                    ...SERVER_INTEGRATIONS.map((s) => ({ name: s.name, sub: 'Media server' })),
                  ].map((svc) => {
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
                    <a href="auramovies://open" onClick={handleOpenApp} className="am-btn am-btn-primary">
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
