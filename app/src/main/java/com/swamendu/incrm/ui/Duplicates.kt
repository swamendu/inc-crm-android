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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Phone
import com.swamendu.incrm.S
import com.swamendu.incrm.ValueParser

/**
 * Possible duplicates: the same name saved under different numbers.
 * Phone-only merging cannot catch these, so they are reviewed by hand.
 */
fun findDuplicateGroups(customers: List<Customer>): List<List<Customer>> {
    val byName = LinkedHashMap<String, MutableList<Customer>>()
    for (c in customers) {
        val key = c.name.trim().lowercase().replace(Regex("\\s+"), " ")
        if (key.length < 3) continue
        byName.getOrPut(key) { mutableListOf() }.add(c)
    }
    return byName.values
        .filter { group ->
            group.size > 1 &&
                group.map { Phone.normalise(it.phone) }.distinct().size > 1
        }
        .sortedByDescending { it.size }
}

@Composable
fun DuplicatesPane(state: CrmState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val groups = remember(state.customers.size) { findDuplicateGroups(state.customers.toList()) }
    var confirm by remember { mutableStateOf<Triple<Customer, List<Customer>, Boolean>?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) {
                Text(S.get("u.duplicates"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (groups.isEmpty()) "Nothing to review"
                    else "${groups.size} names saved under more than one number",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Hairline()

        if (groups.isEmpty()) {
            Box(Modifier.fillMaxSize()) {
                EmptyState(
                    "No duplicates found",
                    "Every customer name appears once, or repeats share the same mobile number."
                )
            }
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(groups) { group ->
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(
                        group.first().name,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${group.size} records",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(7.dp))
                    for (member in group) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Row(
                                Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        Phone.pretty(member.phone),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = Tabular
                                    )
                                    Text(
                                        "₹" + ValueParser.compact(member.totalSpend) +
                                            " · ${member.purchaseCount} purchases" +
                                            if (member.address.isNotBlank()) " · " + member.address.take(28) else "",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(onClick = {
                                    confirm = Triple(member, group.filter { it.id != member.id }, false)
                                }) {
                                    Text("Keep this", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                Hairline()
            }
        }
    }

    val pending = confirm
    if (pending != null) {
        val (keep, others, _) = pending
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Merge ${others.size + 1} records?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Everything moves into ${Phone.pretty(keep.phone)}: purchases, notes and " +
                        "the higher stage. The other ${others.size} record" +
                        (if (others.size == 1) "" else "s") + " will be deleted."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val moved = state.mergeCustomers(keep.id, others.map { it.id })
                    confirm = null
                    toast(ctx, "Merged ${moved} record" + (if (moved == 1) "" else "s") + ".")
                }) { Text(S.get("u.merge")) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(S.get("u.cancel")) } }
        )
    }
}
