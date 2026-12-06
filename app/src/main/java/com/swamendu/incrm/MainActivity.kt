package com.swamendu.incrm

import android.content.Intent
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.swamendu.incrm.ui.CrmApp
import com.swamendu.incrm.ui.IncCrmTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(applicationContext)

        // If the previous run died, show the trace with plain framework views.
        // Compose might be exactly what is broken, so this screen must not use it.
        val crash = CrashLog.read(this)
        if (crash != null) {
            showCrashScreen(crash)
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val ctx = LocalContext.current
            var dark by remember { mutableStateOf(Prefs.darkMode(ctx)) }
            IncCrmTheme(dark = dark) {
                var unlocked by remember { mutableStateOf(!Prefs.lockEnabled(ctx)) }
                if (!unlocked) {
                    com.swamendu.incrm.ui.LockScreen { unlocked = true }
                } else {
                    CrmApp(
                        dark = dark,
                        onDarkChange = {
                            dark = it
                            Prefs.setDarkMode(ctx, it)
                        }
                    )
                }
            }
        }
    }

    private fun showCrashScreen(report: String) {
        val body = TextView(this)
        body.text = buildString {
            append("INC CRM closed unexpectedly last time.\n\n")
            append("Share this report so the bug can be fixed:\n\n")
            append(report)
        }
        body.textSize = 11f
        body.setPadding(40, 60, 40, 60)
        body.setTextIsSelectable(true)
        body.movementMethod = ScrollingMovementMethod()

        val scroll = ScrollView(this)
        scroll.addView(
            body,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val shareButton = Button(this)
        shareButton.text = "Share report"
        shareButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "INC CRM crash report")
                putExtra(Intent.EXTRA_TEXT, report)
            }
            runCatching { startActivity(Intent.createChooser(intent, "Share crash report")) }
        }

        val dismissButton = Button(this)
        dismissButton.text = "Dismiss and open the app"
        dismissButton.setOnClickListener {
            CrashLog.clear(this)
            recreate()
        }

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(
            scroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )
        root.addView(
            shareButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            dismissButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        setContentView(root)
    }
}
