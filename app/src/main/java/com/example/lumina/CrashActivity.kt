package com.example.lumina

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Fallback diagnostic activity shown in an isolated `:crash` process if the main
 * process terminates due to an uncaught JVM exception.
 */
class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val stackTrace = intent.getStringExtra(EXTRA_STACK_TRACE).orEmpty()
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val gap = (12 * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(pad, pad * 2, pad, pad)
        }

        val titleView = TextView(this).apply {
            text = getString(R.string.crash_title)
            setTextColor(Color.parseColor("#FF5252"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
        }

        val subtitleView = TextView(this).apply {
            text = getString(R.string.crash_subtitle)
            setTextColor(Color.LTGRAY)
            textSize = 14f
            setPadding(0, gap / 2, 0, gap)
        }

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val copyButton = Button(this).apply {
            text = getString(R.string.crash_copy)
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Lumina Crash Log", stackTrace))
                Toast.makeText(this@CrashActivity, getString(R.string.crash_copied), Toast.LENGTH_SHORT).show()
            }
        }

        val restartButton = Button(this).apply {
            text = getString(R.string.crash_restart)
            setOnClickListener {
                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                if (launchIntent != null) {
                    startActivity(launchIntent)
                }
                finish()
            }
        }

        buttonRow.addView(copyButton)
        buttonRow.addView(restartButton)

        val logView = TextView(this).apply {
            text = stackTrace
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(0, gap, 0, pad)
        }

        val scrollView = ScrollView(this).apply {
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

        setContentView(root)
    }

    companion object {
        const val EXTRA_STACK_TRACE = "extra_stack_trace"
    }
}
