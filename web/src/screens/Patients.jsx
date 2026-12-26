import React, { useEffect, useState } from 'react';
import { listPatients, savePatient } from '../db.js';

export default function Patients({ navigate }) {
  const [patients, setPatients] = useState([]);
  const [search, setSearch] = useState('');
  const [adding, setAdding] = useState(false);
  const [form, setForm] = useState(emptyForm());
  const [error, setError] = useState('');

  function load() {
    listPatients()
      .then(setPatients)
      .catch((e) => setError(e.message));
  }
  useEffect(load, []);

  const q = search.trim().toLowerCase();
  const shown = patients.filter((p) =>
    `${p.lastName || ''} ${p.firstName || ''} ${p.middleName || ''}`
      .toLowerCase()
      .includes(q)
  );

  async function add(e) {
    e.preventDefault();
    setError('');
    try {
      const id = await savePatient(null, form);
      setAdding(false);
      setForm(emptyForm());
      navigate('patient', { id });
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div>
      <div className="toolbar">
        <input
          className="input search"
          placeholder="Поиск по ФИО"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button className="btn primary" onClick={() => setAdding(!adding)}>
          {adding ? 'Отмена' : 'Добавить пациента'}
        </button>
      </div>

      {error && <p className="error">{error}</p>}

      {adding && (
        <form className="card" onSubmit={add}>
          <div className="grid2">
            <label className="field">
              Фамилия
              <input
                className="input"
                value={form.lastName}
                onChange={(e) => set({ lastName: e.target.value })}
                required
              />
            </label>
            <label className="field">
              Имя
              <input
                className="input"
                value={form.firstName}
                onChange={(e) => set({ firstName: e.target.value })}
                required
              />
            </label>
            <label className="field">
              Отчество
              <input
                className="input"
                value={form.middleName}
                onChange={(e) => set({ middleName: e.target.value })}
              />
            </label>
            <label className="field">
              Дата рождения
              <input
                className="input"
                type="date"
                value={form.dob}
                onChange={(e) => set({ dob: e.target.value })}
              />
            </label>
          </div>
          <label className="field">
            Адрес
            <input
              className="input"
              value={form.address}
              onChange={(e) => set({ address: e.target.value })}
            />
          </label>
          <button className="btn primary">Сохранить</button>
        </form>
      )}

      <ul className="list">
        {shown.map((p) => (
          <li key={p.id}>
            <button
              className="row-btn"
              onClick={() => navigate('patient', { id: p.id })}
            >
              <span className="row-title">
                {[p.lastName, p.firstName, p.middleName]
                  .filter(Boolean)
                  .join(' ')}
              </span>
              <span className="muted">{p.dob || ''}</span>
            </button>
          </li>
        ))}
        {shown.length === 0 && (
          <li className="muted">Пациенты не найдены</li>
        )}
      </ul>
    </div>
  );

  function set(patch) {
    setForm((f) => ({ ...f, ...patch }));
  }
}

function emptyForm() {
  return {
    lastName: '',
    firstName: '',
    middleName: '',
    dob: '',
    address: '',
  };
}
