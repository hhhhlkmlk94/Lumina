package com.example.lumina

import android.app.Application
import android.content.Context
import com.example.lumina.core.ProfileManager
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.sqlcipher.database.SQLiteDatabase
import javax.inject.Inject

/**
 * The main [Application] class for the Lumina project.
 *
 * This class is annotated with [HiltAndroidApp] to trigger Hilt's code generation,
 * which is necessary for dependency injection throughout the application.
 */
@HiltAndroidApp
class LuminaApplication : Application() {

    @Inject
    lateinit var profileManager: Lazy<ProfileManager>

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        if (getProcessName() == base.packageName) {
            StartupDiagnostics.installUncaughtHandler(this)
            if (!StartupDiagnostics.hasPendingCrashReport(this)) {
                StartupDiagnostics.markStage(this, "attachBaseContext")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (getProcessName() != packageName) {
            return
        }

        StartupDiagnostics.installUncaughtHandler(this)
        if (StartupDiagnostics.hasPendingCrashReport(this)) {
            return
        }
        StartupDiagnostics.markStage(this, "app_onCreate_before_loadLibs")

        // Initialize SQLCipher libraries
        SQLiteDatabase.loadLibs(this)
        StartupDiagnostics.markStage(this, "app_onCreate_after_loadLibs")

        // Ensure a default profile exists on application start.
        CoroutineScope(Dispatchers.Main).launch {
            StartupDiagnostics.markStage(this@LuminaApplication, "app_createDefaultProfile_start")
            profileManager.get().createDefaultProfileIfNeeded()
        }
    }
}
