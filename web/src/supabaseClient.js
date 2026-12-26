import { createClient } from '@supabase/supabase-js';

// Supabase project URL (Project Settings → API). Replace the anon key placeholder
// with your project's anon public key.
export const supabase = createClient(
  'https://kfwgnxrgoutixyqkpjpm.supabase.co',
  'sb_publishable_GFF_bkVfdXHjBSVsARcO3g_gn3a-B3w'
);
