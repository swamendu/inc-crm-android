package com.swamendu.incrm.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.Xlsx
import com.swamendu.incrm.findDuplicate

private val IMPORT_FIELDS = listOf("Name", "Phone", "Address", "Value", "Policy no.", "Premium", "Renewal")

@Composable
fun ImportPane(state: CrmState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val rows = state.importRows ?: run {
        onClose()
        return
    }

    val headerRow = remember(rows) { Xlsx.detectHeaderRow(rows) }
    val headers = remember(rows) {
        val raw = rows.getOrElse(headerRow) { emptyList() }
        val width = maxOf(raw.size, rows.drop(headerRow + 1).maxOfOrNull { it.size } ?: raw.size)
        (0 until width).map { i ->
            raw.getOrNull(i)?.trim()?.takeIf { it.isNotBlank() } ?: "Column ${i + 1}"
        }
    }
    val dataRows = remember(rows) {
        rows.drop(headerRow + 1).filter { r -> r.any { it.isNotBlank() } }
    }
    val sample = dataRows.firstOrNull() ?: emptyList()

    var mapping by remember(rows) {
        mutableStateOf(guessMapping(headers, sample))
    }
    var result by remember { mutableStateOf<ImportResult?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("Map your spreadsheet", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${dataRows.size} rows • ${headers.size} columns • ${state.importFileName}",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(onClick = {
                result = runImport(state, headers, dataRows, mapping)
            }) { Text("Import", fontSize = 12.sp) }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
        ) {
            Text(
                "Tell the app which column holds what. Anything left unmapped is kept as an extra field on the customer.",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            for ((fieldIndex, field) in IMPORT_FIELDS.withIndex()) {
                ColumnMapping(
                    label = field,
                    headers = headers,
                    sample = sample,
                    selected = mapping[fieldIndex],
                    onSelect = { idx ->
                        val copy = mapping.toMutableList()
                        copy[fieldIndex] = idx
                        mapping = copy
                    }
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionCard("Preview") {
                val preview = dataRows.take(3)
                for ((i, row) in preview.withIndex()) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(
                            "${i + 1}.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(20.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            val name = mapping[0]?.let { row.getOrNull(it) } ?: ""
                            val phone = mapping[1]?.let { row.getOrNull(it) } ?: ""
                            Text(
                                name.ifBlank { "(no name)" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildString {
                                    if (phone.isNotBlank()) append(phone)
                                    val v = mapping[3]?.let { row.getOrNull(it) } ?: ""
                                    if (v.isNotBlank()) {
                                        if (isNotEmpty()) append("  •  ")
                                        append("₹").append(ValueParser.format(ValueParser.total(v)))
                                    }
                                },
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { result = runImport(state, headers, dataRows, mapping) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Import ${dataRows.size} rows") }
            Spacer(Modifier.height(24.dp))
        }
    }

    val res = result
    if (res != null) {
        AlertDialog(
            onDismissRequest = {
                result = null
                onClose()
            },
            title = { Text("Import finished", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Added ${res.added} new customers.\n" +
                        "Merged ${res.merged} existing profiles (duplicate amounts are not added twice).\n" +
                        "Skipped ${res.skipped} empty rows."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    result = null
                    onClose()
                }) { Text("Done") }
            }
        )
    }
}

private data class ImportResult(val added: Int, val merged: Int, val skipped: Int)

@Composable
private fun ColumnMapping(
    label: String,
    headers: List<String>,
    sample: List<String>,
    selected: Int?,
    onSelect: (Int?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val sampleText = selected?.let { sample.getOrNull(it)?.take(22)?.takeIf { s -> s.isNotBlank() } }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable { open = true }
    ) {
        Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    selected?.let { headers.getOrNull(it) } ?: "— not mapped —",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (sampleText != null) {
                    Text("e.g. $sampleText", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box {
                Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.width(20.dp))
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    DropdownMenuItem(
                        text = { Text("— not mapped —", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        onClick = {
                            open = false
                            onSelect(null)
                        }
                    )
                    HorizontalDivider()
                    for ((i, h) in headers.withIndex()) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(h, fontSize = 12.5.sp)
                                    val s = sample.getOrNull(i)?.take(24)
                                    if (!s.isNullOrBlank()) {
                                        Text(s, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            },
                            onClick = {
                                open = false
                                onSelect(i)
                            }
                        )
                    }
                }
            }
        }
    }
}

/* ------------------------------ logic ------------------------------ */

private fun guessMapping(headers: List<String>, sample: List<String>): List<Int?> {
    val out = MutableList(IMPORT_FIELDS.size) { null as Int? }
    val lowered = headers.map { it.lowercase() }

    // 1. header names are the strongest signal
    fun byHeader(vararg needles: String): Int? =
        lowered.indexOfFirst { h -> needles.any { h.contains(it) } }.takeIf { it >= 0 }

    out[0] = byHeader("name", "customer", "party", "client")
    out[1] = byHeader("phone", "mobile", "contact no", "whatsapp", "cell")
    out[2] = byHeader("address", "location", "city", "place")
    out[3] = byHeader("value", "amount", "purchase", "price", "invest")
    out[4] = byHeader("policy", "folio")
    out[5] = byHeader("premium")
    out[6] = byHeader("renewal", "due date", "maturity")

    // 2. fall back to inspecting the first data row
    for ((i, cell) in sample.withIndex()) {
        if (out.contains(i)) continue
        val text = cell.trim()
        if (text.isEmpty()) continue
        val digits = text.filter { it.isDigit() }
        val isNumber = text.replace(",", "").replace(".", "").all { it.isDigit() }
        val isDate = Regex("""^\d{1,2}[/-]\d{1,2}[/-]\d{2,4}$""").matches(text)

        if (out[6] == null && isDate) { out[6] = i; continue }
        if (out[1] == null && digits.length in 10..13 && !text.contains('/')) { out[1] = i; continue }
        if (out[3] == null && isNumber && text.length < 12) { out[3] = i; continue }
        if (out[0] == null && !text.any { it.isDigit() } && text.length in 3..40 &&
            !text.contains(',') && !text.contains('@')
        ) { out[0] = i; continue }
        if (out[2] == null && (text.contains(',') || (text.length > 12 && text.any { it.isDigit() }))) {
            out[2] = i
            continue
        }
        if (out[4] == null && text.length in 6..20 && text.any { it.isDigit() } && !isNumber) { out[4] = i }
    }
    return out
}

private fun runImport(
    state: CrmState,
    headers: List<String>,
    rows: List<List<String>>,
    mapping: List<Int?>
): ImportResult {
    var added = 0
    var merged = 0
    var skipped = 0

    fun cell(row: List<String>, field: Int): String =
        mapping[field]?.let { row.getOrNull(it)?.trim() ?: "" } ?: ""

    for (row in rows) {
        val name = cell(row, 0)
        val phone = cell(row, 1)
        val address = cell(row, 2)
        val value = cell(row, 3)
        val policy = cell(row, 4)
        val premium = cell(row, 5)
        val renewal = cell(row, 6)

        if (name.isBlank() && phone.isBlank()) {
            skipped++
            continue
        }

        val mappedIdx = mapping.filterNotNull().toSet()
        val extra = LinkedHashMap<String, String>()
        for ((i, h) in headers.withIndex()) {
            if (i in mappedIdx) continue
            val v = row.getOrNull(i)?.trim() ?: ""
            if (v.isNotBlank()) extra[h] = v
        }

        val existing = state.customers.findDuplicate(phone, name)
        if (existing != null) {
            merged++
            if (value.isNotBlank()) existing.value = ValueParser.merge(existing.value, value)
            if (premium.isNotBlank()) existing.premium = ValueParser.merge(existing.premium, premium)
            if (policy.isNotBlank() && existing.policyNo.isBlank()) existing.policyNo = policy
            if (renewal.isNotBlank() && existing.renewalDate.isBlank()) existing.renewalDate = renewal
            if (address.isNotBlank() && !existing.address.contains(address)) {
                existing.address =
                    if (existing.address.isBlank()) address else existing.address + " | " + address
            }
            for ((k, v) in extra) {
                val old = existing.extra[k]
                if (old.isNullOrBlank()) existing.extra[k] = v
                else if (!old.contains(v)) existing.extra[k] = "$old | $v"
            }
            existing.log("Merged a spreadsheet row")
        } else {
            val c = Customer(
                id = System.currentTimeMillis().toString() + (100..999).random() + added,
                name = name,
                phone = phone,
                address = address,
                value = value,
                policyNo = policy,
                premium = premium,
                renewalDate = renewal
            )
            for ((k, v) in extra) c.extra[k] = v
            c.log("Imported from ${state.importFileName}")
            state.add(c)
            added++
        }
    }

    state.persist()
    state.page = 1
    return ImportResult(added, merged, skipped)
}
