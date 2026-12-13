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

    override fun onStop() {
        super.onStop()
        Prefs.setLastActive(this, System.currentTimeMillis())
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // a customer's financial profile must not be captured by screenshots or
        // by the recent-apps thumbnail
        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )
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
            var themeMode by remember { mutableStateOf(Prefs.themeMode(ctx)) }
            val isDark = when (themeMode) {
                "light" -> false
                "dark", "amoled" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            var gradient by remember { mutableStateOf(Prefs.gradientBar(ctx)) }
            var palette by remember { mutableStateOf(Prefs.themePalette(ctx)) }
            var textScale by remember { mutableStateOf(Prefs.textScale(ctx)) }
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current
            IncCrmTheme(paletteId = palette, dark = isDark, amoled = themeMode == "amoled") {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(baseDensity.density, baseDensity.fontScale * textScale)
                ) {
                // splash -> lock (if set) -> app
                var stage by remember { mutableStateOf(0) }
                when (stage) {
                    0 -> com.swamendu.incrm.ui.SplashScreen {
                        val away = System.currentTimeMillis() - Prefs.lastActive(ctx)
                        val limit = Prefs.lockAfterMinutes(ctx) * 60_000L
                        val needsLock = Prefs.lockEnabled(ctx) && (Prefs.lastActive(ctx) == 0L || away > limit)
                        stage = if (needsLock) 1 else 2
                    }
                    1 -> com.swamendu.incrm.ui.LockScreen { stage = 2 }
                    else -> CrmApp(
                        themeMode = themeMode,
                        onThemeChange = {
                            themeMode = it
                            Prefs.setThemeMode(ctx, it)
                        },
                        textScale = textScale,
                        onTextScaleChange = {
                            textScale = it
                            Prefs.setTextScale(ctx, it)
                        },
                        themePalette = palette,
                        onPaletteChange = {
                            palette = it
                            Prefs.setThemePalette(ctx, it)
                        },
                        gradientBar = gradient,
                        onGradientChange = {
                            gradient = it
                            Prefs.setGradientBar(ctx, it)
                        }
                    )
                }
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
