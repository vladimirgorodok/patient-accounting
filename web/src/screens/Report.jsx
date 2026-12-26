import React, { useEffect, useState } from 'react';
import {
  listAllSessions,
  listMethods,
  listPatients,
  listPayments,
} from '../db.js';
import { usePoll } from '../usePoll.js';
import { fmtMoney, monthStats, planForSession } from '../calc.js';
import { asDate, fmtDateTime, localDateKey, monthLabel, shiftMonth } from '../util.js';

export default function Report({ navigate }) {
  const [month, setMonth] = useState(() => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  });
  const [sessions, setSessions] = useState([]);
  const [methods, setMethods] = useState([]);
  const [patients, setPatients] = useState([]);
  const [payments, setPayments] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([listAllSessions(), listMethods(), listPatients(), listPayments()])
      .then(([s, m, p, pay]) => {
        setSessions(s);
        setMethods(m);
        setPatients(p);
        setPayments(pay);
      })
      .catch((e) => setError(e.message));
  }, []);
  usePoll(() => {
    Promise.all([listAllSessions(), listMethods(), listPatients(), listPayments()])
      .then(([s, m, p, pay]) => {
        setSessions(s);
        setMethods(m);
        setPatients(p);
        setPayments(pay);
      })
      .catch(() => {});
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
  const sessionPaid = sessions.reduce((a, s) => {
    const amount = Math.round(Number(s.paymentAmount) || 0);
    if (amount <= 0) return a;
    const d = s.paymentDate || localDateKey(asDate(s.datetime));
    return d && d.slice(0, 7) === month ? a + amount : a;
  }, 0);
  const otherPaid = payments.reduce((a, p) => {
    const amount = Math.round(Number(p.amount) || 0);
    return (p.date || '').slice(0, 7) === month ? a + amount : a;
  }, 0);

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
          <span className="stat-label">Оплаты за сеансы и консультации</span>
          <span className="stat-value">{fmtMoney(sessionPaid)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">Прочие оплаты</span>
          <span className="stat-value">{fmtMoney(otherPaid)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">Всего получено</span>
          <span className="stat-value">{fmtMoney(sessionPaid + otherPaid)} ₽</span>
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
