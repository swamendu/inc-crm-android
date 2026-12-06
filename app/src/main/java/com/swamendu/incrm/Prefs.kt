package com.swamendu.incrm

import android.content.Context

/** Small settings store: theme choice and other UI preferences. */
object Prefs {

    private const val FILE = "incrm_prefs"
    private const val KEY_DARK = "dark_mode"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** null = follow the system, true/false = user forced it */
    fun darkMode(ctx: Context): Boolean? {
        val p = sp(ctx)
        return if (p.contains(KEY_DARK)) p.getBoolean(KEY_DARK, false) else null
    }

    private const val KEY_TABLE = "table_view"

    fun tableView(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_TABLE, true)

    fun setTableView(ctx: Context, table: Boolean) {
        sp(ctx).edit().putBoolean(KEY_TABLE, table).apply()
    }

    private const val KEY_LANG = "language"
    private const val KEY_WALK = "walkthrough_done"

    fun language(ctx: Context): String = sp(ctx).getString(KEY_LANG, "en") ?: "en"

    fun setLanguage(ctx: Context, code: String) {
        sp(ctx).edit().putString(KEY_LANG, code).apply()
    }

    fun walkthroughDone(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_WALK, false)

    fun setWalkthroughDone(ctx: Context, done: Boolean) {
        sp(ctx).edit().putBoolean(KEY_WALK, done).apply()
    }

    fun hintSeen(ctx: Context, key: String): Boolean = sp(ctx).getBoolean("hint_$key", false)

    fun markHintSeen(ctx: Context, key: String) {
        sp(ctx).edit().putBoolean("hint_$key", true).apply()
    }

    fun setDarkMode(ctx: Context, dark: Boolean?) {
        val e = sp(ctx).edit()
        if (dark == null) e.remove(KEY_DARK) else e.putBoolean(KEY_DARK, dark)
        e.apply()
    }
}
