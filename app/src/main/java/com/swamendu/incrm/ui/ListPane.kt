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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.SortKey
import com.swamendu.incrm.Status
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.applyFilter
import com.swamendu.incrm.totals
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.swamendu.incrm.Dates

@Composable
fun ListPane(
    state: CrmState,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onImport: () -> Unit
) {
    val ctx = LocalContext.current
    var showFilters by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var minText by remember { mutableStateOf("") }
    var maxText by remember { mutableStateOf("") }

    val filtered = state.customers.toList().applyFilter(state.filter)
    val totals = filtered.totals()
    val totalPages = if (filtered.isEmpty()) 1 else ((filtered.size - 1) / state.pageSize) + 1
    val page = state.page.coerceIn(1, totalPages)
    val start = (page - 1) * state.pageSize
    val paged = filtered.drop(start).take(state.pageSize)

    Column(Modifier.fillMaxSize()) {

        /* ---------------- search + filters ---------------- */
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.filter.query,
                        onValueChange = {
                            state.filter = state.filter.copy(query = it)
                            state.page = 1
                        },
                        placeholder = { Text("Search name, phone, policy…", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, null, Modifier.size(18.dp))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Box {
                        IconButton(onClick = { sortOpen = true }) {
                            Icon(AppIcons.Sort, "Sort", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                            val options = listOf(
                                Triple("Name A–Z", SortKey.NAME, true),
                                Triple("Name Z–A", SortKey.NAME, false),
                                Triple("Value high → low", SortKey.VALUE, false),
                                Triple("Value low → high", SortKey.VALUE, true),
                                Triple("Premium high → low", SortKey.PREMIUM, false),
                                Triple("Renewal soonest", SortKey.RENEWAL, true),
                                Triple("Address A–Z", SortKey.ADDRESS, true),
                                Triple("Default order", SortKey.NONE, true)
                            )
                            for ((label, key, asc) in options) {
                                DropdownMenuItem(
                                    text = { Text(label, fontSize = 13.sp) },
                                    onClick = {
                                        state.filter = state.filter.copy(sort = key, asc = asc)
                                        state.page = 1
                                        sortOpen = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(
                            AppIcons.Filter,
                            "Filters",
                            Modifier.size(20.dp),
                            tint = if (showFilters) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (showFilters) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Chip("All", state.filter.status == null) {
                            state.filter = state.filter.copy(status = null)
                            state.page = 1
                        }
                        for (s in Status.all) {
                            Chip(s.label, state.filter.status == s) {
                                state.filter = state.filter.copy(status = if (state.filter.status == s) null else s)
                                state.page = 1
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = minText,
                            onValueChange = {
                                minText = it
                                state.filter = state.filter.copy(minValue = it.toDoubleOrNull())
                                state.page = 1
                            },
                            placeholder = { Text("Min ₹", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text("  –  ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = {
                                maxText = it
                                state.filter = state.filter.copy(maxValue = it.toDoubleOrNull())
                                state.page = 1
                            },
                            placeholder = { Text("Max ₹", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (minText.isNotEmpty() || maxText.isNotEmpty() || state.filter.status != null) {
                            TextButton(onClick = {
                                minText = ""
                                maxText = ""
                                state.filter = state.filter.copy(status = null, minValue = null, maxValue = null)
                            }) { Text("Clear", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        /* ---------------- totals ---------------- */
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            StatTile("Leads", totals.count.toString(), MaterialTheme.colorScheme.onSurface)
            StatTile("Value", "₹" + ValueParser.format(totals.value), ColorGreen)
            StatTile("Premium", "₹" + ValueParser.format(totals.premium), ColorIndigo)
            StatTile("Hot", totals.hot.toString(), ColorRed)
            StatTile("Renewals ≤30d", totals.dueSoon.toString(), ColorAmber)
            StatTile("Overdue", totals.overdue.toString(), ColorRed)
        }

        /* ---------------- list ---------------- */
        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f)) {
                EmptyState(
                    if (state.customers.isEmpty()) "No customers yet" else "Nothing matches",
                    if (state.customers.isEmpty())
                        "Add a lead, or import your Excel sheet to get started."
                    else
                        "Try clearing the search or the filters."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp
                ),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(paged, key = { it.id }) { c ->
                    CustomerRow(
                        c = c,
                        onOpen = { onOpen(c.id) },
                        onStatus = { state.setStatus(c.id, it) },
                        onCall = {
                            val d = com.swamendu.incrm.Phone.digits(c.phone)
                            if (d.isNotEmpty()) openUrl(ctx, "tel:$d")
                            else toast(ctx, "No phone number saved.")
                        },
                        onWhatsApp = {
                            val d = com.swamendu.incrm.Phone.withCountryCode(c.phone)
                            if (d.length >= 10) openUrl(ctx, "https://wa.me/$d")
                            else toast(ctx, "No phone number saved.")
                        },
                        onSms = {
                            val d = com.swamendu.incrm.Phone.digits(c.phone)
                            if (d.isNotEmpty()) openUrl(ctx, "sms:$d")
                            else toast(ctx, "No phone number saved.")
                        },
                        onMap = {
                            if (c.address.isNotBlank())
                                openUrl(
                                    ctx,
                                    "https://www.google.com/maps/search/?api=1&query=" +
                                        android.net.Uri.encode(c.address)
                                )
                            else toast(ctx, "No address saved.")
                        }
                    )
                }
            }

            /* ---------------- pagination ---------------- */
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Showing ${start + 1}–${minOf(start + state.pageSize, filtered.size)} of ${filtered.size}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = page > 1,
                        onClick = { state.page = page - 1 }
                    ) { Text("Prev", fontSize = 12.sp) }
                    Text("$page / $totalPages", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(
                        enabled = page < totalPages,
                        onClick = { state.page = page + 1 }
                    ) { Text("Next", fontSize = 12.sp) }
                }
            }
        }
    }
}

private val ColorGreen = androidx.compose.ui.graphics.Color(0xFF15803D)
private val ColorIndigo = androidx.compose.ui.graphics.Color(0xFF4338CA)
private val ColorRed = androidx.compose.ui.graphics.Color(0xFFB91C1C)
private val ColorAmber = androidx.compose.ui.graphics.Color(0xFFB45309)

@Composable
private fun CustomerRow(
    c: Customer,
    onOpen: () -> Unit,
    onStatus: (Status) -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onSms: () -> Unit,
    onMap: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().clickable { onOpen() }
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        c.name.ifBlank { "Unknown name" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (c.name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MonoBadge(c.phone.ifBlank { "no phone" })
                        if (c.policyNo.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            MonoBadge("Policy " + c.policyNo, ColorIndigo)
                        }
                    }
                }
                StatusSelector(c.status, onStatus)
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val total = c.totalValue()
                    Text(
                        if (total > 0) "₹" + ValueParser.format(total) else "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorGreen
                    )
                    if (c.value.contains('+')) {
                        Text(
                            "(" + c.value + ")",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (c.premium.isNotBlank()) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("premium", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "₹" + ValueParser.format(c.totalPremium()),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ColorIndigo
                        )
                    }
                }
            }

            if (c.address.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    c.address,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (c.renewalDate.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                val overdue = Dates.isRenewalOverdue(c.renewalDate)
                val soon = Dates.isRenewalDue(c.renewalDate)
                Text(
                    "Renewal " + c.renewalDate +
                        if (overdue) "  •  overdue" else if (soon) "  •  due soon" else "",
                    fontSize = 10.5.sp,
                    fontWeight = if (overdue || soon) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        overdue -> ColorRed
                        soon -> ColorAmber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActionIcon(AppIcons.WhatsApp, ColorGreen, "WhatsApp", onClick = onWhatsApp)
                Spacer(Modifier.width(6.dp))
                ActionIcon(Icons.Filled.Call, ColorBlue, "Call", onClick = onCall)
                Spacer(Modifier.width(6.dp))
                ActionIcon(AppIcons.Message, ColorAmber, "SMS", onClick = onSms)
                Spacer(Modifier.width(6.dp))
                ActionIcon(Icons.Filled.Place, ColorViolet, "Map", onClick = onMap)
                Spacer(Modifier.weight(1f))
                if (c.notes.isNotEmpty()) {
                    Text(
                        "${c.notes.size} note" + if (c.notes.size > 1) "s" else "",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private val ColorBlue = androidx.compose.ui.graphics.Color(0xFF1D4ED8)
private val ColorViolet = androidx.compose.ui.graphics.Color(0xFF7E22CE)
