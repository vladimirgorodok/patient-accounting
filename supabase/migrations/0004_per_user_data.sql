-- OPTIONAL: isolated data per user (each specialist sees only own patients/sessions).
-- Steps:
--   1. Run 0003_authenticated_only.sql first (or just run this file).
--   2. Replace <FIRST_USER_UID> with the UID of the account that owns the existing data
--      (Supabase Dashboard → Authentication → Users → copy UUID of that user).
--   3. Run this file in Supabase SQL editor.
-- The app needs no changes: inserted rows get owner = auth.uid() automatically,
-- and Row Level Security filters selects/updates/deletes to the signed-in user.
-- Note: the "photos" bucket stays publicly readable (images are shown by URL).

alter table public.records
  add column if not exists owner uuid default auth.uid() references auth.users(id);

update public.records set owner = '<FIRST_USER_UID>'::uuid where owner is null;

alter table public.records alter column owner set default auth.uid();
alter table public.records alter column owner set not null;

drop policy if exists "allow_all_records" on public.records;
drop policy if exists "records_authenticated_all" on public.records;
drop policy if exists "records_owner_all" on public.records;

create policy "records_owner_all" on public.records
  for all
  to authenticated
  using (owner = auth.uid())
  with check (owner = auth.uid());

grant select, insert, update, delete on public.records to authenticated;
revoke all on public.records from anon;
