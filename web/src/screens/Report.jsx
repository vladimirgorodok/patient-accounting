import React, { useEffect, useState } from 'react';
import { listAllSessions, listMethods, listPatients } from '../db.js';
import { usePoll } from '../usePoll.js';
import { fmtMoney, monthStats, planForSession } from '../calc.js';
import { asDate, fmtDate, fmtDateTime, localDateKey, monthLabel, shiftMonth } from '../util.js';

export default function Report({ navigate }) {
  const [month, setMonth] = useState(() => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  });
  const [sessions, setSessions] = useState([]);
  const [methods, setMethods] = useState([]);
  const [patients, setPatients] = useState([]);
  const [error, setError] = useState('');

  function load() {
    return Promise.all([listAllSessions(), listMethods(), listPatients()]).then(
      ([s, m, p]) => {
        setSessions(s);
        setMethods(m);
        setPatients(p);
      }
    );
  }

  useEffect(() => {
    load().catch((e) => setError(e.message));
  }, []);
  usePoll(() => {
    load().catch(() => {});
  }, 4000);

  const methodsById = Object.fromEntries(methods.map((m) => [m.id, m]));
  const names = Object.fromEntries(
    patients.map((p) => [
      p.id,
      [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' '),
    ])
  );
  const { plan, fact, debt } = monthStats(sessions, methodsById, month);
  const debtSum = debt.reduce(
    (a, s) => a + planForSession(s, methodsById),
    0
  );

  const paidSessions = sessions
    .filter((s) => {
      const amount = Math.round(Number(s.paymentAmount) || 0);
      if (amount <= 0) return false;
      const d = s.paymentDate || localDateKey(asDate(s.datetime));
      return d && d.slice(0, 7) === month;
    })
    .sort(
      (a, b) =>
        (b.datetime?.getTime?.() || 0) - (a.datetime?.getTime?.() || 0)
    );
  const sessionPaid = paidSessions.reduce(
    (a, s) => a + Math.round(Number(s.paymentAmount) || 0),
    0
  );

  return (
    <div className="content">
      <div className="toolbar">
        <h2 className="title">Отчёт</h2>
        <div className="cal-top">
          <button
            className="icon-btn"
            aria-label="Предыдущий месяц"
            onClick={() => setMonth(shiftMonth(month, -1))}
          >
            ←
          </button>
          <span className="cal-month">{monthLabel(month)}</span>
          <button
            className="icon-btn"
            aria-label="Следующий месяц"
            onClick={() => setMonth(shiftMonth(month, 1))}
          >
            →
          </button>
        </div>
      </div>
      {error && <p className="error">{error}</p>}

      <div className="stats">
        <div className="stat">
          <span className="stat-label">Оплаты за месяц</span>
          <span className="stat-value">{fmtMoney(sessionPaid)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">План отчислений</span>
          <span className="stat-value">{fmtMoney(plan)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">Факт отчислений</span>
          <span className="stat-value">{fmtMoney(fact)} ₽</span>
        </div>
        <div className="stat danger">
          <span className="stat-label">Долг (не отчислено)</span>
          <span className="stat-value">{fmtMoney(debtSum)} ₽</span>
        </div>
      </div>

      <section className="card">
        <h3>Оплаты за месяц ({paidSessions.length})</h3>
        {paidSessions.length > 0 ? (
          <ul className="list">
            {paidSessions.map((s) => (
              <li key={s.id}>
                <button
                  className="row-btn"
                  onClick={() => navigate('session', { sessionId: s.id })}
                >
                  <span className="row-title">
                    {names[s.patientId] || '—'}
                    <br />
                    <span className="row-sub">
                      {s.type === 'session' ? 'Сеанс' : 'Консультация'} ·{' '}
                      {s.paymentDate
                        ? fmtDate(s.paymentDate)
                        : fmtDateTime(s.datetime)}
                    </span>
                  </span>
                  <span className="row-sub">
                    {fmtMoney(s.paymentAmount)} ₽
                  </span>
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <div className="empty">
            <strong>Оплат нет</strong>
            <span>Оплата указывается в карточке сеанса</span>
          </div>
        )}
      </section>

      <section className="card">
        <h3>Неперечисленные отчисления ({debt.length})</h3>
        {debt.length > 0 ? (
          <ul className="list">
            {debt.map((s) => (
              <li key={s.id}>
                <button
                  className="row-btn"
                  onClick={() => navigate('session', { sessionId: s.id })}
                >
                  <span className="row-title">
                    {names[s.patientId] || '—'}
                    <br />
                    <span className="row-sub">
                      {fmtDateTime(s.datetime)} ·{' '}
                      {methodsById[s.methodId]?.title || '—'}
                    </span>
                  </span>
                  <span className="row-sub">
                    оплата {fmtMoney(s.paymentAmount)} ₽ · план{' '}
                    {fmtMoney(planForSession(s, methodsById))} ₽
                  </span>
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <div className="empty">
            <strong>Всё отчислено</strong>
            <span>Задолженностей нет</span>
          </div>
        )}
      </section>
    </div>
  );
}
