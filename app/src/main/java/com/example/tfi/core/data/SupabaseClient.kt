package com.example.tfi.core.data

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.functions.Functions

/**
 * Singleton que inicializa y expone el cliente de Supabase para toda la aplicación.
 * Usa PostgREST para las queries, Auth para autenticación y Storage para archivos.
 */
object SupabaseClient {

    private const val SUPABASE_URL = "https://yribuxzgggvnfaeghesv.supabase.co"
    private const val SUPABASE_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InlyaWJ1eHpnZ2d2bmZhZWdoZXN2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODgyMDQ4NDQsImV4cCI6MjEwMzc4MDg0NH0.MCHc94edANX7rapMhPWdgiTBnQVx1nOFGyEP2Nk1o6M"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Postgrest)
        install(Auth)
        install(Storage)
        install(Functions)
    }
}
