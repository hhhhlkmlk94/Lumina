package com.example.lumina

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Persists startup stage breadcrumbs and uncaught JVM exceptions so startup crashes
 * (including native aborts on next launch) can be surfaced on-screen without adb.
 */
object StartupDiagnostics {
    private const val STAGE_FILE = "startup_stage.txt"
    private const val CRASH_FILE = "last_crash.txt"

    @Volatile
    private var installed = false

    fun installUncaughtHandler(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext ?: context
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stage = readStage(appContext)
            val report = buildString {
                appendLine("Device: ${Build.BRAND} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
                if (stage != null) appendLine("Last stage: $stage")
                appendLine("Thread: ${thread.name}")
                appendLine()
                append(Log.getStackTraceString(throwable))
            }.take(16384)

            runCatching { File(appContext.filesDir, CRASH_FILE).writeText(report) }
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
        runCatching {
            File(context.filesDir, STAGE_FILE).writeText(
                "$stage\nSDK=${Build.VERSION.SDK_INT}, Device=${Build.BRAND} ${Build.MODEL}"
            )
        }
    }

    fun clearStage(context: Context) {
        runCatching { File(context.filesDir, STAGE_FILE).delete() }
    }

    fun hasPendingCrashReport(context: Context): Boolean {
        val crashFile = File(context.filesDir, CRASH_FILE)
        val stageFile = File(context.filesDir, STAGE_FILE)
        return runCatching {
            (crashFile.exists() && crashFile.length() > 0L) ||
                (stageFile.exists() && stageFile.length() > 0L)
        }.getOrDefault(false)
    }

    fun consumePendingCrashReport(context: Context): String? {
        val crashFile = File(context.filesDir, CRASH_FILE)
        val stageFile = File(context.filesDir, STAGE_FILE)
        val crashText = runCatching { if (crashFile.exists()) crashFile.readText() else null }.getOrNull()
        val stageText = runCatching { if (stageFile.exists()) stageFile.readText() else null }.getOrNull()
        runCatching { crashFile.delete() }
        runCatching { stageFile.delete() }

        if (!crashText.isNullOrBlank()) return crashText
        if (!stageText.isNullOrBlank()) {
            return "上一次启动在界面就绪前异常终止（可能为原生库崩溃或早期进程中止）。\n\n最后记录的启动阶段：\n$stageText"
        }
        return null
    }

    private fun readStage(context: Context): String? = runCatching {
        val file = File(context.filesDir, STAGE_FILE)
        if (file.exists()) file.readText() else null
    }.getOrNull()
}
