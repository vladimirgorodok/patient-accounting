import React, { useEffect, useState } from 'react';
import { listPatients, savePatient } from '../db.js';
import { usePoll } from '../usePoll.js';
import { DateField } from '../fields.jsx';
import { fmtDate } from '../util.js';

export default function Patients({ navigate }) {
  const [patients, setPatients] = useState([]);
  const [search, setSearch] = useState('');
  const [adding, setAdding] = useState(false);
  const [form, setForm] = useState(emptyForm());
  const [error, setError] = useState('');
  const [loaded, setLoaded] = useState(false);

  function load() {
    listPatients()
      .then((list) => {
        setPatients(list);
        setLoaded(true);
      })
      .catch((e) => setError(e.message));
  }
  useEffect(load, []);
  usePoll(() => {
    listPatients()
      .then((list) => {
        setPatients(list);
        setLoaded(true);
      })
      .catch(() => {});
  }, 5000);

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

  function set(patch) {
    setForm((f) => ({ ...f, ...patch }));
  }

  return (
    <div className="content">
      <div className="toolbar">
        <h2 className="title">Пациенты</h2>
        <input
          className="input search"
          placeholder="Поиск по ФИО"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button className="btn primary" onClick={() => setAdding(!adding)}>
          {adding ? 'Отмена' : '+ Добавить пациента'}
        </button>
      </div>

      {error && <p className="error">{error}</p>}

      {adding && (
        <form className="card" onSubmit={add}>
          <h3>Новый пациент</h3>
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
              <DateField
                value={form.dob}
                onChange={(v) => set({ dob: v })}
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
          <div>
            <button className="btn primary">Сохранить</button>
          </div>
        </form>
      )}

      <div className="card">
        {shown.length > 0 ? (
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
                  <span className="muted">{fmtDate(p.dob)}</span>
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <div className="empty">
            <strong>{loaded ? 'Пациенты не найдены' : 'Загрузка…'}</strong>
            <span>
              {loaded && patients.length === 0
                ? 'Нажмите «Добавить пациента», чтобы начать'
                : 'Измените строку поиска'}
            </span>
          </div>
        )}
      </div>
    </div>
  );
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
