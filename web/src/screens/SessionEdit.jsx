import React, { useEffect, useState } from 'react';
import {
  getSession,
  listMethods,
  listPatients,
  saveSession,
} from '../db.js';
import { planForSession, fmtMoney } from '../calc.js';
import { DateField, DateTimeField } from '../fields.jsx';
import { toLocalInput } from '../util.js';

const DEFAULTS = {
  patientId: '',
  type: 'session',
  datetime: '',
  durationMin: 60,
  methodId: '',
  status: 'planned',
  paymentAmount: 0,
  paymentDate: '',
  deductionActual: '',
  deductionPaidAt: '',
  comment: '',
};

export default function SessionEdit({
  sessionId,
  patientId,
  initialDate,
  navigate,
  back,
}) {
  const [form, setForm] = useState(DEFAULTS);
  const [patients, setPatients] = useState([]);
  const [methods, setMethods] = useState([]);
  const [error, setError] = useState('');
  const [loaded, setLoaded] = useState(false);

  useEffect(() => {
    Promise.all([listPatients(), listMethods()])
      .then(([p, m]) => {
        setPatients(p);
        setMethods(m);
      })
      .catch((e) => setError(e.message));
  }, []);

  useEffect(() => {
    if (!sessionId) {
      const base = initialDate ? new Date(`${initialDate}T09:00`) : new Date();
      const d = Number.isNaN(base.getTime()) ? new Date() : base;
      setForm((f) => ({
        ...f,
        patientId: patientId || '',
        datetime: toLocalInput(d),
      }));
      setLoaded(true);
      return;
    }
    getSession(sessionId)
      .then((s) => {
        if (!s) throw new Error('Запись не найдена');
        setForm({
          patientId: s.patientId || '',
          type: s.type || 'session',
          datetime: s.datetime ? toLocalInput(s.datetime) : '',
          durationMin: s.durationMin ?? 60,
          methodId: s.methodId || '',
          status: s.status || 'planned',
          paymentAmount: Math.round(Number(s.paymentAmount) || 0),
          paymentDate: s.paymentDate || '',
          deductionActual:
            s.deductionActual == null
              ? ''
              : Math.round(Number(s.deductionActual) || 0),
          deductionPaidAt: s.deductionPaidAt || '',
          comment: s.comment || '',
        });
        setLoaded(true);
      })
      .catch((e) => setError(e.message));
  }, [sessionId]);

  const methodsById = Object.fromEntries(methods.map((m) => [m.id, m]));
  const isSession = form.type === 'session';
  const plan = isSession ? planForSession(form, methodsById) : 0;

  async function save(e) {
    e.preventDefault();
    setError('');
    if (isSession && !form.methodId) {
      setError('Для сеанса укажите метод');
      return;
    }
    if (!form.datetime) {
      setError('Укажите дату и время');
      return;
    }
    try {
      await saveSession(sessionId || null, {
        patientId: form.patientId,
        type: form.type,
        datetime: new Date(form.datetime),
        durationMin: Math.round(Number(form.durationMin) || 0),
        methodId: isSession ? form.methodId : '',
        status: form.status,
        paymentAmount: Math.round(Number(form.paymentAmount) || 0),
        paymentDate: form.paymentDate || null,
        deductionActual:
          form.deductionActual === ''
            ? null
            : Math.round(Number(form.deductionActual) || 0),
        deductionPaidAt: form.deductionPaidAt || null,
        comment: form.comment || '',
      });
      back();
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove() {
    if (!confirm('Удалить запись?')) return;
    try {
      const { deleteSession } = await import('../db.js');
      await deleteSession(sessionId);
      back();
    } catch (err) {
      setError(err.message);
    }
  }

  const set = (patch) => setForm((f) => ({ ...f, ...patch }));

  return (
    <form className="card" onSubmit={save}>
      <div className="toolbar">
        <button type="button" className="btn ghost" onClick={back}>
          ← Назад
        </button>
        <h2 className="title">
          {sessionId ? 'Запись' : 'Новая запись'}
        </h2>
        {sessionId && (
          <button type="button" className="btn ghost danger" onClick={remove}>
            Удалить
          </button>
        )}
      </div>
      {error && <p className="error">{error}</p>}

      <div className="grid2">
        <label className="field">
          Пациент
          <select
            className="input"
            value={form.patientId}
            onChange={(e) => set({ patientId: e.target.value })}
            required
          >
            <option value="">— выбрать —</option>
            {patients.map((p) => (
              <option key={p.id} value={p.id}>
                {[p.lastName, p.firstName, p.middleName]
                  .filter(Boolean)
                  .join(' ')}
              </option>
            ))}
          </select>
        </label>

        <label className="field">
          Тип
          <select
            className="input"
            value={form.type}
            onChange={(e) => set({ type: e.target.value })}
          >
            <option value="session">Сеанс</option>
            <option value="consultation">Консультация</option>
          </select>
        </label>

        <label className="field">
          Дата и время
          <DateTimeField
            value={form.datetime}
            onChange={(v) => set({ datetime: v })}
            required
          />
        </label>

        <label className="field">
          Длительность, мин
          <input
            className="input"
            type="number"
            min="0"
            step="1"
            value={form.durationMin}
            onChange={(e) => set({ durationMin: e.target.value })}
          />
        </label>

        {isSession && (
          <label className="field">
            Метод
            <select
              className="input"
              value={form.methodId}
              onChange={(e) => set({ methodId: e.target.value })}
              required
            >
              <option value="">— выбрать —</option>
              {methods.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.title} ({Math.round(m.deductionRate ?? 50)}%)
                </option>
              ))}
            </select>
          </label>
        )}

        <label className="field">
          Статус
          <select
            className="input"
            value={form.status}
            onChange={(e) => set({ status: e.target.value })}
          >
            <option value="planned">Запланирован</option>
            <option value="done">Проведён</option>
            <option value="canceled">Отменён</option>
          </select>
        </label>

        <label className="field">
          Сумма оплаты, ₽
          <input
            className="input"
            type="number"
            min="0"
            step="1"
            value={form.paymentAmount}
            onChange={(e) => set({ paymentAmount: e.target.value })}
          />
        </label>

        <label className="field">
          Дата оплаты
          <DateField
            value={form.paymentDate}
            onChange={(v) => set({ paymentDate: v })}
          />
        </label>

        {isSession && (
          <label className="field">
            К отчислению (план)
            <input
              className="input"
              value={`${fmtMoney(plan)} ₽`}
              readOnly
              tabIndex={-1}
            />
          </label>
        )}

        {isSession && (
          <label className="field">
            Фактическое отчисление, ₽
            <input
              className="input"
              type="number"
              min="0"
              step="1"
              value={form.deductionActual}
              onChange={(e) => set({ deductionActual: e.target.value })}
              placeholder="пусто = не перечислено"
            />
          </label>
        )}

        {isSession && (
          <label className="field">
            Дата перечисления
            <DateField
              value={form.deductionPaidAt}
              onChange={(v) => set({ deductionPaidAt: v })}
            />
          </label>
        )}
      </div>

      <label className="field">
        Комментарий
        <textarea
          className="input"
          rows="2"
          value={form.comment}
          onChange={(e) => set({ comment: e.target.value })}
        />
      </label>

      <div className="toolbar">
        <button className="btn primary" disabled={!loaded}>
          Сохранить
        </button>
      </div>
    </form>
  );
}
