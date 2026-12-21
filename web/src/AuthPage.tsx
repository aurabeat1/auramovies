import React, { useState } from 'react';
import type { User } from '@supabase/supabase-js';
import { isSupabaseConfigured, supabase } from './supabase';

export type AuthMode = 'login' | 'signup' | 'reset';

interface AuthPageProps {
  mode: AuthMode;
  user: User | null;
  onNavigate: (path: string) => void;
}

export default function AuthPage({ mode, user, onNavigate }: AuthPageProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const handleSignOut = async () => {
    if (!supabase) return;
    setLoading(true);
    setError(null);
    const { error: signOutError } = await supabase.auth.signOut();
    setLoading(false);
    if (signOutError) {
      setError(signOutError.message);
      return;
    }
    onNavigate('/account/login');
  };

  if (user) {
    return (
      <main className="am-auth-page">
        <section className="am-auth-shell" aria-labelledby="account-heading">
          <h1 id="account-heading" className="am-auth-title">
            Your account.
          </h1>
          <p className="am-auth-subtitle">
            Signed in as <strong>{user.email}</strong>
          </p>

          <div className="am-auth-notice" style={{ marginTop: '1.75rem' }}>
            Your AuraMovies account is active. Synced integrations, collections, watch progress,
            and library settings are connected to this email.
          </div>

          {error && (
            <div className="am-auth-notice am-auth-error" role="alert">
              {error}
            </div>
          )}

          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem', marginTop: '1.75rem' }}>
            <button
              type="button"
              className="am-btn am-btn-primary am-auth-submit"
              onClick={() => onNavigate('/')}
            >
              Back to home
            </button>
            <button
              type="button"
              className="am-btn am-btn-secondary am-auth-submit"
              disabled={loading}
              onClick={handleSignOut}
            >
              {loading ? 'Signing out...' : 'Log out'}
            </button>
          </div>

          <p className="am-auth-note">
            Your account stores sync data and settings. AuraMovies does not host or provide media.
          </p>
        </section>
      </main>
    );
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);

    if (!isSupabaseConfigured || !supabase) {
      setError(
        'Missing VITE_SUPABASE_URL or VITE_SUPABASE_ANON_KEY. Add both in Vercel → Project Settings → Environment Variables, then redeploy.',
      );
      return;
    }

    setLoading(true);
    try {
      if (mode === 'reset') {
        const { error: resetError } = await supabase.auth.resetPasswordForEmail(email, {
          redirectTo: `${window.location.origin}/account/login`,
        });
        if (resetError) throw resetError;
        setMessage('Password reset email sent. Check your inbox for the link.');
      } else if (mode === 'signup') {
        const { data, error: signUpError } = await supabase.auth.signUp({
          email,
          password,
          options: {
            emailRedirectTo: `${window.location.origin}/account`,
          },
        });
        if (signUpError) throw signUpError;
        if (data.session) {
          onNavigate('/account');
        } else {
          setMessage('Account created! Check your email to confirm your address before logging in.');
        }
      } else {
        const { error: signInError } = await supabase.auth.signInWithPassword({
          email,
          password,
        });
        if (signInError) throw signInError;
        onNavigate('/account');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const title =
    mode === 'signup'
      ? 'Create your account.'
      : mode === 'reset'
        ? 'Reset your password.'
        : 'Welcome back.';

  const subtitle =
    mode === 'signup'
      ? 'Sync your integrations, collections, watch progress, and library across every screen.'
      : mode === 'reset'
        ? 'Enter the email address for your AuraMovies account and we will send a reset link.'
        : 'Manage your synced integrations, collections, watch progress, and library.';

  const buttonLabel = loading
    ? mode === 'signup'
      ? 'Creating account...'
      : mode === 'reset'
        ? 'Sending link...'
        : 'Logging in...'
    : mode === 'signup'
      ? 'Create account'
      : mode === 'reset'
        ? 'Send reset link'
        : 'Log in';

  return (
    <main className="am-auth-page">
      <section className="am-auth-shell" aria-labelledby="auth-heading">
        <h1 id="auth-heading" className="am-auth-title">
          {title}
        </h1>
        <p className="am-auth-subtitle">{subtitle}</p>

        <form className="am-auth-form" onSubmit={handleSubmit}>
          <div className="am-field">
            <label htmlFor="auth-email" className="am-label">
              Email
            </label>
            <input
              id="auth-email"
              type="email"
              autoComplete="email"
              required
              placeholder="you@example.com"
              className="am-input"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                setError(null);
                setMessage(null);
              }}
            />
          </div>

          {mode !== 'reset' && (
            <div className="am-field">
              <label htmlFor="auth-password" className="am-label">
                Password
              </label>
              <input
                id="auth-password"
                type="password"
                autoComplete={mode === 'signup' ? 'new-password' : 'current-password'}
                required
                minLength={mode === 'signup' ? 6 : undefined}
                placeholder="••••••••"
                className="am-input"
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value);
                  setError(null);
                  setMessage(null);
                }}
              />
            </div>
          )}

          {mode === 'login' && (
            <div className="am-auth-aux">
              <a
                href="/account/reset-password"
                className="am-text-link"
                onClick={(e) => {
                  e.preventDefault();
                  setError(null);
                  setMessage(null);
                  onNavigate('/account/reset-password');
                }}
              >
                Forgot password?
              </a>
            </div>
          )}

          <button type="submit" disabled={loading} className="am-btn am-btn-primary am-auth-submit">
            {buttonLabel}
          </button>
        </form>

        {error && (
          <div className="am-auth-notice am-auth-error" role="alert">
            {error}
          </div>
        )}

        {message && (
          <div className="am-auth-notice am-auth-success" role="status">
            {message}
          </div>
        )}

        <p className="am-auth-prompt">
          {mode === 'login' ? (
            <>
              Need an account?{' '}
              <a
                href="/account/signup"
                className="am-text-link"
                onClick={(e) => {
                  e.preventDefault();
                  setError(null);
                  setMessage(null);
                  onNavigate('/account/signup');
                }}
              >
                Create one
              </a>
            </>
          ) : (
            <>
              Already have an account?{' '}
              <a
                href="/account/login"
                className="am-text-link"
                onClick={(e) => {
                  e.preventDefault();
                  setError(null);
                  setMessage(null);
                  onNavigate('/account/login');
                }}
              >
                Log in
              </a>
            </>
          )}
        </p>

        <p className="am-auth-note">
          Your account stores sync data and settings. AuraMovies does not host or provide media.
        </p>
      </section>
    </main>
  );
}
