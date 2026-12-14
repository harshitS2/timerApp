package com.example.timerapp

import android.app.Application
import com.example.timerapp.data.AppDatabase
import com.example.timerapp.data.RepositoryProvider
import com.example.timerapp.notification.NotificationManager

class TimerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize database
        AppDatabase.getDatabase(this)
        // Initialize repository
        RepositoryProvider.getRepository(this)
        // Initialize notifications
        NotificationManager.initialize(this)
    }
}