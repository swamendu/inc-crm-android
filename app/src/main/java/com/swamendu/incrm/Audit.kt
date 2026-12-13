package com.swamendu.incrm

import android.content.Context
import java.io.File

/**
 * A plain record of what was done to the customer data, kept for a year.
 *
 * The DPDP Rules expect a data fiduciary to be able to say who did what and when.
 * A single advisor on a single phone has only one "who" - but the "what" and
 * "when" are still worth keeping, because a deleted customer, an exported backup
 * and a restore are exactly the events a complaint turns on.
 */
object Audit {

    private const val FILE = "audit.log"
    private const val KEEP_DAYS = 365

    fun log(ctx: Context, event: String) {
        runCatching {
            val line = System.currentTimeMillis().toString() + "\t" + event
            val f = File(ctx.filesDir, FILE)
            f.appendText(Crypto.encrypt(line) + "\n")
        }
    }

    /** Newest first, trimmed to the last year. */
    fun read(ctx: Context): List<Pair<Long, String>> {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return emptyList()
        val cutoff = System.currentTimeMillis() - KEEP_DAYS * 24L * 60 * 60 * 1000
        return runCatching {
            f.readLines()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val plain = runCatching { Crypto.decrypt(line) }.getOrNull() ?: return@mapNotNull null
                    val at = plain.substringBefore('\t').toLongOrNull() ?: return@mapNotNull null
                    at to plain.substringAfter('\t')
                }
                .filter { it.first >= cutoff }
                .sortedByDescending { it.first }
        }.getOrElse { emptyList() }
    }

    fun clear(ctx: Context) {
        runCatching { File(ctx.filesDir, FILE).delete() }
    }
}
