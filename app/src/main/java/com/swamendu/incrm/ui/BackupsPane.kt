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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Store
import com.swamendu.incrm.S
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The five daily backups the app writes on its own. Restoring one replaces the
 * list, so the confirmation is explicit.
 */
@Composable
fun BackupsPane(state: CrmState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var backups by remember { mutableStateOf<List<Store.AutoBackup>>(emptyList()) }
    var confirm by remember { mutableStateOf<Store.AutoBackup?>(null) }

    LaunchedEffect(Unit) {
        backups = withContext(Dispatchers.IO) { Store.listAutoBackups(ctx) }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) {
                Text("Automatic backups", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (loading) "Reading…" else "${backups.size} saved, one per day",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Hairline()

        if (!loading && backups.isEmpty()) {
            Box(Modifier.fillMaxSize()) {
                EmptyState(
                    "No automatic backups yet",
                    "The app writes one a day once your list has customers in it."
                )
            }
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(backups, key = { it.file.absolutePath }) { b ->
                Row(
                    Modifier.fillMaxWidth().clickable { confirm = b }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(36.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.Document, null, Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            b.label.replaceFirstChar { it.uppercase() }
                                .let { raw ->
                                    // 20261207 -> 07 Dec 2026
                                    if (raw.length == 8) {
                                        val d = raw.substring(6, 8)
                                        val m = raw.substring(4, 6)
                                        val y = raw.substring(0, 4)
                                        val months = listOf(
                                            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
                                        )
                                        val mi = m.toIntOrNull()?.minus(1) ?: 0
                                        "$d ${months.getOrElse(mi) { m }} $y"
                                    } else raw
                                },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${b.customers} customers · ${b.bytes / 1024} KB",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(S.get("u.restore"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                }
                Hairline(Modifier.padding(start = 64.dp))
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    val target = confirm
    if (target != null) {
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Restore this backup?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Everything currently in the app will be replaced by the ${target.label} " +
                        "copy (${target.customers} customers). Your manual backup files are not touched."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val restored = Store.restoreAutoBackup(target)
                    confirm = null
                    if (restored.isNullOrEmpty()) {
                        toast(ctx, "That backup could not be read.")
                    } else {
                        state.replaceAll(restored)
                        toast(ctx, "Restored ${restored.size} customers.")
                        onBack()
                    }
                }) { Text(S.get("u.restore")) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(S.get("u.cancel")) } }
        )
    }
}
