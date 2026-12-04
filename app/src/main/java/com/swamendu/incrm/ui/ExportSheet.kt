package com.swamendu.incrm.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.Status
import com.swamendu.incrm.ValueParser

/** What the export dialog decided: which rows, which columns, which format. */
class ExportRequest(
    val status: Status?,
    val columns: List<String>,
    val rowFor: (Customer) -> List<String>
) {
    val statusLabel: String get() = status?.label ?: "All customers"

    fun weights(): List<Float> = columns.map {
        when (it) {
            "Name" -> 2.6f
            "Phone" -> 1.5f
            "Address" -> 3.2f
            "Policy" -> 1.6f
            "Value" -> 1.3f
            "Premium" -> 1.3f
            "Renewal" -> 1.3f
            "Status" -> 1.1f
            "Notes" -> 2.4f
            else -> 1f
        }
    }
}

private val ALL_COLUMNS = listOf(
    "Name", "Phone", "Address", "Policy", "Value", "Premium", "Renewal", "Status", "Notes"
)

@Composable
fun ExportDialog(
    state: CrmState,
    onDismiss: () -> Unit,
    onExport: (ExportRequest, Boolean) -> Unit
) {
    var statusFilter by remember { mutableStateOf<Status?>(null) }
    var columns by remember { mutableStateOf(setOf("Name", "Phone", "Address", "Value", "Status")) }
    var statusMenu by remember { mutableStateOf(false) }

    val matching = state.customers.filter { statusFilter == null || it.status == statusFilter }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {

                Text("Call status", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { statusMenu = true }
                ) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                        Text(
                            statusFilter?.label ?: "All customers",
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text("▾", fontSize = 11.sp)
                    }
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = statusMenu,
                    onDismissRequest = { statusMenu = false }
                ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("All customers", fontSize = 12.5.sp) },
                        onClick = {
                            statusFilter = null
                            statusMenu = false
                        }
                    )
                    for (s in Status.all) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(s.label, fontSize = 12.5.sp) },
                            onClick = {
                                statusFilter = s
                                statusMenu = false
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Columns", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                for (group in ALL_COLUMNS.chunked(3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(bottom = 5.dp)) {
                        for (col in group) {
                            Chip(col, columns.contains(col)) {
                                columns = if (columns.contains(col)) columns - col else columns + col
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "${matching.size} customers will be exported" +
                        if (columns.isEmpty()) " — pick at least one column" else "",
                    fontSize = 11.sp,
                    color = if (columns.isEmpty()) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Row {
                OutlinedButton(
                    enabled = columns.isNotEmpty(),
                    onClick = {
                        onExport(buildRequest(statusFilter, columns.toList()), true)
                    }
                ) { Text("PDF", fontSize = 12.sp) }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = columns.isNotEmpty(),
                    onClick = {
                        onExport(buildRequest(statusFilter, columns.toList()), false)
                    }
                ) { Text("Excel", fontSize = 12.sp) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun buildRequest(status: Status?, columns: List<String>): ExportRequest {
    // keep a stable, readable column order regardless of tap order
    val ordered = ALL_COLUMNS.filter { columns.contains(it) }
    return ExportRequest(status, ordered) { c ->
        ordered.map { col ->
            when (col) {
                "Name" -> c.name
                "Phone" -> c.phone
                "Address" -> c.address
                "Policy" -> listOfNotNull(
                    c.policyNo.takeIf { it.isNotBlank() },
                    c.insurer.takeIf { it.isNotBlank() },
                    c.product.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                "Value" -> if (c.value.isBlank()) "" else ValueParser.format(c.totalValue())
                "Premium" -> if (c.premium.isBlank()) "" else ValueParser.format(c.totalPremium())
                "Renewal" -> c.renewalDate
                "Status" -> c.status.label
                "Notes" -> c.notes.joinToString(" | ") { "[${Dates.stamp(it.at)}] ${it.text}" }
                else -> ""
            }
        }
    }
}
