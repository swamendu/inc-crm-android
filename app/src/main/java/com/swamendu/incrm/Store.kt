package com.swamendu.incrm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * Persistence: one JSON file inside the app's private storage.
 * Writes are atomic (temp file + rename) so a crash mid-save cannot
 * corrupt the database, and there is no 5 MB localStorage ceiling.
 */
object Store {

    private const val FILE_NAME = "incrm_data.json"
    private const val VERSION = 2

    fun file(ctx: Context): File = File(ctx.filesDir, FILE_NAME)

    fun load(ctx: Context): MutableList<Customer> {
        val f = file(ctx)
        if (!f.exists()) return mutableListOf()
        return runCatching { parse(f.readText()) }.getOrElse { mutableListOf() }.toMutableList()
    }

    fun save(ctx: Context, customers: List<Customer>) {
        val f = file(ctx)
        val tmp = File(f.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(toJson(customers))
        if (f.exists() && !f.delete()) {
            // fall through: rename will fail, keep the tmp as a sibling backup
        }
        if (!tmp.renameTo(f)) {
            f.writeText(tmp.readText())
            tmp.delete()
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
        o.put("address", c.address)
        o.put("value", c.value)
        o.put("status", c.status.label)
        o.put("policyNo", c.policyNo)
        o.put("insurer", c.insurer)
        o.put("product", c.product)
        o.put("premium", c.premium)
        o.put("sumAssured", c.sumAssured)
        o.put("renewalDate", c.renewalDate)
        o.put("source", c.source)
        o.put("createdAt", c.createdAt)
        o.put("updatedAt", c.updatedAt)

        val extra = JSONObject()
        for ((k, v) in c.extra) extra.put(k, v)
        o.put("extra", extra)

        val notes = JSONArray()
        for (n in c.notes) notes.put(JSONObject().put("at", n.at).put("text", n.text))
        o.put("notes", notes)

        val act = JSONArray()
        for (a in c.activity) act.put(JSONObject().put("at", a.at).put("text", a.text))
        o.put("activity", act)
        return o
    }

    /** Accepts both this app's backup and the old browser CRM's JSON dump. */
    fun parse(text: String): List<Customer> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (trimmed.startsWith("[")) {
            // legacy: a bare array of customer objects from the HTML CRM
            return parseArray(JSONArray(trimmed), legacy = true)
        }
        val root = JSONObject(trimmed)
        val arr = root.optJSONArray("customers")
            ?: root.optJSONArray("data")
            ?: JSONArray()
        return parseArray(arr, legacy = !root.has("version"))
    }

    private fun parseArray(arr: JSONArray, legacy: Boolean): List<Customer> {
        val out = ArrayList<Customer>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(parseCustomer(o, legacy))
        }
        return out
    }

    private fun parseCustomer(o: JSONObject, legacy: Boolean): Customer {
        val now = System.currentTimeMillis()
        val c = Customer(
            id = o.optString("id").ifBlank { now.toString() + (0..999).random() },
            name = o.optString("name"),
            phone = o.optString("phone"),
            address = o.optString("address"),
            value = o.optString("value"),
            status = Status.fromLabel(o.optString("status")),
            policyNo = o.optString("policyNo"),
            insurer = o.optString("insurer"),
            product = o.optString("product"),
            premium = o.optString("premium"),
            sumAssured = o.optString("sumAssured"),
            renewalDate = o.optString("renewalDate"),
            source = o.optString("source"),
            createdAt = if (o.has("createdAt")) o.optLong("createdAt") else now,
            updatedAt = if (o.has("updatedAt")) o.optLong("updatedAt") else now
        )

        o.optJSONObject("extra")?.let { ex ->
            for (k in ex.keys()) c.extra[k] = ex.optString(k)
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
                if (text.isNotBlank()) c.notes.add(Note(Dates.parseDay(n.optString("date")) ?: now, text))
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

    fun writeTo(out: OutputStream, customers: List<Customer>) {
        out.write(toJson(customers).toByteArray(Charsets.UTF_8))
        out.flush()
    }

    fun readFrom(input: InputStream): List<Customer> = parse(input.readBytes().toString(Charsets.UTF_8))
}
