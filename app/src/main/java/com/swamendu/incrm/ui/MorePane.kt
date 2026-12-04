package com.swamendu.incrm.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.totals

@Composable
fun MorePane(
    state: CrmState,
    onExport: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onReset: () -> Unit
) {
    val t = state.customers.toList().totals()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard("Data") {
            Text(
                "${ValueParser.format(t.customers.toDouble())} customers • " +
                    "${ValueParser.format(t.purchases.toDouble())} purchase records",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Total spend tracked: ₹" + ValueParser.format(t.spend),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        SectionCard("Tools") {
            MenuRow(AppIcons.Document, "Export to Excel / PDF", "Filter by stage and pick columns", onExport)
            MenuRow(AppIcons.Download, "Backup to a file", "Full copy you can restore later", onBackup)
            MenuRow(AppIcons.Upload, "Restore from a backup", "Replaces everything on this device", onRestore)
            if (state.canUndoImport) {
                MenuRow(
                    Icons.Filled.Refresh, "Undo last import",
                    "Rolls back to the snapshot taken before it", { state.undoImport() }
                )
            }
        }

        SectionCard("Danger zone") {
            MenuRow(
                Icons.Filled.Delete, "Delete all data",
                "Removes every customer, purchase and note", onReset, danger = true
            )
        }

        SectionCard("About") {
            InfoRow("App", "INC CRM")
            InfoRow("Version", "2.0")
            InfoRow("Storage", "On this device only — nothing is uploaded")
            InfoRow("Works offline", "Yes, no internet permission requested")
            Spacer(Modifier.height(6.dp))
            Text(
                "Built for an insurance advisor working from retail customer data. " +
                    "Every bill is grouped by mobile number, so one person = one profile with " +
                    "their lifetime spend.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    danger: Boolean = false
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        Surface(shape = RoundedCornerShape(10.dp), color = tint.copy(alpha = 0.09f)) {
            Icon(icon, null, Modifier.padding(8.dp).size(18.dp), tint = tint)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(subtitle, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.5.dp)) {
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(100.dp))
        Text(value, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Unused() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.Transparent)
    ) {}
}
