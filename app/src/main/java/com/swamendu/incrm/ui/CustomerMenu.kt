package com.swamendu.incrm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Phone
import com.swamendu.incrm.Stage

/**
 * Long-press a customer anywhere in the list: change the stage without opening
 * the record, start a check-up, edit details or log a call.
 */
@Composable
fun CustomerMenu(
    c: Customer,
    state: CrmState,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onFhc: (() -> Unit)? = null,
    onOpen: () -> Unit,
    showOpen: Boolean = true,
    onIncome: () -> Unit = {}
) {
    val ctx = LocalContext.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.heightIn(max = 420.dp)
    ) {
        Text(
            c.name.ifBlank { "This customer" },
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(200.dp).background(
                MaterialTheme.colorScheme.surface
            ).then(Modifier)
        )
        for (s in Stage.entries) {
            DropdownMenuItem(
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(9.dp).background(stageColor(s), CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (s == c.stage) "\u2713  ${s.label}" else "     ${s.label}",
                            fontSize = 13.sp,
                            fontWeight = if (s == c.stage) FontWeight.Bold else FontWeight.Normal,
                            color = if (s == c.stage) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                onClick = {
                    state.setStage(c.id, s)
                    onDismiss()
                }
            )
        }
        androidx.compose.material3.HorizontalDivider()
        if (onFhc != null) {
            DropdownMenuItem(
                text = { Text("Add check-up", fontSize = 13.sp) },
                onClick = {
                    onDismiss()
                    onFhc.invoke()
                }
            )
        }
        DropdownMenuItem(
            text = { Text("Add income / cover", fontSize = 13.sp) },
            onClick = {
                onDismiss()
                onIncome()
            }
        )
        DropdownMenuItem(
            text = { Text("Update details", fontSize = 13.sp) },
            onClick = {
                onDismiss()
                onEdit()
            }
        )
        DropdownMenuItem(
            text = { Text("Log a call", fontSize = 13.sp) },
            onClick = {
                // it says log a call, so it records one as well as dialling
                state.logCall(c.id)
                val d = Phone.digits(c.phone)
                if (d.isNotEmpty()) openUrl(ctx, "tel:$d") else toast(ctx, "Call logged. No number to dial.")
                onDismiss()
            }
        )
        if (showOpen) {
            DropdownMenuItem(
                text = { Text("Open record", fontSize = 13.sp) },
                onClick = {
                    onDismiss()
                    onOpen()
                }
            )
        }
    }
}

private fun stageColor(s: Stage) = when (s) {
    Stage.NEW -> androidx.compose.ui.graphics.Color(0xFF64748B)
    Stage.CONTACTED -> androidx.compose.ui.graphics.Color(0xFF2563EB)
    Stage.INTERESTED -> androidx.compose.ui.graphics.Color(0xFFB45309)
    Stage.FOLLOW_UP -> androidx.compose.ui.graphics.Color(0xFF7C3AED)
    Stage.SOLD -> androidx.compose.ui.graphics.Color(0xFF15803D)
    Stage.LOST -> androidx.compose.ui.graphics.Color(0xFF94A3B8)
}
