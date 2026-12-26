import React, { useEffect, useState } from 'react';
import { listPatients, listSessionsByMonth } from '../db.js';
import { fmtDateTime, monthLabel, shiftMonth } from '../util.js';

const WEEKDAYS = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];

export default function Calendar({ navigate }) {
  const [month, setMonth] = useState(() => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  });
  const [sessions, setSessions] = useState([]);
  const [patients, setPatients] = useState([]);
  const [selected, setSelected] = useState(null); // "YYYY-MM-DD"
  const [error, setError] = useState('');

  useEffect(() => {
    listSessionsByMonth(month)
      .then(setSessions)
      .catch((e) => setError(e.message));
  }, [month]);

  useEffect(() => {
    listPatients().then(setPatients).catch((e) => setError(e.message));
  }, []);

  const names = Object.fromEntries(
    patients.map((p) => [
      p.id,
      [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' '),
    ])
  );

  const [y, m] = month.split('-').map(Number);
  const first = new Date(y, m - 1, 1);
  const daysInMonth = new Date(y, m, 0).getDate();
  const offset = (first.getDay() + 6) % 7; // Monday first
  const cells = [];
  for (let i = 0; i < offset; i++) cells.push(null);
  for (let d = 1; d <= daysInMonth; d++) {
    cells.push(`${month}-${String(d).padStart(2, '0')}`);
  }

  const byDay = {};
  for (const s of sessions) {
    const key = `${s.datetime.getFullYear()}-${String(
      s.datetime.getMonth() + 1
    ).padStart(2, '0')}-${String(s.datetime.getDate()).padStart(2, '0')}`;
    (byDay[key] ||= []).push(s);
  }

  const dayList = selected ? byDay[selected] || [] : [];
  const nextDate = selected || new Date().toISOString().slice(0, 10);

  return (
    <div>
      <div className="toolbar">
        <button className="btn ghost" onClick={() => setMonth(shiftMonth(month, -1))}>
          ←
        </button>
        <h2 className="title">{monthLabel(month)}</h2>
        <button className="btn ghost" onClick={() => setMonth(shiftMonth(month, 1))}>
          →
        </button>
        <button
          className="btn primary"
          onClick={() =>
            navigate('session', { patientId: '', initialDate: nextDate })
          }
        >
          + Сеанс
        </button>
      </div>
      {error && <p className="error">{error}</p>}

      <div className="calendar-wrap">
        <div className="calendar">
          {WEEKDAYS.map((w) => (
            <div key={w} className="cal-head">
              {w}
            </div>
          ))}
          {cells.map((day, i) => (
            <div
              key={i}
              className={
                'cal-cell' +
                (day === selected ? ' selected' : '') +
                (day === todayKey() ? ' today' : '')
              }
              onClick={() => day && setSelected(day)}
            >
              <span className="cal-num">{day ? Number(day.slice(8)) : ''}</span>
              <span className="marks">
                {(byDay[day] || []).slice(0, 4).map((s, k) => (
                  <i key={k} className="dot" data-status={s.status} />
                ))}
                {(byDay[day] || []).length > 4 && (
                  <i className="more">+{byDay[day].length - 4}</i>
                )}
              </span>
            </div>
          ))}
        </div>

        <div className="day-list">
          <h3>{selected ? fmtDate(selected) : 'Выберите день'}</h3>
          <ul className="list">
            {dayList.map((s) => (
              <li key={s.id}>
                <button
                  className="row-btn"
                  onClick={() => navigate('session', { sessionId: s.id })}
                >
                  <span className="row-title">
                    {s.datetime.toLocaleTimeString('ru-RU', {
                      hour: '2-digit',
                      minute: '2-digit',
                    })}{' '}
                    · {s.type === 'session' ? 'сеанс' : 'консультация'} ·{' '}
                    {names[s.patientId] || '—'}
                  </span>
                  <span className="badge" data-status={s.status}>
                    {s.status}
                  </span>
                </button>
              </li>
            ))}
            {dayList.length === 0 && <li className="muted">Ничего нет</li>}
          </ul>
          <button
            className="btn primary"
            onClick={() =>
              navigate('session', { patientId: '', initialDate: nextDate })
            }
          >
            + Добавить на {fmtDate(nextDate)}
          </button>
        </div>
      </div>
    </div>
  );
}

function todayKey() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(
    d.getDate()
  ).padStart(2, '0')}`;
}

function fmtDate(iso) {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d).toLocaleDateString('ru-RU', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    weekday: 'long',
  });
}
