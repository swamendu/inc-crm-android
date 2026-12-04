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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/* ---------------- stage colours ---------------- */
fun stageColors(stage: Stage): Pair<Color, Color> = when (stage) {
    Stage.NEW -> Color(0xFFEEF2F7) to Color(0xFF334155)
    Stage.CONTACTED -> Color(0xFFE0F2FE) to Color(0xFF075985)
    Stage.INTERESTED -> Color(0xFFFEF3C7) to Color(0xFF92400E)
    Stage.FOLLOW_UP -> Color(0xFFEDE9FE) to Color(0xFF5B21B6)
    Stage.SOLD -> Color(0xFFDCFCE7) to Color(0xFF166534)
    Stage.LOST -> Color(0xFFF1F5F9) to Color(0xFF64748B)
}

@Composable
fun StagePill(stage: Stage, modifier: Modifier = Modifier) {
    val (bg, fg) = stageColors(stage)
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(stage.label, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun StageSelector(
    current: Stage,
    onSelect: (Stage) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val (bg, fg) = stageColors(current)
    Box(modifier) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = bg,
            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
            modifier = Modifier.clickable { open = true }
        ) {
            Row(
                modifier = Modifier.padding(start = 11.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(current.label, color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(3.dp))
                Text("▾", color = fg, fontSize = 9.sp)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (s in Stage.all) {
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(stageColors(s).first, CircleShape))
                            Spacer(Modifier.width(9.dp))
                            Text(s.label, fontSize = 13.sp)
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

/* ---------------- cards ---------------- */
@Composable
fun KpiCard(
    label: String,
    value: String,
    sub: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(accent, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(
                    label.uppercase(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                value,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub != null) {
                Text(
                    sub,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(13.dp)) {
            if (title != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    trailing?.invoke()
                }
                Spacer(Modifier.height(9.dp))
            }
            content()
        }
    }
}

@Composable
fun KeyValue(label: String, value: String, emphasise: Boolean = false) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 2.5.dp)) {
        Text(
            label,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(98.dp)
        )
        Text(
            value,
            fontSize = 12.5.sp,
            fontWeight = if (emphasise) FontWeight.Bold else FontWeight.Normal,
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
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(
                if (enabled) tint.copy(alpha = 0.09f) else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else tint.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun EmptyState(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(54.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                AppIcons.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            subtitle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            maxLines = 1
        )
    }
}

@Composable
fun MonoBadge(text: String, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier
            .background(tint.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
            .border(1.dp, tint.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
    }
}

/** Round initials avatar. */
@Composable
fun Avatar(name: String, seed: Int, size: Int = 40) {
    val palette = listOf(
        Color(0xFF1E40AF), Color(0xFF0F766E), Color(0xFF7C2D12),
        Color(0xFF6D28D9), Color(0xFFBE123C), Color(0xFF0369A1)
    )
    val bg = palette[Math.abs(seed) % palette.size]
    val initials = name.trim().split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { "?" }
    Box(
        Modifier.size(size.dp).background(bg.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = bg, fontSize = (size / 2.6).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DividerLine() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
}
