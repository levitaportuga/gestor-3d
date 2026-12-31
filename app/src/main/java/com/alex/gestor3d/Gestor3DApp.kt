package com.alex.gestor3d

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.alex.gestor3d.config.AppConfig
import com.alex.gestor3d.data.local.AppDatabase
import com.alex.gestor3d.data.local.preferences.UserPreferencesRepository
import com.alex.gestor3d.data.remote.DriveBackupService
import com.alex.gestor3d.data.remote.GoogleAuthManager
import com.alex.gestor3d.data.repository.GestorRepository
import com.google.android.gms.ads.MobileAds
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class Gestor3DApp : Application() {
    lateinit var repository: GestorRepository
        private set

    override fun onCreate() {
        super.onCreate()

        // Evita reinicializar dependências pesadas no processo isolado de exibição de crash
        if (isCrashProcess()) return

        installUncaughtExceptionHandler()

        if (AppConfig.mostrarAnuncios) {
            MobileAds.initialize(this)
        }

        val db = AppDatabase.getInstance(this)
        val prefs = UserPreferencesRepository(this)
        val auth = GoogleAuthManager(this)
        val drive = DriveBackupService()
        val networkMonitor = com.alex.gestor3d.util.NetworkMonitor(this)

        repository = GestorRepository(
            context = this,
            db = db,
            preferences = prefs,
            authManager = auth,
            driveService = drive,
            networkMonitor = networkMonitor
        )
    }

    private fun isCrashProcess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName().endsWith(":crash")
        } else {
            false
        }
    }

    private fun installUncaughtExceptionHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                val pw = PrintWriter(sw)
                pw.println("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                pw.println("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL}")
                pw.println("Thread: ${thread.name}")
                pw.println("----------------------------------------")
                throwable.printStackTrace(pw)
                pw.flush()
                val trace = sw.toString()

                getSharedPreferences(CrashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(CrashActivity.KEY_LAST_CRASH, trace)
                    .commit()

                val intent = Intent(this, CrashActivity::class.java).apply {
                    putExtra(CrashActivity.EXTRA_STACK_TRACE, trace)
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                }
                startActivity(intent)

                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (_: Throwable) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
