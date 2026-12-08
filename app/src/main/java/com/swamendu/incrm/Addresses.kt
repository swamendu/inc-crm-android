package com.swamendu.incrm

/**
 * The spreadsheet repeats the same address two or three times inside one cell,
 * sometimes with a stray letter between copies:
 *
 *   "PLOT NO 321/2857 WARD NO 17 CHRISTIAN SA,CUTTACK PLOT NO 321/2857 ... G PLOT ..."
 *
 * This keeps one copy, drops the orphans, and tidies the spacing.
 */
object Addresses {

    private val SPLIT = Regex("[,;]")

    fun clean(raw: String): String {
        if (raw.isBlank()) return ""
        val original = raw.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        if (original.isEmpty()) return ""
        var text = original

        // words, with stray single letters ("G") dropped so repeats line up
        var words = text.split(' ').filter { w -> w.isNotBlank() && !(w.length == 1 && w[0].isLetter()) }
        if (words.isEmpty()) return ""

        // 1. remove any word run that appears twice (the pasted-twice problem)
        words = dropRepeatedRuns(words)

        // 2. collapse a phrase repeated back to back ("SAGADIA SAHI, SAGADIA SAHI")
        var out = words.joinToString(" ")
        val segments = out.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val seen = LinkedHashSet<String>()
        val unique = segments.filter { seg ->
            seen.add(seg.lowercase().replace(Regex("[^a-z0-9]"), ""))
        }
        if (unique.isNotEmpty()) out = unique.joinToString(", ")

        // 3. tidy punctuation and spacing
        out = out.replace(Regex("\\s+"), " ")
            .replace(Regex("\\s*,\\s*"), ", ")
            .replace(Regex("(,\\s*)+"), ", ")
            .trim().trim(',').trim()

        // 3b. "CUTTACKCUTTACK" -> "CUTTACK", and drop rows that are only dots
        out = out.split(' ').joinToString(" ") { w ->
            val n = w.length
            if (n >= 6 && n % 2 == 0 && w.substring(0, n / 2).equals(w.substring(n / 2), true))
                w.substring(0, n / 2) else w
        }
        if (!out.any { it.isLetterOrDigit() }) return ""

        // 4. never cut a pincode off the end; only trim absurdly long text
        // a cleaner must never make things worse
        if (out.isBlank() && original.any { ch -> ch.isLetterOrDigit() }) return original
        if (out.length > original.length) return original

        if (out.length > 220) {
            val pin = Regex("\\b\\d{6}\\b").find(out)?.value
            val cut = out.substring(0, 200)
            val space = cut.lastIndexOf(' ')
            out = (if (space > 120) cut.substring(0, space) else cut).trim().trimEnd(',')
            if (pin != null && !out.contains(pin)) out = "$out, $pin"
        }
        return out
    }

    /**
     * Removes the second and later copies of any word run of two or more words.
     * This is what turns
     *   "CUTTACK SADAR CUTTACK CUTTACK SADAR CUTTACK"
     * into "CUTTACK SADAR CUTTACK".
     */
    private fun dropRepeatedRuns(input: List<String>): List<String> {
        var list = input
        var guard = 0
        while (guard++ < 10) {
            val n = list.size
            if (n < 4) break
            val keys = list.map { it.lowercase().replace(Regex("[^a-z0-9]"), "") }
            var found = false

            val maxRun = minOf(8, n / 2)
            outer@ for (len in maxRun downTo 2) {
                for (i in 0..n - len) {
                    for (j in i + len..n - len) {
                        var same = true
                        for (k in 0 until len) {
                            if (keys[i + k] != keys[j + k]) { same = false; break }
                        }
                        if (same) {
                            list = list.subList(0, j) + list.subList(j + len, n)
                            found = true
                            break@outer
                        }
                    }
                }
            }
            if (!found) break
        }
        return list
    }

    /** True when cleaning actually changed something — used to report the fix. */
    fun wasDuplicated(raw: String): Boolean = clean(raw) != raw.trim()
}
