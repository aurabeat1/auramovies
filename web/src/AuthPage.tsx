import React, { useState } from 'react';

export type AuthMode = 'login' | 'signup' | 'reset';

interface AuthPageProps {
  mode: AuthMode;
  onNavigate: (path: string) => void;
}

export default function AuthPage({ mode, onNavigate }: AuthPageProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [notice, setNotice] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'reset') {
      setNotice('Password reset requires a connected auth backend (e.g. Supabase Auth). Configure your backend keys in Vercel environment variables to enable emails.');
    } else if (mode === 'signup') {
      setNotice('Account creation requires a connected auth backend (e.g. Supabase Auth). Configure your backend keys in Vercel environment variables to enable sign-ups.');
    } else {
      setNotice('Sign-in requires a connected auth backend (e.g. Supabase Auth). Configure your backend keys in Vercel environment variables to enable accounts.');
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

  const buttonLabel =
    mode === 'signup'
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
                setNotice(null);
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
                placeholder="••••••••"
                className="am-input"
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value);
                  setNotice(null);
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
                  setNotice(null);
                  onNavigate('/account/reset-password');
                }}
              >
                Forgot password?
              </a>
            </div>
          )}

          <button type="submit" className="am-btn am-btn-primary am-auth-submit">
            {buttonLabel}
          </button>
        </form>

        {notice && (
          <div className="am-auth-notice" role="status">
            {notice}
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
                  setNotice(null);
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
                  setNotice(null);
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
