package com.swamendu.incrm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * Persistence: one JSON file inside the app's private storage, written
 * atomically. No 5 MB localStorage ceiling, no corruption on a crash.
 */
object Store {

    private const val FILE_NAME = "incrm_data.json"
    private const val BACKUP_NAME = "before_upgrade_v3.json"
    const val VERSION = 3

    data class Loaded(
        val customers: MutableList<Customer>,
        val migratedFrom: Int = 0,
        val backupFile: String? = null,
        val unreadable: Boolean = false
    )

    fun file(ctx: Context): File = File(ctx.filesDir, FILE_NAME)

    fun load(ctx: Context): Loaded {
        val f = file(ctx)
        if (!f.exists()) return Loaded(mutableListOf())

        val raw = runCatching { f.readText() }.getOrNull()
            ?: return Loaded(mutableListOf())

        // Encrypted files are decrypted; a plaintext file from an older build is
        // read as-is and re-written encrypted on the next save.
        val text = if (Crypto.isEncrypted(raw)) {
            runCatching { Crypto.decrypt(raw) }.getOrElse {
                // Keep the bytes: a later build or a restored key could still read them.
                runCatching { File(ctx.filesDir, "incrm_data.unreadable.json").writeText(raw) }
                return Loaded(mutableListOf(), unreadable = true)
            }
        } else raw

        val version = runCatching { JSONObject(text).optInt("version", 2) }.getOrDefault(2)

        // v2 and earlier merged customers by name, which corrupted data when a
        // product column was mapped to Name. Those records cannot be repaired,
        // so they are parked in a backup file and the user re-imports cleanly.
        if (version < VERSION) {
            val backup = File(ctx.filesDir, BACKUP_NAME)
            runCatching { backup.writeText(text) }
            val restored = runCatching { parse(text) }.getOrDefault(emptyList())
            if (restored.isNotEmpty()) {
                runCatching { backup.writeText(text) }
            }
            return Loaded(mutableListOf(), migratedFrom = version, backupFile = BACKUP_NAME)
        }

        val list = runCatching { parse(text) }.getOrDefault(emptyList()).toMutableList()
        return Loaded(list)
    }

    fun save(ctx: Context, customers: List<Customer>) {
        val f = file(ctx)
        val tmp = File(f.parentFile, "$FILE_NAME.tmp")
        runCatching {
            val json = toJson(customers)
            val payload = Crypto.encrypt(json)
            // never write a file we cannot read back
            check(Crypto.decrypt(payload) == json) { "encryption round-trip failed" }
            tmp.writeText(payload)
            if (f.exists() && !f.delete()) {
                // fall through — rename below will still succeed on most devices
            }
            if (!tmp.renameTo(f)) {
                f.writeText(payload)
                tmp.delete()
            }
        }
    }

    fun toJson(customers: List<Customer>): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        val arr = JSONArray()
        for (c in customers) arr.put(customerJson(c))
        root.put("customers", arr)
        return root.toString(2)
    }

    private fun customerJson(c: Customer): JSONObject {
        val o = JSONObject()
        o.put("id", c.id)
        o.put("name", c.name)
        o.put("phone", c.phone)
        o.put("altPhone", c.altPhone)
        o.put("address", c.address)
        o.put("district", c.district)
        o.put("pincode", c.pincode)
        o.put("stage", c.stage.label)
        o.put("source", c.source)
        o.put("policyNo", c.policyNo)
        o.put("insurer", c.insurer)
        o.put("policyProduct", c.policyProduct)
        o.put("premium", c.premium)
        o.put("paymentMode", c.paymentMode)
        o.put("attempts", c.attempts)
        o.put("consentAt", c.consentAt)
        o.put("dob", c.dob)
        o.put("maturityDate", c.maturityDate)
        o.put("policyStart", c.policyStart)
        o.put("household", c.household)
        o.put("optedOut", c.optedOut)
        o.put("optedOutAt", c.optedOutAt)
        o.put("sumAssured", c.sumAssured)
        o.put("renewalDate", c.renewalDate)
        o.put("manualValue", c.manualValue)
        o.put("followUpDate", c.followUpDate)
        o.put("lastContactedAt", c.lastContactedAt)
        o.put("fhcScore", c.fhcScore)
        o.put("fhcPercent", c.fhcPercent)
        o.put("fhcZone", c.fhcZone)
        o.put("fhcDate", c.fhcDate)
        val history = JSONArray()
        for (h in c.fhcHistory) {
            history.put(
                JSONObject()
                    .put("at", h.at).put("score", h.score)
                    .put("percent", h.percent).put("zone", h.zone)
            )
        }
        o.put("fhcHistory", history)
        val fhc = JSONObject()
        for ((k, v) in c.fhcAnswers) fhc.put(k.toString(), v)
        o.put("fhcAnswers", fhc)
        o.put("batchId", c.batchId)
        o.put("createdAt", c.createdAt)
        o.put("updatedAt", c.updatedAt)

        val extra = JSONObject()
        for ((k, v) in c.extra) extra.put(k, v)
        o.put("extra", extra)

        val purchases = JSONArray()
        for (p in c.purchases) {
            purchases.put(
                JSONObject()
                    .put("id", p.id)
                    .put("dateText", p.dateText)
                    .put("dateMillis", p.dateMillis ?: 0L)
                    .put("product", p.product)
                    .put("brand", p.brand)
                    .put("billNo", p.billNo)
                    .put("qty", p.qty)
                    .put("amount", p.amount)
                    .put("salesman", p.salesman)
                    .put("branch", p.branch)
                    .put("batchId", p.batchId)
            )
        }
        // purchase rows are no longer written: this is an insurance CRM

        val notes = JSONArray()
        for (n in c.notes) notes.put(JSONObject().put("at", n.at).put("text", n.text))
        o.put("notes", notes)

        val act = JSONArray()
        for (a in c.activity) act.put(JSONObject().put("at", a.at).put("text", a.text))
        o.put("activity", act)
        return o
    }

    fun parse(text: String): List<Customer> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (trimmed.startsWith("[")) {
            return parseArray(JSONArray(trimmed))
        }
        val root = JSONObject(trimmed)
        val arr = root.optJSONArray("customers")
            ?: root.optJSONArray("data")
            ?: JSONArray()
        return parseArray(arr)
    }

    private fun parseArray(arr: JSONArray): List<Customer> {
        val out = ArrayList<Customer>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(parseCustomer(o))
        }
        return out
    }

    private fun parseCustomer(o: JSONObject): Customer {
        val now = System.currentTimeMillis()
        val c = Customer(
            id = o.optString("id").ifBlank { now.toString() + (0..999).random() },
            name = o.optString("name"),
            phone = o.optString("phone"),
            altPhone = o.optString("altPhone"),
            address = o.optString("address"),
            district = o.optString("district"),
            pincode = o.optString("pincode"),
            stage = Stage.fromLabel(o.optString("stage")) ?: Stage.NEW,
            source = o.optString("source"),
            policyNo = o.optString("policyNo"),
            insurer = o.optString("insurer"),
            policyProduct = o.optString("policyProduct"),
            premium = o.optString("premium"),
            paymentMode = o.optString("paymentMode"),
            attempts = o.optInt("attempts", 0),
            consentAt = o.optLong("consentAt", 0L),
            dob = o.optString("dob"),
            maturityDate = o.optString("maturityDate"),
            policyStart = o.optString("policyStart"),
            household = o.optString("household"),
            optedOut = o.optBoolean("optedOut", false),
            optedOutAt = o.optLong("optedOutAt", 0L),
            sumAssured = o.optString("sumAssured"),
            renewalDate = o.optString("renewalDate"),
            // older files stored the whole purchase figure here
            manualValue = o.optString("manualValue").ifBlank { o.optString("value") },
            followUpDate = o.optString("followUpDate"),
            lastContactedAt = o.optLong("lastContactedAt", 0L),
            fhcScore = o.optDouble("fhcScore", 0.0),
            fhcPercent = o.optInt("fhcPercent", 0),
            fhcZone = o.optString("fhcZone"),
            fhcDate = o.optLong("fhcDate", 0L),
            batchId = o.optString("batchId"),
            createdAt = if (o.has("createdAt")) o.optLong("createdAt") else now,
            updatedAt = if (o.has("updatedAt")) o.optLong("updatedAt") else now
        )

        o.optJSONArray("fhcHistory")?.let { ha ->
            for (i in 0 until ha.length()) {
                val h = ha.optJSONObject(i) ?: continue
                c.fhcHistory.add(
                    FhcEntry(
                        h.optLong("at", 0L),
                        h.optDouble("score", 0.0),
                        h.optInt("percent", 0),
                        h.optString("zone")
                    )
                )
            }
        }

        o.optJSONObject("fhcAnswers")?.let { fa ->
            for (k in fa.keys()) {
                val n = k.toIntOrNull() ?: continue
                c.fhcAnswers[n] = fa.optString(k)
            }
        }

        o.optJSONObject("extra")?.let { ex ->
            for (k in ex.keys()) c.extra[k] = ex.optString(k)
        }

        o.optJSONArray("purchases")?.let { pa ->
            for (i in 0 until pa.length()) {
                val p = pa.optJSONObject(i) ?: continue
                c.purchases.add(
                    Purchase(
                        id = p.optString("id"),
                        dateText = p.optString("dateText"),
                        dateMillis = p.optLong("dateMillis").takeIf { it > 0 },
                        product = p.optString("product"),
                        brand = p.optString("brand"),
                        billNo = p.optString("billNo"),
                        qty = p.optDouble("qty", 1.0),
                        amount = p.optDouble("amount", 0.0),
                        salesman = p.optString("salesman"),
                        branch = p.optString("branch"),
                        batchId = p.optString("batchId")
                    )
                )
            }
            c.purchases.sortByDescending { it.dateMillis ?: 0L }
        }

        o.optJSONArray("notes")?.let { na ->
            for (i in 0 until na.length()) {
                val n = na.optJSONObject(i) ?: continue
                c.notes.add(Note(n.optLong("at", now), n.optString("text")))
            }
        }

        // the browser CRM called these "feedbacks" and stored a display date only
        o.optJSONArray("feedbacks")?.let { fa ->
            for (i in 0 until fa.length()) {
                val n = fa.optJSONObject(i) ?: continue
                val text = n.optString("text")
                if (text.isNotBlank()) {
                    c.notes.add(Note(Dates.parseDay(n.optString("date")) ?: now, text))
                }
            }
        }

        o.optJSONArray("activity")?.let { aa ->
            for (i in 0 until aa.length()) {
                val a = aa.optJSONObject(i) ?: continue
                c.activity.add(ActivityEntry(a.optLong("at", now), a.optString("text")))
            }
        }

        if (c.notes.size > 1) c.notes.sortByDescending { it.at }
        return c
    }

    /** With a password the file is protected; without one it stays readable JSON. */
    fun writeTo(
        out: OutputStream,
        customers: List<Customer>,
        password: String = "",
        prefs: JSONObject? = null
    ) {
        // toJson already returns an object holding a customers array. Wrapping
        // that object in JSONArray() threw, so the file carried settings and no
        // customers at all - merge into the root instead.
        val root = JSONObject(toJson(customers))
        if (prefs != null) root.put("prefs", prefs)
        val json = root.toString()
        val payload = if (password.isBlank()) json else PasswordCrypto.encrypt(json, password)
        out.write(payload.toByteArray(Charsets.UTF_8))
        out.flush()
    }

    /** Returns null when a password-protected file needs a password. */
    fun readFrom(input: InputStream, password: String = ""): List<Customer>? {
        val raw = input.readBytes().toString(Charsets.UTF_8)
        val text = when {
            PasswordCrypto.isProtected(raw) ->
                if (password.isBlank()) return null else PasswordCrypto.decrypt(raw, password) ?: return null
            Crypto.isEncrypted(raw) -> Crypto.decrypt(raw)
            else -> raw
        }
        val body = if (text.trimStart().startsWith("{")) {
            runCatching { JSONObject(text).optJSONArray("customers")?.toString() }.getOrNull() ?: "[]"
        } else text
        return parse(body)
    }

    /** The settings stored alongside the customers, if the file carries any. */
    fun readPrefs(input: InputStream, password: String = ""): JSONObject? {
        val raw = input.readBytes().toString(Charsets.UTF_8)
        val text = when {
            PasswordCrypto.isProtected(raw) ->
                if (password.isBlank()) return null else PasswordCrypto.decrypt(raw, password) ?: return null
            Crypto.isEncrypted(raw) -> Crypto.decrypt(raw)
            else -> raw
        }
        if (!text.trimStart().startsWith("{")) return null
        return runCatching { JSONObject(text).optJSONObject("prefs") }.getOrNull()
    }

    fun needsPassword(input: InputStream): Boolean =
        input.readBytes().toString(Charsets.UTF_8).let { PasswordCrypto.isProtected(it) }

    /** Snapshot taken before an import so it can be undone. */
    fun snapshot(ctx: Context, customers: List<Customer>): Boolean = runCatching {
        val json = toJson(customers)
        File(ctx.filesDir, "pre_import.json").writeText(Crypto.encrypt(json))
        true
    }.getOrDefault(false)

    fun restoreSnapshot(ctx: Context): List<Customer>? = runCatching {
        val f = File(ctx.filesDir, "pre_import.json")
        if (!f.exists()) return null
        val raw = f.readText()
        parse(if (Crypto.isEncrypted(raw)) Crypto.decrypt(raw) else raw)
    }.getOrNull()

    /**
     * Silent daily backup inside the app's own storage. The user never sees a
     * prompt; the banner only appears if this has not run for weeks.
     */
    fun autoBackup(ctx: Context, customers: List<Customer>): Boolean = runCatching {
        val dir = File(ctx.filesDir, "backup").apply { mkdirs() }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT)
            .format(java.util.Date())
        val target = File(dir, "auto_$stamp.json")
        val json = toJson(customers)
        target.writeText(Crypto.encrypt(json))
        // keep the newest 5 days only
        dir.listFiles()?.sortedByDescending { it.name }?.drop(5)?.forEach { it.delete() }
        true
    }.getOrDefault(false)

    data class AutoBackup(val file: File, val label: String, val customers: Int, val bytes: Long)

    fun listAutoBackups(ctx: Context): List<AutoBackup> {
        val dir = File(ctx.filesDir, "backup")
        val files = dir.listFiles()?.filter { it.name.endsWith(".json") } ?: return emptyList()
        return files.sortedByDescending { it.name }.map { f ->
            val count = runCatching {
                val raw = f.readText()
                val text = if (Crypto.isEncrypted(raw)) Crypto.decrypt(raw) else raw
                parse(text).size
            }.getOrDefault(0)
            AutoBackup(f, f.name.removePrefix("auto_").removeSuffix(".json"), count, f.length())
        }
    }

    fun restoreAutoBackup(backup: AutoBackup): List<Customer>? = runCatching {
        val raw = backup.file.readText()
        val text = if (Crypto.isEncrypted(raw)) Crypto.decrypt(raw) else raw
        parse(text)
    }.getOrNull()

    fun autoBackupCount(ctx: Context): Int =
        File(ctx.filesDir, "backup").listFiles()?.size ?: 0

    fun hasSnapshot(ctx: Context): Boolean = File(ctx.filesDir, "pre_import.json").exists()

    /* ---- staff registry, learned from the last import ---- */

    private const val STAFF_FILE = "staff_registry.json"

    fun saveStaff(ctx: Context, mobiles: Set<String>, names: Set<String>) {
        val o = JSONObject()
        o.put("mobiles", JSONArray(mobiles.toList()))
        o.put("names", JSONArray(names.toList()))
        runCatching { File(ctx.filesDir, STAFF_FILE).writeText(o.toString()) }
    }

    fun loadStaff(ctx: Context): Pair<Set<String>, Set<String>> {
        val f = File(ctx.filesDir, STAFF_FILE)
        if (!f.exists()) return emptySet<String>() to emptySet()
        return runCatching {
            val o = JSONObject(f.readText())
            val mobiles = HashSet<String>()
            val names = HashSet<String>()
            o.optJSONArray("mobiles")?.let { a -> for (i in 0 until a.length()) mobiles.add(a.optString(i)) }
            o.optJSONArray("names")?.let { a -> for (i in 0 until a.length()) names.add(a.optString(i)) }
            mobiles to names
        }.getOrDefault(emptySet<String>() to emptySet())
    }

    fun hasStaffRegistry(ctx: Context): Boolean = File(ctx.filesDir, STAFF_FILE).exists()
}
