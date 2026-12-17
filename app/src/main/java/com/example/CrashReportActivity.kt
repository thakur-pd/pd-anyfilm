package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Fallback pure-Android activity displaying uncaught startup or runtime errors
 * so older Android TV / API 21-22 devices never exit silently without diagnostics.
 */
class CrashReportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val trace = intent?.getStringExtra(EXTRA_STACK_TRACE)
            ?: "Unknown error occurred on startup."

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0D0D11"))
            setPadding(36, 36, 36, 36)
        }

        val titleView = TextView(this).apply {
            text = "Pd AnyFilm — Crash Diagnostic"
            setTextColor(Color.parseColor("#FF4D4F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(Typeface.DEFAULT_BOLD)
        }

        val subtitleView = TextView(this).apply {
            text = "Please take a photo of this screen and share it with PD Bhai:"
            setTextColor(Color.parseColor("#CCCCCC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, 8, 0, 16)
        }

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#16161C"))
            setPadding(20, 20, 20, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val traceView = TextView(this).apply {
            text = trace
            setTextColor(Color.parseColor("#FFB4B4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scrollView.addView(traceView)

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, 20, 0, 0)
        }

        val restartBtn = Button(this).apply {
            text = "Restart App"
            setOnClickListener {
                val restartIntent = packageManager.getLaunchIntentForPackage(packageName)
                if (restartIntent != null) {
                    restartIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    startActivity(restartIntent)
                }
                finish()
            }
        }

        val closeBtn = Button(this).apply {
            text = "Close"
            setOnClickListener { finish() }
        }

        buttonRow.addView(restartBtn)
        buttonRow.addView(closeBtn)

        root.addView(titleView)
        root.addView(subtitleView)
        root.addView(scrollView)
        root.addView(buttonRow)

        setContentView(root)
    }

    companion object {
        const val EXTRA_STACK_TRACE = "extra_stack_trace"
    }
}
