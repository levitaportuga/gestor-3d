package com.alex.gestor3d

import android.app.Application
import com.alex.gestor3d.config.AppConfig
import com.alex.gestor3d.data.local.AppDatabase
import com.alex.gestor3d.data.local.preferences.UserPreferencesRepository
import com.alex.gestor3d.data.remote.DriveBackupService
import com.alex.gestor3d.data.remote.GoogleAuthManager
import com.alex.gestor3d.data.repository.GestorRepository
import com.google.android.gms.ads.MobileAds

class Gestor3DApp : Application() {
    lateinit var repository: GestorRepository
        private set

    override fun onCreate() {
        super.onCreate()

        if (AppConfig.mostrarAnuncios) {
            MobileAds.initialize(this)
        }

        val db = AppDatabase.getInstance(this)
        val prefs = UserPreferencesRepository(this)
        val auth = GoogleAuthManager(this)
        val drive = DriveBackupService()

        repository = GestorRepository(
            context = this,
            db = db,
            preferences = prefs,
            authManager = auth,
            driveService = drive
        )
    }
}
