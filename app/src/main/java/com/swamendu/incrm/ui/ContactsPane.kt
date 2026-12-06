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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Contacts
import com.swamendu.incrm.Phone
import com.swamendu.incrm.PhoneContact
import com.swamendu.incrm.S
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pick contacts and turn them into customers. Only numbers that are not
 * already in the CRM are offered, so the list is short and the tap is safe.
 */
@Composable
fun ContactsPane(state: CrmState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(Contacts.hasPermission(ctx)) }
    var loaded by remember { mutableStateOf(false) }
    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { ok ->
        granted = ok
        if (!ok) toast(ctx, "Without permission the app cannot read your contacts.")
    }

    LaunchedEffect(granted) {
        if (granted && !loaded) {
            val existing = state.customers.map { Phone.normalise(it.phone) }.toSet()
            val all = withContext(Dispatchers.IO) { Contacts.read(ctx) }
            contacts = all.filter { Phone.normalise(it.phone) !in existing }
            loaded = true
        }
    }

    val shown = remember(contacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter { it.name.lowercase().contains(q) || it.phone.contains(q) }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) {
                Text(S.get("s.fromContacts", state.lang), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (!granted) "Permission needed"
                    else "${shown.size} numbers not yet in the CRM",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Hairline()

        if (!granted) {
            Box(Modifier.fillMaxSize()) {
                EmptyState(
                    "Allow contact access",
                    "The app reads names and mobile numbers only — it never writes to your contacts " +
                        "and never reads email or photos."
                ) {
                    Button(onClick = {
                        permissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                    }) { Text("Allow access", fontSize = 12.5.sp) }
                }
            }
            return@Column
        }

        if (loaded && contacts.isEmpty()) {
            Box(Modifier.fillMaxSize()) {
                EmptyState(
                    "Nothing new",
                    "Every mobile number in your contacts is already in the CRM."
                )
            }
            return@Column
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(S.get("s.searchContacts", state.lang) + "…", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(17.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${selected.size} selected",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (selected.size == shown.size && shown.isNotEmpty()) "Clear all" else "Select all",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable {
                    selected = if (selected.size == shown.size) emptySet()
                    else shown.map { it.phone }.toSet()
                }
            )
        }

        LazyColumn(Modifier.weight(1f)) {
            items(shown, key = { it.phone }) { c ->
                val checked = selected.contains(c.phone)
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            selected = if (checked) selected - c.phone else selected + c.phone
                        }
                        .padding(end = 14.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = {
                        selected = if (checked) selected - c.phone else selected + c.phone
                    })
                    Column(Modifier.weight(1f)) {
                        Text(
                            c.name,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            Phone.pretty(c.phone),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = Tabular
                        )
                    }
                }
                Hairline(Modifier.padding(start = 52.dp))
            }
        }

        val res = result
        if (res != null) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(res, fontSize = 11.sp, modifier = Modifier.padding(12.dp))
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Column(Modifier.padding(12.dp)) {
                Button(
                    enabled = selected.isNotEmpty(),
                    onClick = {
                        val picked = contacts.filter { selected.contains(it.phone) }
                        val added = state.importContacts(picked)
                        result = "$added customers added from contacts."
                        selected = emptySet()
                        contacts = contacts.filter { it.phone !in picked.map { p -> p.phone } }
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(S.get("s.addToCrm", state.lang) + " (${selected.size})", fontSize = 13.sp)
                }
            }
        }
    }
}
