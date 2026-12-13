package com.swamendu.incrm.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.S
import com.swamendu.incrm.Stage

fun toast(ctx: Context, message: String) {
    Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
}

fun openUrl(ctx: Context, url: String) {
    runCatching {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    }.onFailure { toast(ctx, "No app on this device can open that.") }
}

fun Modifier.clickableText(onClick: () -> Unit): Modifier = this.clickable { onClick() }

/** Tabular figures so money columns line up when scanning a list. */
val Tabular = TextStyle(fontFeatureSettings = "tnum")

fun stageColors(stage: Stage): Pair<Color, Color> = when (stage) {
    Stage.NEW -> Color(0xFFEFF1F6) to Color(0xFF3F4657)
    Stage.CONTACTED -> Color(0xFFE3EEFE) to Color(0xFF1D4ED8)
    Stage.INTERESTED -> Color(0xFFFDF0DC) to Color(0xFF92400E)
    Stage.FOLLOW_UP -> Color(0xFFEEEBFF) to Color(0xFF4C1D95)
    Stage.SOLD -> Color(0xFFDFF6E7) to Color(0xFF166534)
    Stage.LOST -> Color(0xFFF2F3F6) to Color(0xFF6B7280)
}

@Composable
fun StagePill(stage: Stage, modifier: Modifier = Modifier) {
    val (bg, fg) = stageColors(stage)
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        val short = when (stage) {
            Stage.LOST -> "Not int."
            Stage.INTERESTED -> "Interest"
            Stage.FOLLOW_UP -> "Follow-up"
            else -> stage.label
        }
        Text(short, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun StageSelector(current: Stage, onSelect: (Stage) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val (bg, fg) = stageColors(current)
    Box(modifier) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = bg,
            border = BorderStroke(1.dp, fg.copy(alpha = 0.18f)),
            modifier = Modifier.clickable { open = true }
        ) {
            Row(
                modifier = Modifier.padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(current.label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                Text("▾", color = fg, fontSize = 8.sp)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (s in Stage.all) {
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(stageColors(s).second.copy(alpha = 0.7f), CircleShape))
                            Spacer(Modifier.width(9.dp))
                            Text(s.label, fontSize = 12.5.sp)
                        }
                    },
                    onClick = {
                        open = false
                        onSelect(s)
                    }
                )
            }
        }
    }
}

/** Uppercase micro-heading used above every block. */
@Composable
fun SectionLabel(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline,
        thickness = 1.dp,
        modifier = modifier
    )
}

/** Compact statistic cell, separated by hairlines rather than card borders. */
@Composable
fun KpiCard(
    label: String,
    value: String,
    sub: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Column(modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
        Text(
            label.uppercase(),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = Tabular
        )
        if (sub != null) {
            Text(
                sub,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** White block on the canvas, no shadow, hairline border only. */
@Composable
fun SectionCard(
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (title != null) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 13.dp, end = 8.dp, top = 11.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title.uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    trailing?.invoke()
                }
                Hairline()
            }
            Column(Modifier.padding(13.dp)) { content() }
        }
    }
}

@Composable
fun KeyValue(label: String, value: String, emphasise: Boolean = false) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp)
        )
        Text(
            value,
            fontSize = 12.sp,
            fontWeight = if (emphasise) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ActionIcon(
    icon: ImageVector,
    tint: Color,
    description: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    if (enabled) tint.copy(alpha = 0.07f) else Color.Transparent,
                    RoundedCornerShape(8.dp)
                )
                .clickable(enabled = enabled) { onClick() },
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Icon(icon, description, Modifier.size(17.dp), tint = tint)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            description,
            fontSize = 8.5.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyState(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(46.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                AppIcons.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
        Spacer(Modifier.height(3.dp))
        Text(
            subtitle,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(12.dp))
            action()
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 34.dp)
            .clickable { onClick() }
    ) {
        Text(
            text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            maxLines = 1
        )
    }
}

@Composable
fun MonoBadge(text: String, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(
        Modifier
            .background(tint.copy(alpha = 0.07f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Text(text, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1, style = Tabular)
    }
}

@Composable
fun Avatar(name: String, seed: Int, size: Int = 36) {
    val palette = listOf(
        Color(0xFF4338CA), Color(0xFF0F766E), Color(0xFF9A3412),
        Color(0xFF6D28D9), Color(0xFF9F1239), Color(0xFF0369A1)
    )
    val bg = palette[Math.abs(seed) % palette.size]
    val initials = name.trim().split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { "?" }
    Box(
        Modifier.size(size.dp).background(bg.copy(alpha = 0.10f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = bg, fontSize = (size / 2.9).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DividerLine() = Hairline()

/** Pick a message, then open WhatsApp with it already typed. */
@Composable
fun WaTemplateDialog(customer: com.swamendu.incrm.Customer, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val advisor = Prefs.advisorName(context)
    val templates = com.swamendu.incrm.Wa.templates(advisor)

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(S.get("u.waMessage"), fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column {
                for (t in templates) {
                    Column(
                        Modifier.fillMaxWidth()
                            .clickable {
                                val modeLabel = when (customer.paymentMode) {
                                    "Y" -> "yearly"; "H" -> "half-yearly"
                                    "Q" -> "quarterly"; "M" -> "monthly"
                                    else -> ""
                                }
                                val graceEnd = com.swamendu.incrm.Dates.parseDay(customer.renewalDate)
                                    ?.let { it + com.swamendu.incrm.Dates.graceDays(customer.paymentMode) * 24L * 60 * 60 * 1000 }
                                    ?.let { com.swamendu.incrm.Dates.formatDay(it) } ?: ""
                                val body = com.swamendu.incrm.Wa.fill(
                                    t.body, customer.name, advisor,
                                    "₹" + com.swamendu.incrm.ValueParser.compact(customer.totalSpend),
                                    customer.renewalDate,
                                    if (customer.premium.isBlank()) "" else "₹" + customer.premium,
                                    modeLabel,
                                    graceEnd
                                )
                                openUrl(context, com.swamendu.incrm.Wa.sendUrl(customer.phone, body))
                                onDismiss()
                            }
                            .padding(vertical = 9.dp)
                    ) {
                        Text(t.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            t.body.take(64).replace("\n", " ") + "…",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Hairline()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                openUrl(context, com.swamendu.incrm.Wa.sendUrl(customer.phone, ""))
                onDismiss()
            }) { Text("Blank chat", fontSize = 12.sp) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(S.get("u.cancel"), fontSize = 12.sp) } }
    )
}
