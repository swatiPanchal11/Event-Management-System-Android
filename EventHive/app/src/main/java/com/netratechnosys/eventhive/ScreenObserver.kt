package com.netratechnosys.eventhive

import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent


class ScreenObserver : DefaultLifecycleObserver {
    @OnLifecycleEvent(Lifecycle.Event.ON_RESUME)
    fun onForeground() {
        // Called automatically when screen resumes
        Log.d("LIFECYCLE", "Screen is active")
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    fun onBackground() {
        Log.d("LIFECYCLE", "Screen is paused")
    }
}