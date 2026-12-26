import { createClient } from '@supabase/supabase-js';

// Supabase project URL (Project Settings → API). Replace the anon key placeholder
// with your project's anon public key.
export const supabase = createClient(
  'https://kfwgnxrgoutixyqkpjpm.supabase.co',
  'PASTE_ME_SUPABASE_ANON_KEY'
);
