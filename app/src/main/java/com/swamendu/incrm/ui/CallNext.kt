package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Dates
import com.swamendu.incrm.Phone
import com.swamendu.incrm.S
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser

/**
 * One customer at a time. Call, say what happened, save, next.
 * The dropdown + notes + save is deliberate: no accidental stage changes.
 */
@Composable
fun CallNextPane(state: CrmState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val queue = state.callQueue
    val index = state.callIndex

    if (queue.isEmpty() || index >= queue.size) {
        CallQueueDone(state, onClose)
        return
    }

    val customer = state.byId(queue[index])
    if (customer == null) {
        state.advanceCall()
        return
    }

    var note by remember(index) { mutableStateOf("") }
    var stage by remember(index) { mutableStateOf(customer.stage) }
    var followUp by remember(index) { mutableStateOf(customer.followUpDate) }

    Column(Modifier.fillMaxSize()) {

        /* progress header */
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        S.get("home.callNext", state.lang),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${index + 1} of ${queue.size}  •  ${state.callsToday} logged today",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", Modifier.size(19.dp)) }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (index.toFloat() / queue.size).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Hairline()

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)
        ) {
            /* who */
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(customer.name.ifBlank { "?" }, customer.id.hashCode(), 50)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        customer.name.ifBlank { "Unknown" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        Phone.pretty(customer.phone),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = Tabular
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "₹" + ValueParser.compact(customer.totalSpend),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Green,
                        style = Tabular
                    )
                    Text(
                        "${customer.purchaseCount} purchases",
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (customer.address.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    listOf(customer.address, customer.district, customer.pincode)
                        .filter { it.isNotBlank() }.joinToString(", "),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val lastNote = customer.notes.firstOrNull()
            if (lastNote != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFFBEB),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(9.dp)) {
                        Text(
                            "Last note · " + Dates.formatDay(lastNote.at),
                            fontSize = 9.5.sp,
                            color = Color(0xFF78716C)
                        )
                        Text(lastNote.text, fontSize = 11.5.sp, color = Color(0xFF1F2937))
                    }
                }
            }

            /* call actions */
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val d = Phone.digits(customer.phone)
                        if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Call, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call", fontSize = 12.5.sp)
                }
                Button(
                    onClick = {
                        val d = Phone.withCountryCode(customer.phone)
                        if (d.length >= 10) openUrl(ctx, "https://wa.me/$d") else toast(ctx, "No phone number.")
                    },
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Green)
                ) {
                    Icon(AppIcons.WhatsApp, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", fontSize = 12.5.sp)
                }
                ActionIcon(Icons.Filled.Place, Color(0xFF7E22CE), "Map") {
                    val q = listOf(customer.address, customer.district, customer.pincode)
                        .filter { it.isNotBlank() }.joinToString(", ")
                    if (q.isNotBlank()) {
                        openUrl(ctx, "https://www.google.com/maps/search/?api=1&query=" + android.net.Uri.encode(q))
                    } else toast(ctx, "No address saved.")
                }
            }

            /* outcome */
            Spacer(Modifier.height(14.dp))
            Text(
                S.get("c.howGo", state.lang),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            StageSelector(stage, onSelect = {
                stage = it
                if (it == Stage.FOLLOW_UP && followUp.isBlank()) {
                    followUp = Dates.formatDay(System.currentTimeMillis() + 3L * 86_400_000L)
                }
            })

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text(S.get("c.say", state.lang), fontSize = 12.sp) },
                maxLines = 4,
                shape = RoundedCornerShape(9.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            Text(
                "Next follow-up",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Chip("None", followUp.isBlank()) { followUp = "" }
                Chip("+3 days", false) {
                    followUp = Dates.formatDay(System.currentTimeMillis() + 3L * 86_400_000L)
                }
                Chip("+1 week", false) {
                    followUp = Dates.formatDay(System.currentTimeMillis() + 7L * 86_400_000L)
                }
                Chip("+1 month", false) {
                    followUp = Dates.formatDay(System.currentTimeMillis() + 30L * 86_400_000L)
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        /* save bar */
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { state.advanceCall() }) {
                    Text(S.get("c.skip", state.lang), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        state.saveCallOutcome(customer.id, stage, note, followUp)
                        state.advanceCall()
                    },
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text(
                        if (index == queue.lastIndex) "Save & finish" else "Save & next",
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CallQueueDone(state: CrmState, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(64.dp).background(Color(0xFFDCFCE7), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
        }
        Spacer(Modifier.height(14.dp))
        Text(S.get("u.queueDone"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "${state.callsToday} of ${state.dailyTarget} calls logged today.",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))
        Button(onClick = onClose) { Text("Back to Today", fontSize = 13.sp) }
    }
}
