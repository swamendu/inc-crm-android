package com.swamendu.incrm.ui

import androidx.compose.foundation.BorderStroke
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
import com.swamendu.incrm.Purchase
import com.swamendu.incrm.ValueParser

@Composable
fun DetailPane(
    state: CrmState,
    id: String,
    onBack: () -> Unit,
    onEdit: () -> Unit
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

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        /* header */
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit", Modifier.size(19.dp)) }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, "Delete", Modifier.size(19.dp), tint = MaterialTheme.colorScheme.error)
            }
        }

        /* identity */
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 54)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.name.ifBlank { "Unknown name" },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    Phone.pretty(c.phone),
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StageSelector(c.stage, onSelect = { state.setStage(id, it) })
            Spacer(Modifier.weight(1f))
            Text(
                "added " + Dates.formatDay(c.createdAt),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        /* money */
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            KpiCard(
                "Total spend", "₹" + ValueParser.compact(c.totalSpend),
                "${c.purchaseCount} purchases", BrandGreen, Modifier.weight(1f)
            )
            KpiCard(
                "Premium", if (c.premium.isBlank()) "—" else "₹" + ValueParser.compact(ValueParser.total(c.premium)),
                if (c.renewalDate.isBlank()) "no policy" else "renewal " + c.renewalDate,
                Color(0xFF4338CA), Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        /* contact actions */
        SectionCard("Contact") {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                ActionIcon(AppIcons.WhatsApp, BrandGreen, "WhatsApp") {
                    val d = Phone.withCountryCode(c.phone)
                    if (d.length >= 10) openUrl(ctx, "https://wa.me/$d") else toast(ctx, "No phone number.")
                }
                ActionIcon(Icons.Filled.Call, BrandBlueMid, "Call") {
                    val d = Phone.digits(c.phone)
                    if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                }
                ActionIcon(AppIcons.Message, BrandAmber, "SMS") {
                    val d = Phone.digits(c.phone)
                    if (d.isNotEmpty()) openUrl(ctx, "sms:$d") else toast(ctx, "No phone number.")
                }
                ActionIcon(Icons.Filled.Place, Color(0xFF7E22CE), "Map") {
                    val q = listOf(c.address, c.district, c.pincode)
                        .filter { it.isNotBlank() }.joinToString(", ")
                    if (q.isNotBlank()) {
                        openUrl(ctx, "https://www.google.com/maps/search/?api=1&query=" + android.net.Uri.encode(q))
                    } else toast(ctx, "No address saved.")
                }
            }
            Spacer(Modifier.height(8.dp))
            KeyValue("Phone", Phone.pretty(c.phone))
            KeyValue("Alternate", Phone.pretty(c.altPhone))
            KeyValue("Address", c.address)
            KeyValue("District", c.district)
            KeyValue("Pincode", c.pincode)
            KeyValue("Source", c.source)
        }

        Spacer(Modifier.height(10.dp))

        /* purchases */
        SectionCard(
            title = "Purchase history",
            trailing = {
                Text(
                    "₹" + ValueParser.format(c.totalSpend),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreen
                )
            }
        ) {
            if (c.purchases.isEmpty()) {
                Text(
                    if (c.manualValue.isNotBlank())
                        "Manual entry — ₹" + ValueParser.format(ValueParser.total(c.manualValue))
                    else "No purchases recorded.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                for (p in c.purchases) PurchaseRow(p)
            }
        }

        Spacer(Modifier.height(10.dp))

        /* policy */
        SectionCard("Insurance policy") {
            if (c.policyNo.isBlank() && c.insurer.isBlank() && c.premium.isBlank() && c.renewalDate.isBlank()) {
                Text(
                    "No policy yet. Tap the edit icon to add the policy number, premium and renewal date " +
                        "once this lead converts.",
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
                if (c.renewalDate.isNotBlank()) {
                    val overdue = Dates.isRenewalOverdue(c.renewalDate)
                    val soon = Dates.isRenewalDue(c.renewalDate)
                    if (overdue || soon) {
                        Spacer(Modifier.height(7.dp))
                        Box(
                            Modifier
                                .background(
                                    if (overdue) Color(0xFFFEE2E2) else Color(0xFFFEF3C7),
                                    RoundedCornerShape(9.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                if (overdue) "Renewal overdue" else "Renewal due within 30 days",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (overdue) Color(0xFFB91C1C) else Color(0xFF92400E)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        /* notes */
        SectionCard("Notes") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Call summary, next step…", fontSize = 12.sp) },
                    maxLines = 3,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(11.dp),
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
            Spacer(Modifier.height(8.dp))
            if (c.notes.isEmpty()) {
                Text("No notes yet.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                for ((index, n) in c.notes.withIndex()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Column(Modifier.padding(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    Dates.stamp(n.at),
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF78716C),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "edit",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 8.dp).clickableText {
                                        editingNote = index
                                        editingText = n.text
                                    }
                                )
                                Text(
                                    "delete",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.clickableText { state.deleteNote(id, index) }
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(n.text, fontSize = 12.sp, color = Color(0xFF1F2937))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard("Activity") {
            if (c.activity.isEmpty()) {
                Text("Nothing logged yet.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                for (a in c.activity.take(20)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Box(
                            Modifier.padding(top = 5.dp).size(6.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.text, fontSize = 11.5.sp)
                            Text(
                                Dates.stamp(a.at),
                                fontSize = 9.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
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
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingNote = null }) { Text("Cancel") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this customer?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${c.name.ifBlank { "This record" }} and their ${c.purchaseCount} purchase records " +
                        "will be removed from the app."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.delete(id)
                    confirmDelete = false
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PurchaseRow(p: Purchase) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).background(BrandBlueMid.copy(alpha = 0.08f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Table, null, Modifier.size(15.dp), tint = BrandBlueMid)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                p.product.ifBlank { "Purchase" },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    if (p.dateText.isNotBlank()) append(p.dateText)
                    if (p.billNo.isNotBlank()) {
                        if (isNotEmpty()) append("  •  ")
                        append("bill ").append(p.billNo)
                    }
                    if (p.brand.isNotBlank()) {
                        if (isNotEmpty()) append("  •  ")
                        append(p.brand)
                    }
                },
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            "₹" + ValueParser.format(p.amount),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
