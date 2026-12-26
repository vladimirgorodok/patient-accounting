import React, { useEffect, useState } from 'react';
import { listAllSessions, listMethods, listPatients } from '../db.js';
import { fmtMoney, monthStats, planForSession } from '../calc.js';
import { fmtDateTime, monthLabel } from '../util.js';

export default function Report({ navigate }) {
  const [month, setMonth] = useState(() => new Date().toISOString().slice(0, 7));
  const [sessions, setSessions] = useState([]);
  const [methods, setMethods] = useState([]);
  const [patients, setPatients] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([listAllSessions(), listMethods(), listPatients()])
      .then(([s, m, p]) => {
        setSessions(s);
        setMethods(m);
        setPatients(p);
      })
      .catch((e) => setError(e.message));
  }, []);

  const methodsById = Object.fromEntries(methods.map((m) => [m.id, m]));
  const names = Object.fromEntries(
    patients.map((p) => [
      p.id,
      [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' '),
    ])
  );
  const { plan, fact, debt } = monthStats(sessions, methodsById, month);

  return (
    <div>
      <div className="toolbar">
        <h2 className="title">Отчёт</h2>
        <label className="field inline">
          Месяц
          <input
            className="input"
            type="month"
            value={month}
            onChange={(e) => setMonth(e.target.value)}
          />
        </label>
      </div>
      {error && <p className="error">{error}</p>}

      <div className="stats">
        <div className="stat">
          <span className="stat-label">План</span>
          <span className="stat-value">{fmtMoney(plan)}</span>
        </div>
        <div className="stat">
          <span className="stat-label">Факт</span>
          <span className="stat-value">{fmtMoney(fact)}</span>
        </div>
        <div className="stat">
          <span className="stat-label">Долг (не отчислено)</span>
          <span className="stat-value">
            {fmtMoney(debt.reduce((a, s) => a + planForSession(s, methodsById), 0))}
          </span>
        </div>
      </div>
      <p className="muted">{monthLabel(month)}</p>

      <section className="card">
        <h3>Неперечисленные отчисления ({debt.length})</h3>
        <ul className="list">
          {debt.map((s) => (
            <li key={s.id}>
              <button
                className="row-btn"
                onClick={() => navigate('session', { sessionId: s.id })}
              >
                <span className="row-title">
                  {names[s.patientId] || '—'} · {fmtDateTime(s.datetime)} ·{' '}
                  {methodsById[s.methodId]?.title || '—'}
                </span>
                <span className="muted">
                  оплата {fmtMoney(s.paymentAmount)} · план{' '}
                  {fmtMoney(planForSession(s, methodsById))}
                </span>
              </button>
            </li>
          ))}
          {debt.length === 0 && <li className="muted">Нет</li>}
        </ul>
      </section>
    </div>
  );
}
