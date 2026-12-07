package com.swamendu.incrm.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.ImportField
import com.swamendu.incrm.S
import com.swamendu.incrm.Phone
import com.swamendu.incrm.ValueParser

/** The only columns a calling list actually needs. */
private val PRIMARY_FIELDS = listOf(
    ImportField.NAME, ImportField.PHONE, ImportField.ADDRESS, ImportField.PINCODE
)

/** Detected automatically; shown only if the user wants to correct them. */
private val ADVANCED_FIELDS = listOf(
    ImportField.ALT_PHONE, ImportField.DISTRICT, ImportField.AMOUNT,
    ImportField.DATE, ImportField.BILL, ImportField.PRODUCT, ImportField.BRAND,
    ImportField.QTY, ImportField.SALESMAN, ImportField.SALESMAN_PHONE
)

@Composable
fun ImportPane(
    state: CrmState,
    onPickContacts: () -> Unit,
    onPickFile: () -> Unit,
    onOpenCustomer: (String) -> Unit
) {
    when (state.importStage) {
        ImportStage.IDLE -> IdleImport(state, onPickFile, onPickContacts)
        ImportStage.PARSING -> BusyImport(
            title = "Reading " + state.importFileName,
            subtitle = "Parsing rows…",
            progress = state.importProgress
        )
        ImportStage.MAPPING -> MappingImport(state)
        ImportStage.IMPORTING -> BusyImport(
            title = "Importing",
            subtitle = state.importProgress.label,
            progress = state.importProgress
        )
        ImportStage.DONE -> DoneImport(state, onOpenCustomer)
    }
}

/* ---------------------------------------------------------------- */
@Composable
private fun IdleImport(state: CrmState, onPickFile: () -> Unit, onPickContacts: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard("Import a sales spreadsheet") {
            Text(
                "Pick the .xlsx file your billing software exports. The app reads it, groups every " +
                    "bill by mobile number, and adds up what each customer spent — no duplicates.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onPickFile, modifier = Modifier.fillMaxWidth()) {
                Icon(AppIcons.Upload, null, Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Choose Excel file", fontSize = 13.sp)
            }
        }

        val err = state.importError
        if (err != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEE2E2),
                border = BorderStroke(1.dp, Color(0xFFFECACA)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(err, fontSize = 11.5.sp, color = Color(0xFF991B1B), modifier = Modifier.padding(12.dp))
            }
        }

        SectionCard(S.get("i.phone", state.lang)) {
            Text(
                "Pull names and numbers straight from your contact list. Numbers already in " +
                    "the CRM are skipped, so it only ever adds new people.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPickContacts, modifier = Modifier.fillMaxWidth()) {
                Icon(AppIcons.People, null, Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import from contacts", fontSize = 13.sp)
            }
        }

        SectionCard("How merging works") {
            Bullet("A customer is identified by their 10-digit mobile number.")
            Bullet("Buying twice does not create two customers — the spend is added to the same profile.")
            Bullet("Re-importing the same file changes nothing: identical bills are ignored.")
            Bullet("If a bill number is missing, date + product + amount is used to spot the repeat.")
        }

        if (state.canUndoImport) {
            SectionCard("Last import") {
                Text(
                    "A snapshot from before your last import is still saved.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { state.undoImport() }) {
                    Text(S.get("u.undoImport"), fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Box(
            Modifier.padding(top = 6.dp).size(5.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
        )
        Spacer(Modifier.width(9.dp))
        Text(text, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* ---------------------------------------------------------------- */
@Composable
private fun BusyImport(
    title: String,
    subtitle: String,
    progress: com.swamendu.incrm.ImportProgress
) {
    val fraction = if (progress.total > 0) progress.done.toFloat() / progress.total else 0f
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(58.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Table, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(
            if (progress.total > 0) "$subtitle • ${progress.done} of ${progress.total} rows"
            else "$subtitle • ${progress.done} rows",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        if (progress.total > 0) {
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(0.8f).height(7.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(0.8f).height(7.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Keep this screen open — large files take a few seconds.",
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/* ---------------------------------------------------------------- */
@Composable
private fun MappingImport(state: CrmState) {
    val headers = state.importHeaders
    val rows = state.importRows ?: return
    val sample = rows.firstOrNull() ?: emptyList()

    Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(S.get("i.check", state.lang), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${rows.size} rows • ${headers.size} columns • ${state.importFileName}",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = { state.resetImportFlow() }) { Text(S.get("u.cancel"), fontSize = 12.sp) }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Name, phone, address and pincode are all this needs. The rest is read in the background.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            var showAdvanced by remember { mutableStateOf(false) }

            for (field in PRIMARY_FIELDS) {
                ColumnPicker(
                    field = field,
                    headers = headers,
                    sample = sample,
                    selected = state.importMapping[field],
                    onSelect = { idx ->
                        val next = state.importMapping.toMutableMap()
                        if (idx == null) next.remove(field) else next[field] = idx
                        state.importMapping = next
                    }
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().clickable { showAdvanced = !showAdvanced }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showAdvanced) "Hide extra columns" else "Extra columns (detected automatically)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(if (showAdvanced) "▴" else "▾", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
            }
            if (showAdvanced) {
                Text(
                    "Date, bill number and product are read in the background to spot repeat bills " +
                        "and draw the trend chart. Change them only if the preview looks wrong.",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                for (field in ADVANCED_FIELDS) {
                    ColumnPicker(
                        field = field,
                        headers = headers,
                        sample = sample,
                        selected = state.importMapping[field],
                        onSelect = { idx ->
                            val next = state.importMapping.toMutableMap()
                            if (idx == null) next.remove(field) else next[field] = idx
                            state.importMapping = next
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionCard(S.get("i.preview", state.lang)) {
                for ((i, row) in rows.take(3).withIndex()) {
                    val name = state.importMapping[ImportField.NAME]?.let { row.getOrNull(it) } ?: ""
                    val phone = state.importMapping[ImportField.PHONE]?.let { row.getOrNull(it) } ?: ""
                    val amount = state.importMapping[ImportField.AMOUNT]?.let { row.getOrNull(it) } ?: ""
                    val product = state.importMapping[ImportField.PRODUCT]?.let { row.getOrNull(it) } ?: ""
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Text(
                            "${i + 1}.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(20.dp)
                        )
                        Column(Modifier.weight(1f)) {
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
                                    if (amount.isNotBlank()) {
                                        if (isNotEmpty()) append("  •  ")
                                        append("₹").append(ValueParser.format(ValueParser.amountOf(amount)))
                                    }
                                    if (product.isNotBlank()) {
                                        if (isNotEmpty()) append("  •  ")
                                        append(product)
                                    }
                                },
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Column(Modifier.padding(12.dp)) {
                val preview = remember(rows, state.importMapping) { previewOf(rows, state.importMapping) }
                Text(
                    "${ValueParser.format(preview.first.toDouble())} customers · " +
                        "${ValueParser.format(rows.size.toDouble())} purchases · ₹" +
                        ValueParser.format(preview.second),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                val hasPhone = state.importMapping.containsKey(ImportField.PHONE)
                if (!hasPhone) {
                    Text(
                        "Map the mobile number column — without it duplicates cannot be merged.",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Button(
                    enabled = hasPhone,
                    onClick = { state.runImport() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import ${rows.size} rows", fontSize = 13.sp)
                }
            }
        }
    }
}

/** Cheap dry-run: how many distinct numbers, and the total value, without touching data. */
private fun previewOf(rows: List<List<String>>, mapping: Map<ImportField, Int>): Pair<Int, Double> {
    val phoneIdx = mapping[ImportField.PHONE]
    val amountIdx = mapping[ImportField.AMOUNT]
    val qtyIdx = mapping[ImportField.QTY]
    val phones = HashSet<String>()
    var total = 0.0
    for (r in rows) {
        val p = phoneIdx?.let { r.getOrNull(it) }?.let { Phone.normalise(it) } ?: ""
        if (p.length >= 7) phones.add(p)
        val qty = qtyIdx?.let { r.getOrNull(it) }?.toDoubleOrNull()?.takeIf { q -> q > 0 } ?: 1.0
        total += ValueParser.partAmount(amountIdx?.let { r.getOrNull(it) } ?: "") * qty
    }
    return phones.size to total
}

@Composable
private fun ColumnPicker(
    field: ImportField,
    headers: List<String>,
    sample: List<String>,
    selected: Int?,
    onSelect: (Int?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val sampleText = selected?.let { sample.getOrNull(it)?.take(24)?.takeIf { s -> s.isNotBlank() } }

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { open = true }
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(field.label, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        text = {
                            Text(
                                "— not mapped —",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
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
                                    val s = sample.getOrNull(i)?.take(26)
                                    if (!s.isNullOrBlank()) {
                                        Text(
                                            s,
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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

/* ---------------------------------------------------------------- */
@Composable
private fun DoneImport(state: CrmState, onOpenCustomer: (String) -> Unit) {
    val r = state.importResult
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard("Import finished") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).background(Color(0xFFDCFCE7), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = Color(0xFF166534), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(
                        if (r == null) "Done" else "${r.added} new customers",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (r == null) "" else "₹" + ValueParser.format(r.totalValue) + " of purchases added",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (r != null) {
                Spacer(Modifier.height(12.dp))
                StatLine("New customers", r.added.toString())
                StatLine("Existing customers updated", r.updated.toString())
                StatLine("Purchases added", r.purchases.toString())
                StatLine("Duplicate rows ignored", r.duplicates.toString())
                StatLine("Rows skipped (no name or phone)", r.skipped.toString())
                StatLine("Staff purchases ignored", r.staffSkipped.toString())
                StatLine("Shop entries ignored", r.shopSkipped.toString())
                if (r.removedExisting > 0) {
                    StatLine("Staff records removed from the list", r.removedExisting.toString())
                }
                StatLine("Value added", "₹" + ValueParser.format(r.totalValue))
            }
        }

        Button(
            onClick = {
                state.resetImportFlow()
                state.tab = Tab.CUSTOMERS
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(S.get("u.viewCustomers"), fontSize = 13.sp) }

        if (state.canUndoImport) {
            OutlinedButton(
                onClick = { state.undoImport() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Undo this import", fontSize = 13.sp) }
        }

        OutlinedButton(
            onClick = { state.resetImportFlow() },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Import another file", fontSize = 13.sp) }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.5.dp)) {
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
