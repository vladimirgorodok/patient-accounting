# Patient accounting — spec

BaaS: Supabase (Auth Email/Password, таблица `public.records` (`kind` + `data jsonb`), Storage). Single user, single account.
Данные читаются периодически (poll ~2 сек, у Supabase-клиента нет snapshot-прослушивания).

## Records schema (public.records)

Строка: `id uuid, kind text, data jsonb`. `kind` — один из: `patients`, `requests`, `methods`, `sessions`, `patient_requests`, `patient_photos`.
Ключи в `data` — camelCase, поля те же, что и в старых Firestore-картах:

```
patients           lastName, firstName, middleName : string
  dob : "YYYY-MM-DD"
  address : string
  methodIds : string[]          // multi-select of methods (id)
patient_photos     url : string, sort : number
patient_requests   requestId : string            // ref into requests
  date : "YYYY-MM-DD"
  comment : string
requests           title : string
methods            title : string
  deductionRate : number        // percent, default 50
sessions           patientId : string
  type : "session" | "consultation"
  datetime : epoch millis number
  durationMin : number
  methodId : string             // required when type == "session"
  status : "planned" | "done" | "canceled"
  paymentAmount : number        // 0 = not paid
  paymentDate : "YYYY-MM-DD" | null
  deductionActual : number | null   // filled when money transferred out
  deductionPaidAt : "YYYY-MM-DD" | null
  comment : string
```

Deduction plan is NEVER stored: `plan = paymentAmount * method.deductionRate / 100`,
only for `type == "session"` (consultations have no deduction).

Report (per month M):
- Plan: sum of plan over sessions `type=session, status=done, paymentDate in M`.
- Fact: sum of deductionActual where `deductionPaidAt in M`.
- Debt: sessions `type=session, status=done, deductionActual == null` (list).

## Security rules (Supabase RLS)

Single-user demo, open access: policy `allow_all_records` (see `supabase/migrations/0001_schema.sql`).

## Screens (same for Android and web)

1. Login — email/password.
2. Patients — list + search (name) + add.
3. Patient detail — photo gallery (add from storage, tap = fullscreen swipe pager),
   edit name/dob/address, requests (dropdown of requests + date + comment),
   methods multi-select, session history (upcoming + past).
4. Calendar — month grid, marks for sessions/consultations, day list, tap = session edit, add.
5. Session edit — type, date/time, duration, method (session only), status,
   payment amount/date, plan (auto, shown read-only), deductionActual + deductionPaidAt.
6. Dictionaries — requests CRUD; methods CRUD (title + deductionRate).
7. Report — month picker; plan / fact / debt stats; unpaid list → jumps to session.

## Supabase config placeholders

- Android: `SupabaseClient.kt` — Project URL + `PASTE_ME_SUPABASE_ANON_KEY`.
- Web: `web/src/supabaseClient.js` — Project URL + `PASTE_ME_SUPABASE_ANON_KEY` (anon public key from Project Settings → API).
- Storage bucket: `photos`.
