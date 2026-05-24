package com.netratechnosys.adminhive

import android.app.Application
import com.netratechnosys.eventhive.Database.SupabaseHolder

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SupabaseHolder.initialize(this) // Initialize Supabase client once
    }
}
