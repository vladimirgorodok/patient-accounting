// Thin data layer: one function per collection/query, screens stay thin.
import { db } from './firebase.js';
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  where,
} from 'firebase/firestore';

// ---- patients ----
export async function listPatients() {
  const snap = await getDocs(collection(db, 'patients'));
  const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
  list.sort((a, b) => (a.lastName || '').localeCompare(b.lastName || '', 'ru'));
  return list;
}

export async function getPatient(id) {
  const snap = await getDoc(doc(db, 'patients', id));
  return snap.exists() ? { id: snap.id, ...snap.data() } : null;
}

export async function savePatient(id, data) {
  if (id) {
    await setDoc(doc(db, 'patients', id), data, { merge: true });
    return id;
  }
  const ref = await addDoc(collection(db, 'patients'), {
    ...data,
    createdAt: serverTimestamp(),
  });
  return ref.id;
}

// ---- photos (subcollection) ----
export async function listPhotos(patientId) {
  const snap = await getDocs(
    query(collection(db, 'patients', patientId, 'photos'), orderBy('sort'))
  );
  return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
}

export async function addPhoto(patientId, { url, sort }) {
  const ref = await addDoc(collection(db, 'patients', patientId, 'photos'), {
    url,
    sort,
    createdAt: serverTimestamp(),
  });
  return ref.id;
}

// ---- patient requests (subcollection) ----
export async function listPatientRequests(patientId) {
  const snap = await getDocs(
    query(collection(db, 'patients', patientId, 'requests'), orderBy('date', 'desc'))
  );
  return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
}

export async function addPatientRequest(patientId, data) {
  const ref = await addDoc(
    collection(db, 'patients', patientId, 'requests'),
    data
  );
  return ref.id;
}

// ---- requests dictionary ----
export async function listRequests() {
  const snap = await getDocs(
    query(collection(db, 'requests'), orderBy('title'))
  );
  return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
}

export async function saveRequest(id, data) {
  if (id) {
    await updateDoc(doc(db, 'requests', id), data);
    return id;
  }
  const ref = await addDoc(collection(db, 'requests'), data);
  return ref.id;
}

export async function deleteRequest(id) {
  await deleteDoc(doc(db, 'requests', id));
}

// ---- methods dictionary ----
export async function listMethods() {
  const snap = await getDocs(
    query(collection(db, 'methods'), orderBy('title'))
  );
  return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
}

export async function saveMethod(id, data) {
  if (id) {
    await updateDoc(doc(db, 'methods', id), data);
    return id;
  }
  const ref = await addDoc(collection(db, 'methods'), data);
  return ref.id;
}

export async function deleteMethod(id) {
  await deleteDoc(doc(db, 'methods', id));
}

// ---- sessions ----
function toSession(snap) {
  const d = snap.data();
  return {
    id: snap.id,
    ...d,
    datetime: d.datetime?.toDate ? d.datetime.toDate() : d.datetime,
  };
}

export async function listSessionsByMonth(month /* "YYYY-MM" */) {
  const [y, m] = month.split('-').map(Number);
  const start = new Date(y, m - 1, 1);
  const end = new Date(y, m, 1);
  const snap = await getDocs(
    query(
      collection(db, 'sessions'),
      where('datetime', '>=', Timestamp.fromDate(start)),
      where('datetime', '<', Timestamp.fromDate(end)),
      orderBy('datetime')
    )
  );
  return snap.docs.map(toSession);
}

export async function listSessionsByPatient(patientId) {
  const snap = await getDocs(
    query(
      collection(db, 'sessions'),
      where('patientId', '==', patientId),
      orderBy('datetime', 'desc')
    )
  );
  return snap.docs.map(toSession);
}

export async function listAllSessions() {
  const snap = await getDocs(collection(db, 'sessions'));
  return snap.docs.map(toSession);
}

export async function getSession(id) {
  const snap = await getDoc(doc(db, 'sessions', id));
  return snap.exists() ? toSession(snap) : null;
}

export async function saveSession(id, data) {
  const payload = { ...data };
  if (payload.datetime instanceof Date) {
    payload.datetime = Timestamp.fromDate(payload.datetime);
  }
  if (id) {
    await updateDoc(doc(db, 'sessions', id), payload);
    return id;
  }
  const ref = await addDoc(collection(db, 'sessions'), payload);
  return ref.id;
}
