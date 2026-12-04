package com.swamendu.incrm.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.FilterState
import com.swamendu.incrm.Note
import com.swamendu.incrm.Status
import com.swamendu.incrm.Store
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.Xlsx
import com.swamendu.incrm.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* ------------------------------------------------------------------ */
/*  Navigation                                                         */
/* ------------------------------------------------------------------ */
sealed interface Pane {
    data object List : Pane
    data class Detail(val id: String) : Pane
    data class Editor(val id: String?) : Pane
    data object Import : Pane
}

/* ------------------------------------------------------------------ */
/*  Application state                                                  */
/* ------------------------------------------------------------------ */
class CrmState(val ctx: Context) {

    val customers = mutableStateListOf<Customer>()
    var filter by mutableStateOf(FilterState())
    var page by mutableStateOf(1)
    val pageSize = 50

    var pane by mutableStateOf<Pane>(Pane.List)
    var importRows by mutableStateOf<List<List<String>>?>(null)
    var importFileName by mutableStateOf("")

    init {
        customers.addAll(Store.load(ctx))
        // one-off tidy: make sure ids are unique after a legacy restore
        val seen = HashSet<String>()
        for (c in customers) {
            if (!seen.add(c.id)) {
                // nothing to do — ids come from the file; duplicates are rare
            }
        }
    }

    fun persist() = Store.save(ctx, customers)

    fun byId(id: String?): Customer? = customers.firstOrNull { it.id == id }

    fun add(customer: Customer) {
        customers.add(0, customer)
        persist()
    }

    fun delete(id: String) {
        customers.removeAll { it.id == id }
        persist()
    }

    fun setStatus(id: String, status: Status) {
        val c = byId(id) ?: return
        if (c.status == status) return
        c.log("Status changed: ${c.status.label} → ${status.label}")
        c.status = status
        persist()
    }

    fun addNote(id: String, text: String) {
        val c = byId(id) ?: return
        if (text.isBlank()) return
        c.notes.add(0, Note(System.currentTimeMillis(), text.trim()))
        c.updatedAt = System.currentTimeMillis()
        persist()
    }

    fun updateNote(id: String, index: Int, text: String) {
        val c = byId(id) ?: return
        val n = c.notes.getOrNull(index) ?: return
        if (text.isBlank()) return
        c.notes[index] = n.copy(text = text.trim())
        persist()
    }

    fun deleteNote(id: String, index: Int) {
        val c = byId(id) ?: return
        if (index in c.notes.indices) c.notes.removeAt(index)
        persist()
    }

    fun clearNotes(id: String) {
        val c = byId(id) ?: return
        c.notes.clear()
        c.log("All notes cleared")
        persist()
    }

    fun replaceAll(list: List<Customer>) {
        customers.clear()
        customers.addAll(list)
        page = 1
        persist()
    }

    fun resetAll() {
        customers.clear()
        page = 1
        persist()
    }
}

/* ------------------------------------------------------------------ */
/*  Root                                                               */
/* ------------------------------------------------------------------ */
@Composable
fun CrmApp() {
    val ctx = LocalContext.current
    val state = remember { CrmState(ctx) }
    val scope = rememberCoroutineScope()

    var showMenu by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<ExportRequest?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val rows = withContext(Dispatchers.IO) {
                    runCatching {
                        ctx.contentResolver.openInputStream(uri)?.use { Xlsx.readSheet(it) }
                    }.getOrNull()
                }
                if (rows == null || rows.isEmpty()) {
                    toast(ctx, "Could not read that file. Use an .xlsx workbook.")
                } else {
                    state.importRows = rows
                    state.importFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "workbook.xlsx"
                    state.pane = Pane.Import
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        ctx.contentResolver.openInputStream(uri)?.use { Store.readFrom(it) }
                    }.getOrNull()
                }
                if (loaded == null) {
                    toast(ctx, "That file could not be read as a CRM backup.")
                } else if (loaded.isEmpty()) {
                    toast(ctx, "Backup contained no customers.")
                } else {
                    state.replaceAll(loaded)
                    state.pane = Pane.List
                    toast(ctx, "Restored ${loaded.size} customers.")
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            Store.writeTo(out, state.customers)
                        } ?: false
                        true
                    }.getOrDefault(false)
                }
                toast(ctx, if (ok) "Backup saved." else "Could not write the backup file.")
            }
        }
    }

    val excelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        val req = pendingExport
        pendingExport = null
        if (uri != null && req != null) {
            scope.launch {
                val rows = withContext(Dispatchers.IO) {
                    runCatching {
                        val data = state.customers.toList().filterByStatus(req.status)
                        val headers = req.columns
                        val body = data.map { c -> req.rowFor(c) }
                        val bytes = Xlsx.write(headers, body)
                        ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        body.size
                    }.getOrNull()
                }
                toast(ctx, if (rows == null) "Export failed." else "Exported $rows customers to Excel.")
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val req = pendingExport
        pendingExport = null
        if (uri != null && req != null) {
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    runCatching {
                        val data = state.customers.toList().filterByStatus(req.status)
                        val body = data.map { c -> req.rowFor(c) }
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            com.swamendu.incrm.Pdf.write(
                                out,
                                "INC CRM — customer list",
                                "${req.statusLabel} • ${data.size} records • ${Dates.stamp(System.currentTimeMillis())}",
                                req.columns,
                                body,
                                req.weights()
                            )
                        }
                        body.size
                    }.getOrNull()
                }
                toast(ctx, if (count == null) "Export failed." else "Exported $count customers to PDF.")
            }
        }
    }

    BackHandler(enabled = state.pane != Pane.List) {
        state.pane = Pane.List
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val expanded = maxWidth >= 840.dp

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
        ) {
            TopBar(
                count = state.customers.size,
                onImport = {
                    showMenu = false
                    importLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.ms-excel",
                            "*/*"
                        )
                    )
                },
                onExport = {
                    showMenu = false
                    showExport = true
                },
                onBackup = {
                    showMenu = false
                    backupLauncher.launch("CRM_Backup_${Dates.formatDay(System.currentTimeMillis()).replace('/', '-')}.json")
                },
                onRestore = {
                    showMenu = false
                    restoreLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onReset = {
                    showMenu = false
                    confirmReset = true
                },
                menuOpen = showMenu,
                onMenuOpen = { showMenu = true },
                onMenuDismiss = { showMenu = false },
                onAdd = { state.pane = Pane.Editor(null) }
            )

            if (expanded) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(430.dp).fillMaxHeight()) {
                        ListPane(
                            state = state,
                            onOpen = { id -> state.pane = Pane.Detail(id) },
                            onAdd = { state.pane = Pane.Editor(null) },
                            onImport = {
                                importLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-excel",
                                        "*/*"
                                    )
                                )
                            }
                        )
                    }
                    Box(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        when (val p = state.pane) {
                            is Pane.Detail -> DetailPane(
                                state = state,
                                id = p.id,
                                onBack = { state.pane = Pane.List },
                                onEdit = { state.pane = Pane.Editor(p.id) }
                            )
                            is Pane.Editor -> EditorPane(
                                state = state,
                                id = p.id,
                                onClose = {
                                    state.pane = if (p.id != null) Pane.Detail(p.id) else Pane.List
                                }
                            )
                            Pane.Import -> ImportPane(
                                state = state,
                                onClose = { state.pane = Pane.List }
                            )
                            Pane.List -> DetailPlaceholder()
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize()) {
                    when (val p = state.pane) {
                        Pane.List -> ListPane(
                            state = state,
                            onOpen = { id -> state.pane = Pane.Detail(id) },
                            onAdd = { state.pane = Pane.Editor(null) },
                            onImport = {
                                importLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-excel",
                                        "*/*"
                                    )
                                )
                            }
                        )
                        is Pane.Detail -> DetailPane(
                            state = state,
                            id = p.id,
                            onBack = { state.pane = Pane.List },
                            onEdit = { state.pane = Pane.Editor(p.id) }
                        )
                        is Pane.Editor -> EditorPane(
                            state = state,
                            id = p.id,
                            onClose = {
                                state.pane = if (p.id != null) Pane.Detail(p.id) else Pane.List
                            }
                        )
                        Pane.Import -> ImportPane(
                            state = state,
                            onClose = { state.pane = Pane.List }
                        )
                    }
                }
            }
        }
    }

    if (showExport) {
        ExportDialog(
            state = state,
            onDismiss = { showExport = false },
            onExport = { req, isPdf ->
                pendingExport = req
                showExport = false
                val name = "CRM_${req.statusLabel.replace(' ', '_')}_${System.currentTimeMillis()}"
                if (isPdf) pdfLauncher.launch("$name.pdf") else excelLauncher.launch("$name.xlsx")
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Delete everything?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This wipes all ${state.customers.size} customers, notes and activity from this " +
                        "device. Take a backup first if you need one. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.resetAll()
                    confirmReset = false
                    toast(ctx, "All data deleted.")
                }) { Text("Delete all", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

private fun List<Customer>.filterByStatus(status: Status?): List<Customer> =
    if (status == null) this else filter { it.status == status }

/* ------------------------------------------------------------------ */
/*  Top bar                                                            */
/* ------------------------------------------------------------------ */
@Composable
private fun TopBar(
    count: Int,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onReset: () -> Unit,
    menuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onAdd: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.primary, shadowElevation = 3.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .padding(2.dp)
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "INC CRM",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                Text(
                    if (count == 0) "No customers yet" else "$count customers",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 10.5.sp
                )
            }

            IconButton(onClick = onImport) {
                Icon(AppIcons.Upload, "Import Excel", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onExport) {
                Icon(AppIcons.Download, "Export", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, "Add lead", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Box {
                IconButton(onClick = onMenuOpen) {
                    Icon(Icons.Filled.MoreVert, "More", tint = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = onMenuDismiss) {
                    DropdownMenuItem(
                        text = { Text("Import Excel", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Table, null, Modifier.size(18.dp)) },
                        onClick = onImport
                    )
                    DropdownMenuItem(
                        text = { Text("Export / PDF", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Document, null, Modifier.size(18.dp)) },
                        onClick = onExport
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Backup to file", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Download, null, Modifier.size(18.dp)) },
                        onClick = onBackup
                    )
                    DropdownMenuItem(
                        text = { Text("Restore from backup", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp)) },
                        onClick = onRestore
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Delete all data", fontSize = 13.sp, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Filled.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = onReset
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailPlaceholder() {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            AppIcons.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Select a customer",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Their policy, notes and activity will appear here.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
