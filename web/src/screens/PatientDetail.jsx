import React, { useEffect, useRef, useState } from 'react';
import { supabase } from '../supabaseClient.js';
import {
  addPatientRequest,
  addPhoto,
  deletePayment,
  deleteSession,
  getPatient,
  listMethods,
  listPatientRequests,
  listPatients,
  listPaymentsByPatient,
  listPhotos,
  listRequests,
  listSessionsByPatient,
  savePatient,
} from '../db.js';
import { usePoll } from '../usePoll.js';
import { TrashIcon } from '../icons.jsx';
import { fmtDate, fmtDateTime, todayISO } from '../util.js';
import { DateField } from '../fields.jsx';

export default function PatientDetail({ id, navigate, back }) {
  const [patient, setPatient] = useState(null);
  const [photos, setPhotos] = useState([]);
  const [requests, setRequests] = useState([]); // dictionary
  const [patientRequests, setPatientRequests] = useState([]);
  const [methods, setMethods] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [payments, setPayments] = useState([]);
  const [patientNames, setPatientNames] = useState({});
  const [error, setError] = useState('');

  // overlay pager
  const [openAt, setOpenAt] = useState(null);

  // photo upload state
  const [uploading, setUploading] = useState(false);
  const fileRef = useRef(null);

  // requests add form
  const [reqForm, setReqForm] = useState({
    requestId: '',
    date: todayISO(),
    comment: '',
  });

  function loadAll() {
    Promise.all([
      getPatient(id),
      listPhotos(id),
      listRequests(),
      listPatientRequests(id),
      listMethods(),
      listSessionsByPatient(id),
      listPatients(),
      listPaymentsByPatient(id),
    ])
      .then(([p, ph, dict, preq, meth, sess, allPatients, pay]) => {
        setPatient(p);
        setPhotos(ph);
        setRequests(dict);
        setPatientRequests(preq);
        setMethods(meth);
        setSessions(sess);
        setPayments(pay);
        setPatientNames(
          Object.fromEntries(
            allPatients.map((x) => [x.id, fullName(x)])
          )
        );
      })
      .catch((e) => setError(e.message));
  }

  useEffect(loadAll, [id]);

  // Sessions can be added/edited in the APK while this screen stays open.
  usePoll(() => {
    listSessionsByPatient(id)
      .then(setSessions)
      .catch(() => {});
  }, 3000);
  usePoll(() => {
    listPaymentsByPatient(id)
      .then(setPayments)
      .catch(() => {});
  }, 4000);

  async function removePayment(paymentId) {
    if (!confirm('Удалить оплату?')) return;
    setError('');
    try {
      await deletePayment(paymentId);
      setPayments((prev) => prev.filter((p) => p.id !== paymentId));
    } catch (e) {
      setError(e.message);
    }
  }

  async function removeSession(sessionId) {
    if (!confirm('Удалить запись?')) return;
    setError('');
    try {
      await deleteSession(sessionId);
      setSessions((prev) => prev.filter((s) => s.id !== sessionId));
    } catch (e) {
      setError(e.message);
    }
  }

  useEffect(() => {
    if (openAt === null) return;
    const onKey = (e) => {
      if (e.key === 'Escape') setOpenAt(null);
      if (e.key === 'ArrowLeft') setOpenAt((i) => Math.max(0, i - 1));
      if (e.key === 'ArrowRight')
        setOpenAt((i) => Math.min(photos.length - 1, i + 1));
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [openAt, photos.length]);

  if (!patient) {
    return <p className="muted">{error || 'Загрузка…'}</p>;
  }

  const methodsById = Object.fromEntries(methods.map((m) => [m.id, m]));
  const now = Date.now();
  const upcoming = sessions
    .filter((s) => s.datetime && s.datetime.getTime() >= now)
    .sort((a, b) => a.datetime - b.datetime);
  const past = sessions.filter(
    (s) => s.datetime && s.datetime.getTime() < now
  );

  async function addNewPhoto(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    setError('');
    setUploading(true);
    try {
      const path = `patients/${id}/photos/${Date.now()}-${file.name}`;
      const { error: upErr } = await supabase.storage
        .from('photos')
        .upload(path, file);
      if (upErr) throw upErr;
      const { data: pub } = supabase.storage.from('photos').getPublicUrl(path);
      const url = pub.publicUrl;
      await addPhoto(id, { url, sort: (photos.at(-1)?.sort || 0) + 1 });
      const ph = await listPhotos(id);
      setPhotos(ph);
    } catch (err) {
      setError(
        'Не удалось загрузить фото: ' + (err?.message || 'Storage не подключён')
      );
    } finally {
      setUploading(false);
      if (fileRef.current) fileRef.current.value = '';
    }
  }

  async function saveFields(e) {
    e.preventDefault();
    setError('');
    try {
      await savePatient(id, {
        lastName: patient.lastName || '',
        firstName: patient.firstName || '',
        middleName: patient.middleName || '',
        dob: patient.dob || '',
        address: patient.address || '',
        methodIds: patient.methodIds || [],
      });
      const p = await getPatient(id);
      setPatient(p);
    } catch (err) {
      setError(err.message);
    }
  }

  async function addRequest(e) {
    e.preventDefault();
    if (!reqForm.requestId) return;
    setError('');
    try {
      await addPatientRequest(id, reqForm);
      setReqForm({ requestId: '', date: todayISO(), comment: '' });
      setPatientRequests(await listPatientRequests(id));
    } catch (err) {
      setError(err.message);
    }
  }

  function toggleMethod(methodId) {
    const cur = patient.methodIds || [];
    const next = cur.includes(methodId)
      ? cur.filter((x) => x !== methodId)
      : [...cur, methodId];
    setPatient({ ...patient, methodIds: next });
    savePatient(id, { methodIds: next }).catch((err) => setError(err.message));
  }

  return (
    <div>
      <div className="toolbar">
        <button className="btn ghost" onClick={back}>
          ← Назад
        </button>
        <h2 className="title">{fullName(patient)}</h2>
        <button
          className="btn primary"
          onClick={() => navigate('session', { patientId: id })}
        >
          + Сеанс
        </button>
      </div>
      {error && <p className="error">{error}</p>}

      <section className="card">
        <h3>Фото</h3>
        <div className="gallery">
          {photos.map((p, i) => (
            <img
              key={p.id}
              src={p.url}
              alt=""
              className="thumb"
              onClick={() => setOpenAt(i)}
            />
          ))}
          <label className="thumb add">
            <b>{uploading ? '…' : '+'}</b>
            {uploading ? 'Загрузка' : 'Фото'}
            <input
              ref={fileRef}
              type="file"
              accept="image/*"
              hidden
              onChange={addNewPhoto}
            />
          </label>
        </div>
      </section>

      <form className="card" onSubmit={saveFields}>
        <h3>Карточка</h3>
        <div className="grid2">
          <label className="field">
            Фамилия
            <input
              className="input"
              value={patient.lastName || ''}
              onChange={(e) => setPatient({ ...patient, lastName: e.target.value })}
            />
          </label>
          <label className="field">
            Имя
            <input
              className="input"
              value={patient.firstName || ''}
              onChange={(e) => setPatient({ ...patient, firstName: e.target.value })}
            />
          </label>
          <label className="field">
            Отчество
            <input
              className="input"
              value={patient.middleName || ''}
              onChange={(e) =>
                setPatient({ ...patient, middleName: e.target.value })
              }
            />
          </label>
          <label className="field">
            Дата рождения
            <DateField
              value={patient.dob || ''}
              onChange={(v) => setPatient({ ...patient, dob: v })}
            />
          </label>
        </div>
        <label className="field">
          Адрес
          <input
            className="input"
            value={patient.address || ''}
            onChange={(e) => setPatient({ ...patient, address: e.target.value })}
          />
        </label>
        <button className="btn primary">Сохранить</button>
      </form>

      <section className="card">
        <h3>Запросы</h3>
        <form className="row-form" onSubmit={addRequest}>
          <select
            className="input"
            value={reqForm.requestId}
            onChange={(e) => setReqForm({ ...reqForm, requestId: e.target.value })}
            required
          >
            <option value="">— выбрать запрос —</option>
            {requests.map((r) => (
              <option key={r.id} value={r.id}>
                {r.title}
              </option>
            ))}
          </select>
          <DateField
            value={reqForm.date}
            onChange={(v) => setReqForm({ ...reqForm, date: v })}
          />
          <input
            className="input grow"
            placeholder="Комментарий"
            value={reqForm.comment}
            onChange={(e) => setReqForm({ ...reqForm, comment: e.target.value })}
          />
          <button className="btn primary">Добавить</button>
        </form>
        <ul className="list">
          {patientRequests.map((pr) => (
            <li key={pr.id} className="li-row">
              <span>{requests.find((r) => r.id === pr.requestId)?.title || '—'}</span>
              <span className="muted">{fmtDate(pr.date)}</span>
              <span className="muted">{pr.comment}</span>
            </li>
          ))}
        </ul>
      </section>

      <section className="card">
        <h3>Методы</h3>
        <div className="checks">
          {methods.map((m) => (
            <label key={m.id} className="check">
              <input
                type="checkbox"
                checked={(patient.methodIds || []).includes(m.id)}
                onChange={() => toggleMethod(m.id)}
              />
              {m.title}{' '}
              <span className="muted">({m.deductionRate ?? 50}%)</span>
            </label>
          ))}
          {methods.length === 0 && (
            <span className="muted">Справочник методов пуст</span>
          )}
        </div>
      </section>

      <section className="card">
        <h3>Оплаты</h3>
        {payments.length === 0 ? (
          <span className="muted">Отдельных оплат нет</span>
        ) : (
          <ul className="list">
            {payments.map((p) => (
              <li key={p.id} className="row-item">
                <div className="row-btn" style={{ cursor: 'default' }}>
                  <span className="row-title">
                    {fmtDate(p.date)} · {p.comment || 'Оплата'}
                  </span>
                  <span className="pay-amount">
                    {Math.round(Number(p.amount) || 0).toLocaleString('ru-RU')} ₽
                  </span>
                </div>
                <button
                  className="icon-btn row-del"
                  aria-label="Удалить оплату"
                  title="Удалить оплату"
                  onClick={() => removePayment(p.id)}
                >
                  <TrashIcon />
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="card">
        <h3>История сеансов</h3>
        <h4 className="sub">Предстоящие</h4>
        <ul className="list">
          {upcoming.map((s) => (
            <SessionRow
              key={s.id}
              s={s}
              navigate={navigate}
              names={patientNames}
              onDelete={removeSession}
            />
          ))}
          {upcoming.length === 0 && <li className="muted">Нет</li>}
        </ul>
        <h4 className="sub">Прошедшие</h4>
        <ul className="list">
          {past.map((s) => (
            <SessionRow
              key={s.id}
              s={s}
              navigate={navigate}
              names={patientNames}
              onDelete={removeSession}
            />
          ))}
          {past.length === 0 && <li className="muted">Нет</li>}
        </ul>
      </section>

      {openAt !== null && photos.length > 0 && (
        <div className="overlay" onClick={() => setOpenAt(null)}>
          <div className="pager" onClick={(e) => e.stopPropagation()}>
            <button
              className="btn ghost light"
              onClick={() => setOpenAt(Math.max(0, openAt - 1))}
              disabled={openAt === 0}
            >
              ←
            </button>
            <img src={photos[openAt].url} alt="" className="pager-img" />
            <button
              className="btn ghost light"
              onClick={() => setOpenAt(Math.min(photos.length - 1, openAt + 1))}
              disabled={openAt === photos.length - 1}
            >
              →
            </button>
            <button
              className="btn ghost light close"
              onClick={() => setOpenAt(null)}
            >
              ✕
            </button>
            <div className="pager-counter">
              {openAt + 1} / {photos.length}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function SessionRow({ s, navigate, names, onDelete }) {
  return (
    <li className="row-item">
      <button
        className="row-btn"
        onClick={() => navigate('session', { sessionId: s.id })}
      >
        <span className="row-title">
          {s.type === 'session' ? 'Сеанс' : 'Консультация'} ·{' '}
          {names[s.patientId] || '—'} · {fmtDateTime(s.datetime)}
        </span>
        <span className="badge" data-status={s.status}>
          {STATUS_LABEL[s.status] || s.status}
        </span>
      </button>
      {onDelete && (
        <button
          className="icon-btn row-del"
          aria-label="Удалить запись"
          title="Удалить запись"
          onClick={() => onDelete(s.id)}
        >
          <TrashIcon />
        </button>
      )}
    </li>
  );
}

export const STATUS_LABEL = {
  planned: 'запланирован',
  done: 'проведён',
  canceled: 'отменён',
};

function fullName(p) {
  return [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' ');
}
