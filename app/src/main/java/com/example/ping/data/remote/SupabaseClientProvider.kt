package com.example.ping.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseClientProvider {
    @Volatile
    private var instance: SupabaseClient? = null

    fun getOrNull(): SupabaseClient? {
        if (!SupabaseConfig.isConfigured) return null
        return instance ?: synchronized(this) {
            instance ?: createSupabaseClient(
                supabaseUrl = SupabaseConfig.url,
                supabaseKey = SupabaseConfig.anonKey
            ) {
                install(Auth)
                install(Postgrest)
                install(Realtime)
                install(Storage)
            }.also { instance = it }
        }
    }
}
