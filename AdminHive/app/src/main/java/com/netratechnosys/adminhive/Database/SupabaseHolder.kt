package com.netratechnosys.eventhive.Database

import android.content.Context
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseHolder {

    lateinit var client: SupabaseClient
        private set

    fun initialize(context: Context) {
        val url = context.getString(com.netratechnosys.adminhive.R.string.supabase_url)
        val key = context.getString(com.netratechnosys.adminhive.R.string.supabase_service_role_key)

        client = createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = key
        ) {
            install(Auth)       // For authentication
            install(Postgrest)  // For database operations
            install(Storage)
            install(Realtime)   // 🔥 REQUIRED

        }

    }
}
