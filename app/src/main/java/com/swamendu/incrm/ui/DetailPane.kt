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
import androidx.compose.material3.HorizontalDivider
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
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.totals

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
    var confirmClearNotes by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        /* header */
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    c.name.ifBlank { "Unknown name" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Added " + Dates.formatDay(c.createdAt) + "  •  updated " + Dates.stamp(c.updatedAt),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusSelector(c.status, onSelect = { state.setStatus(id, it) })
        }

        Spacer(Modifier.height(8.dp))

        /* quick actions */
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionIcon(AppIcons.WhatsApp, Color(0xFF15803D), "WhatsApp") {
                val d = Phone.withCountryCode(c.phone)
                if (d.length >= 10) openUrl(ctx, "https://wa.me/$d") else toast(ctx, "No phone number saved.")
            }
            ActionIcon(Icons.Filled.Call, Color(0xFF1D4ED8), "Call") {
                val d = Phone.digits(c.phone)
                if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number saved.")
            }
            ActionIcon(AppIcons.Message, Color(0xFFB45309), "SMS") {
                val d = Phone.digits(c.phone)
                if (d.isNotEmpty()) openUrl(ctx, "sms:$d") else toast(ctx, "No phone number saved.")
            }
            ActionIcon(Icons.Filled.Place, Color(0xFF7E22CE), "Map") {
                if (c.address.isNotBlank())
                    openUrl(ctx, "https://www.google.com/maps/search/?api=1&query=" + android.net.Uri.encode(c.address))
                else toast(ctx, "No address saved.")
            }
            Spacer(Modifier.weight(1f))
            ActionIcon(Icons.Filled.Edit, MaterialTheme.colorScheme.primary, "Edit", onClick = onEdit)
            ActionIcon(Icons.Filled.Delete, MaterialTheme.colorScheme.error, "Delete") {
                confirmDelete = true
            }
        }

        Spacer(Modifier.height(10.dp))

        /* money */
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile("Purchased value", "₹" + ValueParser.format(c.totalValue()), Color(0xFF15803D), Modifier.weight(1f))
            StatTile("Premium", "₹" + ValueParser.format(c.totalPremium()), Color(0xFF4338CA), Modifier.weight(1f))
            StatTile("Sum assured", "₹" + ValueParser.format(ValueParser.total(c.sumAssured)), Color(0xFF0F766E), Modifier.weight(1f))
        }

        Spacer(Modifier.height(10.dp))

        SectionCard("Policy") {
            KeyValue("Policy no.", c.policyNo)
            KeyValue("Insurer", c.insurer)
            KeyValue("Product", c.product)
            KeyValue("Premium", if (c.premium.isBlank()) "" else "₹" + ValueParser.format(c.totalPremium()))
            KeyValue("Sum assured", if (c.sumAssured.isBlank()) "" else "₹" + ValueParser.format(ValueParser.total(c.sumAssured)))
            KeyValue("Renewal", c.renewalDate)
            if (c.renewalDate.isNotBlank()) {
                val overdue = Dates.isRenewalOverdue(c.renewalDate)
                val soon = Dates.isRenewalDue(c.renewalDate)
                if (overdue || soon) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .background(
                                if (overdue) Color(0xFFFEE2E2) else Color(0xFFFEF3C7),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (overdue) "Renewal overdue — follow up today"
                            else "Renewal due within 30 days",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (overdue) Color(0xFFB91C1C) else Color(0xFF92400E)
                        )
                    }
                }
            }
            if (c.policyNo.isBlank() && c.insurer.isBlank() && c.product.isBlank() && c.renewalDate.isBlank()) {
                Text(
                    "No policy details yet — tap Edit to add the policy number, premium and renewal date.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard("Contact") {
            KeyValue("Phone", c.phone)
            KeyValue("Address", c.address)
            KeyValue("Source", c.source)
            KeyValue("Purchased", c.value)
        }

        if (c.extra.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            SectionCard("Imported columns") {
                for ((k, v) in c.extra) KeyValue(k, v)
            }
        }

        Spacer(Modifier.height(10.dp))

        /* notes */
        SectionCard(
            title = "Notes & feedback",
            trailing = {
                if (c.notes.isNotEmpty()) {
                    TextButton(onClick = { confirmClearNotes = true }) {
                        Text("Clear all", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Type a note…", fontSize = 12.sp) },
                    singleLine = false,
                    maxLines = 3,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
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
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (c.notes.isEmpty()) {
                Text(
                    "No notes recorded.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                for ((index, n) in c.notes.withIndex()) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Column(Modifier.padding(8.dp)) {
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
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                        .then(Modifier)
                                        .clickableText {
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
                Text(
                    "No activity recorded yet.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                for (a in c.activity.take(25)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Box(
                            Modifier
                                .padding(top = 5.dp)
                                .size(6.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        )
                        Spacer(Modifier.width(8.dp))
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

        Spacer(Modifier.height(24.dp))
    }

    if (editingNote != null) {
        val idx = editingNote!!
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
            text = { Text("All notes and history for ${c.name.ifBlank { "this record" }} will be removed.") },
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

    if (confirmClearNotes) {
        AlertDialog(
            onDismissRequest = { confirmClearNotes = false },
            title = { Text("Clear all notes?", fontWeight = FontWeight.Bold) },
            text = { Text("Every note on this customer will be deleted. The activity log stays.") },
            confirmButton = {
                TextButton(onClick = {
                    state.clearNotes(id)
                    confirmClearNotes = false
                }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClearNotes = false }) { Text("Cancel") } }
        )
    }
}
