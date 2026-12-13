package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Lang
import com.swamendu.incrm.Notify
import com.swamendu.incrm.Audit
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.S
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.totals

@Composable
fun SettingsPane(
    state: CrmState,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    textScale: Float,
    onTextScaleChange: (Float) -> Unit,
    themePalette: String,
    onPaletteChange: (String) -> Unit,
    gradientBar: Boolean,
    onGradientChange: (Boolean) -> Unit,
    onOpenDictionary: () -> Unit,
    onReplayWalkthrough: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenBackups: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenCard: () -> Unit,
    onExport: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onReset: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val t = state.customers.toList().totals()
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        SectionLabel(S.get("f.language", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            for (l in Lang.entries) {
                Row(
                    Modifier.fillMaxWidth().clickable { state.changeLanguage(l) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        l.label,
                        fontSize = 13.sp,
                        fontWeight = if (state.lang == l) FontWeight.Bold else FontWeight.Normal,
                        color = if (state.lang == l) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.lang == l) {
                        Text("✓", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Hairline(Modifier.padding(start = 16.dp))
            }
        }

        SectionLabel(S.get("f.dictionary", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            SettingRow(
                AppIcons.Document, S.get("f.dictionary", state.lang),
                "Every insurance term in plain words", onOpenDictionary
            )
            Hairline(Modifier.padding(start = 52.dp))
            SettingRow(AppIcons.People, "Show the walkthrough again", "Three screens, skip anytime", onReplayWalkthrough)
        }

        SectionLabel(S.get("s.appearance", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text(S.get("u.theme"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    when (themeMode) {
                        "light" -> "Always light"
                        "dark" -> "Always dark"
                        "amoled" -> "Ultra dark — pure black for AMOLED screens"
                        else -> "Following the system"
                    },
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((mode, label) in listOf(
                        "system" to "System", "light" to "Light",
                        "dark" to "Dark", "amoled" to "Ultra dark"
                    )) {
                        Chip(label, themeMode == mode) { onThemeChange(mode) }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Gradient bar", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Blends the header into the accent colour",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = gradientBar,
                        onCheckedChange = { onGradientChange(it) }
                    )
                }

                Spacer(Modifier.height(12.dp))
                var paletteOpen by remember { mutableStateOf(false) }
                Box {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { paletteOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Theme colour · " + (Themes.byId(themePalette).label),
                            fontSize = 12.5.sp
                        )
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = paletteOpen,
                        onDismissRequest = { paletteOpen = false },
                        modifier = Modifier.heightIn(max = 340.dp)
                    ) {
                        for (t in Themes.all) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = {
                                    Text(
                                        if (t.id == themePalette) "\u2713  ${t.label}" else "     ${t.label}",
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = { onPaletteChange(t.id); paletteOpen = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(S.get("u.textSize"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Scales every label in the app, not just this screen",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((scale, label) in listOf(
                        0.9f to "Small", 1.0f to "Normal", 1.15f to "Large", 1.3f to "Huge"
                    )) {
                        Chip(label, kotlin.math.abs(textScale - scale) < 0.01f) {
                            onTextScaleChange(scale)
                        }
                    }
                }
            }
        }

        SectionLabel("Data")
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${ValueParser.format(t.customers.toDouble())} customers",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${ValueParser.format(t.purchases.toDouble())} purchase records · ₹" +
                            ValueParser.format(t.spend),
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Hairline(Modifier.padding(start = 16.dp))
            SettingRow(AppIcons.Document, "Export to Excel or PDF", "Filter by stage, choose columns", onExport)
            Hairline(Modifier.padding(start = 52.dp))
            SettingRow(AppIcons.Download, "Backup to a file", "A complete copy you can restore", onBackup)
            Hairline(Modifier.padding(start = 52.dp))
            SettingRow(AppIcons.Upload, "Restore from backup", "Replaces everything on this device", onRestore)
            if (state.hasStaffRegistry()) {
                Hairline(Modifier.padding(start = 52.dp))
                SettingRow(
                    AppIcons.People, "Remove staff & shop entries",
                    "Deletes records that match a salesman's name or number",
                    { val n = state.removeStaffEntries(); toast(ctx, if (n == 0) "No staff entries found." else "Removed $n staff/shop records.") }
                )
            }
            if (state.canUndoImport) {
                Hairline(Modifier.padding(start = 52.dp))
                SettingRow(
                    Icons.Filled.Refresh, "Undo last import",
                    "Roll back to the snapshot taken before it", { state.undoImport() }
                )
            }
        }

        SectionLabel(S.get("s.details", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            var advisor by remember { mutableStateOf(Prefs.advisorName(ctx)) }
            Column(Modifier.padding(16.dp)) {
                Text("Name used in WhatsApp messages", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = advisor,
                    onValueChange = {
                        advisor = it
                        Prefs.setAdvisorName(ctx, it)
                    },
                    singleLine = true,
                    placeholder = { Text("e.g. Swamendu Roy", fontSize = 12.sp) },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SectionLabel("Splash screen")
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            var quoteOn by remember { mutableStateOf(Prefs.splashQuote(ctx)) }
            var taglineOn by remember { mutableStateOf(Prefs.splashTagline(ctx)) }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(S.get("u.dailyQuote"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("A different line on every launch", fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = quoteOn, onCheckedChange = {
                    quoteOn = it
                    Prefs.setSplashQuote(ctx, it)
                })
            }
            Hairline(Modifier.padding(start = 16.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Subtitle under the name", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("\"Insurance calling desk\"", fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = taglineOn, onCheckedChange = {
                    taglineOn = it
                    Prefs.setSplashTagline(ctx, it)
                })
            }
        }

        SectionLabel(S.get("s.security", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            var lockOn by remember { mutableStateOf(Prefs.lockEnabled(ctx)) }
            var showPin by remember { mutableStateOf(false) }
            var pinValue by remember { mutableStateOf("") }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("App lock", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        if (lockOn) "Fingerprint or a 4-digit PIN on open"
                        else "Anyone holding the phone can read this list",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = lockOn, onCheckedChange = { on ->
                    if (on) {
                        showPin = true
                    } else {
                        lockOn = false
                        Prefs.setLockEnabled(ctx, false)
                    }
                })
            }
            if (lockOn) {
                Hairline(Modifier.padding(start = 16.dp))
                SettingRow(
                    AppIcons.Shield, "Change PIN", "4 digits, used when fingerprint is unavailable",
                    { pinValue = ""; showPin = true }
                )
                Hairline(Modifier.padding(start = 16.dp))
                var lockAfter by remember { mutableStateOf(Prefs.lockAfterMinutes(ctx)) }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("Lock again after", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Minutes away before the PIN is asked again",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (m in listOf(0, 1, 2, 5, 15)) {
                            Chip(if (m == 0) "Instantly" else "$m min", lockAfter == m) {
                                lockAfter = m
                                Prefs.setLockAfterMinutes(ctx, m)
                            }
                        }
                    }
                }
            }

            if (showPin) {
                var usePassword by remember { mutableStateOf(false) }
                var value by remember { mutableStateOf("") }
                var reveal by remember { mutableStateOf(false) }

                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showPin = false },
                    title = {
                        Text(
                            if (usePassword) "Set a password" else "Set a PIN",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column {
                            Text(
                                "Used when fingerprint is not available.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chip("PIN", !usePassword) { usePassword = false; value = "" }
                                Chip("Password", usePassword) { usePassword = true; value = "" }
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = value,
                                onValueChange = {
                                    value = if (usePassword) it.take(24)
                                    else it.filter { ch -> ch.isDigit() }.take(6)
                                },
                                singleLine = true,
                                label = {
                                    Text(
                                        if (usePassword) "At least 6 characters" else "4 to 6 digits",
                                        fontSize = 11.sp
                                    )
                                },
                                visualTransformation = if (reveal)
                                    androidx.compose.ui.text.input.VisualTransformation.None
                                else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (usePassword) KeyboardType.Text else KeyboardType.NumberPassword
                                ),
                                trailingIcon = {
                                    TextButton(onClick = { reveal = !reveal }) {
                                        Text(if (reveal) "Hide" else "Show", fontSize = 10.5.sp)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            val valid = if (usePassword) value.length >= 6 else value.length in 4..6
                            Text(
                                when {
                                    value.isEmpty() -> "No recovery if you forget it."
                                    valid -> "Good. Save to switch the lock on."
                                    usePassword -> "At least 6 characters needed"
                                    else -> "A PIN needs 4 to 6 digits"
                                },
                                fontSize = 10.sp,
                                color = if (valid) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = if (usePassword) value.length >= 6 else value.length in 4..6,
                            onClick = {
                                Prefs.setPin(ctx, value)
                                Prefs.setLockEnabled(ctx, true)
                                lockOn = true
                                showPin = false
                                toast(ctx, "App lock on.")
                            }
                        ) { Text(S.get("u.save")) }
                    },
                    dismissButton = { TextButton(onClick = { showPin = false }) { Text(S.get("u.cancel")) } }
                )
            }
        }

        SectionLabel(S.get("s.hygiene", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            SettingRow(
                AppIcons.People, "Possible duplicates",
                "Same name, different mobile numbers", onOpenDuplicates
            )
            Hairline(Modifier.padding(start = 52.dp))
            SettingRow(
                AppIcons.Document, "Automatic backups",
                "One saved every day, restore any of the last five", onOpenBackups
            )
            Hairline(Modifier.padding(start = 52.dp))
            SettingRow(
                Icons.Filled.Refresh,
                if (Notify.canScheduleExact(ctx)) "Reminder timing: exact" else "Reminder timing: approximate",
                if (Notify.canScheduleExact(ctx)) "Android allows alarms to the minute"
                else "Tap to allow exact alarms in system settings",
                {
                    Notify.openExactAlarmSettings(ctx)
                    toast(ctx, "Allow alarms & reminders for INC CRM, then reopen the app.")
                }
            )
        }

        SectionLabel("Records")
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            var showAudit by remember { mutableStateOf(false) }
            SettingRow(
                AppIcons.Document, "Activity log",
                "Backups, restores and deletions, kept for a year",
                { showAudit = true }
            )
            if (showAudit) {
                val entries = remember { com.swamendu.incrm.Audit.read(ctx) }
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showAudit = false },
                    title = { Text("Activity log", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                            if (entries.isEmpty()) {
                                Text(
                                    "Nothing recorded yet. Backups, restores and deletions appear here.",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                for ((at, what) in entries.take(80)) {
                                    val d = java.text.SimpleDateFormat("dd/MM/yy HH:mm", java.util.Locale.UK)
                                        .format(java.util.Date(at))
                                    Text("$d  ·  $what", fontSize = 11.sp)
                                    Hairline()
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showAudit = false }) { Text("Close") } }
                )
            }
        }

        SectionLabel(S.get("s.danger", state.lang))
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            SettingRow(
                Icons.Filled.Delete, "Delete all data",
                "Every customer, purchase and note on this device", onReset, danger = true
            )
        }

        SectionLabel("About")
        Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
            InfoLine("App", "INC CRM")
            InfoLine(
                "Version",
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "3.9"
            )
            InfoLine("Storage", "This device only — nothing is uploaded")
            InfoLine("Internet", "Not required, no permission requested")
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    danger: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp)
                .background(
                    if (danger) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    RoundedCornerShape(9.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon, null, Modifier.size(17.dp),
                tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(subtitle, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        Text(value, fontSize = 11.sp, modifier = Modifier.weight(1f))
    }
}
