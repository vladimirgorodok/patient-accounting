-- Storage policies for the public "photos" bucket.
-- Run AFTER creating the bucket "photos" (Storage → New bucket → Public).
-- Public read; upload/update/delete only for signed-in users.

drop policy if exists "photos_read" on storage.objects;
create policy "photos_read" on storage.objects
  for select
  to anon, authenticated
  using (bucket_id = 'photos');

drop policy if exists "photos_insert" on storage.objects;
create policy "photos_insert" on storage.objects
  for insert
  to authenticated
  with check (bucket_id = 'photos');

drop policy if exists "photos_update" on storage.objects;
create policy "photos_update" on storage.objects
  for update
  to authenticated
  using (bucket_id = 'photos')
  with check (bucket_id = 'photos');

drop policy if exists "photos_delete" on storage.objects;
create policy "photos_delete" on storage.objects
  for delete
  to authenticated
  using (bucket_id = 'photos');
