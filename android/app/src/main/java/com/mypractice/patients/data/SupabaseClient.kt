package com.mypractice.patients.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

// Supabase dashboard → Project Settings → API: Project URL and anon public key.
const val SUPABASE_URL = "https://kfwgnxrgoutixyqkpjpm.supabase.co"
const val SUPABASE_ANON_KEY = "sb_publishable_GFF_bkVfdXHjBSVsARcO3g_gn3a-B3w"

val supabase: SupabaseClient by lazy {
    createSupabaseClient(SUPABASE_URL, SUPABASE_ANON_KEY) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }
}
