package com.swamendu.incrm

import java.util.Calendar
import java.util.Locale

/* ------------------------------------------------------------------
 *  Status
 * ------------------------------------------------------------------ */
enum class Status(val label: String) {
    PENDING("Pending"),
    NO_ANSWER("No Answer"),
    HOT("Hot"),
    IN_HURRY("In Hurry"),
    FOLLOW_UP("Follow Up"),
    SUCCESS("Success");

    companion object {
        val all: List<Status> = listOf(PENDING, NO_ANSWER, HOT, IN_HURRY, FOLLOW_UP, SUCCESS)
        fun fromLabel(s: String?): Status =
            all.firstOrNull { it.label.equals(s?.trim(), ignoreCase = true) } ?: PENDING
    }
}

/* ------------------------------------------------------------------
 *  Notes + activity trail
 * ------------------------------------------------------------------ */
data class Note(
    val at: Long,
    val text: String
)

data class ActivityEntry(
    val at: Long,
    val text: String
)

/* ------------------------------------------------------------------
 *  Customer
 * ------------------------------------------------------------------ */
data class Customer(
    val id: String,
    var name: String = "",
    var phone: String = "",
    var address: String = "",
    var value: String = "",
    var status: Status = Status.PENDING,
    var policyNo: String = "",
    var insurer: String = "",
    var product: String = "",
    var premium: String = "",
    var sumAssured: String = "",
    var renewalDate: String = "",
    var source: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis(),
    val extra: LinkedHashMap<String, String> = LinkedHashMap(),
    val notes: MutableList<Note> = mutableListOf(),
    val activity: MutableList<ActivityEntry> = mutableListOf()
) {
    fun totalValue(): Double = ValueParser.total(value)
    fun totalPremium(): Double = ValueParser.total(premium)

    fun haystack(): String = buildString {
        append(name).append(' ').append(phone).append(' ').append(address).append(' ')
        append(value).append(' ').append(status.label).append(' ')
        append(policyNo).append(' ').append(insurer).append(' ').append(product).append(' ')
        append(premium).append(' ').append(source).append(' ')
        for ((k, v) in extra) { append(k).append(' ').append(v).append(' ') }
    }.lowercase(Locale.ROOT)

    fun log(text: String) {
        activity.add(0, ActivityEntry(System.currentTimeMillis(), text))
        updatedAt = System.currentTimeMillis()
        while (activity.size > 60) activity.removeAt(activity.size - 1)
    }
}

/* ------------------------------------------------------------------
 *  Money parsing: handles 1,50,000 / 1.5 Lakh / 2 Cr / 5000 + 3000
 * ------------------------------------------------------------------ */
object ValueParser {

    fun tokens(raw: String?): List<String> =
        raw?.split('+')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

    /** Amount of a single token, Lakh / Cr / K aware. */
    fun partAmount(token: String): Double {
        var s = token.trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) return 0.0
        s = s.replace("₹", "")
            .replace("rs.", "")
            .replace("rs", "")
            .replace(",", "")
            .replace(" ", "")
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
        // last resort: keep digits and a single dot
        val digits = s.filter { it.isDigit() || it == '.' }
        return digits.toDoubleOrNull() ?: 0.0
    }

    fun total(raw: String?): Double = tokens(raw).sumOf { partAmount(it) }

    /**
     * Appends [incoming] to [existing] without duplicating an amount that is
     * already recorded. Re-importing the same sheet therefore changes nothing.
     */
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

    fun format(n: Double): String {
        if (n == 0.0) return "0"
        val negative = n < 0
        val v = Math.abs(n)
        val whole = Math.floor(v).toLong()
        val paise = Math.round((v - whole) * 100).toInt()
        var s = whole.toString()
        // Indian grouping: 12,34,567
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

    fun rupee(raw: String?): String = "₹" + format(total(raw))
}

/* ------------------------------------------------------------------
 *  Dates (SimpleDateFormat / Calendar — safe on every API level)
 * ------------------------------------------------------------------ */
object Dates {
    private const val PATTERN = "dd/MM/yyyy"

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
        val d = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        var y = parts[2].toIntOrNull() ?: return null
        if (y < 100) y += 2000
        if (m !in 1..12 || d !in 1..31 || y < 1900) return null
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, 0, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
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
        val d = daysUntil(t)
        return d in 0..withinDays.toLong()
    }

    fun isRenewalOverdue(renewal: String): Boolean {
        val t = parseDay(renewal) ?: return false
        return daysUntil(t) < 0
    }
}

/* ------------------------------------------------------------------
 *  Filtering / sorting
 * ------------------------------------------------------------------ */
data class FilterState(
    var query: String = "",
    var status: Status? = null,
    var minValue: Double? = null,
    var maxValue: Double? = null,
    var sort: SortKey = SortKey.NONE,
    var asc: Boolean = true
)

enum class SortKey { NONE, NAME, ADDRESS, VALUE, PREMIUM, RENEWAL }

fun List<Customer>.applyFilter(f: FilterState): List<Customer> {
    val q = f.query.trim().lowercase(Locale.ROOT)
    var out = this.filter { c ->
        val okQuery = q.isEmpty() || c.haystack().contains(q)
        val okStatus = f.status == null || c.status == f.status
        val total = c.totalValue()
        val okMin = f.minValue == null || total >= f.minValue!!
        val okMax = f.maxValue == null || total <= f.maxValue!!
        okQuery && okStatus && okMin && okMax
    }
    out = when (f.sort) {
        SortKey.NONE -> out
        SortKey.NAME -> out.sortedBy { it.name.lowercase(Locale.ROOT) }
        SortKey.ADDRESS -> out.sortedBy { it.address.lowercase(Locale.ROOT) }
        SortKey.VALUE -> out.sortedBy { it.totalValue() }
        SortKey.PREMIUM -> out.sortedBy { it.totalPremium() }
        SortKey.RENEWAL -> out.sortedBy { Dates.parseDay(it.renewalDate) ?: Long.MAX_VALUE }
    }
    return if (f.sort != SortKey.NONE && !f.asc) out.reversed() else out
}

/* ------------------------------------------------------------------
 *  Aggregate totals for the dashboard strip
 * ------------------------------------------------------------------ */
data class Totals(
    val count: Int,
    val value: Double,
    val premium: Double,
    val hot: Int,
    val success: Int,
    val dueSoon: Int,
    val overdue: Int
)

fun List<Customer>.totals(): Totals {
    var value = 0.0
    var premium = 0.0
    var hot = 0
    var success = 0
    var due = 0
    var overdue = 0
    for (c in this) {
        value += c.totalValue()
        premium += c.totalPremium()
        if (c.status == Status.HOT) hot++
        if (c.status == Status.SUCCESS) success++
        if (Dates.isRenewalDue(c.renewalDate)) due++
        if (Dates.isRenewalOverdue(c.renewalDate)) overdue++
    }
    return Totals(size, value, premium, hot, success, due, overdue)
}

/* ------------------------------------------------------------------
 *  Duplicate detection (phone first, then name)
 * ------------------------------------------------------------------ */
/** Last 10 digits, so "+91 98765 43210", "09876543210" and "9876543210" compare equal. */
fun normalisePhone(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return if (d.length > 10) d.takeLast(10) else d
}

fun List<Customer>.findDuplicate(phone: String, name: String, excludeId: String? = null): Customer? {
    val digits = normalisePhone(phone)
    if (digits.length >= 7) {
        val byPhone = firstOrNull {
            it.id != excludeId && normalisePhone(it.phone) == digits
        }
        if (byPhone != null) return byPhone
    }
    val n = name.trim().lowercase(Locale.ROOT)
    if (n.isNotEmpty()) {
        return firstOrNull { it.id != excludeId && it.name.trim().lowercase(Locale.ROOT) == n }
    }
    return null
}

/* ------------------------------------------------------------------
 *  Phone helpers — WhatsApp needs a country code, tel: does not
 * ------------------------------------------------------------------ */
object Phone {
    fun digits(raw: String): String = raw.filter { it.isDigit() }

    /** Indian numbers get 91 prefixed; anything already long enough is left alone. */
    fun withCountryCode(raw: String, cc: String = "91"): String {
        var d = digits(raw)
        if (d.startsWith("00")) d = d.substring(2)
        if (d.length > 10) return d            // already has a country code
        if (d.length == 10) return cc + d
        return d
    }

    fun display(raw: String): String = raw.trim()
}
