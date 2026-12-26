import React, { useEffect, useState } from 'react';
import { supabase } from './supabaseClient.js';
import { ThemeButton } from './theme.jsx';
import Login from './screens/Login.jsx';
import Patients from './screens/Patients.jsx';
import PatientDetail from './screens/PatientDetail.jsx';
import Calendar from './screens/Calendar.jsx';
import SessionEdit from './screens/SessionEdit.jsx';
import Dictionaries from './screens/Dictionaries.jsx';
import Payments from './screens/Payments.jsx';
import Report from './screens/Report.jsx';

const TABS = [
  ['patients', 'Пациенты', 'patients'],
  ['calendar', 'Календарь', 'calendar'],
  ['payments', 'Оплаты', 'wallet'],
  ['dictionaries', 'Справочники', 'book'],
  ['report', 'Отчёт', 'chart'],
];

function NavIcon({ name }) {
  const p = {
    patients: (
      <>
        <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
        <circle cx="9" cy="7" r="4" />
        <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
        <path d="M16 3.13a4 4 0 0 1 0 7.75" />
      </>
    ),
    calendar: (
      <>
        <rect x="3" y="4" width="18" height="18" rx="2" />
        <path d="M16 2v4M8 2v4M3 10h18" />
      </>
    ),
    book: (
      <>
        <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
        <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
      </>
    ),
    chart: (
      <>
        <path d="M3 3v18h18" />
        <path d="M7 15v3M12 10v8M17 6v12" />
      </>
    ),
    wallet: (
      <>
        <path d="M3 7a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v1" />
        <path d="M3 7v10a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-6a2 2 0 0 0-2-2H5a2 2 0 0 1-2-2z" />
        <path d="M16 13h.01" />
      </>
    ),
  }[name];
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {p}
    </svg>
  );
}

export default function App() {
  const [user, setUser] = useState(undefined); // undefined = loading
  const [history, setHistory] = useState([{ screen: 'patients', params: {} }]);

  useEffect(() => {
    supabase.auth.getSession().then(({ data }) => setUser(data.session?.user ?? null));
    const { data: sub } = supabase.auth.onAuthStateChange((_event, session) =>
      setUser(session?.user ?? null)
    );
    return () => sub.subscription.unsubscribe();
  }, []);

  const route = history[history.length - 1];
  const navigate = (screen, params = {}) =>
    setHistory((h) => [...h, { screen, params }]);
  const back = () => setHistory((h) => (h.length > 1 ? h.slice(0, -1) : h));
  const replace = (screen, params = {}) =>
    setHistory([{ screen, params }]);

  if (user === undefined) {
    return <div className="center muted">Загрузка…</div>;
  }
  if (user === null) {
    return <Login />;
  }

  const screen = route.screen;
  const params = route.params || {};
  const activeTab =
    screen === 'patient' || screen === 'session' ? null : screen;

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark">П</span>
          <span>
            Практика
            <small>учёт пациентов</small>
          </span>
        </div>
        <nav className="tabs">
          {TABS.map(([name, label, icon]) => (
            <button
              key={name}
              className={activeTab === name ? 'tab active' : 'tab'}
              onClick={() => replace(name, {})}
            >
              <NavIcon name={icon} />
              {label}
            </button>
          ))}
        </nav>
        <div className="user-chip">
          <ThemeButton />
          <button
            className="btn ghost small danger"
            onClick={() => supabase.auth.signOut()}
            title={user.email}
          >
            Выйти
          </button>
        </div>
      </header>

      <main className="content">
        {screen === 'patients' && <Patients navigate={navigate} />}
        {screen === 'patient' && (
          <PatientDetail navigate={navigate} back={back} id={params.id} />
        )}
        {screen === 'calendar' && <Calendar navigate={navigate} />}
        {screen === 'payments' && <Payments navigate={navigate} />}
        {screen === 'session' && (
          <SessionEdit navigate={navigate} back={back} {...params} />
        )}
        {screen === 'dictionaries' && <Dictionaries />}
        {screen === 'report' && <Report navigate={navigate} />}
      </main>
    </div>
  );
}
