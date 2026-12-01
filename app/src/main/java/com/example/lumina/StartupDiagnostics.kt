package com.example.lumina

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.io.File

internal class StartupStateStore(private val dir: File) {
    private val stageFile = File(dir, "startup_stage.txt")
    private val crashFile = File(dir, "last_crash.txt")

    @Volatile
    private var pendingCrashReport: String? = null

    fun consumePreviousAndStart(stageText: String): Boolean {
        val prevCrash = runCatching { if (crashFile.exists()) crashFile.readText() else null }.getOrNull()
        val prevStage = runCatching { if (stageFile.exists()) stageFile.readText() else null }.getOrNull()

        runCatching { crashFile.delete() }
        runCatching { stageFile.delete() }

        pendingCrashReport = when {
            !prevCrash.isNullOrBlank() -> prevCrash
            !prevStage.isNullOrBlank() ->
                "上一次启动在界面就绪前异常终止（可能为原生库崩溃或早期进程中止）。\n\n最后记录的启动阶段：\n$prevStage"
            else -> null
        }

        if (pendingCrashReport == null) {
            writeStage(stageText)
            return true
        }
        return false
    }

    fun writeStage(stageText: String) {
        runCatching { stageFile.writeText(stageText) }
    }

    fun readStage(): String? = runCatching {
        if (stageFile.exists()) stageFile.readText() else null
    }.getOrNull()

    fun clearStage() {
        runCatching { stageFile.delete() }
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
 * Persists startup stage breadcrumbs and uncaught JVM exceptions so startup crashes
 * (including native aborts on next launch) can be surfaced on-screen without adb.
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
        stateStore.consumePreviousAndStart(formatStage("attachBaseContext"))
        installUncaughtHandler(appContext, stateStore)
    }

    private fun installUncaughtHandler(appContext: Context, stateStore: StartupStateStore) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stage = stateStore.readStage()
            val report = buildString {
                appendLine("Device: ${Build.BRAND} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
                if (stage != null) appendLine("Last stage: $stage")
                appendLine("Thread: ${thread.name}")
                appendLine()
                append(Log.getStackTraceString(throwable))
            }.take(16384)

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

    fun markStage(context: Context, stage: String) {
        val targetStore = store ?: StartupStateStore((context.applicationContext ?: context).filesDir).also { store = it }
        targetStore.writeStage(formatStage(stage))
    }

    fun clearStage(context: Context) {
        val targetStore = store ?: StartupStateStore((context.applicationContext ?: context).filesDir)
        targetStore.clearStage()
    }

    fun hasPendingCrashReport(): Boolean = store?.hasPendingCrashReport() == true

    fun consumePendingCrashReport(): String? = store?.consumePendingCrashReport()

    private fun formatStage(stage: String): String =
        "$stage\nSDK=${Build.VERSION.SDK_INT}, Device=${Build.BRAND} ${Build.MODEL}"
}
