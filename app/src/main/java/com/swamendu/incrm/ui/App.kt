package com.swamendu.incrm.ui

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.ColumnMapper
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Audit
import com.swamendu.incrm.Dates
import com.swamendu.incrm.FilterState
import com.swamendu.incrm.isDueToday
import com.swamendu.incrm.ImportField
import com.swamendu.incrm.ImportProgress
import com.swamendu.incrm.ImportResult
import com.swamendu.incrm.Importer
import com.swamendu.incrm.Note
import com.swamendu.incrm.Lang
import com.swamendu.incrm.Notify
import com.swamendu.incrm.Phone
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.S
import com.swamendu.incrm.Stage
import com.swamendu.incrm.Addresses
import com.swamendu.incrm.Store
import com.swamendu.incrm.Xlsx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab { HOME, INSIGHTS, CUSTOMERS, CARD, DICT, MORE }

enum class ImportStage { IDLE, PARSING, MAPPING, IMPORTING, DONE }

/* ------------------------------------------------------------------ */
/*  State                                                              */
/* ------------------------------------------------------------------ */
class CrmState(val ctx: Context, private val scope: kotlinx.coroutines.CoroutineScope) {

    val customers = mutableStateListOf<Customer>()
    var filter by mutableStateOf(FilterState())
    var page by mutableStateOf(1)
    val pageSize = 50
    var tableView by mutableStateOf(true)
    var lang by mutableStateOf(Lang.from(Prefs.language(ctx)))
    var callQueue by mutableStateOf<List<String>>(emptyList())
    var callIndex by mutableStateOf(0)
    var callsToday by mutableStateOf(0)
    var dailyTarget by mutableStateOf(30)
    var monthlyTarget by mutableStateOf(600)
    var reminderOn by mutableStateOf(true)
    var reminderHour by mutableStateOf(9)
    var reminderMinute by mutableStateOf(30)
    var lastBackupAt by mutableStateOf(0L)
    /**
     * Bumped whenever a customer's fields change. Customer is a mutable data
     * class, so editing it does not invalidate Compose by itself — this counter
     * is what makes the list repaint (the FHC column was staying blank).
     */
    var dataVersion by mutableStateOf(0)
    var tab by mutableStateOf(Tab.HOME)

    var detailId by mutableStateOf<String?>(null)
    var editorOpen by mutableStateOf(false)
    var editorId by mutableStateOf<String?>(null)

    /** lowercased search text per customer, built once per data change */
    var searchIndex by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    var notice by mutableStateOf<String?>(null)

    // import
    var importStage by mutableStateOf(ImportStage.IDLE)
    var importFileName by mutableStateOf("")
    var importRows by mutableStateOf<List<List<String>>?>(null)
    var importHeaderRow by mutableStateOf(0)
    var importHeaders by mutableStateOf<List<String>>(emptyList())
    var importMapping by mutableStateOf<Map<ImportField, Int>>(emptyMap())
    var importProgress by mutableStateOf(ImportProgress(0, 0, ""))
    var importResult by mutableStateOf<ImportResult?>(null)
    var importError by mutableStateOf<String?>(null)
    var canUndoImport by mutableStateOf(false)

    private val main = Handler(Looper.getMainLooper())

    var loading by mutableStateOf(true)
    private var loadStarted = false

    init {
        tableView = Prefs.tableView(ctx)
        dailyTarget = Prefs.dailyTarget(ctx)
        monthlyTarget = Prefs.monthlyTarget(ctx)
        callsToday = Prefs.callsToday(ctx, Dates.formatDay(Dates.dayStart()))
        reminderOn = Prefs.reminderEnabled(ctx)
        reminderHour = Prefs.reminderHour(ctx)
        reminderMinute = Prefs.reminderMinute(ctx)
        lastBackupAt = Prefs.lastBackup(ctx)
    }

    /**
     * Decrypting and parsing a few megabytes must not happen on the frame that
     * paints the first screen — that was the 5-7 second wait after unlocking.
     */
    fun loadAsync() {
        if (loadStarted) return
        loadStarted = true
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { Store.load(ctx) }
            val index = withContext(Dispatchers.Default) { buildIndex(loaded.customers) }
            // one-off tidy of every stored address. This used to run on the main
            // thread and blocked the spinner while it chewed through 3,600 rows.
            withContext(Dispatchers.Default) {
                for (c in loaded.customers) {
                    val cleaned = Addresses.clean(c.address)
                    if (cleaned != c.address) c.address = cleaned
                }
            }
            customers.clear()
            customers.addAll(loaded.customers)
            searchIndex = index
            canUndoImport = withContext(Dispatchers.IO) { Store.hasSnapshot(ctx) }
            if (loaded.unreadable) {
                notice = "The data file could not be read on this device. A copy was kept as " +
                    "incrm_data.unreadable.json. Restore a backup from Settings to recover."
            }
            if (loaded.migratedFrom in 1..2) {
                notice = "Old records were from a broken import and have been cleared. " +
                    "A backup of them is saved. Re-import your Excel file to rebuild the list."
            }
            loading = false
            maybeAutoBackup()
        }
    }

    /** Writes a silent copy at most once a day, so the nag banner stays away. */
    fun maybeAutoBackup() {
        val last = Prefs.lastBackup(ctx)
        if (last > 0 && System.currentTimeMillis() - last < 20L * 60 * 60 * 1000) return
        val snapshot = customers.toList()
        if (snapshot.isEmpty()) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) { Store.autoBackup(ctx, snapshot) }
            if (ok) {
                Prefs.markBackup(ctx)
                lastBackupAt = System.currentTimeMillis()
            }
        }
    }

    fun markBackedUp() {
        Prefs.markBackup(ctx)
        lastBackupAt = System.currentTimeMillis()
    }

    private fun buildIndex(list: List<Customer>): Map<String, String> {
        val map = HashMap<String, String>(list.size * 2)
        for (c in list) map[c.id] = c.searchText()
        return map
    }

    fun changeLanguage(l: Lang) {
        lang = l
        Prefs.setLanguage(ctx, l.code)
    }

    fun rebuildIndex() {
        searchIndex = customers.associate { it.id to it.searchText() }
    }

    private var saveJob: kotlinx.coroutines.Job? = null

    /**
     * Saving now encrypts the whole file, so it runs off the UI thread and
     * coalesces rapid edits. The snapshot is taken on the calling thread.
     */
    fun persist() {
        dataVersion++
        val snapshot = customers.toList()
        Prefs.setDueCount(ctx, snapshot.count { it.isDueToday() })
        saveJob?.cancel()
        saveJob = scope.launch(Dispatchers.IO) {
            delay(250)
            runCatching { Store.save(ctx, snapshot) }
        }
    }

    /** Writes without the debounce — used when the app goes to the background. */
    fun persistNow() {
        val snapshot = customers.toList()
        scope.launch(Dispatchers.IO) { runCatching { Store.save(ctx, snapshot) } }
    }

    /* ---------------- call mode ---------------- */

    fun startCallQueue() {
        val due = customers.filter { it.isDueToday() }
            .sortedBy { Dates.parseDay(it.followUpDate) ?: Long.MAX_VALUE }
        val fresh = customers
            .filter { it.stage == Stage.NEW && it.lastContactedAt == 0L && !it.isDueToday() }
            .sortedByDescending { it.totalSpend }
        callQueue = (due + fresh).map { it.id }.distinct().take(60)
        callIndex = 0
    }

    fun advanceCall() {
        if (callIndex < callQueue.size) callIndex++
    }

    fun saveCallOutcome(id: String, stage: Stage, note: String, followUp: String) {
        val c = byId(id) ?: return
        if (c.stage != stage) c.log("Stage: ${c.stage.label} → ${stage.label}")
        c.stage = stage
        c.lastContactedAt = System.currentTimeMillis()
        c.attempts = c.attempts + 1
        c.followUpDate = followUp
        if (note.isNotBlank()) {
            c.notes.add(0, Note(System.currentTimeMillis(), note.trim()))
        }
        c.log("Call logged")
        callsToday = Prefs.bumpCallsToday(ctx, Dates.formatDay(Dates.dayStart()))
        persist()
    }

    /** Creates customers from picked phone contacts, skipping numbers already here. */
    fun importContacts(picked: List<com.swamendu.incrm.PhoneContact>): Int {
        val existing = customers.map { Phone.normalise(it.phone) }.toSet()
        var added = 0
        for (c in picked) {
            val key = Phone.normalise(c.phone)
            if (key.length < 7 || key in existing) continue
            val customer = Customer(
                id = "c" + System.currentTimeMillis() + (100..999).random() + added,
                name = c.name,
                phone = c.phone,
                source = "Contacts"
            )
            customer.log("Added from phone contacts")
            customers.add(customer)
            added++
        }
        if (added > 0) {
            rebuildIndex()
            persist()
        }
        return added
    }

    /** Moves everything from [dropIds] into [keepId], then deletes the rest. */
    fun bump() { dataVersion++ }

    fun mergeCustomers(keepId: String, dropIds: List<String>): Int {
        val keep = byId(keepId) ?: return 0
        var merged = 0
        for (id in dropIds) {
            val other = byId(id) ?: continue
            for (p in other.purchases) keep.addPurchase(p)
            for (n in other.notes) if (keep.notes.none { it.text == n.text && it.at == n.at }) keep.notes.add(n)
            keep.notes.sortByDescending { it.at }
            if (keep.address.isBlank()) keep.address = other.address
            if (keep.district.isBlank()) keep.district = other.district
            if (keep.pincode.isBlank()) keep.pincode = other.pincode
            if (keep.altPhone.isBlank() && other.phone != keep.phone) keep.altPhone = other.phone
            if (keep.policyNo.isBlank()) keep.policyNo = other.policyNo
            if (keep.premium.isBlank()) keep.premium = other.premium
            if (keep.followUpDate.isBlank()) keep.followUpDate = other.followUpDate
            if (keep.lastContactedAt < other.lastContactedAt) keep.lastContactedAt = other.lastContactedAt
            // keep whichever stage is further along
            if (Stage.all.indexOf(other.stage) > Stage.all.indexOf(keep.stage)) keep.stage = other.stage
            keep.log("Merged duplicate record " + Phone.pretty(other.phone))
            customers.removeAll { it.id == id }
            merged++
        }
        rebuildIndex()
        persist()
        return merged
    }

    /** Applies a stage or a follow-up date to many customers at once. */
    fun bulkStage(ids: Set<String>, stage: Stage) {
        for (id in ids) {
            val c = byId(id) ?: continue
            if (c.stage != stage) {
                c.log("Stage: ${c.stage.label} → ${stage.label} (bulk)")
                c.stage = stage
            }
        }
        persist()
    }

    fun bulkFollowUp(ids: Set<String>, date: String) {
        for (id in ids) {
            val c = byId(id) ?: continue
            c.followUpDate = date
            c.log("Follow-up set for $date (bulk)")
        }
        persist()
    }

    fun bulkDelete(ids: Set<String>): Int {
        val n = customers.count { it.id in ids }
        customers.removeAll { it.id in ids }
        rebuildIndex()
        persist()
        return n
    }

    fun calledToday(): Int {
        val c = java.util.Calendar.getInstance()
        c.set(java.util.Calendar.HOUR_OF_DAY, 0)
        c.set(java.util.Calendar.MINUTE, 0)
        c.set(java.util.Calendar.SECOND, 0)
        c.set(java.util.Calendar.MILLISECOND, 0)
        val start = c.timeInMillis
        return customers.count { it.lastContactedAt >= start }
    }

    fun calledThisMonth(): Int {
        val c = java.util.Calendar.getInstance()
        c.set(java.util.Calendar.DAY_OF_MONTH, 1)
        c.set(java.util.Calendar.HOUR_OF_DAY, 0)
        c.set(java.util.Calendar.MINUTE, 0)
        c.set(java.util.Calendar.SECOND, 0)
        c.set(java.util.Calendar.MILLISECOND, 0)
        val start = c.timeInMillis
        return customers.count { it.lastContactedAt >= start }
    }

    fun setReminder(on: Boolean, hour: Int = reminderHour, minute: Int = reminderMinute) {
        reminderOn = on
        reminderHour = hour
        reminderMinute = minute
        if (on) {
            Prefs.setReminder(ctx, hour, minute)
            Notify.schedule(ctx)
        } else {
            Prefs.disableReminder(ctx)
            Notify.cancel(ctx)
        }
    }

    fun updateDailyTarget(n: Int) {
        dailyTarget = n
        Prefs.setDailyTarget(ctx, n)
    }

    fun byId(id: String?): Customer? = customers.firstOrNull { it.id == id }

    fun add(customer: Customer) {
        customers.add(0, customer)
        rebuildIndex()
        persist()
    }

    fun delete(id: String) {
        byId(id)?.let { Audit.log(ctx, "Customer erased: " + it.name.ifBlank { it.phone }) }
        customers.removeAll { it.id == id }
        rebuildIndex()
        persist()
    }

    fun setStage(id: String, stage: Stage) {
        val c = byId(id) ?: return
        if (c.stage == stage) return
        c.log("Stage: ${c.stage.label} → ${stage.label}")
        c.stage = stage
        persist()
    }

    fun setFollowUp(id: String, date: String) {
        val c = byId(id) ?: return
        c.followUpDate = date
        c.log(if (date.isBlank()) "Follow-up cleared" else "Follow-up set for $date")
        persist()
    }

    fun logCall(id: String) {
        val c = byId(id) ?: return
        c.lastContactedAt = System.currentTimeMillis()
        if (c.stage == Stage.NEW) c.stage = Stage.CONTACTED
        c.log("Called today")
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

    fun replaceAll(list: List<Customer>) {
        customers.clear()
        customers.addAll(list)
        rebuildIndex()
        persist()
    }

    fun resetAll() {
        customers.clear()
        rebuildIndex()
        persist()
    }

    /* ---------------- import orchestration ---------------- */

    fun beginParse(uri: Uri, fileName: String) {
        importStage = ImportStage.PARSING
        importFileName = fileName
        importProgress = ImportProgress(0, 0, "Reading file")
        importResult = null
        importError = null
        scope.launch {
            val rows = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        Xlsx.readSheet(input) { done ->
                            main.post { importProgress = ImportProgress(done, 0, "Reading rows") }
                        }
                    }
                }.getOrElse { e ->
                    main.post { importError = e.message ?: "Could not read that file." }
                    null
                }
            }
            if (rows == null || rows.size < 2) {
                importStage = ImportStage.IDLE
                if (importError == null) importError = "That file has no usable rows."
                return@launch
            }
            val headerRow = Xlsx.detectHeaderRow(rows)
            val raw = rows.getOrElse(headerRow) { emptyList() }
            val width = maxOf(raw.size, rows.drop(headerRow + 1).maxOfOrNull { it.size } ?: raw.size)
            val headers = (0 until width).map { i ->
                raw.getOrNull(i)?.trim()?.takeIf { it.isNotBlank() } ?: "Column ${i + 1}"
            }
            val dataRows = rows.drop(headerRow + 1).filter { r -> r.any { it.isNotBlank() } }
            importRows = dataRows
            importHeaderRow = headerRow
            importHeaders = headers
            importMapping = ColumnMapper.guess(headers, dataRows.firstOrNull() ?: emptyList())
            importStage = ImportStage.MAPPING
        }
    }

    fun runImport() {
        val rows = importRows ?: return
        importStage = ImportStage.IMPORTING
        importProgress = ImportProgress(0, rows.size, "Preparing")
        scope.launch {
            val snapshotOk = withContext(Dispatchers.IO) { Store.snapshot(ctx, customers.toList()) }
            val batchId = "b" + System.currentTimeMillis()
            val result = withContext(Dispatchers.Default) {
                Importer.run(customers, rows, importMapping, batchId) { p ->
                    main.post { importProgress = p }
                }
            }
            rebuildIndex()
            withContext(Dispatchers.IO) {
                persist()
                Store.saveStaff(ctx, result.staffMobiles, result.staffNames)
            }
            importResult = result
            canUndoImport = snapshotOk
            importStage = ImportStage.DONE
        }
    }

    fun undoImport() {
        val restored = Store.restoreSnapshot(ctx)
        if (restored == null) {
            notice = "No pre-import snapshot is available."
            return
        }
        replaceAll(restored)
        canUndoImport = false
        importStage = ImportStage.IDLE
        importResult = null
        notice = "Import undone — the list is back to how it was before."
    }

    /** Removes customers that look like staff or shop accounts. */
    fun removeStaffEntries(): Int {
        val (mobiles, names) = Store.loadStaff(ctx)
        val removed = Importer.purgeStaff(customers, mobiles, names)
        if (removed > 0) {
            rebuildIndex()
            persist()
        }
        return removed
    }

    fun hasStaffRegistry(): Boolean = Store.hasStaffRegistry(ctx)

    fun resetImportFlow() {
        importStage = ImportStage.IDLE
        importRows = null
        importHeaders = emptyList()
        importMapping = emptyMap()
        importResult = null
        importError = null
        importFileName = ""
        importProgress = ImportProgress(0, 0, "")
    }
}

/* ------------------------------------------------------------------ */
/*  Root                                                               */
/* ------------------------------------------------------------------ */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CrmApp(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    textScale: Float,
    onTextScaleChange: (Float) -> Unit,
    themePalette: String,
    onPaletteChange: (String) -> Unit,
    gradientBar: Boolean,
    onGradientChange: (Boolean) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { CrmState(ctx, scope) }

    var menuOpen by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<ExportRequest?>(null) }
    var backupPassword by remember { mutableStateOf("") }
    var showWalkthrough by remember { mutableStateOf(!Prefs.walkthroughDone(ctx)) }
    var showDictionary by remember { mutableStateOf(false) }
    var showCallNext by remember { mutableStateOf(false) }
    var showDuplicates by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var backupPasswordFor by remember { mutableStateOf<String?>(null) }   // filename awaiting a password
    var restoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showRestorePassword by remember { mutableStateOf(false) }
    var showAutoBackups by remember { mutableStateOf(false) }
    var fhcCustomerId by remember { mutableStateOf<String?>(null) }
    var showContacts by remember { mutableStateOf(false) }
    var showCard by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    var showPerms by remember { mutableStateOf(!Prefs.permAsked(ctx)) }

    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        Prefs.setPermAsked(ctx)
        showPerms = false
        val contacts = grants[android.Manifest.permission.READ_CONTACTS] == true
        val notify = grants[android.Manifest.permission.POST_NOTIFICATIONS] == true
        toast(
            ctx,
            when {
                contacts && notify -> "Contacts and reminders allowed."
                contacts -> "Contacts allowed. Reminders stay off."
                notify -> "Reminders allowed. Contacts stay private."
                else -> "Skipped. You can allow them later in Settings."
            }
        )
    }
    var showAbout by remember { mutableStateOf(false) }
    var showCalling by remember { mutableStateOf(false) }
    var showSheet by remember { mutableStateOf(false) }
    var showRenewals by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not, the app works either way */ }

    LaunchedEffect(state.lang) {
        S.current = state.lang
    }

    LaunchedEffect(Unit) {
        state.loadAsync()
        Notify.ensureChannel(ctx)
        Notify.schedule(ctx)
        com.swamendu.incrm.catchUpReminder(ctx)
        // the onboarding dialog owns the permission request; asking here as well
        // produced two prompts on top of each other
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "spreadsheet.xlsx"
            state.beginParse(uri, name)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val protected = withContext(Dispatchers.IO) {
                    runCatching {
                        ctx.contentResolver.openInputStream(uri)?.use {
                            val raw = it.readBytes().toString(Charsets.UTF_8)
                            com.swamendu.incrm.PasswordCrypto.isProtected(raw)
                        } ?: false
                    }.getOrDefault(false)
                }
                if (protected) {
                    restoreUri = uri
                    showRestorePassword = true
                } else {
                    val loaded = withContext(Dispatchers.IO) {
                        runCatching {
                            ctx.contentResolver.openInputStream(uri)?.use { Store.readFrom(it) }
                        }.getOrNull()
                    }
                    if (loaded.isNullOrEmpty()) toast(ctx, "That file could not be read as a CRM backup.")
                    else {
                        state.replaceAll(loaded)
                        toast(ctx, "Restored ${loaded.size} customers.")
                    }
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
                        ctx.contentResolver.openOutputStream(uri)?.use {
                            Store.writeTo(it, state.customers, backupPassword, Prefs.dump(ctx))
                                Audit.log(ctx, "Backup written: ${state.customers.size} customers")
                        }
                        true
                    }.getOrDefault(false)
                }
                if (ok) state.markBackedUp()
                toast(ctx, if (ok) "Backup saved." else "Could not write the backup.")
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
                val count = withContext(Dispatchers.IO) {
                    runCatching {
                        val data = req.select(state.customers)
                        val body = data.map { req.rowFor(it) }
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(Xlsx.write(req.columns, body))
                        }
                        body.size
                    }.getOrNull()
                }
                toast(ctx, if (count == null) "Export failed." else "Exported $count customers to Excel.")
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
                        val data = req.select(state.customers)
                        val body = data.map { req.rowFor(it) }
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            com.swamendu.incrm.Pdf.write(
                                out,
                                "INC CRM — customer list",
                                "${req.statusLabel} • ${data.size} customers • " +
                                    Dates.stamp(System.currentTimeMillis()),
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

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) state.persistNow()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // at the root, back asks before leaving
    BackHandler(enabled = true) {
        val overlayOpen = state.detailId != null || state.editorOpen || showCallNext ||
            showDictionary || showCard || showContacts || showDuplicates || fhcCustomerId != null
        when {
            overlayOpen -> {
                state.detailId = null
                state.editorOpen = false
                showCallNext = false
                showDictionary = false
                showCard = false
                showContacts = false
                showDuplicates = false
                fhcCustomerId = null
            }
            state.tab != Tab.HOME -> state.tab = Tab.HOME
            else -> confirmExit = true
        }
    }

    val backupTarget = backupPasswordFor
    if (backupTarget != null) {
        var pw by remember(backupTarget) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { backupPasswordFor = null },
            title = { Text("Protect this backup?", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "A password encrypts the file, so it is safe to keep in Drive or send " +
                            "on WhatsApp. Leave it empty for a plain, readable file.",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pw,
                        onValueChange = { pw = it },
                        singleLine = true,
                        label = { Text("Password (optional)", fontSize = 11.sp) },
                        visualTransformation =
                            androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pw.isNotEmpty() && pw.length < 6) {
                        Spacer(Modifier.height(4.dp))
                        Text("At least 6 characters", fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pw.isEmpty() || pw.length >= 6,
                    onClick = {
                        backupPassword = pw
                        backupPasswordFor = null
                        backupLauncher.launch(backupTarget)
                    }
                ) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { backupPasswordFor = null }) { Text(S.get("u.cancel")) } }
        )
    }

    if (showRestorePassword) {
        var pw by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showRestorePassword = false },
            title = { Text("Password needed", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("This backup is encrypted.", fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pw,
                        onValueChange = { pw = it; wrong = false },
                        singleLine = true,
                        label = { Text("Password", fontSize = 11.sp) },
                        isError = wrong,
                        visualTransformation =
                            androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (wrong) {
                        Spacer(Modifier.height(4.dp))
                        Text(S.get("u.wrongPassword"), fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = pw.isNotEmpty(), onClick = {
                    val uri = restoreUri
                    scope.launch {
                        val loaded = withContext(Dispatchers.IO) {
                            runCatching {
                                Audit.log(ctx, "Restore started")
                                val restoredPrefs = ctx.contentResolver.openInputStream(uri!!)?.use {
                                    Store.readPrefs(it, pw)
                                }
                                if (restoredPrefs != null) Prefs.restore(ctx, restoredPrefs)
                                ctx.contentResolver.openInputStream(uri!!)?.use { Store.readFrom(it, pw) }
                            }.getOrNull()
                        }
                        if (loaded.isNullOrEmpty()) {
                            wrong = true
                        } else {
                            state.replaceAll(loaded)
                            showRestorePassword = false
                            toast(ctx, "Restored ${loaded.size} customers.")
                        }
                    }
                }) { Text(S.get("u.restore")) }
            },
            dismissButton = { TextButton(onClick = { showRestorePassword = false }) { Text(S.get("u.cancel")) } }
        )
    }

    if (showPerms) {
        AlertDialog(
            onDismissRequest = { Prefs.setPermAsked(ctx); showPerms = false },
            title = { Text("Two permissions", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Contacts — to build your customer list from your phone book. " +
                            "Names and numbers only, read once, never uploaded.",
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Notifications — for the daily call reminder you set in Settings.",
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Both are optional. The app works without either.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    permLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.READ_CONTACTS,
                            if (android.os.Build.VERSION.SDK_INT >= 33)
                                android.Manifest.permission.POST_NOTIFICATIONS
                            else android.Manifest.permission.READ_CONTACTS
                        )
                    )
                }) { Text("Allow") }
            },
            dismissButton = {
                TextButton(onClick = {
                    Prefs.setPermAsked(ctx)
                    showPerms = false
                }) { Text("Not now") }
            }
        )
    }

    if (showSheet) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    .padding(bottom = 20.dp)
            ) {
                for ((label, t) in listOf(
                    "Today" to Tab.HOME,
                    "Customers" to Tab.CUSTOMERS,
                    "Business card" to Tab.CARD,
                    "Dictionary" to Tab.DICT,
                    "Settings" to Tab.MORE
                )) {
                    DrawerItem(label, state.tab == t) { state.tab = t; showSheet = false }
                }
                androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 6.dp))
                DrawerItem("Calling & targets", false) { showCalling = true; showSheet = false }
                DrawerItem("Import", false) { showImport = true; showSheet = false }
                DrawerItem("Renewals", false) { showRenewals = true; showSheet = false }
                DrawerItem("Backups", false) { showAutoBackups = true; showSheet = false }
                androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 6.dp))
                DrawerItem("FAQs", false) { showFaq = true; showSheet = false }
                DrawerItem("About this app", false) { showAbout = true; showSheet = false }
                DrawerItem("Exit", false) { confirmExit = true; showSheet = false }
            }
        }
    }

    if (showRenewals) {
        val due = state.customers
            .filter { Dates.isRenewalDue(it.renewalDate, 90) || Dates.isRenewalOverdue(it.renewalDate) }
            .sortedBy { Dates.parseDay(it.renewalDate) ?: Long.MAX_VALUE }
        AlertDialog(
            onDismissRequest = { showRenewals = false },
            title = { Text("Renewals, next 90 days", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    if (due.isEmpty()) {
                        Text(
                            "No policies renew in the next 90 days. Add a renewal date on a customer to see it here.",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            due.size.toString() + " policies",
                            fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        for (c in due) {
                            val late = Dates.isRenewalOverdue(c.renewalDate)
                            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                                Text(
                                    c.name.ifBlank { c.phone },
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                                )
                                Text(
                                    (if (late) "Overdue · " else "") + c.renewalDate +
                                        if (c.sumAssured.isNotBlank()) "  ·  ₹" + c.sumAssured else "",
                                    fontSize = 10.5.sp,
                                    color = if (late) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                    val maturing = state.customers
                        .filter {
                            Dates.parseDay(it.maturityDate)?.let { d -> Dates.daysUntil(d) in 0..365 } == true
                        }
                        .sortedBy { Dates.parseDay(it.maturityDate) ?: Long.MAX_VALUE }
                    if (maturing.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "MATURITIES, NEXT 12 MONTHS",
                            fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        for (c in maturing) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                                Text(
                                    c.name.ifBlank { c.phone },
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                                )
                                Text(
                                    c.maturityDate + if (c.sumAssured.isNotBlank()) "  ·  ₹" + c.sumAssured else "",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRenewals = false }) { Text("Close") } }
        )
    }

    if (showCalling) {
        // a Dialog floats above everything; a plain Surface here sat under the
        // main screen and appeared to do nothing when tapped
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showCalling = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CallingPane(state) { showCalling = false }
        }
    }

    if (showFaq) {
        AlertDialog(
            onDismissRequest = { showFaq = false },
            title = { Text("FAQs", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Faq("How do I import my billing sheet?",
                        "Settings -> Import customers -> Choose Excel file. Only name, phone, address, district and pincode are kept; bills and product rows are ignored.")
                    Faq("What is the gap?",
                        "The gap is the ceiling minus the cover he already holds. The ceiling follows the 2026 age multiple: 35x income to age 30, 30x to 35, 25x to 40, 20x to 45, 15x to 50, 10x to 55, 5x above. It is the most an insurer will issue, not what a family needs.")
                    Faq("Why does a customer show a plus sign?",
                        "No age or income entered yet. Tap the plus, fill both, save.")
                    Faq("How do I fit my photo on the card?",
                        "Drag the card preview with one finger to move the photo, pinch with two fingers to resize it, or use the 1x / 1.3x / 1.7x buttons. The crop is saved with the card.")
                    Faq("The reminder did not appear",
                        "Settings -> Daily reminder -> Send a test notification now. If that says notifications are blocked, Android is stopping them: open Settings -> Apps -> INC CRM -> Notifications and allow them.")
                    Faq("How do I run a check-up quickly?",
                        "Tap the N/A in the FHA column of the customer list, or hold a name and choose Add check-up. Ten questions, then a score and a certificate you can share.")
                    Faq("Where is my data?",
                        "Only on this phone, encrypted. A copy is written automatically once a day; Settings -> Automatic backups restores any of the last five.")
                    Faq("How do I move to a new phone?",
                        "Settings -> Back up to a file, optionally with a password, then Restore from backup on the new phone.")
                }
            },
            confirmButton = { TextButton(onClick = { showFaq = false }) { Text("Close") } }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("About this app", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    AboutLine("App", "INC CRM")
                    AboutLine("Version", runCatching {
                        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
                    }.getOrNull() ?: "7.2")
                    AboutLine("Android API", android.os.Build.VERSION.SDK_INT.toString())
                    AboutLine("Device", android.os.Build.MODEL)
                    AboutLine("Storage", "This device only, encrypted")
                    AboutLine("Internet", "Not required")
                }
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } }
        )
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Leave INC CRM?", fontWeight = FontWeight.Bold) },
            text = { Text("Your list is saved on this phone. Nothing is lost by closing.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    (ctx as? android.app.Activity)?.finish()
                }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text("Stay") }
            }
        )
    }

    BackHandler(enabled = state.detailId != null || state.editorOpen) {
        if (state.editorOpen) state.editorOpen = false else state.detailId = null
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.loading) {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Opening your customer list…",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Box
        }

        Column(Modifier.fillMaxSize()) {
            AppBar(
                lang = state.lang,
                tab = state.tab,
                count = state.customers.size,
                onAdd = {
                    state.editorId = null
                    state.editorOpen = true
                },
                menuOpen = menuOpen,
                onMenuOpen = { showSheet = true },
                onMenuDismiss = { menuOpen = false },
                onFaq = { showFaq = true },
                onCalling = { showCalling = true },
                gradient = gradientBar,
                onAbout = { showAbout = true },
                onExit = { confirmExit = true }
            )

            // on a tablet the content would stretch edge to edge and read badly;
            // cap it and centre it instead
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .align(androidx.compose.ui.Alignment.CenterHorizontally)
            ) {
                when (state.tab) {
                    Tab.HOME -> HomePane(
                        state = state,
                        onOpen = { state.detailId = it },
                        onGoCustomers = { state.tab = Tab.CUSTOMERS },
                        onImport = { showImport = true },
                        onBackup = {
                            backupPasswordFor = backupFileName(ctx)
                        },
                        onCallNext = {
                            state.startCallQueue()
                            showCallNext = true
                        },
                        onStartFhc = {
                            val next = state.customers.firstOrNull { !it.screened }
                            if (next != null) fhcCustomerId = next.id
                            else toast(ctx, "Every customer has been screened.")
                        },
                        onFhcCustomer = { fhcCustomerId = it },
                        onImportContacts = { showContacts = true },
                        onImportBackup = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        onOpenCalling = { showCalling = true }
                    )
                    Tab.INSIGHTS -> InsightsSection(state, onOpen = { state.detailId = it })

                    Tab.CUSTOMERS -> CustomersPane(
                        onFhc = { fhcCustomerId = it },
                        state = state,
                        onOpen = { state.detailId = it },
                        onAdd = {
                            state.editorId = null
                            state.editorOpen = true
                        }
                    )
                    Tab.CARD -> CardPane { state.tab = Tab.HOME }
                    Tab.DICT -> DictionaryPane(state.lang) { state.tab = Tab.HOME }
                    Tab.MORE -> SettingsPane(
                        state = state,
                        themeMode = themeMode,
                        onThemeChange = onThemeChange,
                        textScale = textScale,
                        onTextScaleChange = onTextScaleChange,
                        themePalette = themePalette,
                        onPaletteChange = onPaletteChange,
                        gradientBar = gradientBar,
                        onGradientChange = onGradientChange,
                        onOpenDictionary = { showDictionary = true },
                        onReplayWalkthrough = { showWalkthrough = true },
                        onOpenDuplicates = { showDuplicates = true },
                        onOpenBackups = { showAutoBackups = true },
                        onOpenImport = { showImport = true },
                        onOpenCard = { showCard = true },
                        onExport = { showExport = true },
                        onBackup = {
                            backupLauncher.launch("INC_CRM_backup_${Dates.formatDay(System.currentTimeMillis()).replace('/', '-')}.json")
                        },
                        onRestore = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        onReset = { confirmReset = true }
                    )
                }
            }

            BottomNav(state.tab, state.lang) { state.tab = it }
        }

        // full-screen overlays
        if (state.editorOpen) {
            Surface(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
                color = MaterialTheme.colorScheme.background
            ) {
                EditorPane(state, state.editorId) { state.editorOpen = false }
            }
        } else {
            val id = state.detailId
            if (id != null) {
                Surface(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DetailPane(
                        state = state,
                        id = id,
                        onBack = { state.detailId = null },
                        onEdit = {
                            state.editorId = id
                            state.editorOpen = true
                        },
                        onOpenFhc = { fhcCustomerId = id }
                    )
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
                val name = "INC_CRM_${req.statusLabel.replace(' ', '_')}_${System.currentTimeMillis()}"
                if (isPdf) pdfLauncher.launch("$name.pdf") else excelLauncher.launch("$name.xlsx")
            }
        )
    }

    if (showCallNext) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            CallNextPane(state) { showCallNext = false }
        }
    }

    val fhcId = fhcCustomerId
    if (fhcId != null) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            FhcPane(state, fhcId) { fhcCustomerId = null }
        }
    }

    if (showImport) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                        .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showImport = false }) {
                        Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp))
                    }
                    Text("Import", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                ImportPane(
                    state = state,
                    onPickContacts = { showContacts = true },
                    onPickFile = {
                        importLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "*/*"
                            )
                        )
                    },
                    onOpenCustomer = { state.detailId = it }
                )
            }
        }
    }

    if (showCard) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            CardPane { showCard = false }
        }
    }

    if (showAutoBackups) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            BackupsPane(state) { showAutoBackups = false }
        }
    }

    if (showContacts) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            ContactsPane(state) { showContacts = false }
        }
    }

    if (showDuplicates) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background) {
            DuplicatesPane(state) { showDuplicates = false }
        }
    }

    if (showDictionary) {
        Surface(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            color = MaterialTheme.colorScheme.background
        ) {
            DictionaryPane(state.lang) { showDictionary = false }
        }
    }

    if (showWalkthrough) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            Walkthrough(state.lang) {
                Prefs.setWalkthroughDone(ctx, true)
                showWalkthrough = false
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Delete everything?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes all ${state.customers.size} customers, their purchase history and notes " +
                        "from this device. Take a backup first if you need one. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Audit.log(ctx, "ALL DATA DELETED by the user")
                    state.resetAll()
                    confirmReset = false
                    toast(ctx, "All data deleted.")
                }) { Text("Delete all", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(S.get("u.cancel")) } }
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Chrome                                                             */
/* ------------------------------------------------------------------ */
@Composable
private fun AppBar(
    lang: Lang,
    tab: Tab,
    count: Int,
    onAdd: () -> Unit,
    menuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onFaq: () -> Unit,
    onCalling: () -> Unit,
    onAbout: () -> Unit,
    onExit: () -> Unit,
    onNavigate: (Tab) -> Unit = {},
    onImport: () -> Unit = {},
    onBackups: () -> Unit = {},
    gradient: Boolean = false
) {
    val title = when (tab) {
        Tab.HOME -> S.get("home.today", lang)
        Tab.INSIGHTS -> "Insights"
        Tab.CUSTOMERS -> S.get("nav.customers", lang)
        Tab.CARD -> "Business card"
        Tab.DICT -> "Dictionary"
        Tab.MORE -> S.get("nav.settings", lang)
    }
    val barBase = MaterialTheme.colorScheme.primary
    val barBrush: androidx.compose.ui.graphics.Brush =
        if (gradient) androidx.compose.ui.graphics.Brush.horizontalGradient(
            listOf(barBase, blendTo(barBase, MaterialTheme.colorScheme.secondary, 0.55f))
        ) else androidx.compose.ui.graphics.SolidColor(barBase)
    Surface(color = Color.Transparent, shadowElevation = 4.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(barBrush)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "INC CRM",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            if (tab == Tab.CUSTOMERS || tab == Tab.HOME) {
                IconButton(onClick = onAdd) {
                    Icon(Icons.Filled.Add, "Add customer", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Box {
                IconButton(onClick = onMenuOpen) {
                    Icon(Icons.Filled.Menu, "Menu", tint = Color.White)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = onMenuDismiss,
                    modifier = Modifier.heightIn(max = 520.dp)
                ) {
                    for ((label, t) in listOf(
                        "Today" to Tab.HOME,
                        "Customers" to Tab.CUSTOMERS,
                        "Business card" to Tab.CARD,
                        "Dictionary" to Tab.DICT,
                        "Settings" to Tab.MORE
                    )) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    (if (tab == t) "\u2713  " else "     ") + label,
                                    fontSize = 13.sp,
                                    fontWeight = if (tab == t) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = { onMenuDismiss(); onNavigate(t) }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Calling & targets", fontSize = 13.sp) },
                        onClick = { onMenuDismiss(); onCalling() }
                    )
                    DropdownMenuItem(
                        text = { Text("Import", fontSize = 13.sp) },
                        onClick = { onMenuDismiss(); onImport() }
                    )
                    DropdownMenuItem(
                        text = { Text("Backups", fontSize = 13.sp) },
                        onClick = { onMenuDismiss(); onBackups() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("FAQs", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Message, null, Modifier.size(18.dp)) },
                        onClick = { onMenuDismiss(); onFaq() }
                    )
                    DropdownMenuItem(
                        text = { Text("About this app", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Shield, null, Modifier.size(18.dp)) },
                        onClick = { onMenuDismiss(); onAbout() }
                    )
                    DropdownMenuItem(
                        text = { Text("Calling", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Upload, null, Modifier.size(18.dp)) },
                        onClick = { onMenuDismiss(); onCalling() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Exit", fontSize = 13.sp) },
                        leadingIcon = { Icon(AppIcons.Home, null, Modifier.size(18.dp)) },
                        onClick = { onMenuDismiss(); onExit() }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNav(current: Tab, lang: Lang, onSelect: (Tab) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        data class Item(val tab: Tab, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
        // three keep a one-tap home; everything else lives in the hamburger
        val items = listOf(
            Item(Tab.HOME, S.get("nav.home", lang), AppIcons.Home),
            Item(Tab.INSIGHTS, "Insights", AppIcons.Chart),
            Item(Tab.CUSTOMERS, S.get("nav.customers", lang), AppIcons.People),
            Item(Tab.MORE, S.get("nav.settings", lang), AppIcons.Settings)
        )
        for (item in items) {
            NavigationBarItem(
                selected = current == item.tab,
                onClick = { onSelect(item.tab) },
                icon = { Icon(item.icon, item.label, Modifier.size(21.dp)) },
                label = { Text(item.label, fontSize = 10.5.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun Faq(q: String, a: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(q, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        Text(a, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label, fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp)
        )
        Text(value, fontSize = 11.sp, modifier = Modifier.weight(1f))
    }
}

private fun blendTo(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color, t: Float) =
    androidx.compose.ui.graphics.Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = 1f
    )

@Composable
private fun DrawerItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else androidx.compose.ui.graphics.Color.Transparent
            )
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** The person on the business card gives the backup its name. */
private fun backupFileName(ctx: Context): String {
    val who = Prefs.cardProfile(ctx).name.trim()
    val safe = who.replace(Regex("[^A-Za-z0-9 ]"), "").trim().replace(' ', '_')
    val day = Dates.formatDay(System.currentTimeMillis()).replace('/', '-')
    return (if (safe.isBlank()) "INC_CRM" else safe) + "_backup_" + day + ".json"
}
