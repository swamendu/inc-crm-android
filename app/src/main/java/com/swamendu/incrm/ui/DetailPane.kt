package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.followUp

private data class TimelineItem(
    val at: Long,
    val kind: String,
    val title: String,
    val detail: String,
    val amount: Double = 0.0
)

@Composable
fun DetailPane(
    state: CrmState,
    id: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenFhc: () -> Unit
) {
    val ctx = LocalContext.current
    val c = state.byId(id)
    if (c == null) {
        Box(Modifier.fillMaxSize()) { EmptyState("Customer not found", "It may have been deleted.") }
        return
    }

    var noteText by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<Int?>(null) }
    var editingText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var waOpen by remember { mutableStateOf(false) }
    var finOpen by remember { mutableStateOf(false) }
    var stageMenu by remember { mutableStateOf(false) }

    val timeline = remember(c.notes.size, c.activity.size, c.lastContactedAt) {
        buildList {
            // purchase history is no longer imported
            c.notes.forEach {
                add(TimelineItem(it.at, "note", "Note", it.text))
            }
            c.activity.forEach {
                add(TimelineItem(it.at, "activity", "Activity", it.text))
            }
        }.sortedByDescending { it.at }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        /* header */
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(19.dp)) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                val text = buildString {
                    append(c.name.ifBlank { "Customer" }).append("\n")
                    append(Phone.pretty(c.phone)).append("\n")
                    if (c.address.isNotBlank()) append(c.address).append("\n")
                    if (c.hasFinance) {
                        append("Annual income: ₹").append(ValueParser.format(c.incomePerYear)).append("\n")
                        append("Cover needed: ₹").append(ValueParser.format(c.coverRequired)).append("\n")
                        append("Gap: ₹").append(ValueParser.format(c.coverGap)).append("\n")
                    }
                    if (c.policyNo.isNotBlank()) {
                        append("Policy: ").append(c.policyNo)
                        if (c.insurer.isNotBlank()) append(" · ").append(c.insurer)
                        append("\n")
                    }
                    if (c.screened) {
                        append("Financial health: ")
                        append(String.format(java.util.Locale.ROOT, "%.1f", c.fhcScore))
                        append("/50 · ").append(c.fhcZone).append("\n")
                    }
                }
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                }
                runCatching {
                    ctx.startActivity(android.content.Intent.createChooser(intent, "Share customer"))
                }
            }) { Icon(AppIcons.Message, "Share", Modifier.size(18.dp)) }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit", Modifier.size(18.dp)) }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, "Delete", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
            }
        }
        Hairline()

        /* identity + spend */
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 46)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        c.name.ifBlank { "Unknown name" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        Phone.pretty(c.phone),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = Tabular
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (c.hasFinance) "₹" + ValueParser.compact(c.incomePerYear) else "—",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Green,
                        style = Tabular
                    )
                    Text(
                        if (c.hasFinance) "per year" else "no income yet",
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Box {
                Chip(c.stage.label, false) { stageMenu = true }
                CustomerMenu(
                    c = c, state = state,
                    expanded = stageMenu,
                    onDismiss = { stageMenu = false },
                    onEdit = { state.editorId = id; state.editorOpen = true },
                    onFhc = onOpenFhc,
                    onOpen = {},
                    showOpen = false
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                ActionIcon(AppIcons.Table, Indigo, "Finance", modifier = Modifier.weight(1f)) { finOpen = true }
                ActionIcon(AppIcons.WhatsApp, Green, "WhatsApp", modifier = Modifier.weight(1f)) {
                    if (Phone.withCountryCode(c.phone).length >= 10) waOpen = true
                    else toast(ctx, "No phone number.")
                }
                ActionIcon(Icons.Filled.Call, Indigo, "Call", modifier = Modifier.weight(1f)) {
                    val d = Phone.digits(c.phone)
                    if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                }
                ActionIcon(AppIcons.Message, Amber, "SMS", modifier = Modifier.weight(1f)) {
                    val d = Phone.digits(c.phone)
                    if (d.isNotEmpty()) openUrl(ctx, "sms:$d") else toast(ctx, "No phone number.")
                }
                ActionIcon(Icons.Filled.Place, Color(0xFF7E22CE), "Directions", modifier = Modifier.weight(1f)) {
                    val q = listOf(c.address, c.district, c.pincode).filter { it.isNotBlank() }.joinToString(", ")
                    if (q.isNotBlank()) {
                        openUrl(ctx, com.swamendu.incrm.Wa.directionsUrl(q))
                    } else toast(ctx, "No address saved.")
                }
            }
        }
        Hairline()

        /* follow-up */
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "NEXT FOLLOW-UP",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        c.followUpDate.ifBlank { "Not scheduled" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when (c.followUp()) {
                            com.swamendu.incrm.FollowUp.OVERDUE -> Red
                            com.swamendu.incrm.FollowUp.TODAY -> Indigo
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (c.lastContactedAt > 0) {
                        Text(
                            "last spoke " + Dates.formatDay(c.lastContactedAt),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = {
                    state.logCall(id)
                    toast(ctx, "Logged today's call.")
                }) { Text(S.get("d.logCall", state.lang), fontSize = 11.5.sp) }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Chip("Today", c.followUpDate == Dates.formatDay(Dates.dayStart())) {
                    state.setFollowUp(id, Dates.formatDay(Dates.dayStart()))
                }
                Chip("+3 days", false) { state.setFollowUp(id, Dates.formatDay(System.currentTimeMillis() + 3L * 86_400_000L)) }
                Chip("+1 week", false) { state.setFollowUp(id, Dates.formatDay(System.currentTimeMillis() + 7L * 86_400_000L)) }
                Chip("+1 month", false) { state.setFollowUp(id, Dates.formatDay(System.currentTimeMillis() + 30L * 86_400_000L)) }
                if (c.followUpDate.isNotBlank()) {
                    Chip("Clear", false) { state.setFollowUp(id, "") }
                }
            }
        }
        Hairline()

        /* details */
        if (c.address.isNotBlank() || c.district.isNotBlank() || c.altPhone.isNotBlank()) {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                KeyValue("Address", c.address)
                KeyValue("District", c.district)
                KeyValue("Pincode", c.pincode)
                KeyValue("Alternate", Phone.pretty(c.altPhone))
                KeyValue("Source", c.source)
            }
            Hairline()
        }

        /* policy */
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
            Text(
                "INSURANCE POLICY",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            if (c.policyNo.isBlank() && c.insurer.isBlank() && c.premium.isBlank()) {
                Text(
                    "No policy yet — tap edit to add one when this lead converts.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                KeyValue("Policy no.", c.policyNo, emphasise = true)
                KeyValue("Insurer", c.insurer)
                KeyValue("Plan", c.policyProduct)
                KeyValue("Premium", if (c.premium.isBlank()) "" else "₹" + ValueParser.format(ValueParser.total(c.premium)))
                KeyValue("Sum assured", if (c.sumAssured.isBlank()) "" else "₹" + ValueParser.format(ValueParser.total(c.sumAssured)))
                KeyValue("Renewal", c.renewalDate)
            }
        }
        Hairline()

        /* financial health */
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "FINANCIAL HEALTH",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (c.screened) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                String.format(java.util.Locale.ROOT, "%.1f", c.fhcScore),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (c.fhcZone) {
                                    "green" -> Color(0xFF15803D)
                                    "amber" -> Color(0xFFB45309)
                                    else -> Color(0xFFB91C1C)
                                },
                                style = Tabular
                            )
                            Text(
                                " / 50 · ${c.fhcPercent}% · ${c.fhcZone}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (c.fhcHistory.size >= 2) {
                            Spacer(Modifier.height(4.dp))
                            Sparkline(
                                values = c.fhcHistory.take(6).reversed().map { it.score },
                                color = when (c.fhcZone) {
                                    "green" -> Color(0xFF15803D)
                                    "amber" -> Color(0xFFB45309)
                                    else -> Color(0xFFB91C1C)
                                },
                                modifier = Modifier.fillMaxWidth(0.55f).height(26.dp)
                            )
                        }
                        Text(
                            "checked " + Dates.formatDay(c.fhcDate) +
                                if (c.fhcHistory.size > 1)
                                    "  ·  " + c.fhcHistory.take(3).joinToString(" → ") {
                                        String.format(java.util.Locale.ROOT, "%.1f", it.score)
                                    }
                                else "",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Not screened yet",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onOpenFhc) {
                    Text(if (c.screened) "Review" else "Start", fontSize = 11.5.sp)
                }
            }
        }
        Hairline()

        /* notes composer */
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("What happened on the call?", fontSize = 12.sp) },
                    maxLines = 3,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = noteText.isNotBlank(),
                    onClick = {
                        state.addNote(id, noteText)
                        noteText = ""
                    }
                ) {
                    Icon(
                        Icons.Filled.Send,
                        "Add note",
                        tint = if (noteText.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
            }
        }
        Hairline()

        /* merged timeline */
        SectionLabel("Timeline")
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            if (timeline.isEmpty()) {
                Text(
                    "Nothing recorded yet.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
            for (item in timeline.take(40)) {
                TimelineRow(item) {
                    if (item.kind == "note") {
                        val idx = c.notes.indexOfFirst { it.text == item.detail }
                        if (idx >= 0) {
                            editingNote = idx
                            editingText = item.detail
                        }
                    }
                }
                Hairline(Modifier.padding(start = 44.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (finOpen) {
        FinanceSheet(c, state) { finOpen = false }
    }

    if (waOpen) {
        WaTemplateDialog(c) { waOpen = false }
    }

    val idx = editingNote
    if (idx != null) {
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("Edit note", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 6
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.updateNote(id, idx, editingText)
                    editingNote = null
                }) { Text(S.get("u.save")) }
            },
            dismissButton = { TextButton(onClick = { editingNote = null }) { Text(S.get("u.cancel")) } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this customer?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${c.name.ifBlank { "This record" }} and their history " +
                        "will be removed."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.delete(id)
                    confirmDelete = false
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(S.get("u.cancel")) } }
        )
    }
}

@Composable
private fun TimelineRow(item: TimelineItem, onLongPress: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .size(18.dp)
                .background(
                    when (item.kind) {
                        "purchase" -> Green.copy(alpha = 0.12f)
                        "note" -> Amber.copy(alpha = 0.14f)
                        else -> Indigo.copy(alpha = 0.10f)
                    },
                    RoundedCornerShape(5.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                when (item.kind) {
                    "purchase" -> "₹"
                    "note" -> "✎"
                    else -> "·"
                },
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = when (item.kind) {
                    "purchase" -> Green
                    "note" -> Amber
                    else -> Indigo
                }
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.amount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "₹" + ValueParser.format(item.amount),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Green,
                        style = Tabular
                    )
                }
            }
            if (item.detail.isNotBlank() && item.kind != "note") {
                Text(
                    item.detail,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.kind == "note") {
                Text(item.detail, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            if (item.at > 0) {
                Text(
                    Dates.formatDay(item.at),
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
