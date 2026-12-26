import React, {
  createContext,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import { createPortal } from 'react-dom';

export const MODES = [
  { id: 'system', label: 'Система' },
  { id: 'light', label: 'Светлая' },
  { id: 'dark', label: 'Тёмная' },
];

export const ACCENTS = [
  { id: 'teal', label: 'Бирюза', color: '#14b8a6' },
  { id: 'indigo', label: 'Индиго', color: '#6366f1' },
  { id: 'violet', label: 'Фиалка', color: '#a855f7' },
  { id: 'rose', label: 'Роза', color: '#f43f5e' },
  { id: 'amber', label: 'Янтарь', color: '#f59e0b' },
  { id: 'emerald', label: 'Изумруд', color: '#10b981' },
  { id: 'sky', label: 'Небо', color: '#0ea5e9' },
];

export const SUBTHEMES = [
  { id: 'clinic', label: 'Клиника', desc: 'Чистый и воздушный' },
  { id: 'warm', label: 'Тёплая', desc: 'Мягкая бумага и уют' },
  { id: 'aurora', label: 'Аврора', desc: 'Цветные переливы' },
  { id: 'graphite', label: 'Графит', desc: 'Строгий контраст' },
];

const STORAGE_KEY = 'praktika-theme-v1';
const DEFAULTS = { mode: 'system', accent: 'teal', subtheme: 'clinic' };

function loadTheme() {
  try {
    const raw = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}');
    return {
      mode: MODES.some((m) => m.id === raw.mode) ? raw.mode : DEFAULTS.mode,
      accent: ACCENTS.some((a) => a.id === raw.accent)
        ? raw.accent
        : DEFAULTS.accent,
      subtheme: SUBTHEMES.some((s) => s.id === raw.subtheme)
        ? raw.subtheme
        : DEFAULTS.subtheme,
    };
  } catch {
    return DEFAULTS;
  }
}

const ThemeContext = createContext(null);

export function ThemeProvider({ children }) {
  const [theme, setTheme] = useState(loadTheme);
  const [systemDark, setSystemDark] = useState(() => {
    try {
      return window.matchMedia('(prefers-color-scheme: dark)').matches;
    } catch {
      return false;
    }
  });

  useEffect(() => {
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const onChange = (e) => setSystemDark(e.matches);
    if (mq.addEventListener) mq.addEventListener('change', onChange);
    else mq.addListener(onChange);
    return () => {
      if (mq.removeEventListener) mq.removeEventListener('change', onChange);
      else mq.removeListener(onChange);
    };
  }, []);

  const resolved =
    theme.mode === 'system' ? (systemDark ? 'dark' : 'light') : theme.mode;

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(theme));
    } catch {
      /* storage unavailable: theme still applies for this session */
    }
  }, [theme]);

  useEffect(() => {
    const root = document.documentElement;
    root.dataset.theme = resolved;
    root.dataset.accent = theme.accent;
    root.dataset.subtheme = theme.subtheme;
    root.style.colorScheme = resolved;
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) {
      meta.setAttribute('content', resolved === 'dark' ? '#0a141d' : '#eef4f8');
    }
  }, [resolved, theme.accent, theme.subtheme]);

  const value = useMemo(
    () => ({
      ...theme,
      resolved,
      setMode: (mode) => setTheme((t) => ({ ...t, mode })),
      setAccent: (accent) => setTheme((t) => ({ ...t, accent })),
      setSubtheme: (subtheme) => setTheme((t) => ({ ...t, subtheme })),
      reset: () => setTheme(DEFAULTS),
    }),
    [theme, resolved]
  );

  return (
    <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
  );
}

export function useTheme() {
  const ctx = useContext(ThemeContext);
  if (!ctx) throw new Error('useTheme must be used inside ThemeProvider');
  return ctx;
}

function PaletteIcon() {
  return (
    <svg
      width="18"
      height="18"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <circle cx="12" cy="12" r="9" />
      <circle cx="8.5" cy="9.5" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="12" cy="7.5" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="15.5" cy="10" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="15" cy="14.5" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="10" cy="15" r="1.2" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function ThemeButton() {
  const [open, setOpen] = useState(false);
  const theme = useTheme();

  useEffect(() => {
    if (!open) return;
    const onKey = (e) => e.key === 'Escape' && setOpen(false);
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open]);

  return (
    <>
      <button
        className="icon-btn"
        onClick={() => setOpen(true)}
        title="Оформление"
        aria-label="Оформление"
      >
        <PaletteIcon />
      </button>
      {open &&
        createPortal(
          <div className="sheet-overlay" onClick={() => setOpen(false)}>
            <div
              className="sheet"
              role="dialog"
              aria-label="Оформление"
              onClick={(e) => e.stopPropagation()}
            >
            <div className="sheet-head">
              <h3>Оформление</h3>
              <button
                className="icon-btn"
                onClick={() => setOpen(false)}
                aria-label="Закрыть"
              >
                ✕
              </button>
            </div>

            <div className="sheet-section">
              <span className="sheet-label">Режим</span>
              <div className="mode-grid">
                {MODES.map((m) => (
                  <button
                    key={m.id}
                    className={
                      'mode-btn' + (theme.mode === m.id ? ' active' : '')
                    }
                    onClick={() => theme.setMode(m.id)}
                  >
                    {m.id === 'system' ? '◐' : m.id === 'light' ? '☀' : '☾'}
                    <span>{m.label}</span>
                  </button>
                ))}
              </div>
            </div>

            <div className="sheet-section">
              <span className="sheet-label">Акцент</span>
              <div className="accent-grid">
                {ACCENTS.map((a) => (
                  <button
                    key={a.id}
                    className={
                      'accent-btn' + (theme.accent === a.id ? ' active' : '')
                    }
                    onClick={() => theme.setAccent(a.id)}
                    title={a.label}
                    aria-label={a.label}
                  >
                    <span
                      className="accent-dot"
                      style={{ background: a.color }}
                    />
                    <span>{a.label}</span>
                  </button>
                ))}
              </div>
            </div>

            <div className="sheet-section">
              <span className="sheet-label">Подтема</span>
              <div className="subtheme-grid">
                {SUBTHEMES.map((s) => (
                  <button
                    key={s.id}
                    className={
                      'subtheme-btn' +
                      (theme.subtheme === s.id ? ' active' : '')
                    }
                    onClick={() => theme.setSubtheme(s.id)}
                  >
                    <span className={`subtheme-preview preview-${s.id}`} />
                    <span className="subtheme-text">
                      <strong>{s.label}</strong>
                      <small>{s.desc}</small>
                    </span>
                  </button>
                ))}
              </div>
            </div>

            <button className="btn ghost small sheet-reset" onClick={theme.reset}>
              Сбросить к стандартной
            </button>
            </div>
          </div>,
          document.body
        )}
    </>
  );
}
