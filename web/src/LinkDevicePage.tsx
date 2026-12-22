import React, { useState } from 'react';
import type { User } from '@supabase/supabase-js';
import { CheckCircle2, Link2, Loader2 } from 'lucide-react';
import AuthPage from './AuthPage';
import { isSupabaseConfigured, supabase } from './supabase';

interface LinkDevicePageProps {
  user: User | null;
  onNavigate: (path: string) => void;
}

function formatCode(raw: string): string {
  const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6);
  return clean.length > 3 ? `${clean.slice(0, 3)}-${clean.slice(3)}` : clean;
}

export default function LinkDevicePage({ user, onNavigate }: LinkDevicePageProps) {
  const initialCode = (() => {
    const params = new URLSearchParams(window.location.search);
    return formatCode(params.get('code') ?? params.get('user_code') ?? '');
  })();

  const [code, setCode] = useState(initialCode);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  if (!user) {
    return (
      <div>
        <div
          style={{
            maxWidth: '28rem',
            margin: '5.5rem auto -4rem',
            padding: '0 1.25rem',
            textAlign: 'center',
            fontSize: '0.9rem',
            color: 'var(--am-fg-muted)',
          }}
        >
          Sign in below to link your device
          {code ? (
            <>
              {' '}
              with code <strong className="mono">{code}</strong>
            </>
          ) : null}
          .
        </div>
        <AuthPage
          mode="login"
          user={null}
          onNavigate={(path) => {
            if (path !== '/account') onNavigate(path);
          }}
        />
      </div>
    );
  }

  const handleApprove = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);

    if (!isSupabaseConfigured || !supabase) {
      setError('Supabase is not configured on this website.');
      return;
    }

    const cleanCode = code.toUpperCase().replace(/[^A-Z0-9]/g, '');
    if (cleanCode.length !== 6) {
      setError('Please enter the 6-character code shown on your AuraMovies app.');
      return;
    }

    setLoading(true);
    try {
      const { data: sessionData, error: sessionErr } = await supabase.auth.getSession();
      if (sessionErr) throw sessionErr;
      const session = sessionData.session;
      if (!session?.access_token || !session?.refresh_token) {
        setError('Your session expired. Please sign out and sign back in.');
        return;
      }

      const { data, error: rpcErr } = await supabase.rpc('approve_device_login_session', {
        p_user_code: cleanCode,
        p_access_token: session.access_token,
        p_refresh_token: session.refresh_token,
        p_expires_in: session.expires_in ?? 3600,
        p_token_type: session.token_type ?? 'bearer',
      });

      if (rpcErr) throw rpcErr;
      const row = Array.isArray(data) ? data[0] : data;
      if (!row?.approved) {
        setError(row?.message ?? 'Could not approve this code. Generate a new code in your app.');
        return;
      }

      const deviceLabel = row.device_name ? ` (${row.device_name})` : '';
      setSuccess(
        `Device linked${deviceLabel}! Return to your AuraMovies app — it will sign in automatically.`,
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to approve device code.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="am-auth-page">
      <section className="am-auth-shell" aria-labelledby="link-device-heading">
        <div
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            width: '3rem',
            height: '3rem',
            borderRadius: '999px',
            background: 'rgba(139, 92, 246, 0.14)',
            color: '#8b5cf6',
            marginBottom: '1rem',
          }}
        >
          <Link2 size={22} />
        </div>

        <h1 id="link-device-heading" className="am-auth-title">
          Link your device.
        </h1>
        <p className="am-auth-subtitle">
          Signed in as <strong>{user.email}</strong>. Enter the 6-character code displayed on your
          AuraMovies app to sign in instantly.
        </p>

        <form className="am-auth-form" onSubmit={handleApprove}>
          <div className="am-field">
            <label htmlFor="device-code-input" className="am-label">
              Device code
            </label>
            <input
              id="device-code-input"
              type="text"
              inputMode="text"
              autoComplete="one-time-code"
              placeholder="ABC-123"
              maxLength={7}
              required
              className="am-input mono"
              style={{
                textAlign: 'center',
                fontSize: '1.35rem',
                letterSpacing: '0.18em',
                fontWeight: 700,
              }}
              value={code}
              onChange={(e) => {
                setCode(formatCode(e.target.value));
                setError(null);
                setSuccess(null);
              }}
            />
          </div>

          <button type="submit" disabled={loading} className="am-btn am-btn-primary am-auth-submit">
            {loading ? (
              <>
                <Loader2 size={16} className="am-spin" />
                Linking device...
              </>
            ) : (
              'Approve & Sign In Device'
            )}
          </button>
        </form>

        {error && (
          <div className="am-auth-notice am-auth-error" role="alert">
            {error}
          </div>
        )}

        {success && (
          <div
            className="am-auth-notice am-auth-success"
            role="status"
            style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}
          >
            <CheckCircle2 size={18} style={{ flexShrink: 0 }} />
            <span>{success}</span>
          </div>
        )}

        <p className="am-auth-prompt">
          <a
            href="/account"
            className="am-text-link"
            onClick={(e) => {
              e.preventDefault();
              onNavigate('/account');
            }}
          >
            Go to your account dashboard
          </a>
        </p>
      </section>
    </main>
  );
}
