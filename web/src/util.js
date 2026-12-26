const pad = (n) => String(n).padStart(2, '0');

export function localDateKey(d) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export function todayISO() {
  return localDateKey(new Date());
}

export function currentMonth() {
  return todayISO().slice(0, 7);
}

export function monthLabel(month /* "YYYY-MM" */) {
  const [y, m] = month.split('-').map(Number);
  const name = new Date(y, m - 1, 1).toLocaleString('ru-RU', { month: 'long' });
  return name.charAt(0).toUpperCase() + name.slice(1) + ' ' + y;
}

export function shiftMonth(month, delta) {
  const [y, m] = month.split('-').map(Number);
  const d = new Date(y, m - 1 + delta, 1);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`;
}

export function toLocalInput(d) {
  const dt = d instanceof Date ? d : new Date(d);
  return `${dt.getFullYear()}-${pad(dt.getMonth() + 1)}-${pad(dt.getDate())}T${pad(dt.getHours())}:${pad(dt.getMinutes())}`;
}

export function dateToInput(d) {
  const dt = d instanceof Date ? d : new Date(d);
  return localDateKey(dt);
}

export function dayOfMonth(dateStr /* "YYYY-MM-DD" */) {
  return Number(dateStr?.slice(8, 10));
}

/** Safely turn Date | millis | ISO string into a valid Date (or null). */
export function asDate(value) {
  if (!value) return null;
  if (value instanceof Date) return Number.isNaN(value.getTime()) ? null : value;
  if (typeof value === 'number') {
    const d = new Date(value);
    return Number.isNaN(d.getTime()) ? null : d;
  }
  if (typeof value === 'string') {
    const s = value.trim();
    if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
      const [y, m, d] = s.split('-').map(Number);
      const dt = new Date(y, m - 1, d);
      return Number.isNaN(dt.getTime()) ? null : dt;
    }
    const dt = new Date(s);
    return Number.isNaN(dt.getTime()) ? null : dt;
  }
  return null;
}

/** "HH:mm" for a session datetime value. */
export function fmtTime(value) {
  const d = asDate(value);
  if (!d) return '';
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** "YYYY-MM-DD" | Date | millis → "ДД.ММ.ГГГГ" */
export function fmtDate(value) {
  if (!value) return '';
  if (typeof value === 'string') {
    const iso = /^(\d{4})-(\d{2})-(\d{2})/.exec(value);
    if (iso) return `${iso[3]}.${iso[2]}.${iso[1]}`;
    const ru = /^(\d{2})\.(\d{2})\.(\d{4})$/.exec(value.trim());
    if (ru) return value.trim();
    const dt = new Date(value);
    return Number.isNaN(dt.getTime()) ? value : dateObjRu(dt);
  }
  const dt = value instanceof Date ? value : new Date(value);
  return Number.isNaN(dt.getTime()) ? '' : dateObjRu(dt);
}

function dateObjRu(dt) {
  return `${pad(dt.getDate())}.${pad(dt.getMonth() + 1)}.${dt.getFullYear()}`;
}

/** Date | millis | "YYYY-MM-DDTHH:mm" → "ДД.ММ.ГГГГ ЧЧ:ММ" */
export function fmtDateTime(value) {
  if (!value) return '';
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return fmtDate(value);
  }
  const dt = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(dt.getTime())) return typeof value === 'string' ? fmtDate(value) : '';
  return `${dateObjRu(dt)} ${pad(dt.getHours())}:${pad(dt.getMinutes())}`;
}

/** "YYYY-MM-DD" → "26.12.2026, суббота" */
export function fmtDateLong(iso) {
  const [y, m, d] = String(iso).split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  const wd = dt.toLocaleDateString('ru-RU', { weekday: 'long' });
  return `${fmtDate(iso)}, ${wd}`;
}

// ---- DD.MM.YYYY text input masks/parsers ----

export function maskDateRu(raw) {
  const d = String(raw).replace(/\D/g, '').slice(0, 8);
  let out = d.slice(0, 2);
  if (d.length > 2) out += '.' + d.slice(2, 4);
  if (d.length > 4) out += '.' + d.slice(4, 8);
  return out;
}

export function parseDateRu(text) {
  const m = /^(\d{2})\.(\d{2})\.(\d{4})$/.exec(String(text).trim());
  if (!m) return '';
  const dd = Number(m[1]);
  const mm = Number(m[2]);
  const yyyy = Number(m[3]);
  const dt = new Date(yyyy, mm - 1, dd);
  if (
    dt.getFullYear() !== yyyy ||
    dt.getMonth() !== mm - 1 ||
    dt.getDate() !== dd
  ) {
    return '';
  }
  return `${yyyy}-${pad(mm)}-${pad(dd)}`;
}

export function maskDateTimeRu(raw) {
  const d = String(raw).replace(/\D/g, '').slice(0, 12);
  let out = maskDateRu(d.slice(0, 8));
  if (d.length > 8) out += ' ' + d.slice(8, 10);
  if (d.length > 10) out += ':' + d.slice(10, 12);
  return out;
}

/** "ДД.ММ.ГГГГ ЧЧ:ММ" → "YYYY-MM-DDTHH:mm" (local datetime-local value) */
export function parseDateTimeRu(text) {
  const m = /^(\d{2})\.(\d{2})\.(\d{4}) (\d{2}):(\d{2})$/.exec(String(text).trim());
  if (!m) return '';
  const iso = parseDateRu(`${m[1]}.${m[2]}.${m[3]}`);
  if (!iso) return '';
  const hh = Number(m[4]);
  const mi = Number(m[5]);
  if (hh > 23 || mi > 59) return '';
  return `${iso}T${pad(hh)}:${pad(mi)}`;
}

export const STATUS_LABEL = {
  planned: 'Запланирован',
  done: 'Проведён',
  canceled: 'Отменён',
};

export const TYPE_LABEL = {
  session: 'Сеанс',
  consultation: 'Консультация',
};
