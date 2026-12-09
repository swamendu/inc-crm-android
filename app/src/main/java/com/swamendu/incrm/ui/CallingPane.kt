package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Notify
import com.swamendu.incrm.Prefs

/** Targets, reminders and snooze, out of Settings and in one place. */
@Composable
fun CallingPane(state: CrmState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val done = state.calledToday()
    val month = state.calledThisMonth()

    androidx.compose.runtime.LaunchedEffect(done, state.dailyTarget) {
        if (state.dailyTarget > 0 && done >= state.dailyTarget) {
            val fmt = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT)
            val today = fmt.format(java.util.Date())
            if (Prefs.streakDay(ctx) != today) {
                val y = java.util.Calendar.getInstance()
                y.add(java.util.Calendar.DAY_OF_YEAR, -1)
                val yesterday = fmt.format(y.time)
                val next = if (Prefs.streakDay(ctx) == yesterday) Prefs.streak(ctx) + 1 else 1
                Prefs.setStreak(ctx, next, today)
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                    .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
                Column(Modifier.weight(1f)) {
                    Text("Calling", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "$done today · $month this month",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

                SectionLabel("Today")
                if (Prefs.streak(ctx) > 0) {
                    Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                        Text(
                            "${Prefs.streak(ctx)} day${if (Prefs.streak(ctx) == 1) "" else "s"} in a row",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Hit the daily target to keep it going.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Progress("Calls made today", done, state.dailyTarget)
                    Spacer(Modifier.height(12.dp))
                    Text("Daily target", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (n in listOf(10, 20, 30, 40, 50, 60)) {
                            Chip(n.toString(), state.dailyTarget == n) { state.updateDailyTarget(n) }
                        }
                    }
                }

                SectionLabel("This month")
                Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Progress("Calls made this month", month, state.monthlyTarget)
                    Spacer(Modifier.height(12.dp))
                    Text("Monthly target", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (n in listOf(300, 400, 500, 600, 750, 1000)) {
                            Chip(n.toString(), state.monthlyTarget == n) {
                                state.monthlyTarget = n
                                Prefs.setMonthlyTarget(ctx, n)
                            }
                        }
                    }
                }

                SectionLabel("Reminder")
                Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Text(
                        if (state.reminderOn)
                            "A notification at ${String.format("%02d:%02d", state.reminderHour, state.reminderMinute)}"
                        else "Off",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Chip("Off", !state.reminderOn) { state.setReminder(false) }
                        for ((label, h, m) in listOf(
                            Triple("8:00", 8, 0), Triple("9:30", 9, 30),
                            Triple("11:00", 11, 0), Triple("17:00", 17, 0)
                        )) {
                            Chip(label, state.reminderOn && state.reminderHour == h && state.reminderMinute == m) {
                                state.setReminder(true, h, m)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Snooze", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for ((label, mins) in listOf("30 min" to 30, "1 hour" to 60, "2 hours" to 120)) {
                            Chip(label, false) {
                                Notify.snooze(ctx, mins)
                                toast(ctx, "Reminder in $label.")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = {
                            if (!Notify.canPost(ctx))
                                toast(ctx, "Notifications are blocked. Allow them in Android settings.")
                            else {
                                Notify.showNow(ctx)
                                toast(ctx, "Sent. Check your notification shade.")
                            }
                        }
                    ) { Text("Send a test notification now", fontSize = 11.5.sp) }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Progress(label: String, done: Int, target: Int) {
    val pct = if (target <= 0) 0f else (done.toFloat() / target).coerceIn(0f, 1f)
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("$done / $target", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(
                color = androidx.compose.ui.graphics.Color(0x22000000),
                cornerRadius = CornerRadius(4f, 4f)
            )
            if (pct > 0f) {
                drawRoundRect(
                    color = androidx.compose.ui.graphics.Color(0xFF4338CA),
                    size = Size(size.width * pct, size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}
