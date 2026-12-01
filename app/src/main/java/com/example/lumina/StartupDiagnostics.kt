package com.example.lumina

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.io.File

internal class StartupStateStore(private val dir: File) {
    private val crashFile = File(dir, "last_crash.txt")

    @Volatile
    private var pendingCrashReport: String? = null

    fun consumePreviousCrash(): String? {
        val prevCrash = runCatching { if (crashFile.exists()) crashFile.readText() else null }.getOrNull()
        runCatching { crashFile.delete() }
        pendingCrashReport = prevCrash?.takeIf { it.isNotBlank() }
        return pendingCrashReport
    }

    fun writeCrash(report: String) {
        runCatching { crashFile.writeText(report) }
    }

    fun hasPendingCrashReport(): Boolean = pendingCrashReport != null

    fun consumePendingCrashReport(): String? {
        val report = pendingCrashReport
        pendingCrashReport = null
        return report
    }
}

/**
 * Persists uncaught JVM exceptions so startup crashes can be surfaced in-place
 * on next launch without adb, without false positives from background preloads.
 */
object StartupDiagnostics {
    @Volatile
    private var initialized = false

    @Volatile
    private var store: StartupStateStore? = null

    fun initializeOnLaunch(context: Context) {
        if (initialized) return
        initialized = true
        val appContext = context.applicationContext ?: context
        val stateStore = StartupStateStore(appContext.filesDir).also { store = it }
        stateStore.consumePreviousCrash()
        installUncaughtHandler(appContext, stateStore)
    }

    private val URL_REDACTION_REGEX = Regex(
        """(?:https?|ftp|file)://[^\s)\]>'"]+|about:[^\s)\]>'"]+""",
        RegexOption.IGNORE_CASE
    )

    internal fun sanitizeCrashReport(raw: String): String {
        return URL_REDACTION_REGEX.replace(raw, "[REDACTED_URL]")
    }

    private fun installUncaughtHandler(appContext: Context, stateStore: StartupStateStore) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val rawReport = buildString {
                appendLine("Device: ${Build.BRAND} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
                appendLine("Thread: ${thread.name}")
                appendLine()
                append(Log.getStackTraceString(throwable))
            }
            val report = sanitizeCrashReport(rawReport).take(16384)

            stateStore.writeCrash(report)
            runCatching {
                val intent = Intent(appContext, CrashActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(CrashActivity.EXTRA_STACK_TRACE, report)
                }
                appContext.startActivity(intent)
                Thread.sleep(250)
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    fun hasPendingCrashReport(): Boolean = store?.hasPendingCrashReport() == true

    fun consumePendingCrashReport(): String? = store?.consumePendingCrashReport()
}
