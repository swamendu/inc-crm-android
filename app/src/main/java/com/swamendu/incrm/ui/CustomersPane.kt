package com.swamendu.incrm.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.swamendu.incrm.Phone
import com.swamendu.incrm.SortKey
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.applyFilter

@Composable
fun CustomersPane(
    state: CrmState,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit
) {
    val ctx = LocalContext.current
    var sortOpen by remember { mutableStateOf(false) }

    val filtered = remember(
        state.customers.size,
        state.filter.query,
        state.filter.stage,
        state.filter.minSpend,
        state.filter.sort,
        state.filter.asc
    ) {
        state.customers.toList().applyFilter(state.filter, state.searchIndex)
    }

    Column(Modifier.fillMaxSize()) {

        /* search + sort */
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.filter.query,
                        onValueChange = { state.filter = state.filter.copy(query = it) },
                        placeholder = { Text("Search name, phone, product, bill…", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        IconButton(onClick = { sortOpen = true }) {
                            Icon(AppIcons.Sort, "Sort", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                            val options = listOf(
                                Triple("Spend: high to low", SortKey.SPEND, false),
                                Triple("Spend: low to high", SortKey.SPEND, true),
                                Triple("Name A–Z", SortKey.NAME, true),
                                Triple("Recently purchased", SortKey.RECENT, false),
                                Triple("Most purchases", SortKey.PURCHASES, false)
                            )
                            for ((label, key, asc) in options) {
                                DropdownMenuItem(
                                    text = { Text(label, fontSize = 13.sp) },
                                    onClick = {
                                        state.filter = state.filter.copy(sort = key, asc = asc)
                                        sortOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(7.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Chip("All (${state.customers.size})", state.filter.stage == null) {
                        state.filter = state.filter.copy(stage = null)
                    }
                    for (s in Stage.all) {
                        val n = state.customers.count { it.stage == s }
                        if (n == 0 && state.filter.stage != s) continue
                        Chip("${s.label} ($n)", state.filter.stage == s) {
                            state.filter = state.filter.copy(stage = if (state.filter.stage == s) null else s)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f)) {
                EmptyState(
                    if (state.customers.isEmpty()) "No customers yet" else "Nothing matches",
                    if (state.customers.isEmpty())
                        "Import a spreadsheet or add a customer to get started."
                    else
                        "Try a different search or clear the stage filter."
                ) {
                    if (state.customers.isEmpty()) {
                        androidx.compose.material3.Button(onClick = onAdd) {
                            Text("Add customer", fontSize = 12.5.sp)
                        }
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${filtered.size} customers",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "₹" + ValueParser.compact(filtered.sumOf { it.totalSpend }),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreen
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 12.dp, end = 12.dp, bottom = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { c ->
                    CustomerCard(
                        c = c,
                        onClick = { onOpen(c.id) },
                        onCall = {
                            val d = Phone.digits(c.phone)
                            if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerCard(
    c: Customer,
    onClick: () -> Unit,
    onCall: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column(Modifier.padding(11.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 38)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        c.name.ifBlank { "Unknown name" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        Phone.pretty(c.phone),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "₹" + ValueParser.compact(c.totalSpend),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandGreen
                    )
                    Text(
                        if (c.purchaseCount == 1) "1 purchase" else "${c.purchaseCount} purchases",
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StagePill(c.stage)
                Spacer(Modifier.width(6.dp))
                val last = c.lastPurchase
                if (last?.dateMillis != null) {
                    Text(
                        "last " + Dates.formatDay(last.dateMillis),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.weight(1f))
                if (c.address.isNotBlank()) {
                    Text(
                        c.address,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(120.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(30.dp)
                        .background(BrandBlueMid.copy(alpha = 0.09f), RoundedCornerShape(9.dp))
                        .clickable { onCall() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Call, "Call", Modifier.size(15.dp), tint = BrandBlueMid)
                }
            }
        }
    }
}

