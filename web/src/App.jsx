import React, { useEffect, useState } from 'react';
import { supabase } from './supabaseClient.js';
import Login from './screens/Login.jsx';
import Patients from './screens/Patients.jsx';
import PatientDetail from './screens/PatientDetail.jsx';
import Calendar from './screens/Calendar.jsx';
import SessionEdit from './screens/SessionEdit.jsx';
import Dictionaries from './screens/Dictionaries.jsx';
import Report from './screens/Report.jsx';

const TABS = [
  ['patients', 'Пациенты'],
  ['calendar', 'Календарь'],
  ['dictionaries', 'Справочники'],
  ['report', 'Отчёт'],
];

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

  return (
    <div className="app">
      <header className="topbar">
        <nav className="tabs">
          {TABS.map(([name, label]) => (
            <button
              key={name}
              className={screen === name ? 'tab active' : 'tab'}
              onClick={() => replace(name, {})}
            >
              {label}
            </button>
          ))}
        </nav>
        <button
          className="btn ghost"
          onClick={() => supabase.auth.signOut()}
          title={user.email}
        >
          Выйти
        </button>
      </header>

      <main className="content">
        {screen === 'patients' && <Patients navigate={navigate} />}
        {screen === 'patient' && (
          <PatientDetail navigate={navigate} back={back} id={params.id} />
        )}
        {screen === 'calendar' && <Calendar navigate={navigate} />}
        {screen === 'session' && (
          <SessionEdit navigate={navigate} back={back} {...params} />
        )}
        {screen === 'dictionaries' && <Dictionaries />}
        {screen === 'report' && <Report navigate={navigate} />}
      </main>
    </div>
  );
}
