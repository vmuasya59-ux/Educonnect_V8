package com.educonnect.v8

import android.app.Application
import com.educonnect.v8.data.AppDatabase

class EduConnectApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    override fun onCreate() {
        super.onCreate()
        // Room seeding is handled on first database creation.
        // Sync monitoring starts when SyncManager is instantiated.
    }
}
