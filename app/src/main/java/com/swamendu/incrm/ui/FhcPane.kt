package com.swamendu.incrm.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Dates
import com.swamendu.incrm.Fhc
import com.swamendu.incrm.FhcAnswer
import com.swamendu.incrm.FhcZone
import com.swamendu.incrm.Lang
import com.swamendu.incrm.S

private fun zoneColor(zone: FhcZone): Color = when (zone) {
    FhcZone.GREEN -> Color(0xFF15803D)
    FhcZone.AMBER -> Color(0xFFB45309)
    FhcZone.RED -> Color(0xFFB91C1C)
}

private fun zoneTint(zone: FhcZone): Color = when (zone) {
    FhcZone.GREEN -> Color(0xFFDCFCE7)
    FhcZone.AMBER -> Color(0xFFFEF3C7)
    FhcZone.RED -> Color(0xFFFEE2E2)
}

@Composable
fun FhcPane(
    state: CrmState,
    customerId: String,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val customer = state.byId(customerId)
    if (customer == null) {
        Box(Modifier.fillMaxSize()) { EmptyState("Customer not found", "It may have been deleted.") }
        return
    }
    val lang = state.lang

    var answers by remember {
        mutableStateOf<Map<Int, FhcAnswer>>(customer.fhcAnswersTyped())
    }
    var showingResult by remember { mutableStateOf(customer.screened) }

    val live = remember(answers) { Fhc.score(answers) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) {
                Text(
                    S.get("fhc.title", lang),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    customer.name.ifBlank { "Unknown" } + " · 10 questions, 5 points each",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (showingResult) {
                TextButton(onClick = { showingResult = false }) {
                    Text("Change answers", fontSize = 11.sp)
                }
            }
        }
        Hairline()

        if (showingResult && customer.screened && answers == customer.fhcAnswersTyped()) {
            FhcResultView(
                customer.fhcScore, customer.fhcPercent, customer.fhcZoneEnum(),
                customer.fhcAnswersTyped(), lang, onClose,
                customerName = customer.name,
                advisor = com.swamendu.incrm.Prefs.advisorName(ctx)
            )
            return@Column
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {

            /* live score strip */
            Row(
                Modifier.fillMaxWidth()
                    .background(zoneTint(live.zone), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "LIVE SCORE",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = zoneColor(live.zone).copy(alpha = 0.75f)
                    )
                    Text(
                        String.format(java.util.Locale.ROOT, "%.1f / 50", live.scaled),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = zoneColor(live.zone),
                        style = Tabular
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Fhc.zoneLabel(live.zone, lang),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = zoneColor(live.zone)
                    )
                    Text(
                        "${live.answered} of 10 answered",
                        fontSize = 10.sp,
                        color = zoneColor(live.zone).copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { live.answered / 10f },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = zoneColor(live.zone),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            for (q in Fhc.questions) {
                val chosen = answers[q.n]
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${q.n}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(18.dp)
                            )
                            Text(
                                q.title.getOrNull(lang.col) ?: q.title[0],
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            q.q.getOrNull(lang.col) ?: q.q[0],
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            q.bench.getOrNull(lang.col) ?: q.bench[0],
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 14.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            val options = buildList {
                                add(FhcAnswer.YES to "Yes")
                                add(FhcAnswer.PARTIAL to "Partial")
                                add(FhcAnswer.NO to "No")
                                if (q.allowNa) add(FhcAnswer.NA to "N/A")
                            }
                            for ((answer, label) in options) {
                                val active = chosen == answer
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                        .clickable {
                                            answers = if (active) answers - q.n else answers + (q.n to answer)
                                        }
                                ) {
                                    Text(
                                        label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 7.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                enabled = live.answered > 0,
                onClick = {
                    customer.applyFhc(answers)
                    state.persist()
                    state.bump()
                    toast(ctx, "Check-up saved: " + String.format(java.util.Locale.ROOT, "%.1f", live.scaled) + "/50")
                    showingResult = true
                },
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Save check-up", fontSize = 13.5.sp)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun FhcResultView(
    score: Double,
    percent: Int,
    zone: FhcZone?,
    answers: Map<Int, FhcAnswer>,
    lang: Lang,
    onClose: () -> Unit,
    customerName: String,
    advisor: String
) {
    val ctx = LocalContext.current
    val result = remember(answers) { Fhc.score(answers) }
    var pending by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val saveLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = pending
        if (uri != null && bmp != null) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use {
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
                true
            }.getOrDefault(false)
            toast(ctx, if (ok) "Certificate saved." else "Could not save the image.")
        }
        pending = null
    }

    val z = zone ?: result.zone
    val color = zoneColor(z)
    var certStyle by remember { mutableStateOf(com.swamendu.incrm.Prefs.certStyle(ctx)) }
    var certVariant by remember { mutableStateOf(com.swamendu.incrm.Prefs.certVariant(ctx)) }

    fun buildCertificate(): android.graphics.Bitmap = com.swamendu.incrm.Certificate.render(
        customerName, advisor, score, percent, z, result.priorities, certStyle, certVariant
    )

    // the actual design, shown small so you can see what you are about to share
    val preview = remember(certStyle, certVariant, score, z) {
        val full = com.swamendu.incrm.Certificate.render(
            customerName, advisor, score, percent, z, result.priorities, certStyle, certVariant
        )
        android.graphics.Bitmap.createScaledBitmap(full, 405, 506, true)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Column(
            Modifier.fillMaxWidth().background(zoneTint(z), RoundedCornerShape(14.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FhcFace(score, z, 64.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                "FINANCIAL HEALTH",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = color.copy(alpha = 0.8f)
            )
            Text(
                String.format(java.util.Locale.ROOT, "%.1f", score),
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                style = Tabular
            )
            Text("out of 50  ·  $percent%", fontSize = 11.5.sp, color = color)
            Spacer(Modifier.height(6.dp))
            Text(
                Fhc.zoneLabel(z, lang),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                "${result.earned} of ${result.available} available points, ${result.answered} answered",
                fontSize = 10.sp,
                color = color.copy(alpha = 0.8f)
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "TOP 3 PRIORITIES",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))

        if (result.priorities.isEmpty()) {
            Text(
                "No gaps in the answered questions. Move to growth and protection review.",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            for (n in result.priorities) {
                val q = Fhc.questions.first { it.n == n }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            q.title.getOrNull(lang.col) ?: q.title[0],
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            q.fix.getOrNull(lang.col) ?: q.fix[0],
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "CERTIFICATE DESIGN",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((i, label) in listOf("Classic", "Split", "Minimal", "Banner").withIndex()) {
                Chip(label, certStyle == i) {
                    certStyle = i
                    com.swamendu.incrm.Prefs.setCertStyle(ctx, i)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((i, label) in listOf("Plain", "Glow", "Lines").withIndex()) {
                Chip(label, certVariant == i) {
                    certVariant = i
                    com.swamendu.incrm.Prefs.setCertVariant(ctx, i)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            androidx.compose.foundation.Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "Certificate preview",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().padding(6.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        val status = Fhc.zoneLabel(z, Lang.EN)
        val message = "Financial Health Check-up\n" +
            "Score: " + String.format(java.util.Locale.ROOT, "%.1f", score) + " / 50 ($percent%)\n" +
            "Zone: $status\n" +
            (if (result.priorities.isEmpty()) "" else
                "Top priorities: " + result.priorities.joinToString(", ") {
                    Fhc.questions.first { q -> q.n == it }.title[0]
                } + "\n")

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val file = runCatching {
                        val dir = java.io.File(ctx.cacheDir, "cards").apply { mkdirs() }
                        val f = java.io.File(dir, "certificate_${System.currentTimeMillis()}.png")
                        val bmp = buildCertificate()
                        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                        f
                    }.getOrNull()

                    if (file != null) {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            ctx, "${ctx.packageName}.fileprovider", file
                        )
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                            putExtra(android.content.Intent.EXTRA_TEXT, message)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            ctx.startActivity(android.content.Intent.createChooser(intent, "Share certificate"))
                        }.onFailure { toast(ctx, "No app could take the image.") }
                    } else {
                        toast(ctx, "Could not build the certificate.")
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Share image", fontSize = 12.5.sp) }

            OutlinedButton(
                onClick = {
                    pending = buildCertificate()
                    val safe = customerName.ifBlank { "customer" }
                        .replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
                    saveLauncher.launch("INC_CRM_certificate_$safe.png")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Download", fontSize = 12.5.sp) }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    openUrl(ctx, "https://wa.me/?text=" + android.net.Uri.encode(message))
                },
                modifier = Modifier.weight(1f)
            ) { Text("WhatsApp", fontSize = 12.5.sp) }
            OutlinedButton(
                onClick = {
                    val clip = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                    clip.setPrimaryClip(android.content.ClipData.newPlainText("Check-up result", message))
                    toast(ctx, "Copied. Paste it anywhere.")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Copy text", fontSize = 12.5.sp) }

            TextButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                Text(S.get("u.done"), fontSize = 12.5.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * A face that reads the score: the mouth curves with the number, so 50 is a
 * wide smile, 25 is flat, 18 is a frown. Drawn rather than an emoji so it
 * looks the same on every phone and matches the zone colour.
 */
@Composable
fun FhcFace(score: Double, zone: FhcZone, size: androidx.compose.ui.unit.Dp = 56.dp) {
    val tint = zoneTint(zone)
    val ink = zoneColor(zone)
    val t = (score / 50.0).coerceIn(0.0, 1.0).toFloat()

    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(color = tint, radius = r)
        drawCircle(color = ink.copy(alpha = 0.25f), radius = r, style = Stroke(width = r * 0.06f))

        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val eyeY = cy - r * 0.30f
        val eyeDx = r * 0.34f
        val eyeR = r * 0.085f

        // very happy -> eyes become upward arcs; otherwise plain dots
        if (t > 0.85f) {
            for (dx in listOf(-eyeDx, eyeDx)) {
                drawArc(
                    color = ink,
                    startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(cx + dx - r * 0.16f, eyeY - r * 0.10f),
                    size = Size(r * 0.32f, r * 0.26f),
                    style = Stroke(width = r * 0.075f, cap = StrokeCap.Round)
                )
            }
        } else {
            drawCircle(ink, eyeR, Offset(cx - eyeDx, eyeY))
            drawCircle(ink, eyeR, Offset(cx + eyeDx, eyeY))
        }

        // mouth: curvature follows the score
        val mouthY = cy + r * 0.18f
        val half = r * 0.42f
        val curve = (t - 0.5f) * r * 1.05f
        val path = Path().apply {
            moveTo(cx - half, mouthY)
            quadraticTo(cx, mouthY + curve * 2.1f, cx + half, mouthY)
        }
        drawPath(
            path, ink,
            style = Stroke(width = r * 0.085f, cap = StrokeCap.Round)
        )
    }
}
