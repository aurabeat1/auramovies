import React, { useState } from 'react';
import type { User } from '@supabase/supabase-js';
import {
  CheckCircle2,
  Download,
  ExternalLink,
  Home,
  LogOut,
  Monitor,
  Play,
  Shield,
  Smartphone,
  Tv,
  User as UserIcon,
} from 'lucide-react';
import { GITHUB_URL, METADATA_INTEGRATIONS, SERVER_INTEGRATIONS } from './data';
import { supabase } from './supabase';

interface AccountDashboardProps {
  user: User;
  onNavigate: (path: string) => void;
}

export default function AccountDashboard({ user, onNavigate }: AccountDashboardProps) {
  const [signingOut, setSigningOut] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const initial = (user.email?.[0] ?? 'A').toUpperCase();
  const createdDate = user.created_at
    ? new Date(user.created_at).toLocaleDateString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
      })
    : 'Just now';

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

  return (
    <main className="am-dash-page">
      <div className="am-shell">
        {/* Top Greeting Header */}
        <section className="am-dash-header">
          <div className="am-dash-identity">
            <div className="am-dash-avatar" aria-hidden="true">
              {initial}
            </div>
            <div>
              <div className="am-eyebrow mono" style={{ marginBottom: '0.25rem' }}>
                SIGNED IN · SYNC ACTIVE
              </div>
              <h1 className="am-dash-title">Welcome back.</h1>
              <p className="am-dash-email">{user.email}</p>
            </div>
          </div>

          <div className="am-dash-actions">
            <a
              href="auramovies://open"
              className="am-btn am-btn-primary"
              style={{ minHeight: '2.65rem', paddingInline: '1.1rem' }}
            >
              <Play size={16} />
              Open in App
            </a>
            <button
              type="button"
              className="am-btn am-btn-secondary"
              style={{ minHeight: '2.65rem', paddingInline: '1.1rem' }}
              onClick={() => onNavigate('/')}
            >
              <Home size={16} />
              Home
            </button>
            <button
              type="button"
              className="am-btn am-btn-secondary"
              style={{ minHeight: '2.65rem', paddingInline: '1.1rem' }}
              disabled={signingOut}
              onClick={handleSignOut}
            >
              <LogOut size={16} />
              {signingOut ? 'Logging out...' : 'Log out'}
            </button>
          </div>
        </section>

        {error && (
          <div className="am-auth-notice am-auth-error" role="alert" style={{ marginBottom: '1.5rem' }}>
            {error}
          </div>
        )}

        {/* Quick Status Cards */}
        <section className="am-dash-stats" aria-label="Account summary">
          <div className="am-dash-card">
            <div className="am-dash-card-head">
              <CheckCircle2 size={18} />
              <span className="mono">ACCOUNT STATUS</span>
            </div>
            <div className="am-dash-card-val">Active</div>
            <div className="am-dash-card-meta">Member since {createdDate}</div>
          </div>

          <div className="am-dash-card">
            <div className="am-dash-card-head">
              <Shield size={18} />
              <span className="mono">EMAIL VERIFIED</span>
            </div>
            <div className="am-dash-card-val">
              {user.email_confirmed_at ? 'Confirmed' : 'Pending'}
            </div>
            <div className="am-dash-card-meta">
              {user.email_confirmed_at
                ? 'Sync & recovery enabled'
                : 'Check your inbox to verify'}
            </div>
          </div>

          <div className="am-dash-card">
            <div className="am-dash-card-head">
              <UserIcon size={18} />
              <span className="mono">PROFILE ID</span>
            </div>
            <div className="am-dash-card-val mono" style={{ fontSize: '0.95rem' }}>
              {user.id.slice(0, 12)}…
            </div>
            <div className="am-dash-card-meta">Ready for cross-device sync</div>
          </div>
        </section>

        {/* Main Grid */}
        <div className="am-dash-grid">
          {/* Get the Apps */}
          <section className="am-dash-panel">
            <div className="am-eyebrow mono">GET AURAMOVIES ON EVERY SCREEN</div>
            <h2 className="am-dash-panel-title">Sign in on your devices</h2>
            <p className="am-dash-panel-sub">
              Install AuraMovies on your phone, TV, or desktop and sign in with{' '}
              <strong>{user.email}</strong> to keep your library and watch progress in sync.
            </p>

            <div className="am-dash-devices">
              <a
                href="#get"
                className="am-dash-device-row"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate('#get');
                }}
              >
                <Smartphone size={18} />
                <div>
                  <strong>Phone</strong>
                  <span>Android &amp; iOS</span>
                </div>
                <Download size={15} style={{ marginLeft: 'auto', opacity: 0.5 }} />
              </a>

              <a
                href="#get"
                className="am-dash-device-row"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate('#get');
                }}
              >
                <Tv size={18} />
                <div>
                  <strong>TV &amp; Smart TV</strong>
                  <span>Android TV, Google TV, Tizen &amp; webOS</span>
                </div>
                <Download size={15} style={{ marginLeft: 'auto', opacity: 0.5 }} />
              </a>

              <a
                href="#get"
                className="am-dash-device-row"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate('#get');
                }}
              >
                <Monitor size={18} />
                <div>
                  <strong>Desktop</strong>
                  <span>Windows, macOS &amp; Linux</span>
                </div>
                <Download size={15} style={{ marginLeft: 'auto', opacity: 0.5 }} />
              </a>
            </div>
          </section>

          {/* Integrations Overview */}
          <section className="am-dash-panel">
            <div className="am-eyebrow mono">SUPPORTED INTEGRATIONS</div>
            <h2 className="am-dash-panel-title">Connect your services</h2>
            <p className="am-dash-panel-sub">
              AuraMovies connects to the metadata, tracking, and self-hosted media servers you
              already use.
            </p>

            <div className="am-dash-integrations">
              {METADATA_INTEGRATIONS.map((item) => (
                <a
                  key={item.name}
                  href={item.url}
                  target="_blank"
                  rel="noreferrer"
                  className="am-dash-int-chip"
                >
                  <span>{item.name}</span>
                  <ExternalLink size={13} style={{ opacity: 0.45 }} />
                </a>
              ))}
              {SERVER_INTEGRATIONS.map((item) => (
                <a
                  key={item.name}
                  href={item.url}
                  target="_blank"
                  rel="noreferrer"
                  className="am-dash-int-chip"
                >
                  <span>{item.name}</span>
                  {item.beta && <span className="am-beta-badge mono">BETA</span>}
                </a>
              ))}
            </div>

            <div style={{ marginTop: '1.25rem' }}>
              <a
                href={GITHUB_URL}
                target="_blank"
                rel="noreferrer"
                className="am-text-link"
                style={{ fontSize: '0.875rem' }}
              >
                View source &amp; documentation on GitHub →
              </a>
            </div>
          </section>
        </div>

        <p className="am-auth-note" style={{ marginTop: '2.5rem', textAlign: 'center' }}>
          Your account stores sync data and settings. AuraMovies does not host or provide media.
        </p>
      </div>
    </main>
  );
}
