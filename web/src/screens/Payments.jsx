import React, { useEffect, useMemo, useState } from 'react';
import {
  deletePayment,
  getSession,
  listAllSessions,
  listPayments,
  listPatients,
  savePayment,
  saveSession,
} from '../db.js';
import { fmtMoney } from '../calc.js';
import { usePoll } from '../usePoll.js';
import { PencilIcon, TrashIcon } from '../icons.jsx';
import { DateField } from '../fields.jsx';
import {
  asDate,
  currentMonth,
  fmtDate,
  fmtDateTime,
  localDateKey,
  monthLabel,
  shiftMonth,
  todayISO,
} from '../util.js';

function paymentDateOf(session) {
  if (session.paymentDate) return session.paymentDate;
  const d = asDate(session.datetime);
  return d ? localDateKey(d) : '';
}

const EMPTY_FORM = {
  patientId: '',
  date: todayISO(),
  amount: '',
  comment: '',
  sessionId: '',
};

export default function Payments({ navigate }) {
  const [month, setMonth] = useState(currentMonth);
  const [sessions, setSessions] = useState([]);
  const [payments, setPayments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [error, setError] = useState('');
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [showForm, setShowForm] = useState(false);

  function loadAll() {
    return Promise.all([listAllSessions(), listPayments(), listPatients()]).then(
      ([s, p, pt]) => {
        setSessions(s);
        setPayments(p);
        setPatients(pt);
      }
    );
  }

  useEffect(() => {
    loadAll().catch((e) => setError(e.message));
  }, []);

  usePoll(() => {
    loadAll().catch(() => {});
  }, 4000);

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

  const rows = useMemo(() => {
    const list = [];
    for (const s of sessions) {
      const amount = Math.round(Number(s.paymentAmount) || 0);
      const date = paymentDateOf(s);
      if (amount <= 0 || !date || date.slice(0, 7) !== month) continue;
      const dt = asDate(s.datetime);
      list.push({
        key: 's:' + s.id,
        kind: 'session',
        sessionId: s.id,
        date,
        sortTime: dt ? dt.getTime() : 0,
        patientId: s.patientId,
        amount,
        label: s.type === 'session' ? 'Сеанс' : 'Консультация',
        sub: [dt ? fmtDateTime(dt) : '', s.comment].filter(Boolean).join(' · '),
      });
    }
    for (const p of payments) {
      if (!p.date || p.date.slice(0, 7) !== month) continue;
      list.push({
        key: 'p:' + p.id,
        kind: 'payment',
        paymentId: p.id,
        date: p.date,
        sortTime: new Date(p.date + 'T00:00:00').getTime(),
        patientId: p.patientId,
        amount: Math.round(Number(p.amount) || 0),
        label: 'Оплата',
        sub: p.comment || '',
        payment: p,
      });
    }
    list.sort((a, b) => b.date.localeCompare(a.date) || b.sortTime - a.sortTime);
    return list;
  }, [sessions, payments, month]);

  const totals = useMemo(() => {
    let sessionsSum = 0;
    let consultSum = 0;
    let otherSum = 0;
    for (const r of rows) {
      if (r.kind === 'payment') otherSum += r.amount;
      else if (r.label === 'Сеанс') sessionsSum += r.amount;
      else consultSum += r.amount;
    }
    return {
      sessionsSum,
      consultSum,
      otherSum,
      total: sessionsSum + consultSum + otherSum,
    };
  }, [rows]);

  const unpaidSessions = useMemo(() => {
    if (!form.patientId) return [];
    return sessions
      .filter(
        (s) =>
          s.patientId === form.patientId &&
          Math.round(Number(s.paymentAmount) || 0) <= 0
      )
      .sort((a, b) => (asDate(b.datetime)?.getTime() || 0) - (asDate(a.datetime)?.getTime() || 0));
  }, [sessions, form.patientId]);

  function openAdd() {
    setEditingId(null);
    setForm({ ...EMPTY_FORM, date: todayISO() });
    setError('');
    setShowForm(true);
  }

  function openEdit(p) {
    setEditingId(p.id);
    setForm({
      patientId: p.patientId || '',
      date: p.date || todayISO(),
      amount: String(Math.round(Number(p.amount) || 0)),
      comment: p.comment || '',
      sessionId: '',
    });
    setError('');
    setShowForm(true);
  }

  function closeForm() {
    setShowForm(false);
    setEditingId(null);
    setForm(EMPTY_FORM);
  }

  async function submit(e) {
    e.preventDefault();
    setError('');
    const amount = Math.round(Number(form.amount) || 0);
    if (!form.patientId) {
      setError('Выберите пациента');
      return;
    }
    if (amount <= 0) {
      setError('Укажите сумму оплаты');
      return;
    }
    if (!form.date) {
      setError('Укажите дату оплаты');
      return;
    }
    try {
      if (editingId) {
        await savePayment(editingId, {
          patientId: form.patientId,
          date: form.date,
          amount,
          comment: form.comment.trim(),
        });
      } else if (form.sessionId) {
        const s = await getSession(form.sessionId);
        if (!s) throw new Error('Сеанс не найден');
        await saveSession(s.id, {
          paymentAmount: amount,
          paymentDate: form.date,
        });
      } else {
        await savePayment(null, {
          patientId: form.patientId,
          date: form.date,
          amount,
          comment: form.comment.trim(),
        });
      }
      closeForm();
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function removePayment(id) {
    if (!confirm('Удалить оплату?')) return;
    setError('');
    try {
      await deletePayment(id);
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="content">
      <div className="toolbar">
        <h2 className="title">Оплаты</h2>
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
        <button className="btn ghost" onClick={() => setMonth(currentMonth())}>
          Текущий месяц
        </button>
        <button className="btn primary" onClick={openAdd}>
          + Оплата
        </button>
      </div>

      {error && <p className="error">{error}</p>}

      <div className="stats">
        <div className="stat">
          <span className="stat-label">За сеансы</span>
          <span className="stat-value">{fmtMoney(totals.sessionsSum)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">За консультации</span>
          <span className="stat-value">{fmtMoney(totals.consultSum)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">Прочие оплаты</span>
          <span className="stat-value">{fmtMoney(totals.otherSum)} ₽</span>
        </div>
        <div className="stat">
          <span className="stat-label">Итого получено</span>
          <span className="stat-value">{fmtMoney(totals.total)} ₽</span>
        </div>
      </div>

      {showForm && (
        <form className="card" onSubmit={submit}>
          <h3>{editingId ? 'Изменить оплату' : 'Новая оплата'}</h3>
          <div className="grid2">
            <label className="field">
              Пациент
              <select
                className="input"
                value={form.patientId}
                onChange={(e) =>
                  setForm({ ...form, patientId: e.target.value, sessionId: '' })
                }
                required
              >
                <option value="">— выбрать —</option>
                {patients.map((p) => (
                  <option key={p.id} value={p.id}>
                    {names[p.id]}
                  </option>
                ))}
              </select>
            </label>
            <label className="field">
              Дата оплаты
              <DateField
                value={form.date}
                onChange={(v) => setForm({ ...form, date: v })}
                required
              />
            </label>
            <label className="field">
              Сумма, ₽
              <input
                className="input"
                type="number"
                min="0"
                step="1"
                value={form.amount}
                onChange={(e) => setForm({ ...form, amount: e.target.value })}
                required
              />
            </label>
            {!editingId && (
              <label className="field">
                За какой сеанс?
                <select
                  className="input"
                  value={form.sessionId}
                  onChange={(e) =>
                    setForm({ ...form, sessionId: e.target.value })
                  }
                >
                  <option value="">— без привязки (предоплата / прочее) —</option>
                  {unpaidSessions.map((s) => (
                    <option key={s.id} value={s.id}>
                      {fmtDateTime(s.datetime)} ·{' '}
                      {s.type === 'session' ? 'сеанс' : 'консультация'}
                    </option>
                  ))}
                </select>
              </label>
            )}
          </div>
          <label className="field">
            Комментарий
            <input
              className="input"
              value={form.comment}
              onChange={(e) => setForm({ ...form, comment: e.target.value })}
              placeholder="Например: оплата за курс / перевод"
            />
          </label>
          <div className="toolbar" style={{ marginTop: 10 }}>
            <button className="btn primary">Сохранить</button>
            <button type="button" className="btn ghost" onClick={closeForm}>
              Отмена
            </button>
          </div>
        </form>
      )}

      <section className="card">
        <h3>Оплаты за {monthLabel(month).toLowerCase()}</h3>
        {rows.length === 0 ? (
          <div className="empty">
            <strong>Оплат нет</strong>
            <span>Нажмите «+ Оплата», чтобы добавить поступление</span>
          </div>
        ) : (
          <ul className="list">
            {rows.map((r) => (
              <li key={r.key} className="row-item">
                <button
                  className="row-btn"
                  onClick={() =>
                    r.kind === 'session'
                      ? navigate('session', { sessionId: r.sessionId })
                      : openEdit(r.payment)
                  }
                >
                  <span className="row-title">
                    {fmtDate(r.date)} · {names[r.patientId] || 'Пациент не указан'}
                    <br />
                    <span className="row-sub">
                      {r.label}
                      {r.sub ? ' · ' + r.sub : ''}
                    </span>
                  </span>
                  <span className="pay-amount">{fmtMoney(r.amount)} ₽</span>
                </button>
                {r.kind === 'payment' ? (
                  <>
                    <button
                      className="icon-btn"
                      aria-label="Изменить оплату"
                      title="Изменить оплату"
                      onClick={() => openEdit(r.payment)}
                    >
                      <PencilIcon />
                    </button>
                    <button
                      className="icon-btn row-del"
                      aria-label="Удалить оплату"
                      title="Удалить оплату"
                      onClick={() => removePayment(r.paymentId)}
                    >
                      <TrashIcon />
                    </button>
                  </>
                ) : (
                  <button
                    className="icon-btn"
                    aria-label="Открыть сеанс"
                    title="Открыть сеанс"
                    onClick={() => navigate('session', { sessionId: r.sessionId })}
                  >
                    <PencilIcon />
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
