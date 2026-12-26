# Contract: Firebase → Supabase migration

Reference for agents rewriting the Android and web clients. Read before touching code.

## 1. Schema

Run `supabase/migrations/0001_schema.sql` in the Supabase SQL editor (or via `supabase db push`).

Table: `public.records (id uuid pk default gen_random_uuid(), kind text, data jsonb)`.

Kinds and their `data` fields (camelCase keys, unchanged from the old Firestore maps):

- `patients`: lastName, firstName, middleName, dob, address, methodIds (list of id strings)
- `requests`: title
- `methods`: title, deductionRate (number)
- `sessions`: patientId, type, datetime (epoch millis number), durationMin, methodId, status, paymentAmount, paymentDate (string "YYYY-MM-DD" | null), deductionActual (number | null), deductionPaidAt (string | null), comment
- `patient_requests`: requestId, date, comment
- `patient_photos`: url, sort (number)

Paths used by the app (unchanged): `patients`, `requests`, `methods`, `sessions`, `patients/{id}`, `patients/{id}/photos`, `patients/{id}/requests`, `sessions/{id}`.

## 2. Models (package com.mypractice.patients.data, file Models.kt)

`Session.datetime` becomes a `Long` (epoch millis). `Session.parseDateTime(s: String): Long` parses "yyyy-MM-dd HH:mm" to millis; `Session.now(): Long`. `dateStr()`/`timeStr()` use `java.time.Instant.ofEpochMilli(datetime)`.

parse functions keep signature `(id: String, m: Map<String, Any?>) -> T`; read datetime from `(m["datetime"] as? Number)?.toLong()`.

## 3. Android data layer (replace Firestore.kt)

Keep the same call surface so screens change minimally:

- `object Db { fun newId(collectionPath: String): String; fun set(path: String, data: Map<String, Any?>); fun delete(path: String) }`
  - `newId("patients")` → uuid; `set("patients/{id}", data)`; `delete("patients/{id}")`.
- `@Composable fun <T> useList(path: String, parse: (String, Map<String, Any?>) -> T): List<T>`
- `@Composable fun <T> useDoc(path: String, parse: (String, Map<String, Any?>) -> T): T?`

Implementation notes (supabase-kt):
- Create the client in a `SupabaseClient.kt` in the same package using `createSupabaseClient(supabaseUrl, supabaseKey)` with `install(Auth)`, `install(Postgrest)`, `install(Storage)`. URL and key: read from `PASTE_ME` placeholders in that file (user will paste real values).
- Query pattern: `supabase.from("records").select("id,data") { filter { eq("kind", kind) } }` (check https://supabase.com/docs/reference/kotlin/using-filters). Result: `PostgrestResult`; its `.data` is a JSON string: an array of `{id, data}` objects. Parse with kotlinx.serialization Json into `List<Pair<String, Map<String, Any?>>>`.
- For a doc: also `eq("id", id)`.
- `useList`/`useDoc` must re-fetch periodically (poll every ~2s) since supabase-kt does not push snapshots; keep previous items while refetching.
- Storage bucket: `photos`. Upload: `supabase.storage.from("photos").from(path).upload(bytes)` (check https://supabase.com/docs/reference/kotlin/storage-from-upload); public URL: `supabase.storage.from("photos").from(path).getPublicUrl()`.

## 4. Web data layer

Replace `web/src/db.js` Firestore imports with `@supabase/supabase-js`:
- client init in `web/src/supabaseClient.js` (createClient with PASTE placeholders for SUPABASE_URL, SUPABASE_ANON_KEY; export `supabase`).
- Queries: `const { data } = await supabase.from('records').select('id,data').eq('kind', 'patients')`; each row: `{ id, data }`; spread `...row.data` to get fields.
- Keep the same exported function names (listPatients, getPatient, savePatient, listPhotos, addPhoto, listPatientRequests, addPatientRequest, listRequests, saveRequest, deleteRequest, listMethods, saveMethod, deleteMethod, listSessionsByMonth, listSessionsByPatient, listAllSessions, getSession, saveSession).
- Auth: `supabase.auth.signInWithPassword({ email, password })` in the login screen.
- Storage upload: `const { data } = await supabase.storage.from('photos').from(path).upload(file); const { data } = await supabase.storage.from('photos').from(path).getPublicUrl();`

## 5. Dependency changes

Android (`android/app/build.gradle.kts`, root `build.gradle.kts`):
- Remove `com.google.gms.google-services` plugin and all `com.google.firebase:*` dependencies.
- Add: kotlin("plugin.serialization") (root), `implementation(platform("io.github.jan-tennert.supabase:bom:<version>"))`, modules: `io.github.jan-tennert.supabase:auth-kt`, `io.github.jan-tennert.supabase:postgrest-kt`, `io.github.jan-tennert.supabase:storage-kt`, `io.ktor:ktor-client-android:<version>`.
- Delete `android/app/google-services.json`.

Web (`web/package.json`): remove `firebase`, add `@supabase/supabase-js`.

## 6. Auth changes

- `LoginScreen.kt` / web login: sign in via supabase auth (email+password), listen to auth state changes (android: `supabase.auth.onAuthStateChange` or check `supabase.auth.currentUser`; web: `supabase.auth.onAuthStateChange`).
- MainActivity Root: use the supabase client session instead of FirebaseAuth.

## 7. Out of scope

Do not redesign the UI. Screens keep their layout; only data access, login, and photo upload change.
