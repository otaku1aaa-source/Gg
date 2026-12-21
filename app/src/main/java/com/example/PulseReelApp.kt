package com.example

import android.app.Application
import com.example.data.MediaRepository
import com.example.data.SettingsStore
import com.example.data.db.PulseReelDatabase

class PulseReelApp : Application() {
    lateinit var database: PulseReelDatabase
        private set
    lateinit var repository: MediaRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = PulseReelDatabase.getInstance(this)
        repository = MediaRepository(this, database)
        settingsStore = SettingsStore(this)
    }
}
