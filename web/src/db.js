// Thin data layer: one function per collection/query, screens stay thin.
// Supabase: single `records` table (kind, data jsonb); rows are { id, data }.
import { supabase } from './supabaseClient.js';

const toRow = (row) => ({ id: row.id, ...row.data });

function rows(list) {
  return (list || []).map(toRow);
}

async function listKind(kind) {
  const { data, error } = await supabase
    .from('records')
    .select('id,data')
    .eq('kind', kind);
  if (error) throw error;
  return rows(data);
}

async function insert(kind, data) {
  const { data: row, error } = await supabase
    .from('records')
    .insert({ kind, data })
    .select()
    .single();
  if (error) throw error;
  return row.id;
}

async function update(id, data) {
  const { error } = await supabase
    .from('records')
    .update({ data })
    .eq('id', id);
  if (error) throw error;
  return id;
}

async function remove(id) {
  const { error } = await supabase.from('records').delete().eq('id', id);
  if (error) throw error;
}

async function getById(kind, id) {
  const { data, error } = await supabase
    .from('records')
    .select('id,data')
    .eq('kind', kind)
    .eq('id', id)
    .maybeSingle();
  if (error) throw error;
  return data ? toRow(data) : null;
}

// ---- patients ----
export async function listPatients() {
  const list = await listKind('patients');
  list.sort((a, b) => (a.lastName || '').localeCompare(b.lastName || '', 'ru'));
  return list;
}

export async function getPatient(id) {
  return getById('patients', id);
}

export async function savePatient(id, data) {
  if (id) {
    const cur = await getPatient(id);
    const merged = { ...(cur || {}), ...data };
    delete merged.id;
    await update(id, merged);
    return id;
  }
  return insert('patients', data);
}

// ---- photos ----
export async function listPhotos(patientId) {
  const list = (await listKind('patient_photos')).filter(
    (p) => p.patientId === patientId
  );
  list.sort((a, b) => (a.sort || 0) - (b.sort || 0));
  return list;
}

export async function addPhoto(patientId, { url, sort }) {
  return insert('patient_photos', { patientId, url, sort });
}

// ---- patient requests ----
export async function listPatientRequests(patientId) {
  const list = (await listKind('patient_requests')).filter(
    (r) => r.patientId === patientId
  );
  list.sort((a, b) => String(b.date || '').localeCompare(String(a.date || '')));
  return list;
}

export async function addPatientRequest(patientId, data) {
  return insert('patient_requests', { patientId, ...data });
}

// ---- requests dictionary ----
export async function listRequests() {
  const list = await listKind('requests');
  list.sort((a, b) => (a.title || '').localeCompare(b.title || '', 'ru'));
  return list;
}

export async function saveRequest(id, data) {
  if (id) {
    const cur = (await listKind('requests')).find((r) => r.id === id);
    const merged = { ...(cur || {}), ...data };
    delete merged.id;
    await update(id, merged);
    return id;
  }
  return insert('requests', data);
}

export async function deleteRequest(id) {
  await remove(id);
}

// ---- methods dictionary ----
export async function listMethods() {
  const list = await listKind('methods');
  list.sort((a, b) => (a.title || '').localeCompare(b.title || '', 'ru'));
  return list;
}

export async function saveMethod(id, data) {
  if (id) {
    const cur = (await listKind('methods')).find((m) => m.id === id);
    const merged = { ...(cur || {}), ...data };
    delete merged.id;
    await update(id, merged);
    return id;
  }
  return insert('methods', data);
}

export async function deleteMethod(id) {
  await remove(id);
}

// ---- standalone payments (not tied to a session: prepayment, package, other) ----
export async function listPayments() {
  const list = await listKind('payments');
  list.sort((a, b) => String(b.date || '').localeCompare(String(a.date || '')));
  return list;
}

export async function listPaymentsByPatient(patientId) {
  return (await listPayments()).filter((p) => p.patientId === patientId);
}

export async function savePayment(id, data) {
  if (id) {
    const cur = (await listKind('payments')).find((p) => p.id === id);
    const merged = { ...(cur || {}), ...data };
    delete merged.id;
    await update(id, merged);
    return id;
  }
  return insert('payments', data);
}

export async function deletePayment(id) {
  await remove(id);
}

// ---- sessions (datetime stored as epoch millis, returned as Date) ----
function toSession(row) {
  // Callers pass already-flattened rows (listKind/getById apply toRow once).
  const d = Number(row.datetime);
  return {
    ...row,
    datetime: Number.isFinite(d) ? new Date(d) : row.datetime,
  };
}

async function listAllSessionsRaw() {
  const list = await listKind('sessions');
  list.sort((a, b) => Number(a.datetime || 0) - Number(b.datetime || 0));
  return list;
}

export async function listSessionsByMonth(month /* "YYYY-MM" */) {
  const [y, m] = month.split('-').map(Number);
  const start = new Date(y, m - 1, 1).getTime();
  const end = new Date(y, m, 1).getTime();
  const list = (await listAllSessionsRaw()).filter((s) => {
    const t = Number(s.datetime);
    return t >= start && t < end;
  });
  return list.map(toSession);
}

export async function listSessionsByPatient(patientId) {
  const list = (await listAllSessionsRaw())
    .filter((s) => s.patientId === patientId)
    .sort((a, b) => Number(b.datetime || 0) - Number(a.datetime || 0));
  return list.map(toSession);
}

export async function listAllSessions() {
  return (await listAllSessionsRaw()).map(toSession);
}

export async function getSession(id) {
  const row = await getById('sessions', id);
  return row ? toSession(row) : null;
}

export async function deleteSession(id) {
  await remove(id);
}

export async function saveSession(id, data) {
  const payload = { ...data };
  if (payload.datetime instanceof Date) {
    payload.datetime = payload.datetime.getTime();
  }
  if (id) {
    const cur = await getById('sessions', id);
    const merged = { ...(cur || {}), ...payload };
    delete merged.id;
    await update(id, merged);
    return id;
  }
  return insert('sessions', payload);
}
