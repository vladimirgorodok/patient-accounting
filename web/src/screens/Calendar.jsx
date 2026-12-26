import React, { useEffect, useMemo, useState } from 'react';
import { deleteSession, listPatients, listSessionsByMonth } from '../db.js';
import { usePoll } from '../usePoll.js';
import { TrashIcon } from '../icons.jsx';
import {
  asDate,
  currentMonth,
  fmtDate,
  fmtDateLong,
  fmtTime,
  localDateKey,
  monthLabel,
  shiftMonth,
  STATUS_LABEL,
  TYPE_LABEL,
} from '../util.js';

const WEEKDAYS = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];

export default function Calendar({ navigate }) {
  const [month, setMonth] = useState(currentMonth);
  const [sessions, setSessions] = useState([]);
  const [patients, setPatients] = useState([]);
  const [selected, setSelected] = useState(() => localDateKey(new Date()));
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let alive = true;
    setError('');
    setLoading(true);
    listSessionsByMonth(month)
      .then((list) => {
        if (alive) setSessions(list);
      })
      .catch((e) => {
        if (alive) setError(e.message || 'Не удалось загрузить записи');
      })
      .finally(() => {
        if (alive) setLoading(false);
      });
    return () => {
      alive = false;
    };
  }, [month]);

  useEffect(() => {
    listPatients()
      .then(setPatients)
      .catch((e) => setError(e.message));
  }, []);

  // Pull sessions written from the APK / another device without manual reload.
  usePoll(() => {
    listSessionsByMonth(month)
      .then((list) => setSessions(list))
      .catch(() => {});
  }, 3000);
  usePoll(() => {
    listPatients()
      .then(setPatients)
      .catch(() => {});
  }, 5000);

  async function removeSession(id) {
    if (!confirm('Удалить запись?')) return;
    setError('');
    try {
      await deleteSession(id);
      setSessions((prev) => prev.filter((s) => s.id !== id));
    } catch (e) {
      setError(e.message);
    }
  }

  const names = useMemo(
    () =>
      Object.fromEntries(
        patients.map((p) => [
          p.id,
          [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' '),
        ])
      ),
    [patients]
  );

  const cells = useMemo(() => {
    const [y, m] = month.split('-').map(Number);
    const first = new Date(y, m - 1, 1);
    const daysInMonth = new Date(y, m, 0).getDate();
    const offset = (first.getDay() + 6) % 7; // Monday first
    const list = [];
    for (let i = 0; i < offset; i++) list.push(null);
    for (let d = 1; d <= daysInMonth; d++) {
      const dt = new Date(y, m - 1, d);
      list.push({
        key: `${month}-${String(d).padStart(2, '0')}`,
        day: d,
        sunday: dt.getDay() === 0,
      });
    }
    return list;
  }, [month]);

  const byDay = useMemo(() => {
    const map = {};
    for (const s of sessions) {
      const d = asDate(s.datetime);
      if (!d) continue;
      const key = localDateKey(d);
      (map[key] ||= []).push(s);
    }
    for (const key of Object.keys(map)) {
      map[key].sort(
        (a, b) => (asDate(a.datetime)?.getTime() || 0) - (asDate(b.datetime)?.getTime() || 0)
      );
    }
    return map;
  }, [sessions]);

  const today = localDateKey(new Date());
  const dayList = selected ? byDay[selected] || [] : [];
  const nextDate = selected || today;

  function changeMonth(delta) {
    const next = shiftMonth(month, delta);
    setMonth(next);
    setSelected((cur) => (cur && cur.slice(0, 7) === next ? cur : null));
  }

  function goToday() {
    const d = new Date();
    setMonth(currentMonth());
    setSelected(localDateKey(d));
  }

  return (
    <div className="content">
      <div className="toolbar">
        <h2 className="title">Календарь</h2>
        <div className="cal-top">
          <button
            className="icon-btn"
            aria-label="Предыдущий месяц"
            onClick={() => changeMonth(-1)}
          >
            ←
          </button>
          <span className="cal-month">{monthLabel(month)}</span>
          <button
            className="icon-btn"
            aria-label="Следующий месяц"
            onClick={() => changeMonth(1)}
          >
            →
          </button>
        </div>
        <button className="btn ghost" onClick={goToday}>
          Сегодня
        </button>
        <button
          className="btn primary"
          onClick={() =>
            navigate('session', { patientId: '', initialDate: nextDate })
          }
        >
          + Запись
        </button>
      </div>

      {error && <p className="error">{error}</p>}

      <div className="calendar-wrap">
        <div className="calendar" role="grid" aria-busy={loading}>
          {WEEKDAYS.map((w) => (
            <div key={w} className="cal-head">
              {w}
            </div>
          ))}
          {cells.map((cell, i) => {
            if (!cell) {
              return <div key={`blank-${i}`} className="cal-cell blank" />;
            }
            const list = byDay[cell.key] || [];
            return (
              <div
                key={cell.key}
                role="button"
                tabIndex={0}
                className={
                  'cal-cell' +
                  (cell.key === selected ? ' selected' : '') +
                  (cell.key === today ? ' today' : '') +
                  (cell.sunday ? ' sunday' : '')
                }
                onClick={() => setSelected(cell.key)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    setSelected(cell.key);
                  }
                }}
              >
                <span className="cal-num">{cell.day}</span>
                <span className="cal-events">
                  {list.slice(0, 2).map((s) => (
                    <span
                      key={s.id}
                      className="cal-chip"
                      data-status={s.status}
                    >
                      {fmtTime(s.datetime)} {names[s.patientId] || ''}
                    </span>
                  ))}
                  {list.length > 2 && (
                    <span className="more">+{list.length - 2}</span>
                  )}
                </span>
              </div>
            );
          })}
        </div>

        <div className="day-list">
          <h3>{selected ? fmtDateLong(selected) : 'Выберите день'}</h3>
          {selected && dayList.length === 0 && (
            <div className="empty">
              <strong>Свободный день</strong>
              <span>Записей нет</span>
            </div>
          )}
          <ul className="list">
            {dayList.map((s) => (
              <li key={s.id} className="row-item">
                <button
                  className="row-btn"
                  onClick={() => navigate('session', { sessionId: s.id })}
                >
                  <span className="row-title">
                    {fmtTime(s.datetime)} · {TYPE_LABEL[s.type] || 'Сеанс'}
                    <br />
                    <span className="row-sub">
                      {names[s.patientId] || 'Пациент не указан'}
                    </span>
                  </span>
                  <span className="badge" data-status={s.status}>
                    {STATUS_LABEL[s.status] || s.status}
                  </span>
                </button>
                <button
                  className="icon-btn row-del"
                  aria-label="Удалить запись"
                  title="Удалить запись"
                  onClick={() => removeSession(s.id)}
                >
                  <TrashIcon />
                </button>
              </li>
            ))}
          </ul>
          <button
            className="btn primary"
            onClick={() =>
              navigate('session', { patientId: '', initialDate: nextDate })
            }
          >
            + Добавить на {selected ? fmtDate(selected) : '—'}
          </button>
        </div>
      </div>
    </div>
  );
}
