package com.swamendu.incrm.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.ValueParser

data class TrendPoint(val label: String, val value: Double)

/** Area + line chart for monthly purchase value. */
@Composable
fun TrendChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier,
    height: Int = 132
) {
    if (points.isEmpty()) return
    val line = MaterialTheme.colorScheme.primary
    val fill = line.copy(alpha = 0.10f)
    val grid = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val max = points.maxOf { it.value }.takeIf { it > 0 } ?: 1.0

    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height.dp)) {
            val w = size.width
            val h = size.height
            val bottomPad = 18f
            val topPad = 6f
            val usableH = h - bottomPad - topPad

            // baseline + mid grid
            drawLine(grid, Offset(0f, h - bottomPad), Offset(w, h - bottomPad), strokeWidth = 1f)
            drawLine(grid.copy(alpha = 0.5f), Offset(0f, h - bottomPad - usableH / 2), Offset(w, h - bottomPad - usableH / 2), 1f)

            val stepX = if (points.size > 1) w / (points.size - 1) else w
            val coords = points.mapIndexed { i, p ->
                Offset(i * stepX, h - bottomPad - (p.value / max * usableH).toFloat())
            }

            val area = Path().apply {
                moveTo(0f, h - bottomPad)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(w, h - bottomPad)
                close()
            }
            drawPath(area, fill)

            val path = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                coords.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, line, style = Stroke(width = 2.2f))

            coords.forEach { drawCircle(line, radius = 2.6f, center = it) }

            val paint = Paint().apply {
                color = labelColor
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            points.forEachIndexed { i, p ->
                drawContext.canvas.nativeCanvas.drawText(p.label, coords[i].x.coerceIn(16f, w - 16f), h - 3f, paint)
            }
        }
    }
}

/** Vertical bars for spend bands. */
@Composable
fun Histogram(
    buckets: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
    height: Int = 116,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    if (buckets.isEmpty()) return
    val max = buckets.maxOf { it.second }.takeIf { it > 0 } ?: 1
    val grid = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Canvas(modifier.fillMaxWidth().height(height.dp)) {
        val w = size.width
        val h = size.height
        val bottomPad = 20f
        val usableH = h - bottomPad - 8f
        val slot = w / buckets.size
        val barW = slot * 0.52f

        drawLine(grid, Offset(0f, h - bottomPad), Offset(w, h - bottomPad), 1f)

        val paint = Paint().apply {
            color = labelColor
            textSize = 20f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        buckets.forEachIndexed { i, (label, count) ->
            val barH = (count.toFloat() / max) * usableH
            val x = i * slot + (slot - barW) / 2
            drawRoundRect(
                color = accent.copy(alpha = if (count == 0) 0.12f else 0.75f),
                topLeft = Offset(x, h - bottomPad - barH),
                size = androidx.compose.ui.geometry.Size(barW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
            drawContext.canvas.nativeCanvas.drawText(label, x + barW / 2, h - 4f, paint)
        }
    }
}

/** Horizontal stage breakdown with counts and value. */
@Composable
fun StageFunnel(
    rows: List<Triple<String, Int, Double>>,
    total: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        for ((label, count, value) in rows) {
            val fraction = if (total == 0) 0f else count.toFloat() / total
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(88.dp),
                    maxLines = 1
                )
                Box(Modifier.weight(1f).height(6.dp)) {
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .padding(end = 0.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .height(6.dp)
                                .then(Modifier)
                        ) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                                drawRoundRect(
                                    color = Color(0xFF4338CA).copy(alpha = 0.35f + 0.5f * fraction),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    count.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(34.dp),
                    style = Tabular
                )
                Text(
                    if (value > 0) "₹" + ValueParser.compact(value) else "",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(58.dp),
                    style = Tabular
                )
            }
        }
    }
}

/** Tiny line chart for a customer's check-up history. */
@Composable
fun Sparkline(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    val maxV = 50.0
    Canvas(modifier = modifier) {
        val stepX = size.width / (values.size - 1)
        val path = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - (v / maxV * size.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.2f * density,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )
        values.forEachIndexed { i, v ->
            drawCircle(
                color = color,
                radius = 2.6f * density,
                center = androidx.compose.ui.geometry.Offset(
                    i * stepX,
                    size.height - (v / maxV * size.height).toFloat()
                )
            )
        }
    }
}
