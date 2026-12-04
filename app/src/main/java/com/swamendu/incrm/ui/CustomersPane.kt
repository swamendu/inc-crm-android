package com.swamendu.incrm.ui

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
import androidx.compose.material3.Text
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
import com.swamendu.incrm.FollowUp
import com.swamendu.incrm.Phone
import com.swamendu.incrm.SortKey
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.applyFilter
import com.swamendu.incrm.followUp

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
        state.filter.dueOnly,
        state.filter.sort,
        state.filter.asc
    ) {
        state.customers.toList().applyFilter(state.filter, state.searchIndex)
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.filter.query,
                    onValueChange = { state.filter = state.filter.copy(query = it) },
                    placeholder = { Text("Name, phone, product, bill…", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(17.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { sortOpen = true }) {
                        Icon(AppIcons.Sort, "Sort", Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                        val options = listOf(
                            Triple("Spend, high to low", SortKey.SPEND, false),
                            Triple("Spend, low to high", SortKey.SPEND, true),
                            Triple("Name A–Z", SortKey.NAME, true),
                            Triple("Recently purchased", SortKey.RECENT, false),
                            Triple("Most purchases", SortKey.PURCHASES, false),
                            Triple("Follow-up date", SortKey.FOLLOWUP, true)
                        )
                        for ((label, key, asc) in options) {
                            DropdownMenuItem(
                                text = { Text(label, fontSize = 12.5.sp) },
                                onClick = {
                                    state.filter = state.filter.copy(sort = key, asc = asc)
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
                }
                Chip("Due now", state.filter.dueOnly) {
                    state.filter = state.filter.copy(dueOnly = !state.filter.dueOnly)
                }
                for (s in Stage.all) {
                    val n = state.customers.count { it.stage == s }
                    if (n == 0 && state.filter.stage != s) continue
                    Chip("${s.label} $n", state.filter.stage == s) {
                        state.filter = state.filter.copy(stage = if (state.filter.stage == s) null else s)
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
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${filtered.size} customers",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "₹" + ValueParser.compact(filtered.sumOf { it.totalSpend }),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Green,
                    style = Tabular
                )
            }

            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(filtered, key = { it.id }) { c ->
                    CustomerRow(c, onClick = { onOpen(c.id) }, onCall = {
                        val d = Phone.digits(c.phone)
                        if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "No phone number.")
                    })
                    Hairline(Modifier.padding(start = 62.dp))
                }
            }
        }
    }
}

@Composable
private fun CustomerRow(c: Customer, onClick: () -> Unit, onCall: () -> Unit) {
    val due = c.followUp()
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 34)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                c.name.ifBlank { "Unknown name" },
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
                "₹" + ValueParser.compact(c.totalSpend),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Green,
                style = Tabular
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                StagePill(c.stage)
                Spacer(Modifier.width(4.dp))
                Text(
                    "${c.purchaseCount}",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = Tabular
                )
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
}
