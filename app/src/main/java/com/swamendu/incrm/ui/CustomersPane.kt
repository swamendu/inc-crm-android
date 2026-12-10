package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.swamendu.incrm.SortKey
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.applyFilter
import com.swamendu.incrm.followUp
import kotlinx.coroutines.delay

@Composable
fun CustomersPane(
    state: CrmState,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onFhc: (String) -> Unit
) {
    val ctx = LocalContext.current
    var menuFor by remember { mutableStateOf<String?>(null) }
    var finMetric by remember { mutableStateOf(0) }          // 0 income · 1 cover · 2 gap · 3 freedom
    var financeFor by remember { mutableStateOf<Customer?>(null) }

    financeFor?.let { fc ->
        FinanceSheet(fc, state) { financeFor = null }
    }
    var sortOpen by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bulkStageOpen by remember { mutableStateOf(false) }
    var confirmBulkDelete by remember { mutableStateOf(false) }

    fun toggle(id: String) {
        selected = if (selected.contains(id)) selected - id else selected + id
    }

    // search is debounced: filtering 3,600 rows on every keystroke is what made it stutter
    var query by remember { mutableStateOf(state.filter.query) }
    LaunchedEffect(query) {
        if (query != state.filter.query) {
            delay(220)
            state.filter = state.filter.copy(query = query)
            state.page = 1
        }
    }

    // counts are computed once per data change, not per frame
    val stageCounts = remember(state.dataVersion, state.customers.size) {
        Stage.all.associateWith { s -> state.customers.count { it.stage == s } }
    }

    val filtered = remember(
        state.dataVersion,
        state.customers.size,
        state.filter.query,
        state.filter.stage,
        state.filter.dueOnly,
        state.filter.sort,
        state.filter.asc
    ) {
        state.customers.toList().applyFilter(state.filter, state.searchIndex)
    }

    val totalPages = if (filtered.isEmpty()) 1 else ((filtered.size - 1) / state.pageSize) + 1
    val page = state.page.coerceIn(1, totalPages)
    val start = (page - 1) * state.pageSize
    val pageItems = filtered.drop(start).take(state.pageSize)
    val pageValue = remember(state.dataVersion, state.customers.size, state.filter.query, state.filter.stage, page) {
        pageItems.count { it.hasFinance }
    }

    Column(Modifier.fillMaxSize()) {

        /* ---- search, filters, view toggle ---- */
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Name, phone, product, bill…", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(17.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    selectMode = !selectMode
                    selected = emptySet()
                }) {
                    Text(
                        if (selectMode) "Cancel" else "Select",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = {
                    state.tableView = !state.tableView
                    Prefs.setTableView(ctx, state.tableView)
                }) {
                    Icon(
                        if (state.tableView) AppIcons.People else AppIcons.Table,
                        if (state.tableView) "Card view" else "Table view",
                        Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Box {
                    IconButton(onClick = { sortOpen = true }) {
                        Icon(AppIcons.Sort, "Sort", Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                        val options = listOf(
                            Triple("Income, high to low", SortKey.SPEND, false),
                            Triple("Income, low to high", SortKey.SPEND, true),
                            Triple("Cover needed, high to low", SortKey.COVER, false),
                            Triple("Gap, high to low", SortKey.GAP, false),
                            Triple("Name A–Z", SortKey.NAME, true),
                            Triple("Recently contacted", SortKey.RECENT, false),
                            Triple("Never contacted", SortKey.NEVER_CONTACTED, false),
                            Triple("Follow-up date", SortKey.FOLLOWUP, true)
                        )
                        for ((label, key, asc) in options) {
                            DropdownMenuItem(
                                text = { Text(label, fontSize = 12.5.sp) },
                                onClick = {
                                    state.filter = state.filter.copy(sort = key, asc = asc)
                                    state.page = 1
                                    sortOpen = false
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Chip("All ${state.customers.size}", state.filter.stage == null && !state.filter.dueOnly) {
                    state.filter = state.filter.copy(stage = null, dueOnly = false)
                    state.page = 1
                }
                Chip("Due now", state.filter.dueOnly) {
                    state.filter = state.filter.copy(dueOnly = !state.filter.dueOnly)
                    state.page = 1
                }
                for (s in Stage.all) {
                    val n = stageCounts[s] ?: 0
                    if (n == 0 && state.filter.stage != s) continue
                    Chip("${s.label} $n", state.filter.stage == s) {
                        state.filter = state.filter.copy(stage = if (state.filter.stage == s) null else s)
                        state.page = 1
                    }
                }
            }
        }
        Hairline()

        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f)) {
                EmptyState(
                    if (state.customers.isEmpty()) "No customers yet" else "Nothing matches",
                    if (state.customers.isEmpty()) "Import a spreadsheet or add a customer."
                    else "Try a different search or clear the filters."
                )
            }
            return@Column
        }

        /* ---- matrix header ---- */
        if (state.tableView) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("NAME", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(
                    text = when (finMetric) { 0 -> "INCOME"; 1 -> "COVER"; 2 -> "GAP"; else -> "FREEDOM" } + " \u21C5",
                    fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(66.dp).clickable { finMetric = (finMetric + 1) % 4 })
                Text("FHA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
                Text("STAGE", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(68.dp))
                Spacer(Modifier.width(30.dp))
            }
            Hairline()
        }

        /* ---- rows ---- */
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(pageItems, key = { it.id + "#" + state.dataVersion }) { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectMode) {
                        Checkbox(
                            checked = selected.contains(c.id),
                            onCheckedChange = { toggle(c.id) },
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                    Box(Modifier.weight(1f)) {
                if (state.tableView) {
                    MatrixRow(c, metric = finMetric, onFinance = { financeFor = c }, onFhc = { onFhc(c.id) }, onClick = {
                        if (selectMode) toggle(c.id) else onOpen(c.id)
                    }, onLongClick = { menuFor = c.id }, onCall = {
                        val d = Phone.digits(c.phone)
                        if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                    }, menu = {
                        CustomerMenu(
                            c = c, state = state,
                            expanded = menuFor == c.id,
                            onDismiss = { menuFor = null },
                            onEdit = { state.editorId = c.id; state.editorOpen = true },
                            onFhc = { onFhc(c.id) },
                            onOpen = { onOpen(c.id) }
                        )
                    })
                } else {
                    CustomerRow(c, onClick = {
                        if (selectMode) toggle(c.id) else onOpen(c.id)
                    }, onLongClick = { menuFor = c.id }, onCall = {
                        val d = Phone.digits(c.phone)
                        if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                    }, menu = {
                        CustomerMenu(
                            c = c, state = state,
                            expanded = menuFor == c.id,
                            onDismiss = { menuFor = null },
                            onEdit = { state.editorId = c.id; state.editorOpen = true },
                            onFhc = { onFhc(c.id) },
                            onOpen = { onOpen(c.id) }
                        )
                    })
                }
                    }
                }
            }
        }

        if (selectMode) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${selected.size} selected",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    TextButton(onClick = { bulkStageOpen = true }, enabled = selected.isNotEmpty()) {
                        Text("Stage", fontSize = 11.5.sp)
                    }
                    DropdownMenu(expanded = bulkStageOpen, onDismissRequest = { bulkStageOpen = false }) {
                        for (st in Stage.all) {
                            DropdownMenuItem(
                                text = { Text(st.label, fontSize = 12.5.sp) },
                                onClick = {
                                    state.bulkStage(selected, st)
                                    bulkStageOpen = false
                                    toast(ctx, "${selected.size} moved to ${st.label}")
                                    selected = emptySet()
                                }
                            )
                        }
                    }
                }
                TextButton(
                    enabled = selected.isNotEmpty(),
                    onClick = {
                        state.bulkFollowUp(selected, Dates.formatDay(System.currentTimeMillis() + 3L * 86_400_000L))
                        toast(ctx, "Follow-up set to +3 days for ${selected.size}")
                        selected = emptySet()
                    }
                ) { Text("+3d", fontSize = 11.5.sp) }
                TextButton(
                    enabled = selected.isNotEmpty(),
                    onClick = {
                        if (!confirmBulkDelete) {
                            confirmBulkDelete = true
                        } else {
                            val n = state.bulkDelete(selected)
                            toast(ctx, "Deleted $n customer" + (if (n == 1) "" else "s") + ".")
                            selected = emptySet()
                            confirmBulkDelete = false
                            selectMode = false
                        }
                    }
                ) {
                    Text(
                        if (confirmBulkDelete) "Confirm?" else "Delete",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Hairline()
        } else {
        /* ---- pagination ---- */
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${start + 1}–${minOf(start + state.pageSize, filtered.size)} of ${filtered.size}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "$pageValue with income",
                    fontSize = 9.5.sp,
                    color = Green,
                    style = Tabular
                )
            }
            TextButton(enabled = page > 1, onClick = { state.page = page - 1 }) {
                Text("Prev", fontSize = 11.5.sp)
            }
            Text(
                "$page / $totalPages",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                style = Tabular
            )
            TextButton(enabled = page < totalPages, onClick = { state.page = page + 1 }) {
                Text("Next", fontSize = 11.5.sp)
            }
        }
        Hairline()
        }
    }
}

/* ---------------- matrix row ---------------- */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MatrixRow(
    c: Customer,
    metric: Int,
    onFinance: () -> Unit,
    onFhc: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCall: () -> Unit,
    menu: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
    val due = c.followUp()
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                c.name.ifBlank { com.swamendu.incrm.Phone.pretty(c.phone) },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                Phone.pretty(c.phone),
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = Tabular,
                maxLines = 1
            )
            if (due == FollowUp.OVERDUE || due == FollowUp.TODAY) {
                Text(
                    if (due == FollowUp.OVERDUE) "overdue" else "due today",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (due == FollowUp.OVERDUE) Red else Indigo
                )
            } else if (c.hasFinance) {
                Text(
                    "gap " + ValueParser.compact(c.coverGap),
                    fontSize = 8.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = when {
                !c.hasFinance -> "\uFF0B"
                metric == 1 -> "₹" + ValueParser.compact(c.coverRequired)
                metric == 2 -> "₹" + ValueParser.compact(c.coverGap)
                metric == 3 -> "₹" + ValueParser.compact(c.monthlyExpense * 300)
                else -> "₹" + ValueParser.compact(c.incomePerYear)
            },
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (!c.hasFinance) MaterialTheme.colorScheme.primary else Green,
            modifier = Modifier.width(66.dp).clickable { onFinance() },
            maxLines = 1,
            style = Tabular
        )
        // financial health score, or N/A which opens the check-up
        Box(Modifier.width(42.dp).clickable { onFhc() }) {
            if (c.screened) {
                val tone = when (c.fhcZone) {
                    "green" -> Color(0xFF15803D)
                    "amber" -> Color(0xFFB45309)
                    else -> Color(0xFFB91C1C)
                }
                Text(
                    String.format(java.util.Locale.ROOT, "%.0f", c.fhcScore),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = tone,
                    style = Tabular
                )
            } else {
                Text(
                    "N/A",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Box(Modifier.width(68.dp)) { StagePill(c.stage) }
        Box(
            Modifier
                .size(28.dp)
                .background(Indigo.copy(alpha = 0.07f), RoundedCornerShape(7.dp))
                .clickable { onCall() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Call, "Call", Modifier.size(13.dp), tint = Indigo)
        }
    }
    Hairline()

        menu()
    }
}

/* ---------------- card row ---------------- */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CustomerRow(c: Customer, onClick: () -> Unit, onLongClick: () -> Unit, onCall: () -> Unit, menu: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
    val due = c.followUp()
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(c.name.ifBlank { "#" }, c.id.hashCode(), 34)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                c.name.ifBlank { com.swamendu.incrm.Phone.pretty(c.phone) },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Phone.pretty(c.phone),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = Tabular
                )
                if (due == FollowUp.TODAY || due == FollowUp.OVERDUE) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (due == FollowUp.OVERDUE) "overdue" else "due today",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (due == FollowUp.OVERDUE) Red else Indigo
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (c.hasFinance) "₹" + ValueParser.compact(c.incomePerYear) else "—",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Green,
                style = Tabular
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                StagePill(c.stage)
                Spacer(Modifier.width(4.dp))
                Text(if (c.hasFinance) ValueParser.compact(c.coverGap) else "—", fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = Tabular)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(30.dp)
                .background(Indigo.copy(alpha = 0.07f), RoundedCornerShape(8.dp))
                .clickable { onCall() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Call, "Call", Modifier.size(14.dp), tint = Indigo)
        }
    }
    Hairline(Modifier.padding(start = 60.dp))

        menu()
    }
}
