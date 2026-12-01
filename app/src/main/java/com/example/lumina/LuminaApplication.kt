package com.example.lumina

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import com.example.lumina.core.ProfileManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.sqlcipher.database.SQLiteDatabase
import javax.inject.Inject
import kotlin.system.exitProcess

/**
 * The main [Application] class for the Lumina project.
 *
 * This class is annotated with [HiltAndroidApp] to trigger Hilt's code generation,
 * which is necessary for dependency injection throughout the application.
 */
@HiltAndroidApp
class LuminaApplication : Application() {

    @Inject
    lateinit var profileManager: ProfileManager

    override fun onCreate() {
        super.onCreate()
        if (getProcessName() != packageName) {
            return
        }

        installCrashHandler()

        // Initialize SQLCipher libraries
        SQLiteDatabase.loadLibs(this)

        // Ensure a default profile exists on application start.
        CoroutineScope(Dispatchers.Main).launch {
            profileManager.createDefaultProfileIfNeeded()
        }
    }

    private fun installCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = buildString {
                    append("Device: ").append(Build.BRAND).append(' ').append(Build.MODEL)
                        .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
                    append("Thread: ").append(thread.name).append("\n\n")
                    append(Log.getStackTraceString(throwable))
                }.take(16384)

                val crashIntent = Intent(this, CrashActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(CrashActivity.EXTRA_STACK_TRACE, report)
                }
                startActivity(crashIntent)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (_: Throwable) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
