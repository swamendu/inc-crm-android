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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.Phone
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.totals

@Composable
fun DashboardPane(
    state: CrmState,
    onOpenCustomer: (String) -> Unit,
    onGoCustomers: () -> Unit,
    onImport: () -> Unit
) {
    val all = state.customers.toList()
    val t = all.totals()

    val stageCounts = Stage.all.associateWith { s -> all.count { it.stage == s } }
    val top = all.sortedByDescending { it.totalSpend }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val notice = state.notice
        if (notice != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Text(
                            notice,
                            fontSize = 11.5.sp,
                            color = Color(0xFF92400E),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Dismiss",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(start = 8.dp).clickableText { state.notice = null }
                        )
                    }
                }
            }
        }

        if (all.isEmpty()) {
            item {
                EmptyState(
                    "No customers yet",
                    "Import the sales spreadsheet from your outlet — the app groups every bill " +
                        "by mobile number and adds up what each customer spent."
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onImport) { Text("Import Excel", fontSize = 12.5.sp) }
                        OutlinedButton(onClick = {
                            state.editorId = null
                            state.editorOpen = true
                        }) { Text("Add manually", fontSize = 12.5.sp) }
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    "Customers", ValueParser.format(t.customers.toDouble()),
                    "${t.purchases} purchases", BrandBlueMid, Modifier.weight(1f)
                )
                KpiCard(
                    "Total spend", "₹" + ValueParser.compact(t.spend),
                    "all time", BrandGreen, Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    "Avg per customer", "₹" + ValueParser.compact(t.avgSpend),
                    "lifetime", BrandTeal, Modifier.weight(1f)
                )
                KpiCard(
                    "Policies sold", t.sold.toString(),
                    "${t.followUps} need follow-up", BrandAmber, Modifier.weight(1f)
                )
            }
        }

        item {
            SectionCard("Pipeline") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (s in Stage.all) {
                        val count = stageCounts[s] ?: 0
                        val fraction = if (t.customers == 0) 0f else count.toFloat() / t.customers
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                s.label,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(96.dp)
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(99.dp))
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                                        .height(7.dp)
                                        .background(stageColors(s).second.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                                )
                            }
                            Text(
                                count.toString(),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(38.dp).padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "Top customers by spend",
                trailing = {
                    TextButton(onClick = onGoCustomers) {
                        Text("View all", fontSize = 10.5.sp)
                    }
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (c in top) {
                        TopCustomerRow(c) { onOpenCustomer(c.id) }
                    }
                }
            }
        }

        item {
            SectionCard("Quick actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onImport, modifier = Modifier.weight(1f)) {
                        Icon(AppIcons.Upload, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            state.editorId = null
                            state.editorOpen = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.People, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add customer", fontSize = 12.5.sp)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun TopCustomerRow(c: Customer, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(c.name.ifBlank { "?" }, c.id.hashCode(), 34)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                c.name.ifBlank { "Unknown" },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    append(Phone.pretty(c.phone))
                    if (c.purchaseCount > 0) append("  •  ${c.purchaseCount} purchase")
                    if (c.purchaseCount > 1) append("s")
                },
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "₹" + ValueParser.compact(c.totalSpend),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreen
            )
            val last = c.lastPurchase?.dateMillis
            if (last != null) {
                Text(
                    Dates.formatDay(last),
                    fontSize = 9.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
