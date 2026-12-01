package com.example.lumina

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Fallback diagnostic activity shown if an uncaught JVM exception occurs after startup.
 */
class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stackTrace = intent.getStringExtra(EXTRA_STACK_TRACE).orEmpty()
        CrashReportView.show(this, stackTrace)
    }

    companion object {
        const val EXTRA_STACK_TRACE = "extra_stack_trace"
    }
}

/**
 * Shared pure-framework crash view renderer so [MainActivity] can display a previous
 * crash report directly in-place without relying on starting another activity/process.
 */
object CrashReportView {
    fun show(activity: Activity, stackTrace: String) {
        activity.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val density = activity.resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val gap = (12 * density).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(pad, pad * 2, pad, pad)
        }

        val titleView = TextView(activity).apply {
            text = activity.getString(R.string.crash_title)
            setTextColor(Color.parseColor("#FF5252"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
        }

        val subtitleView = TextView(activity).apply {
            text = activity.getString(R.string.crash_subtitle)
            setTextColor(Color.LTGRAY)
            textSize = 14f
            setPadding(0, gap / 2, 0, gap)
        }

        val buttonRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val copyButton = Button(activity).apply {
            text = activity.getString(R.string.crash_copy)
            setOnClickListener {
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Lumina Crash Log", stackTrace).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        description.extras = PersistableBundle().apply {
                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                        }
                    }
                }
                cm.setPrimaryClip(clip)
                Toast.makeText(activity, activity.getString(R.string.crash_copied), Toast.LENGTH_SHORT).show()
            }
        }

        val restartButton = Button(activity).apply {
            text = activity.getString(R.string.crash_restart)
            setOnClickListener {
                val launchIntent = activity.packageManager.getLaunchIntentForPackage(activity.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                if (launchIntent != null) {
                    activity.startActivity(launchIntent)
                }
                activity.finish()
            }
        }

        buttonRow.addView(copyButton)
        buttonRow.addView(restartButton)

        val logView = TextView(activity).apply {
            text = stackTrace
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(0, gap, 0, pad)
        }

        val scrollView = ScrollView(activity).apply {
            addView(logView)
        }

        root.addView(titleView)
        root.addView(subtitleView)
        root.addView(buttonRow)
        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        activity.setContentView(root)
    }
}
