import React, { useEffect, useState } from 'react';
import {
  deleteMethod,
  deleteRequest,
  listMethods,
  listRequests,
  saveMethod,
  saveRequest,
} from '../db.js';

export default function Dictionaries() {
  const [tab, setTab] = useState('methods');
  return (
    <div className="content">
      <div className="toolbar">
        <h2 className="title">Справочники</h2>
      </div>
      <div className="segmented">
        <button
          className={tab === 'methods' ? 'tab active' : 'tab'}
          onClick={() => setTab('methods')}
        >
          Методы
        </button>
        <button
          className={tab === 'requests' ? 'tab active' : 'tab'}
          onClick={() => setTab('requests')}
        >
          Запросы
        </button>
      </div>
      {tab === 'methods' ? <Methods /> : <Requests />}
    </div>
  );
}

function Requests() {
  const [items, setItems] = useState([]);
  const [title, setTitle] = useState('');
  const [editing, setEditing] = useState(null);
  const [error, setError] = useState('');

  function load() {
    listRequests().then(setItems).catch((e) => setError(e.message));
  }
  useEffect(load, []);

  async function submit(e) {
    e.preventDefault();
    setError('');
    try {
      await saveRequest(editing || null, { title: title.trim() });
      setTitle('');
      setEditing(null);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(id) {
    if (!confirm('Удалить запрос?')) return;
    try {
      await deleteRequest(id);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="card">
      <h3>Справочник запросов</h3>
      {error && <p className="error">{error}</p>}
      <form className="row-form" onSubmit={submit}>
        <input
          className="input grow"
          placeholder="Название запроса"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
        />
        <button className="btn primary">{editing ? 'Изменить' : 'Добавить'}</button>
        {editing && (
          <button
            type="button"
            className="btn ghost"
            onClick={() => {
              setEditing(null);
              setTitle('');
            }}
          >
            Отмена
          </button>
        )}
      </form>
      <ul className="list">
        {items.map((r) => (
          <li key={r.id} className="li-row">
            <span>{r.title}</span>
            <span>
              <button
                className="btn ghost small"
                onClick={() => {
                  setEditing(r.id);
                  setTitle(r.title);
                }}
              >
                Изменить
              </button>
              <button
                className="btn ghost small danger"
                onClick={() => remove(r.id)}
              >
                Удалить
              </button>
            </span>
          </li>
        ))}
        {items.length === 0 && <li className="muted">Пусто</li>}
      </ul>
    </section>
  );
}

function Methods() {
  const [items, setItems] = useState([]);
  const [title, setTitle] = useState('');
  const [rate, setRate] = useState(50);
  const [editing, setEditing] = useState(null);
  const [error, setError] = useState('');

  function load() {
    listMethods().then(setItems).catch((e) => setError(e.message));
  }
  useEffect(load, []);

  async function submit(e) {
    e.preventDefault();
    setError('');
    try {
      await saveMethod(editing || null, {
        title: title.trim(),
        deductionRate: Math.round(Number(rate) || 0),
      });
      setTitle('');
      setRate(50);
      setEditing(null);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(id) {
    if (!confirm('Удалить метод?')) return;
    try {
      await deleteMethod(id);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="card">
      <h3>Справочник методов</h3>
      {error && <p className="error">{error}</p>}
      <form className="row-form" onSubmit={submit}>
        <input
          className="input grow"
          placeholder="Название метода"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
        />
        <input
          className="input narrow"
          type="number"
          min="0"
          max="100"
          step="1"
          title="Ставка отчисления, %"
          value={rate}
          onChange={(e) => setRate(e.target.value)}
        />
        <span className="muted">%</span>
        <button className="btn primary">{editing ? 'Изменить' : 'Добавить'}</button>
        {editing && (
          <button
            type="button"
            className="btn ghost"
            onClick={() => {
              setEditing(null);
              setTitle('');
              setRate(50);
            }}
          >
            Отмена
          </button>
        )}
      </form>
      <ul className="list">
        {items.map((m) => (
          <li key={m.id} className="li-row">
            <span>{m.title}</span>
            <span className="badge">{Math.round(m.deductionRate ?? 50)}%</span>
            <span>
              <button
                className="btn ghost small"
                onClick={() => {
                  setEditing(m.id);
                  setTitle(m.title);
                  setRate(Math.round(m.deductionRate ?? 50));
                }}
              >
                Изменить
              </button>
              <button
                className="btn ghost small danger"
                onClick={() => remove(m.id)}
              >
                Удалить
              </button>
            </span>
          </li>
        ))}
        {items.length === 0 && <li className="muted">Пусто</li>}
      </ul>
    </section>
  );
}
