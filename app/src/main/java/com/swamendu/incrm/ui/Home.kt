package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.FollowUp
import com.swamendu.incrm.Phone
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.RenewalPhase
import com.swamendu.incrm.renewalPhase
import com.swamendu.incrm.propensity
import com.swamendu.incrm.S
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.followUp
import com.swamendu.incrm.totals
import java.util.Calendar
import java.util.Locale

@Composable
fun HomePane(
    state: CrmState,
    onOpen: (String) -> Unit,
    onGoCustomers: () -> Unit,
    onImport: () -> Unit,
    onCallNext: () -> Unit,
    onBackup: () -> Unit,
    onStartFhc: () -> Unit,
    onFhcCustomer: (String) -> Unit,
    onImportContacts: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenCalling: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        TodaySection(state, onOpen, onGoCustomers, onImport, onCallNext, onBackup, onStartFhc, onFhcCustomer, onImportContacts, onImportBackup, onOpenCalling)
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(3.dp)
        ) {
            options.forEachIndexed { i, label ->
                val active = i == selected
                Box(
                    Modifier
                        .weight(1f)
                        .background(
                            if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onSelect(i) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    Hairline()
}

/* ------------------------------------------------------------------ */
/*  TODAY — the calling queue                                          */
/* ------------------------------------------------------------------ */
@Composable
private fun TodaySection(
    state: CrmState,
    onOpen: (String) -> Unit,
    onGoCustomers: () -> Unit,
    onImport: () -> Unit,
    onCallNext: () -> Unit,
    onBackup: () -> Unit,
    onStartFhc: () -> Unit,
    onFhcCustomer: (String) -> Unit,
    onImportContacts: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenCalling: () -> Unit
) {
    val ctx = LocalContext.current
    val all = state.customers.toList()
    val t = all.totals()

    if (all.isEmpty()) {
        Box(Modifier.fillMaxSize()) {
            EmptyState(
                "Your list is empty",
                "Bring in your customers from the billing sheet, your phone contacts, or a backup file."
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                        Text("Import from Excel", fontSize = 12.5.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onImportContacts, modifier = Modifier.fillMaxWidth()) {
                        Text("Import from contacts", fontSize = 12.5.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onImportBackup, modifier = Modifier.fillMaxWidth()) {
                        Text("Import from a backup", fontSize = 12.5.sp)
                    }
                }
            }
        }
        return
    }

    val overdue = all.filter { it.followUp() == FollowUp.OVERDUE }.sortedBy { it.followUpDate }
    val today = all.filter { it.followUp() == FollowUp.TODAY }
    val untouched = all
        .filter { it.stage == Stage.NEW && it.notes.isEmpty() && it.lastContactedAt == 0L }
        .sortedByDescending { it.coverGap }
        .take(8)

    var quickId by remember { mutableStateOf<String?>(null) }
    quickId?.let { id ->
        val person = state.byId(id)
        if (person != null) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { quickId = null },
                title = { Text("How did it go?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                text = {
                    Column {
                        Text(
                            person.name.ifBlank { person.phone },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        for ((label, stage, days) in listOf(
                            Triple("Interested", Stage.INTERESTED, 7),
                            Triple("Call later", Stage.FOLLOW_UP, 3),
                            Triple("Not now", Stage.CONTACTED, 30),
                            Triple("Not reachable", Stage.CONTACTED, 1)
                        )) {
                            TextButton(
                                onClick = {
                                    val cal = java.util.Calendar.getInstance()
                                    cal.add(java.util.Calendar.DAY_OF_YEAR, days)
                                    state.saveCallOutcome(id, stage, "", Dates.formatDay(cal.timeInMillis))
                                    quickId = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(label, fontSize = 13.sp) }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { quickId = null }) { Text("Cancel") } }
            )
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // one card that answers "who do I ring right now?"
        // a policy inside its grace period can still be rescued; one that lapsed
        // years ago cannot. Six unanswered calls earns a 90-day rest.
        val coolOff = 90L * 24 * 60 * 60 * 1000
        val reachable = state.customers.filter { c ->
            // someone who asked not to be contacted is never suggested
            !c.optedOut && (c.attempts < 6 || System.currentTimeMillis() - c.lastContactedAt > coolOff)
        }
        val nextUp =
            reachable.firstOrNull { it.renewalPhase() == RenewalPhase.IN_GRACE }
            ?: reachable.firstOrNull { it.followUp() == FollowUp.OVERDUE || it.followUp() == FollowUp.TODAY }
            ?: reachable.firstOrNull { it.renewalPhase() == RenewalPhase.DUE_SOON }
            ?: reachable.firstOrNull { it.lastContactedAt == 0L }
            ?: reachable.firstOrNull { it.renewalPhase() == RenewalPhase.DEEP_LAPSED }
        val topTen = state.customers
            .filter { !it.optedOut }
            .map { it to it.propensity() }
            .sortedByDescending { (_, s) -> s }
            .take(10)
        if (topTen.isNotEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "TOP 10 THIS MONTH",
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Warmth, age, surplus, existing cover, maturities and age changes - not cover gap.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    for ((c, sc) in topTen) {
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpen(c.id) }.padding(vertical = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                sc.toString(),
                                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                color = if (sc >= 60) Green else if (sc >= 35) Amber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(28.dp),
                                style = Tabular
                            )
                            Text(
                                c.name.ifBlank { c.phone },
                                fontSize = 12.5.sp, maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                c.stage.label,
                                fontSize = 9.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        val turningSoon = state.customers
            .filter { !it.optedOut }
            .mapNotNull { c -> Dates.daysToBirthday(c.dob)?.let { d -> c to d } }
            .filter { (_, d) -> d <= 30 }
            .sortedBy { (_, d) -> d }
        if (turningSoon.isNotEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "TURNING SOON",
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Their cover multiple drops on the birthday. Ring before, not after.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    for ((c, d) in turningSoon.take(5)) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    c.name.ifBlank { c.phone },
                                    fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                                )
                                Text(
                                    "turns " + (Dates.ageFromDob(c.dob) + 1) +
                                        " · " + if (d == 0) "today" else "in $d days",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onOpen(c.id) }) {
                                Text("Open", fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }

        if (nextUp != null) {
            val why = when (nextUp.renewalPhase()) {
                RenewalPhase.IN_GRACE -> "In grace - still rescueable"
                RenewalPhase.DUE_SOON -> "Renewal due"
                RenewalPhase.DEEP_LAPSED -> "Lapsed policy"
                RenewalPhase.NONE ->
                    if (nextUp.lastContactedAt == 0L) "Never contacted" else "Follow-up due"
            }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(12.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        "NEXT ACTION",
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        nextUp.name.ifBlank { nextUp.phone },
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1
                    )
                    Text(why, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { quickId = nextUp.id }, modifier = Modifier.weight(1f).height(42.dp)) {
                            Text("Called", fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = { onOpen(nextUp.id) },
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) { Text("Open", fontSize = 13.sp) }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                KpiCard("Due today", t.dueToday.toString(), "calls", Indigo, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(56.dp).background(MaterialTheme.colorScheme.outline))
                KpiCard("Overdue", t.overdue.toString(), "follow-ups", Red, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(56.dp).background(MaterialTheme.colorScheme.outline))
                KpiCard("Untouched", t.untouched.toString(), "new leads", Amber, Modifier.weight(1f))
            }
            Hairline()
        }

        val lastBackup = state.lastBackupAt
        val daysSinceBackup = if (lastBackup == 0L) -1L
            else ((System.currentTimeMillis() - lastBackup) / 86_400_000L)
        // automatic backups run daily; this only appears if they stopped working
        if (daysSinceBackup >= 21) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Automatic backup has not run for $daysSinceBackup days. Tap to save a copy.",
                            fontSize = 11.sp,
                            color = Color(0xFF92400E),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Back up",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E),
                            modifier = Modifier.clickableText { onBackup() }
                        )
                    }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "TODAY'S CALLS",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${state.callsToday} of ${state.dailyTarget}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            style = Tabular
                        )
                    }
                    Button(onClick = onCallNext, modifier = Modifier.height(40.dp)) {
                        Icon(AppIcons.People, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call next", fontSize = 12.5.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onOpenCalling, modifier = Modifier.height(40.dp)) {
                        Text("Targets", fontSize = 12.5.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = {
                        if (state.dailyTarget == 0) 0f
                        else (state.callsToday.toFloat() / state.dailyTarget).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Green,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
            Hairline()
        }

        item {
            val screened = all.count { it.screened }
            val remaining = all.size - screened
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "FINANCIAL HEALTH",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "$screened done  ·  $remaining remaining",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            style = Tabular
                        )
                    }
                    if (remaining > 0) {
                        Button(onClick = onStartFhc, modifier = Modifier.height(38.dp)) {
                            Text("Check up next", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (all.isEmpty()) 0f else screened.toFloat() / all.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Indigo,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
            Hairline()
        }

        if (overdue.isEmpty() && today.isEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "No calls scheduled. Set a follow-up date on a customer to build your queue.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
                Hairline()
            }
        }

        if (overdue.isNotEmpty()) {
            item { SectionLabel("Overdue · ${overdue.size}") }
            items(overdue.take(20), key = { "o" + it.id }) { c ->
                Box {
                    var open by remember { mutableStateOf(false) }
                    QueueRow(c, onOpen, ctx, overdue = true, onLongClick = { open = true })
                    CustomerMenu(
                        c = c, state = state, expanded = open,
                        onDismiss = { open = false },
                        onEdit = { state.editorId = c.id; state.editorOpen = true },
                        onFhc = { onFhcCustomer(c.id) },
                        onOpen = { onOpen(c.id) }
                    )
                }
            }
            item { Hairline() }
        }

        if (today.isNotEmpty()) {
            item { SectionLabel("Due today · ${today.size}") }
            items(today.take(20), key = { "t" + it.id }) { c ->
                Box {
                    var open by remember { mutableStateOf(false) }
                    QueueRow(c, onOpen, ctx, overdue = false, onLongClick = { open = true })
                    CustomerMenu(
                        c = c, state = state, expanded = open,
                        onDismiss = { open = false },
                        onEdit = { state.editorId = c.id; state.editorOpen = true },
                        onFhc = { onFhcCustomer(c.id) },
                        onOpen = { onOpen(c.id) }
                    )
                }
            }
            item { Hairline() }
        }

        val renewals = state.customers
            .filter { Dates.isRenewalDue(it.renewalDate, 30) || Dates.isRenewalOverdue(it.renewalDate) }
            .sortedBy { Dates.parseDay(it.renewalDate) ?: Long.MAX_VALUE }
        if (renewals.isNotEmpty()) {
            item {
                SectionLabel("Renewals due") {
                    TextButton(onClick = onGoCustomers) {
                        Text(S.get("u.viewAll"), fontSize = 10.5.sp)
                    }
                }
            }
            items(renewals.take(5), key = { "r" + it.id }) { c ->
                QueueRow(c, onOpen, ctx, overdue = Dates.isRenewalOverdue(c.renewalDate), onLongClick = {})
            }
            item { Hairline() }
        }

        if (untouched.isNotEmpty()) {
            item {
                SectionLabel("New leads, never contacted") {
                    TextButton(onClick = onGoCustomers) { Text(S.get("u.viewAll"), fontSize = 10.5.sp) }
                }
            }
            items(untouched, key = { "u" + it.id }) { c ->
                Box {
                    var open by remember { mutableStateOf(false) }
                    QueueRow(c, onOpen, ctx, overdue = false, onLongClick = { open = true })
                    CustomerMenu(
                        c = c, state = state, expanded = open,
                        onDismiss = { open = false },
                        onEdit = { state.editorId = c.id; state.editorOpen = true },
                        onFhc = { onFhcCustomer(c.id) },
                        onOpen = { onOpen(c.id) }
                    )
                }
            }
            item { Hairline() }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Icon(AppIcons.Upload, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", fontSize = 12.sp)
                }
                Button(
                    onClick = onGoCustomers,
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(S.get("u.allCustomers"), fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun QueueRow(
    c: Customer,
    onOpen: (String) -> Unit,
    ctx: android.content.Context,
    overdue: Boolean,
    onLongClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = { onOpen(c.id) }, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 34)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                c.name.ifBlank { "Unknown" },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Phone.pretty(c.phone),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (c.followUpDate.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        c.followUpDate,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (overdue) Red else Indigo
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (c.hasFinance) "gap ₹" + ValueParser.compact(c.coverGap) else "—",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Green,
                style = Tabular
            )
            Spacer(Modifier.height(2.dp))
            StagePill(c.stage)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(32.dp)
                .background(Indigo.copy(alpha = 0.07f), RoundedCornerShape(8.dp))
                .clickable {
                    val d = Phone.digits(c.phone)
                    if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Call, "Call", Modifier.size(15.dp), tint = Indigo)
        }
    }
    Hairline(Modifier.padding(start = 61.dp))
}

/* ------------------------------------------------------------------ */
/*  INSIGHTS                                                           */
/* ------------------------------------------------------------------ */
@Composable
fun InsightsSection(state: CrmState, onOpen: (String) -> Unit) {
    val all = state.customers.toList()
    val t = all.totals()

    // monthly purchase value
    val months = remember(state.customers.size) { monthlyTotals(all) }

    // spend bands
    val bands = remember(state.customers.size) {
        val edges = listOf(0.0, 10_000.0, 25_000.0, 50_000.0, 100_000.0, 300_000.0)
        val labels = listOf("<10k", "10-25k", "25-50k", "50k-1L", "1-3L", "3L+")
        val counts = IntArray(6)
        for (c in all) {
            val v = c.incomePerYear
            var idx = edges.indexOfLast { v >= it }
            if (v >= 300_000) idx = 5
            if (idx < 0) idx = 0
            counts[idx.coerceIn(0, 5)]++
        }
        labels.zip(counts.toList())
    }

    val funnelRows = Stage.all.map { s ->
        val group = all.filter { it.stage == s }
        Triple(s.label, group.size, group.sumOf { it.coverGap })
    }

    val top = all.filter { it.hasFinance }.sortedByDescending { it.coverGap }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                KpiCard("Customers", ValueParser.format(t.customers.toDouble()), "${t.withIncome} with income", Indigo, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(56.dp).background(MaterialTheme.colorScheme.outline))
                KpiCard("Max cover", "₹" + ValueParser.compact(t.totalCover), "underwriting ceiling", Green, Modifier.weight(1f))
            }
            Hairline()
            // 13th-month persistency: of the policies that have crossed a year,
            // how many are still alive. This is what an insurer judges an agent on.
            val aged = state.customers.filter { c ->
                Dates.parseDay(c.policyStart)?.let { d -> Dates.daysUntil(d) < -365 } == true
            }
            if (aged.isNotEmpty()) {
                val alive = aged.count { it.renewalPhase() != RenewalPhase.DEEP_LAPSED }
                val pct = (alive * 100) / aged.size
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                    Text(
                        "13TH-MONTH PERSISTENCY",
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "$pct%",
                        fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        color = if (pct >= 80) Green else if (pct >= 60) Amber else MaterialTheme.colorScheme.error
                    )
                    Text(
                        "$alive of ${aged.size} policies older than a year are still in force",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Hairline()
            }

            Hairline()
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                Text(
                    "PIPELINE",
                    fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                for (st in Stage.all) {
                    val n = state.customers.count { it.stage == st }
                    if (n == 0) continue
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(st.label, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            n.toString(),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = if (st == Stage.SOLD) Green else MaterialTheme.colorScheme.primary,
                            style = Tabular
                        )
                    }
                }
            }
            Hairline()
            val freedomTotal = state.customers.sumOf { it.monthlyExpense * 300 }
            if (freedomTotal > 0) {
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                    KpiCard(
                        "Freedom corpus",
                        "₹" + ValueParser.compact(freedomTotal),
                        "300 months of household expense",
                        Indigo, Modifier.weight(1f)
                    )
                }
                Hairline()
            }
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                KpiCard("Total gap", "₹" + ValueParser.compact(t.totalGap), "still uncovered", Teal, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(56.dp).background(MaterialTheme.colorScheme.outline))
                KpiCard("Policies", t.sold.toString(), "sold", Amber, Modifier.weight(1f))
            }
            Hairline()
        }

        item {
            SectionLabel("Income recorded")
            Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (months.isEmpty()) {
                    Text("Enter income for a customer and this fills up.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    TrendChart(months)
                }
            }
            Hairline()
        }

        item {
            SectionLabel("Customers by cover gap")
            Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Histogram(bands)
            }
            Hairline()
        }

        item {
            SectionLabel("Pipeline")
            Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 8.dp)) {
                StageFunnel(funnelRows, t.customers)
            }
            Hairline()
        }

        item {
            val screened = all.filter { it.screened }
            val green = screened.count { it.fhcZone == "green" }
            val amber = screened.count { it.fhcZone == "amber" }
            val red = screened.count { it.fhcZone == "red" }
            val avg = if (screened.isEmpty()) 0.0 else screened.sumOf { it.fhcScore } / screened.size

            SectionLabel("Financial health")
            Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                if (screened.isEmpty()) {
                    Text(
                        "No customer screened yet. Open a customer and run the 10-question check-up.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            String.format(Locale.ROOT, "%.1f", avg),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            style = Tabular
                        )
                        Text(
                            "  average score of ${screened.size} screened",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    for ((label, count, color) in listOf(
                        Triple("Green", green, Color(0xFF15803D)),
                        Triple("Amber", amber, Color(0xFFB45309)),
                        Triple("Red", red, Color(0xFFB91C1C))
                    )) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(color, androidx.compose.foundation.shape.CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f))
                            Text(
                                "$count  ·  " + (if (screened.isEmpty()) 0 else count * 100 / screened.size) + "%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style = Tabular
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { if (all.isEmpty()) 0f else screened.size.toFloat() / all.size },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = Indigo,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "${screened.size} done  ·  ${all.size - screened.size} remaining",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Hairline()
        }

        item { SectionLabel("Top customers by spend") }
        items(top, key = { it.id }) { c ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onOpen(c.id) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 30)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        c.name.ifBlank { "Unknown" },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (c.hasFinance) "gap ₹" + ValueParser.compact(c.coverGap) else "income not set",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    if (c.hasFinance) "gap ₹" + ValueParser.compact(c.coverGap) else "—",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Green,
                    style = Tabular
                )
            }
            Hairline(Modifier.padding(start = 56.dp))
        }
    }
}

/** No purchase data is imported any more, so this chart has nothing to show. */
private fun monthlyTotals(all: List<Customer>): List<TrendPoint> = emptyList()
