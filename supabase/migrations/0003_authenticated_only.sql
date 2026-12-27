-- Recommended for multi-user access: close anonymous access to public.records.
-- Every user still shares the same database, but only signed-in accounts can read/write.
-- Run in Supabase SQL editor once (after 0001_schema.sql). Both apps always sign in first.

drop policy if exists "allow_all_records" on public.records;
drop policy if exists "records_authenticated_all" on public.records;

create policy "records_authenticated_all" on public.records
  for all
  to authenticated
  using (true)
  with check (true);

grant select, insert, update, delete on public.records to authenticated;
revoke all on public.records from anon;
