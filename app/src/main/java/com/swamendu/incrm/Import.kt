package com.swamendu.incrm

import java.util.Locale

/* ------------------------------------------------------------------
 *  Which spreadsheet column feeds which field
 * ------------------------------------------------------------------ */
enum class ImportField(val label: String, val hint: String) {
    NAME("Customer name", "the person who bought"),
    PHONE("Mobile number", "used to merge duplicates"),
    ALT_PHONE("Alternate phone", "landline or second number"),
    ADDRESS("Address", "street / locality"),
    DISTRICT("District or city", ""),
    PINCODE("Pincode", ""),
    AMOUNT("Purchase amount", "per line, before quantity"),
    QTY("Quantity", "multiplied with amount"),
    DATE("Purchase date", ""),
    PRODUCT("Product", ""),
    BRAND("Brand", ""),
    BILL("Bill number", "keeps re-imports from double counting"),
    SALESMAN("Salesman", "who billed the sale — never a customer"),
    SALESMAN_PHONE("Salesman phone", "used to reject the staff's own purchases")
}

data class ColumnGuess(
    val headers: List<String>,
    val mapping: Map<ImportField, Int>
)

/**
 * Header matching that understands a retail export.
 * "Customer Name" beats "Product Name", and salesman/branch columns are
 * explicitly blocked from being mistaken for a customer.
 */
object ColumnMapper {

    private val exact = mapOf(
        ImportField.NAME to listOf("customer name", "customer", "party name", "buyer name", "name of customer"),
        ImportField.PHONE to listOf("mobile no", "mobile number", "mobile", "mob no", "contact no", "contact", "whatsapp", "cell"),
        ImportField.ALT_PHONE to listOf("phone", "phone no", "alternate mobile", "alt mobile", "landline", "residence"),
        ImportField.ADDRESS to listOf("address", "customer address", "res address"),
        ImportField.DISTRICT to listOf("district", "city", "town", "tehsil"),
        ImportField.PINCODE to listOf("pincode", "pin code", "pin", "zip", "postal"),
        ImportField.AMOUNT to listOf("product value", "amount", "net amount", "total amount", "sale value", "value", "price", "net", "total"),
        ImportField.QTY to listOf("qty", "quantity", "nos", "units"),
        ImportField.DATE to listOf("date", "bill date", "invoice date", "sale date", "purchase date"),
        ImportField.PRODUCT to listOf("product name", "product", "item", "model", "description"),
        ImportField.BRAND to listOf("brand", "make", "company"),
        ImportField.BILL to listOf("bill number", "bill no", "invoice no", "invoice number", "bill", "invoice", "receipt"),
        ImportField.SALESMAN to listOf("salesman", "sales man", "sales executive", "executive", "agent", "staff"),
        ImportField.SALESMAN_PHONE to listOf("salesman mobno", "salesman mobile", "salesman phone", "sales man mobile")
    )

    /** A column containing these words must never be used for the field. */
    private val blocked = mapOf(
        ImportField.NAME to listOf("product", "brand", "item", "model", "salesman", "shop", "branch", "company", "firm"),
        ImportField.PHONE to listOf("salesman", "shop", "branch", "office", "gst"),
        ImportField.ADDRESS to listOf("delivery", "shop", "branch", "office", "regd"),
        ImportField.AMOUNT to listOf("qty", "quantity", "count"),
        ImportField.DATE to listOf("delivery", "birth", "dob", "expiry", "warranty")
    )

    fun guess(headers: List<String>, sample: List<String>): Map<ImportField, Int> {
        val used = HashSet<Int>()
        val result = LinkedHashMap<ImportField, Int>()

        // header text is the strongest signal, assigned in priority order
        val order = listOf(
            ImportField.SALESMAN_PHONE,
            ImportField.PHONE, ImportField.NAME, ImportField.ADDRESS, ImportField.AMOUNT,
            ImportField.QTY, ImportField.DATE, ImportField.BILL, ImportField.PRODUCT,
            ImportField.BRAND, ImportField.SALESMAN, ImportField.DISTRICT,
            ImportField.PINCODE, ImportField.ALT_PHONE
        )
        for (field in order) {
            val best = bestHeaderMatch(field, headers, used)
            if (best != null) {
                result[field] = best
                used.add(best)
            }
        }

        // fall back to the shape of the first data row
        for ((index, raw) in sample.withIndex()) {
            if (index in used) continue
            val text = raw.trim()
            if (text.isEmpty()) continue
            val digits = text.filter { it.isDigit() }
            val numeric = text.replace(",", "").replace(".", "").all { it.isDigit() }

            when {
                !result.containsKey(ImportField.PHONE) && digits.length in 10..13 &&
                    !text.contains('/') -> {
                    result[ImportField.PHONE] = index
                    used.add(index)
                }
                !result.containsKey(ImportField.AMOUNT) && numeric && text.length in 2..9 -> {
                    result[ImportField.AMOUNT] = index
                    used.add(index)
                }
                !result.containsKey(ImportField.DATE) && Dates.parseDay(text) != null -> {
                    result[ImportField.DATE] = index
                    used.add(index)
                }
                !result.containsKey(ImportField.NAME) && text.length in 3..40 &&
                    !text.any { it.isDigit() } && !text.contains(',') -> {
                    result[ImportField.NAME] = index
                    used.add(index)
                }
            }
        }
        // A pairing that shares no keyword with its header cannot be right —
        // this is what let "Brand" end up on a "Near Location" column.
        val validated = LinkedHashMap<ImportField, Int>()
        for ((field, idx) in result) {
            val header = headers.getOrNull(idx) ?: continue
            val shapeAssigned = field == ImportField.PHONE || field == ImportField.AMOUNT ||
                field == ImportField.DATE || field == ImportField.NAME
            if (plausible(field, header) || header.startsWith("Column ") || shapeAssigned) {
                validated[field] = idx
            }
        }
        return validated
    }

    /** True when this header text plausibly belongs to the field. */
    fun plausible(field: ImportField, header: String): Boolean {
        val h = header.lowercase(Locale.ROOT).trim()
        if (h.isEmpty() || h.startsWith("column ")) return false
        if (field == ImportField.SALESMAN_PHONE) {
            return h.contains("salesman") &&
                (h.contains("mob") || h.contains("phone") || h.contains("mobile"))
        }
        val wants = exact[field] ?: return false
        val avoid = blocked[field] ?: emptyList()
        if (avoid.any { h.contains(it) }) return false
        return wants.any { h.contains(it) }
    }

    private fun bestHeaderMatch(field: ImportField, headers: List<String>, used: Set<Int>): Int? {
        val wants = exact[field] ?: return null
        val avoid = blocked[field] ?: emptyList()
        var bestIndex = -1
        var bestScore = 0
        for ((i, raw) in headers.withIndex()) {
            if (i in used) continue
            val h = raw.lowercase(Locale.ROOT).trim()
            if (h.isEmpty()) continue
            if (avoid.any { h.contains(it) }) continue
            for ((rank, want) in wants.withIndex()) {
                val score = when {
                    h == want -> 1000 - rank
                    h.startsWith(want) -> 700 - rank
                    h.contains(want) -> 500 - rank
                    else -> 0
                }
                if (score > bestScore) {
                    bestScore = score
                    bestIndex = i
                }
            }
        }
        return if (bestIndex >= 0) bestIndex else null
    }
}

/* ------------------------------------------------------------------
 *  Staff detection
 * ------------------------------------------------------------------ */
/**
 * A sales outlet's register contains the staff's own purchases: the salesman
 * buys on his own number, or a row is booked in the shop's name. Those are not
 * customers and must never enter the CRM.
 */
object StaffFilter {

    /** "Rashmi ranjan Baral (Hapipola)" -> "rashmi ranjan baral" */
    fun cleanName(raw: String): String =
        raw.substringBefore('(').trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    fun isShopName(name: String): Boolean {
        val n = name.lowercase(Locale.ROOT)
        return n.contains("shop") || n.contains("showroom") || n.contains("store")
    }

    /** Cheap edit distance, capped at 2 — enough to catch SOMENDRA vs Soumendra. */
    fun closeEnough(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.isEmpty() || b.isEmpty()) return false
        if (Math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++; j++
            } else {
                edits++
                if (edits > 1) return false
                when {
                    a.length > b.length -> i++
                    b.length > a.length -> j++
                    else -> { i++; j++ }
                }
            }
        }
        return edits + (a.length - i) + (b.length - j) <= 1
    }
}

/* ------------------------------------------------------------------
 *  Import run
 * ------------------------------------------------------------------ */
data class ImportResult(
    val added: Int,
    val updated: Int,
    val purchases: Int,
    val duplicates: Int,
    val skipped: Int,
    val staffSkipped: Int,
    val shopSkipped: Int,
    val removedExisting: Int,
    val totalValue: Double,
    val batchId: String,
    val staffMobiles: Set<String>,
    val staffNames: Set<String>
)

data class ImportProgress(val done: Int, val total: Int, val label: String)

object Importer {

    fun run(
        customers: MutableList<Customer>,
        rows: List<List<String>>,
        mapping: Map<ImportField, Int>,
        batchId: String,
        onProgress: (ImportProgress) -> Unit
    ): ImportResult {
        val byPhone = HashMap<String, Customer>()
        val byName = HashMap<String, Customer>()
        for (c in customers) {
            val p = Phone.normalise(c.phone)
            if (p.length >= 7) byPhone[p] = c
            val n = c.name.trim().lowercase(Locale.ROOT)
            if (n.isNotEmpty()) byName.putIfAbsent(n, c)
        }

        // ---- learn who the staff are, from the whole sheet ----
        val staffMobiles = HashSet<String>()
        val staffNames = HashSet<String>()
        mapping[ImportField.SALESMAN_PHONE]?.let { idx ->
            for (r in rows) {
                val d = Phone.normalise(r.getOrNull(idx) ?: "")
                if (d.length >= 10) staffMobiles.add(d)
            }
        }
        mapping[ImportField.SALESMAN]?.let { idx ->
            for (r in rows) {
                val n = StaffFilter.cleanName(r.getOrNull(idx) ?: "")
                if (n.length >= 3) staffNames.add(n)
            }
        }

        fun matchesStaff(name: String, phone: String): Boolean {
            // a salesman buying on his own number is definitive
            val digits = Phone.normalise(phone)
            if (digits.length >= 10 && staffMobiles.contains(digits)) return true
            // otherwise only the FULL name counts, never a shared first name
            val full = name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
            if (full.length < 3) return false
            if (staffNames.contains(full)) return true
            for (s in staffNames) if (StaffFilter.closeEnough(full, s)) return true
            return false
        }

        var added = 0
        var updated = 0
        var purchases = 0
        var duplicates = 0
        var skipped = 0
        var staffSkipped = 0
        var shopSkipped = 0
        var removedExisting = 0
        var value = 0.0

        val total = rows.size
        for ((i, row) in rows.withIndex()) {
            if (i % 100 == 0) onProgress(ImportProgress(i, total, "Importing"))

            fun cell(field: ImportField): String =
                mapping[field]?.let { row.getOrNull(it)?.trim() ?: "" } ?: ""

            val name = cell(ImportField.NAME)
            val phoneRaw = cell(ImportField.PHONE)
            val altRaw = cell(ImportField.ALT_PHONE)

            var phone = phoneRaw
            if (Phone.normalise(phone).length < 10 && Phone.normalise(altRaw).length >= 10) {
                phone = altRaw
            }
            val alt = if (phone == phoneRaw) altRaw else phoneRaw

            if (name.isBlank() && Phone.normalise(phone).isEmpty()) {
                skipped++
                continue
            }

            // staff and shop entries never become customers
            if (matchesStaff(name, phone)) {
                staffSkipped++
                val key = Phone.normalise(phone)
                val existing = if (key.length >= 7) byPhone[key] else null
                if (existing != null) {
                    customers.remove(existing)
                    byPhone.remove(key)
                    byName.remove(existing.name.trim().lowercase(Locale.ROOT))
                    removedExisting++
                }
                continue
            }
            if (StaffFilter.isShopName(name)) {
                shopSkipped++
                val key = Phone.normalise(phone)
                val existing = if (key.length >= 7) byPhone[key] else null
                if (existing != null) {
                    customers.remove(existing)
                    byPhone.remove(key)
                    byName.remove(existing.name.trim().lowercase(Locale.ROOT))
                    removedExisting++
                }
                continue
            }

            val amountRaw = cell(ImportField.AMOUNT)
            val qtyRaw = cell(ImportField.QTY)
            val qty = qtyRaw.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0
            val amount = ValueParser.partAmount(amountRaw) * qty
            val dateText = cell(ImportField.DATE)
            val dateMillis = Dates.parseCellDate(dateText)

            val purchase = Purchase(
                id = "$batchId-$i",
                dateText = if (dateMillis != null) Dates.formatDay(dateMillis) else dateText,
                dateMillis = dateMillis,
                product = cell(ImportField.PRODUCT),
                brand = cell(ImportField.BRAND),
                billNo = cell(ImportField.BILL),
                qty = qty,
                amount = amount,
                salesman = cell(ImportField.SALESMAN),
                branch = cell(ImportField.DISTRICT),
                batchId = batchId
            )

            // A phone number is the identity; names are only a fallback when
            // the row has no usable number.
            val key = Phone.normalise(phone)
            val hasPhone = key.length >= 7
            var customer = if (hasPhone) byPhone[key] else null
            if (customer == null && !hasPhone) {
                val n = name.lowercase(Locale.ROOT)
                if (n.isNotEmpty()) customer = byName[n]
            }

            if (customer == null) {
                customer = Customer(
                    id = "c${System.currentTimeMillis()}${(100..999).random()}$i",
                    name = name,
                    phone = phone,
                    altPhone = if (Phone.normalise(alt) == key) "" else alt,
                    address = Addresses.clean(cell(ImportField.ADDRESS)),
                    district = cell(ImportField.DISTRICT),
                    pincode = cell(ImportField.PINCODE),
                    source = "Imported",
                    batchId = batchId
                )
                customer.log("Created from spreadsheet import")
                customers.add(customer)
                added++
            } else {
                updated++
                if (customer.name.isBlank() && name.isNotBlank()) customer.name = name
                if (customer.address.isBlank()) customer.address = Addresses.clean(cell(ImportField.ADDRESS))
                if (customer.district.isBlank()) customer.district = cell(ImportField.DISTRICT)
                if (customer.pincode.isBlank()) customer.pincode = cell(ImportField.PINCODE)
                if (customer.altPhone.isBlank() && alt.isNotBlank() && alt != phone) customer.altPhone = alt
            }

            val before = customer.purchases.size
            // purchase rows are no longer created on import
            if (customer.purchases.size > before) {
                purchases++
                value += amount
            } else {
                duplicates++
            }

            if (key.length >= 7) byPhone[key] = customer
            val n = customer.name.trim().lowercase(Locale.ROOT)
            if (n.isNotEmpty()) byName.putIfAbsent(n, customer)
        }

        onProgress(ImportProgress(total, total, "Finishing"))
        return ImportResult(
            added = added,
            updated = updated,
            purchases = purchases,
            duplicates = duplicates,
            skipped = skipped,
            staffSkipped = staffSkipped,
            shopSkipped = shopSkipped,
            removedExisting = removedExisting,
            totalValue = value,
            batchId = batchId,
            staffMobiles = staffMobiles,
            staffNames = staffNames
        )
    }

    /** Removes customers that match a known staff/shop signature. */
    fun purgeStaff(customers: MutableList<Customer>, mobiles: Set<String>, names: Set<String>): Int {
        val before = customers.size
        customers.removeAll { c ->
            val d = Phone.normalise(c.phone)
            val full = c.name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
            val byPhone = d.length >= 10 && mobiles.contains(d)
            val byName = full.length >= 3 && (
                names.contains(full) || names.any { StaffFilter.closeEnough(full, it) }
                )
            byPhone || byName || StaffFilter.isShopName(c.name)
        }
        return before - customers.size
    }
}
