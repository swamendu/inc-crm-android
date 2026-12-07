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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.Phone
import com.swamendu.incrm.S
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser

class ExportRequest(
    val stage: Stage?,
    val columns: List<String>,
    val rowFor: (Customer) -> List<String>,
    val select: (List<Customer>) -> List<Customer>
) {
    val statusLabel: String get() = stage?.label ?: "All"

    fun weights(): List<Float> = columns.map {
        when (it) {
            "Name" -> 2.4f
            "Phone" -> 1.5f
            "Address" -> 3f
            "Income" -> 1.2f
            "Cover needed" -> 1.4f
            "Gap" -> 1.1f
            "Stage" -> 1.1f
            "Policy" -> 1.6f
            "FHC" -> 1.1f
            "Notes" -> 2.2f
            else -> 1f
        }
    }
}

private val ALL_COLUMNS = listOf(
    "Name", "Phone", "Address", "Income", "Cover needed", "Gap", "Stage", "Policy", "FHC", "Notes"
)

@Composable
fun ExportDialog(
    state: CrmState,
    onDismiss: () -> Unit,
    onExport: (ExportRequest, Boolean) -> Unit
) {
    var stageFilter by remember { mutableStateOf<Stage?>(null) }
    var columns by remember { mutableStateOf(setOf("Name", "Phone", "Income", "Gap", "Stage")) }
    var stageMenu by remember { mutableStateOf(false) }

    val matching = state.customers.filter { stageFilter == null || it.stage == stageFilter }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Pipeline stage", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { stageMenu = true }
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(stageFilter?.label ?: "All customers", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        Text("▾", fontSize = 11.sp)
                    }
                }
                DropdownMenu(expanded = stageMenu, onDismissRequest = { stageMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(S.get("u.allCustomers"), fontSize = 12.5.sp) },
                        onClick = {
                            stageFilter = null
                            stageMenu = false
                        }
                    )
                    for (s in Stage.all) {
                        DropdownMenuItem(
                            text = { Text(s.label, fontSize = 12.5.sp) },
                            onClick = {
                                stageFilter = s
                                stageMenu = false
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
                    "${matching.size} customers" +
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
                    onClick = { onExport(buildRequest(stageFilter, columns.toList()), true) }
                ) { Text("PDF", fontSize = 12.sp) }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = columns.isNotEmpty(),
                    onClick = { onExport(buildRequest(stageFilter, columns.toList()), false) }
                ) { Text("Excel", fontSize = 12.sp) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(S.get("u.cancel")) } }
    )
}

private fun buildRequest(stage: Stage?, picked: List<String>): ExportRequest {
    val ordered = ALL_COLUMNS.filter { picked.contains(it) }
    return ExportRequest(
        stage = stage,
        columns = ordered,
        rowFor = { c ->
            ordered.map { col ->
                when (col) {
                    "Name" -> c.name
                    "Phone" -> Phone.pretty(c.phone)
                    "Address" -> listOf(c.address, c.district, c.pincode)
                        .filter { it.isNotBlank() }.joinToString(", ")
                    "Income" -> if (c.hasFinance) ValueParser.format(c.incomePerYear) else ""
                    "Cover needed" -> if (c.hasFinance) ValueParser.format(c.coverRequired) else ""
                    "Gap" -> if (c.hasFinance) ValueParser.format(c.coverGap) else ""
                    "Stage" -> c.stage.label
                    "Policy" -> listOf(c.policyNo, c.insurer, c.policyProduct)
                        .filter { it.isNotBlank() }.joinToString(" · ")
                    "FHC" -> if (!c.screened) "" else
                        String.format(java.util.Locale.ROOT, "%.1f", c.fhcScore) + "/50 " + c.fhcZone
                    "Notes" -> c.notes.joinToString(" | ") { "[${Dates.stamp(it.at)}] ${it.text}" }
                    else -> ""
                }
            }
        },
        select = { all -> if (stage == null) all else all.filter { it.stage == stage } }
    )
}
