-- Supabase schema for patient accounting app.
-- Single generic table: kind = "patients" | "requests" | "methods" | "sessions" | "patient_requests" | "patient_photos"
-- data jsonb holds the row fields (camelCase keys).

create table if not exists public.records (
  id uuid primary key default gen_random_uuid(),
  kind text not null,
  data jsonb not null
);

alter table public.records enable row level security;

drop policy if exists "allow_all_records" on public.records;
create policy "allow_all_records" on public.records
  for all
  to anon, authenticated
  using (true)
  with check (true);

grant select, insert, update, delete on public.records to anon, authenticated;
