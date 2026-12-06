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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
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
            FhcResultView(customer.fhcScore, customer.fhcPercent, customer.fhcZoneEnum(), customer.fhcAnswersTyped(), lang, onClose)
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
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val result = remember(answers) { Fhc.score(answers) }
    val z = zone ?: result.zone
    val color = zoneColor(z)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Column(
            Modifier.fillMaxWidth().background(zoneTint(z), RoundedCornerShape(14.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val status = Fhc.zoneLabel(z, Lang.EN)
                    val msg = "Financial Health Check-up\n" +
                        "Score: " + String.format(java.util.Locale.ROOT, "%.1f", score) + " / 50 ($percent%)\n" +
                        "Zone: $status\n" +
                        (if (result.priorities.isEmpty()) "" else
                            "Top priorities: " + result.priorities.joinToString(", ") {
                                Fhc.questions.first { q -> q.n == it }.title[0]
                            } + "\n")
                    openUrl(ctx, "https://wa.me/?text=" + android.net.Uri.encode(msg))
                },
                modifier = Modifier.weight(1f)
            ) { Text("Share result", fontSize = 12.5.sp) }
            TextButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                Text("Done", fontSize = 12.5.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
