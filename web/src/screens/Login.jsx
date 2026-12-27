import React, { useState } from 'react';
import { supabase } from '../supabaseClient.js';
import { ThemeButton } from '../theme.jsx';

export default function Login() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const { error: authErr } = await supabase.auth.signInWithPassword({
        email: email.trim(),
        password,
      });
      if (authErr) throw authErr;
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="center">
      <div className="auth-theme">
        <ThemeButton />
      </div>
      <form className="card login-form" onSubmit={submit}>
        <div className="brand" style={{ marginBottom: 8 }}>
          <span className="brand-mark">
            <img src="./brand-mark.png" alt="" />
          </span>
          <span>
            Практика
            <small>учёт пациентов</small>
          </span>
        </div>
        <h1>Вход</h1>
        <p className="login-sub">Войдите, чтобы открыть базу пациентов</p>
        <label className="field">
          Email
          <input
            className="input"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            autoComplete="email"
            required
          />
        </label>
        <label className="field">
          Пароль
          <input
            className="input"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button className="btn primary" disabled={busy}>
          {busy ? '…' : 'Войти'}
        </button>
      </form>
    </div>
  );
}
