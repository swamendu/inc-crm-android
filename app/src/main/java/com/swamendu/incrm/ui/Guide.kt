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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Lang
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.S

/* ------------------------------------------------------------------
 *  First-run walkthrough — three screens, skippable
 * ------------------------------------------------------------------ */
@Composable
fun Walkthrough(lang: Lang, onDone: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    val pages = listOf(
        Triple("walk.1.title", "walk.1.body", AppIcons.People),
        Triple("walk.2.title", "walk.2.body", AppIcons.Upload),
        Triple("walk.3.title", "walk.3.body", AppIcons.Chart),
        Triple("walk.4.title", "walk.4.body", AppIcons.Document),
        Triple("walk.5.title", "walk.5.body", AppIcons.Shield),
        Triple("walk.6.title", "walk.6.body", AppIcons.Settings),
        Triple("Your business card", "Set up a card now, or skip and do it later from the menu. Name, phone and photo can be changed any time.", AppIcons.Document)
    )
    val current = pages[page]

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (page < pages.lastIndex) {
                    TextButton(onClick = onDone) {
                        Text(S.get("walk.skip", lang), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Box(
                Modifier
                    .size(78.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(current.third, null, Modifier.size(38.dp), tint = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.height(22.dp))
            Text(
                S.get(current.first, lang),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                S.get(current.second, lang),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 21.sp
            )

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                for (i in pages.indices) {
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (i == page) 20.dp else 7.dp, 7.dp)
                            .background(
                                if (i == page) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                    )
                }
            }

            val ctx = androidx.compose.ui.platform.LocalContext.current
            if (page == pages.lastIndex) {
                Button(
                    onClick = {
                        val p = Prefs.cardProfile(ctx)
                        Prefs.setCardProfile(
                            ctx,
                            p.copy(
                                name = p.name.ifBlank { Prefs.advisorName(ctx) },
                                title = p.title.ifBlank { "Life Advisor" }
                            )
                        )
                        Prefs.setWalkthroughDone(ctx, true)
                        onDone()
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) { Text("Create my card", fontSize = 14.sp) }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { Prefs.setWalkthroughDone(ctx, true); onDone() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Not now", fontSize = 12.5.sp) }
            } else {
                Button(
                    onClick = { page++ },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(S.get("act.next", lang), fontSize = 14.sp)
                }
            }
        }
    }
}

/* ------------------------------------------------------------------
 *  Inline explainer shown once per key
 * ------------------------------------------------------------------ */
@Composable
fun HintOnce(key: String, text: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var visible by remember { mutableStateOf(!Prefs.hintSeen(ctx, key)) }
    if (!visible) return
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 11.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
                lineHeight = 16.sp
            )
            Text(
                "Got it",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clickable {
                        Prefs.markHintSeen(ctx, key)
                        visible = false
                    }
            )
        }
    }
}

/* ------------------------------------------------------------------
 *  Jargon dictionary
 * ------------------------------------------------------------------ */
@Composable
fun DictionaryPane(lang: Lang, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val terms = remember(query, lang) {
        val q = query.trim().lowercase()
        S.dictionary.filter { t ->
            q.isEmpty() ||
                S.termName(t, lang).lowercase().contains(q) ||
                S.termSimple(t, lang).lowercase().contains(q) ||
                t.term[0].lowercase().contains(q)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) {
                Text(S.get("f.dictionary", lang), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${S.dictionary.size} terms, in plain words",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Hairline()
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search a term…", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(17.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )

        LazyColumn(Modifier.fillMaxSize()) {
            items(terms) { t ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)) {
                    Text(
                        S.termName(t, lang),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        S.termSimple(t, lang),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            "e.g.",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            t.example,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
                Hairline()
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
