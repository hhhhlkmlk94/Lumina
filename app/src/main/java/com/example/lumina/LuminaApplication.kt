package com.example.lumina

import android.app.Application
import android.content.Context
import android.util.Log
import com.example.lumina.core.ProfileManager
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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

    private val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, throwable ->
            Log.e("LuminaApplication", "Failed to initialize default profile", throwable)
        }
    )

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        if (getProcessName() == base.packageName) {
            StartupDiagnostics.initializeOnLaunch(this)
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (getProcessName() != packageName) {
            return
        }

        if (StartupDiagnostics.hasPendingCrashReport()) {
            return
        }

        // Load SQLCipher native library
        System.loadLibrary("sqlcipher")

        // Ensure a default profile exists on application start.
        appScope.launch {
            profileManager.get().createDefaultProfileIfNeeded()
        }
    }
}
