package com.swamendu.incrm

import java.util.Calendar
import java.util.Locale

/* ------------------------------------------------------------------
 *  Pipeline
 * ------------------------------------------------------------------ */
enum class Stage(val label: String) {
    NEW("New"),
    CONTACTED("Contacted"),
    INTERESTED("Interested"),
    FOLLOW_UP("Follow-up"),
    SOLD("Policy sold"),
    LOST("Not interested");

    companion object {
        val all: List<Stage> = listOf(NEW, CONTACTED, INTERESTED, FOLLOW_UP, SOLD, LOST)
        fun fromLabel(s: String?): Stage? {
            val t = s?.trim() ?: return null
            all.firstOrNull { it.label.equals(t, true) }?.let { return it }
            // migration from the old call-status values
            return when (t.lowercase(Locale.ROOT)) {
                "hot" -> INTERESTED
                "follow up" -> FOLLOW_UP
                "success" -> SOLD
                "no answer" -> CONTACTED
                "in hurry" -> FOLLOW_UP
                "pending" -> NEW
                else -> null
            }
        }
    }
}

/* ------------------------------------------------------------------
 *  A single purchase line, as it appeared in the sheet
 * ------------------------------------------------------------------ */
data class Purchase(
    val id: String,
    val dateText: String = "",
    val dateMillis: Long? = null,
    val product: String = "",
    val brand: String = "",
    val billNo: String = "",
    val qty: Double = 1.0,
    val amount: Double = 0.0,
    val salesman: String = "",
    val branch: String = "",
    val batchId: String = ""
) {
    /**
     * Identity of this sale, used to make re-importing the same file a no-op.
     * A genuine repeat purchase differs in bill number, date or product, so it
     * is kept; the very same line is not counted twice.
     */
    val key: String
        get() = listOf(
            billNo.trim().lowercase(Locale.ROOT),
            dateText.trim(),
            product.trim().lowercase(Locale.ROOT),
            amount.toLong().toString()
        ).joinToString("|")
}

data class FhcEntry(
    val at: Long,
    val score: Double,
    val percent: Int,
    val zone: String
)

data class Note(val at: Long, val text: String)
data class ActivityEntry(val at: Long, val text: String)

/* ------------------------------------------------------------------
 *  Customer
 * ------------------------------------------------------------------ */
data class Customer(
    val id: String,
    var name: String = "",
    var phone: String = "",
    var altPhone: String = "",
    var address: String = "",
    var district: String = "",
    var pincode: String = "",
    var stage: Stage = Stage.NEW,
    var source: String = "",
    var policyNo: String = "",
    var insurer: String = "",
    var policyProduct: String = "",
    var premium: String = "",
    var paymentMode: String = "",   // Y yearly, H half, Q quarter, M monthly
    var attempts: Int = 0,          // calls made since the last real conversation
    var consentAt: Long = 0L,       // when he agreed to be contacted; 0 means not recorded
    var optedOut: Boolean = false,  // he asked not to be called or messaged
    var optedOutAt: Long = 0L,
    var sumAssured: String = "",
    var renewalDate: String = "",
    var manualValue: String = "",
    var age: Int = 0,
    var dob: String = "",           // dd/mm/yyyy; when set, the age is derived from it
    var maturityDate: String = "",  // dd/mm/yyyy, when the policy pays out
    var policyStart: String = "",   // dd/mm/yyyy, when the policy began
    var household: String = "",     // a shared label that groups one family
    var annualIncome: Double = 0.0,
    var monthlyIncome: Double = 0.0,
    var monthlyExpense: Double = 0.0,
    var monthlyEmi: Double = 0.0,
    var existingCover: Double = 0.0,
    var otherSavings: Double = 0.0,
    var hlvMethod: Int = Hlv.METHOD_AGE_MULTIPLE,
    var followUpDate: String = "",
    var lastContactedAt: Long = 0L,
    var fhcScore: Double = 0.0,
    var fhcPercent: Int = 0,
    var fhcZone: String = "",
    var fhcDate: Long = 0L,
    val fhcAnswers: LinkedHashMap<Int, String> = LinkedHashMap(),
    val fhcHistory: MutableList<FhcEntry> = mutableListOf(),
    var batchId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis(),
    val purchases: MutableList<Purchase> = mutableListOf(),
    val notes: MutableList<Note> = mutableListOf(),
    val activity: MutableList<ActivityEntry> = mutableListOf(),
    val extra: LinkedHashMap<String, String> = LinkedHashMap()
) {
    val screened: Boolean get() = fhcDate > 0L && fhcAnswers.isNotEmpty()

    fun fhcZoneEnum(): FhcZone? = when (fhcZone) {
        "green" -> FhcZone.GREEN
        "amber" -> FhcZone.AMBER
        "red" -> FhcZone.RED
        else -> null
    }

    fun fhcAnswersTyped(): Map<Int, FhcAnswer> =
        fhcAnswers.mapNotNull { (k, v) ->
            val a = runCatching { FhcAnswer.valueOf(v) }.getOrNull()
            if (a == null) null else k to a
        }.toMap()

    fun applyFhc(answers: Map<Int, FhcAnswer>) {
        val result = Fhc.score(answers)
        fhcAnswers.clear()
        for ((k, v) in answers) fhcAnswers[k] = v.name
        fhcScore = result.scaled
        fhcPercent = result.percent
        fhcZone = result.zone.key
        fhcDate = System.currentTimeMillis()
        fhcHistory.add(0, FhcEntry(fhcDate, result.scaled, result.percent, result.zone.key))
        while (fhcHistory.size > 12) fhcHistory.removeAt(fhcHistory.size - 1)
        log("Financial health check-up: " + String.format(java.util.Locale.ROOT, "%.1f", result.scaled) + "/50")
        updatedAt = System.currentTimeMillis()
    }

    /** Kept so existing screens compile until they are switched to income/gap. */
    val totalSpend: Double get() = 0.0
    val purchaseCount: Int get() = 0
    val lastPurchase: Purchase? get() = null

    /** Monthly money left after household spend and EMIs. */
    val monthlySaving: Double
        get() = (monthlyIncome - monthlyExpense - monthlyEmi).coerceAtLeast(0.0)

    /** Annual income, inferred from the monthly figure when only that is filled. */
    val incomePerYear: Double
        get() = if (annualIncome > 0.0) annualIncome else monthlyIncome * 12

    val coverRequired: Double
        get() = Hlv.required(age, incomePerYear, hlvMethod)

    val coverGap: Double
        get() = Hlv.gap(age, incomePerYear, existingCover, hlvMethod)

    val hasFinance: Boolean
        get() = incomePerYear > 0.0

    fun searchText(): String = buildString {
        append(name).append(' ').append(phone).append(' ').append(altPhone).append(' ')
        append(address).append(' ').append(district).append(' ').append(pincode).append(' ')
        append(stage.label).append(' ').append(source).append(' ')
        append(policyNo).append(' ').append(insurer).append(' ').append(policyProduct).append(' ')
        for (p in purchases) {
            append(p.product).append(' ').append(p.brand).append(' ').append(p.billNo).append(' ')
        }
        for ((k, v) in extra) { append(k).append(' ').append(v).append(' ') }
    }.lowercase(Locale.ROOT)

    fun log(text: String) {
        activity.add(0, ActivityEntry(System.currentTimeMillis(), text))
        updatedAt = System.currentTimeMillis()
        while (activity.size > 60) activity.removeAt(activity.size - 1)
    }

    fun addPurchase(p: Purchase) {
        if (purchases.any { it.key == p.key }) return
        purchases.add(p)
        purchases.sortByDescending { it.dateMillis ?: 0L }
        updatedAt = System.currentTimeMillis()
    }
}

/* ------------------------------------------------------------------
 *  Money parsing: 1,50,000 / 1.5 Lakh / 2 Cr / 5000 + 3000
 * ------------------------------------------------------------------ */
object ValueParser {

    fun tokens(raw: String?): List<String> =
        raw?.split('+')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    fun partAmount(token: String): Double {
        var s = token.trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) return 0.0
        s = s.replace("₹", "").replace("rs.", "").replace("rs", "")
            .replace(",", "").replace(" ", "")
        s = s.trimEnd('/', '-', '.', '=')
        if (s.isEmpty()) return 0.0

        val m = Regex("""^([0-9]*\.?[0-9]+)(cr|crore|crores|lakh|lakhs|lac|lacs|l|k)?$""").find(s)
        if (m != null) {
            val n = m.groupValues[1].toDoubleOrNull() ?: return 0.0
            val mult = when (m.groupValues[2]) {
                "k" -> 1_000.0
                "l", "lac", "lacs", "lakh", "lakhs" -> 100_000.0
                "cr", "crore", "crores" -> 10_000_000.0
                else -> 1.0
            }
            return n * mult
        }
        val digits = s.filter { it.isDigit() || it == '.' }
        return digits.toDoubleOrNull() ?: 0.0
    }

    fun total(raw: String?): Double = tokens(raw).sumOf { partAmount(it) }

    /** A single cell's value, Lakh/Cr aware. */
    fun amountOf(raw: String?): Double = partAmount(raw ?: "")

    fun merge(existing: String?, incoming: String?): String {
        val kept = tokens(existing).toMutableList()
        val seen = kept.map { round(partAmount(it)) }.toMutableSet()
        for (t in tokens(incoming)) {
            val n = round(partAmount(t))
            if (n <= 0.0) continue
            if (seen.add(n)) kept.add(t)
        }
        return kept.joinToString(" + ")
    }

    private fun round(d: Double): Double = Math.round(d * 100.0) / 100.0

    /** Indian grouping: 12,34,567 */
    fun format(n: Double): String {
        if (n == 0.0) return "0"
        val negative = n < 0
        val v = Math.abs(n)
        val whole = Math.floor(v).toLong()
        val paise = Math.round((v - whole) * 100).toInt()
        var s = whole.toString()
        if (s.length > 3) {
            val last3 = s.substring(s.length - 3)
            var rest = s.substring(0, s.length - 3)
            val parts = ArrayList<String>()
            while (rest.length > 2) {
                parts.add(0, rest.substring(rest.length - 2))
                rest = rest.substring(0, rest.length - 2)
            }
            if (rest.isNotEmpty()) parts.add(0, rest)
            s = parts.joinToString(",") + "," + last3
        }
        val dec = if (paise > 0) "." + paise.toString().padStart(2, '0') else ""
        return (if (negative) "-" else "") + s + dec
    }

    /** Full Indian grouping with a rupee sign, for sentences: ₹10,00,000 */
    fun rupees(n: Double): String = "₹" + format(n)

    /** 1,04,95,278 -> "1.05 Cr" for tight dashboard tiles */
    fun compact(n: Double): String = when {
        n >= 10_000_000 -> String.format(Locale.ROOT, "%.2f Cr", n / 10_000_000.0)
        n >= 100_000 -> String.format(Locale.ROOT, "%.1f L", n / 100_000.0)
        n >= 1_000 -> String.format(Locale.ROOT, "%.1f k", n / 1_000.0)
        else -> format(n)
    }
}

/* ------------------------------------------------------------------
 *  Dates
 * ------------------------------------------------------------------ */
object Dates {
    fun dayStart(cal: Calendar = Calendar.getInstance()): Long {
        val c = cal.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun parseDay(text: String): Long? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val parts = t.split('/', '-', '.')
        if (parts.size != 3) return null
        var d = parts[0].toIntOrNull() ?: return null
        var m = parts[1].toIntOrNull() ?: return null
        var y = parts[2].toIntOrNull() ?: return null
        // tolerate yyyy-mm-dd as well as dd/mm/yyyy
        if (y < 100) y += 2000
        if (parts[0].length == 4) {
            y = parts[0].toIntOrNull() ?: return null
            m = parts[1].toIntOrNull() ?: return null
            d = parts[2].toIntOrNull() ?: return null
        }
        if (m !in 1..12 || d !in 1..31 || y < 1900) return null
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, 0, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    /**
     * Excel stores dates as days since 1899-12-30. Cells arrive as "46115",
     * which must not be shown to the user as a date string.
     */
    fun fromExcelSerial(value: Double): Long? {
        if (value < 1 || value > 80000) return null
        val c = Calendar.getInstance()
        c.set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis + Math.round(value * 86_400_000.0)
    }

    /** Best-effort date from a spreadsheet cell: dd/mm/yyyy text or an Excel serial. */
    fun parseCellDate(raw: String): Long? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        parseDay(t)?.let { return it }
        t.toDoubleOrNull()?.let { return fromExcelSerial(it) }
        return null
    }

    fun formatDay(millis: Long?): String {
        if (millis == null || millis <= 0) return ""
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        return String.format(
            Locale.ROOT, "%02d/%02d/%04d",
            c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR)
        )
    }

    fun stamp(millis: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        return String.format(
            Locale.ROOT, "%02d/%02d/%04d %02d:%02d",
            c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR),
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)
        )
    }

    fun daysUntil(millis: Long): Long =
        Math.round((dayStartOf(millis) - dayStart()) / 86_400_000.0)

    private fun dayStartOf(millis: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        return dayStart(c)
    }

    fun isRenewalDue(renewal: String, withinDays: Int = 30): Boolean {
        val t = parseDay(renewal) ?: return false
        return daysUntil(t) in 0..withinDays.toLong()
    }

    /** Grace is 15 days on monthly mode and 30 on every other mode. */
    /** Whole years between a dd/mm/yyyy birth date and today. */
    fun ageFromDob(dob: String, now: Long = System.currentTimeMillis()): Int {
        val born = parseDay(dob) ?: return 0
        val a = java.util.Calendar.getInstance().apply { timeInMillis = born }
        val b = java.util.Calendar.getInstance().apply { timeInMillis = now }
        var years = b.get(java.util.Calendar.YEAR) - a.get(java.util.Calendar.YEAR)
        val before = b.get(java.util.Calendar.DAY_OF_YEAR) < a.get(java.util.Calendar.DAY_OF_YEAR)
        if (before) years -= 1
        return years.coerceIn(0, 120)
    }

    /** Days until the next birthday, or null when no date of birth is held. */
    fun daysToBirthday(dob: String, now: Long = System.currentTimeMillis()): Int? {
        val born = parseDay(dob) ?: return null
        val b = java.util.Calendar.getInstance().apply { timeInMillis = born }
        val today = java.util.Calendar.getInstance().apply {
            timeInMillis = now
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        val next = java.util.Calendar.getInstance().apply {
            timeInMillis = today.timeInMillis
            set(java.util.Calendar.MONTH, b.get(java.util.Calendar.MONTH))
            set(java.util.Calendar.DAY_OF_MONTH, b.get(java.util.Calendar.DAY_OF_MONTH))
        }
        if (next.before(today)) next.add(java.util.Calendar.YEAR, 1)
        return ((next.timeInMillis - today.timeInMillis) / (24L * 60 * 60 * 1000)).toInt()
    }

    fun graceDays(paymentMode: String): Int = if (paymentMode == "M") 15 else 30

    fun isRenewalOverdue(renewal: String): Boolean {
        val t = parseDay(renewal) ?: return false
        return daysUntil(t) < 0
    }
}

/* ------------------------------------------------------------------
 *  Filtering / sorting
 * ------------------------------------------------------------------ */
enum class SortKey { NONE, NAME, NEVER_CONTACTED, FOLLOWUP, SPEND, COVER, GAP, RECENT, PURCHASES }

enum class FollowUp(val label: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    NONE("Not scheduled")
}

/** Where a customer sits in the calling queue. */
fun Customer.followUp(): FollowUp {
    val t = Dates.parseDay(followUpDate) ?: return FollowUp.NONE
    val days = Dates.daysUntil(t)
    return when {
        days < 0 -> FollowUp.OVERDUE
        days == 0L -> FollowUp.TODAY
        else -> FollowUp.UPCOMING
    }
}

fun Customer.isDueToday(): Boolean = followUp() == FollowUp.TODAY || followUp() == FollowUp.OVERDUE

data class FilterState(
    var query: String = "",
    var stage: Stage? = null,
    var minSpend: Double? = null,
    var dueOnly: Boolean = false,
    var sort: SortKey = SortKey.NAME,
    var asc: Boolean = false
)

fun List<Customer>.applyFilter(f: FilterState, searchIndex: Map<String, String>? = null): List<Customer> {
    val q = f.query.trim().lowercase(Locale.ROOT)
    var out = this.filter { c ->
        val okQuery = q.isEmpty() || (searchIndex?.get(c.id) ?: c.searchText()).contains(q)
        val okStage = f.stage == null || c.stage == f.stage
        val okMin = f.minSpend == null || c.incomePerYear >= f.minSpend!!
        val okDue = !f.dueOnly || c.isDueToday()
        okQuery && okStage && okMin && okDue
    }
    // alphabetical, then never contacted, then whoever is due a follow-up
    out = when (f.sort) {
        SortKey.NONE -> out
        SortKey.NAME -> out.sortedWith(
            compareBy<Customer> { it.name.lowercase(Locale.ROOT) }
                .thenBy { if (it.lastContactedAt == 0L) 0 else 1 }
                .thenBy { Dates.parseDay(it.followUpDate) ?: Long.MAX_VALUE }
        )
        SortKey.NEVER_CONTACTED -> out.sortedWith(
            compareBy<Customer> { if (it.lastContactedAt == 0L) 0 else 1 }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
        SortKey.FOLLOWUP -> out.sortedBy { Dates.parseDay(it.followUpDate) ?: Long.MAX_VALUE }
        SortKey.SPEND -> out.sortedByDescending { it.incomePerYear }
        SortKey.COVER -> out.sortedByDescending { it.coverRequired }
        SortKey.GAP -> out.sortedByDescending { it.coverGap }
        SortKey.RECENT -> out.sortedByDescending { it.lastContactedAt }
        SortKey.PURCHASES -> out.sortedByDescending { it.createdAt }
    }
    return if (f.sort != SortKey.NONE && !f.asc) out.reversed() else out
}

/* ------------------------------------------------------------------
 *  Dashboard aggregates
 * ------------------------------------------------------------------ */
data class Totals(
    val customers: Int,
    val spend: Double,
    val purchases: Int,
    val withIncome: Int,
    val totalGap: Double,
    val totalCover: Double,
    val sold: Int,
    val followUps: Int,
    val avgSpend: Double,
    val dueToday: Int = 0,
    val overdue: Int = 0,
    val untouched: Int = 0
)

fun List<Customer>.totals(): Totals {
    var spend = 0.0
    var purchases = 0
    var withIncome = 0
    var gap = 0.0
    var cover = 0.0
    var sold = 0
    var follow = 0
    var due = 0
    var overdue = 0
    var untouched = 0
    for (c in this) {
        if (c.hasFinance) {
            withIncome++
            gap += c.coverGap
            cover += c.coverRequired
        }
        if (c.stage == Stage.SOLD) sold++
        if (c.stage == Stage.FOLLOW_UP || c.stage == Stage.INTERESTED) follow++
        when (c.followUp()) {
            FollowUp.TODAY -> due++
            FollowUp.OVERDUE -> overdue++
            else -> {}
        }
        if (c.stage == Stage.NEW && c.notes.isEmpty() && c.lastContactedAt == 0L) untouched++
    }
    return Totals(
        customers = size,
        spend = spend,
        purchases = purchases,
        withIncome = withIncome,
        totalGap = gap,
        totalCover = cover,
        sold = sold,
        followUps = follow,
        avgSpend = if (isEmpty()) 0.0 else spend / size,
        dueToday = due,
        overdue = overdue,
        untouched = untouched
    )
}

/* ------------------------------------------------------------------
 *  Phone helpers
 * ------------------------------------------------------------------ */
object Phone {

    fun digits(raw: String): String = raw.filter { it.isDigit() }

    /** Last 10 digits, so "+91 98765 43210" and "9876543210" match. */
    fun normalise(raw: String): String {
        var d = digits(raw)
        if (d.startsWith("00")) d = d.substring(2)
        if (d.length > 10) d = d.takeLast(10)
        return d
    }

    fun withCountryCode(raw: String, cc: String = "91"): String {
        var d = digits(raw)
        if (d.startsWith("00")) d = d.substring(2)
        if (d.length > 10) return d
        if (d.length == 10) return cc + d
        return d
    }

    fun isValid(raw: String): Boolean {
        val n = normalise(raw)
        return n.length == 10 && n[0] in '6'..'9'
    }

    fun pretty(raw: String): String {
        val n = normalise(raw)
        return if (n.length == 10) "${n.substring(0, 5)} ${n.substring(5)}" else raw.trim()
    }
}

/** Where a policy stands, which decides how urgent the call is. */
enum class RenewalPhase(val label: String) {
    NONE("No renewal"),
    DUE_SOON("Renewal due"),
    IN_GRACE("In grace"),
    DEEP_LAPSED("Lapsed")
}

fun Customer.renewalPhase(): RenewalPhase {
    val t = Dates.parseDay(renewalDate) ?: return RenewalPhase.NONE
    val days = Dates.daysUntil(t)
    return when {
        days in 0..30 -> RenewalPhase.DUE_SOON
        days < 0 && -days <= Dates.graceDays(paymentMode) -> RenewalPhase.IN_GRACE
        days < 0 -> RenewalPhase.DEEP_LAPSED
        else -> RenewalPhase.NONE
    }
}

/**
 * How likely this person is to buy this month, out of 100.
 *
 * Deterministic and offline - no model, no training, nothing that can drift. The
 * weights are a judgement about life-insurance buying, not a measured result, and
 * they are written here so they can be argued with and changed.
 */
fun Customer.propensity(): Int {
    var score = 0

    // warmth: talked recently, and kept the appointment
    val daysSince = if (lastContactedAt == 0L) 999L
                    else ((System.currentTimeMillis() - lastContactedAt) / 86_400_000L)
    score += when {
        daysSince <= 14 -> 25
        daysSince <= 45 -> 18
        daysSince <= 120 -> 10
        daysSince == 999L -> 6      // never contacted: unknown, not warm
        else -> 2
    }

    // prime buying age
    val a = if (dob.isNotBlank()) Dates.ageFromDob(dob) else age
    score += when {
        a in 28..45 -> 20
        a in 25..27 || a in 46..52 -> 14
        a in 18..24 -> 8
        a > 52 -> 5
        else -> 4
    }

    // money left at the end of the month
    val surplus = monthlyIncome - monthlyExpense - monthlyEmi
    score += when {
        monthlyIncome <= 0.0 -> 0
        surplus >= 20_000 -> 15
        surplus >= 10_000 -> 12
        surplus >= 5_000 -> 8
        surplus > 0 -> 4
        else -> 0
    }

    // a little trust already: one or two policies is the sweet spot
    val held = if (existingCover > 0) 1 else 0
    score += when (held) {
        1 -> 10
        else -> 4
    }

    // a payout arriving is a conversation arriving
    Dates.parseDay(maturityDate)?.let { if (Dates.daysUntil(it) in 0..365) score += 10 }

    // about to cross into a lower underwriting band
    val days = Dates.daysToBirthday(dob)
    if (days != null && days <= 45) {
        val next = a + 1
        if (next in listOf(31, 36, 41, 46, 51, 56)) score += 10 else score += 4
    }

    // a live EMI means obligations, and usually a reason to talk
    if (monthlyEmi > 0) score += 5

    // burnt out: six tries without a conversation
    if (attempts >= 6) score -= 30

    // asked not to be contacted: never
    if (optedOut) return 0

    return score.coerceIn(0, 100)
}
