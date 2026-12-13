package com.swamendu.incrm

import android.content.Context

/** Small settings store: theme choice and other UI preferences. */
object Prefs {

    private const val FILE = "incrm_prefs"
    private const val KEY_DARK = "dark_mode"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private const val KEY_THEME = "theme_mode"
    private const val KEY_QUOTE = "quote_index"

    /** system | light | dark | amoled */
    fun themeMode(ctx: Context): String {
        val p = sp(ctx)
        val stored = p.getString(KEY_THEME, null)
        if (stored != null) return stored
        // migrate the old boolean switch
        val old = p.getBoolean(KEY_DARK, false)
        return if (p.contains(KEY_DARK) && old) "dark" else "system"
    }

    fun setThemeMode(ctx: Context, mode: String) {
        sp(ctx).edit().putString(KEY_THEME, mode).remove(KEY_DARK).apply()
    }

    /** Advances the quote each time the app is opened or unlocked. */
    fun nextQuoteIndex(ctx: Context, size: Int): Int {
        if (size <= 0) return 0
        val p = sp(ctx)
        val next = (p.getInt(KEY_QUOTE, -1) + 1) % size
        p.edit().putInt(KEY_QUOTE, next).apply()
        return next
    }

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

    private const val KEY_TARGET = "daily_target"
    private const val KEY_REMINDER = "reminder_hour"
    private const val KEY_CALLS_DATE = "calls_date"
    private const val KEY_CALLS_COUNT = "calls_count"
    private const val KEY_DUE = "due_count"

    fun dailyTarget(ctx: Context): Int = sp(ctx).getInt(KEY_TARGET, 30)

    fun setDailyTarget(ctx: Context, n: Int) {
        sp(ctx).edit().putInt(KEY_TARGET, n).apply()
    }

    /** -1 means the reminder is off. */
    fun reminderHour(ctx: Context): Int = sp(ctx).getInt(KEY_REMINDER, 9)
    fun reminderMinute(ctx: Context): Int = sp(ctx).getInt("reminder_minute", 30)

    fun setReminder(ctx: Context, hour: Int, minute: Int) {
        sp(ctx).edit().putInt(KEY_REMINDER, hour).putInt("reminder_minute", minute).apply()
    }

    fun disableReminder(ctx: Context) {
        sp(ctx).edit().putInt(KEY_REMINDER, -1).apply()
    }

    fun reminderEnabled(ctx: Context): Boolean = reminderHour(ctx) >= 0

    /** Calls logged today, reset when the date changes. */
    fun callsToday(ctx: Context, today: String): Int {
        val p = sp(ctx)
        return if (p.getString(KEY_CALLS_DATE, "") == today) p.getInt(KEY_CALLS_COUNT, 0) else 0
    }

    fun bumpCallsToday(ctx: Context, today: String): Int {
        val p = sp(ctx)
        val current = if (p.getString(KEY_CALLS_DATE, "") == today) p.getInt(KEY_CALLS_COUNT, 0) else 0
        p.edit().putString(KEY_CALLS_DATE, today).putInt(KEY_CALLS_COUNT, current + 1).apply()
        return current + 1
    }

    fun dueCount(ctx: Context): Int = sp(ctx).getInt(KEY_DUE, 0)
    fun setDueCount(ctx: Context, n: Int) { sp(ctx).edit().putInt(KEY_DUE, n).apply() }

    private const val KEY_LOCK = "lock_enabled"
    private const val KEY_PIN = "lock_pin"
    private const val KEY_BACKUP = "last_backup"

    fun lockEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_LOCK, false)

    fun setLockEnabled(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean(KEY_LOCK, on).apply()
    }

    fun pin(ctx: Context): String = sp(ctx).getString(KEY_PIN, "") ?: ""

    fun setPin(ctx: Context, value: String) {
        sp(ctx).edit().putString(KEY_PIN, value).apply()
    }

    fun lastBackup(ctx: Context): Long = sp(ctx).getLong(KEY_BACKUP, 0L)

    fun markBackup(ctx: Context) {
        sp(ctx).edit().putLong(KEY_BACKUP, System.currentTimeMillis()).apply()
    }

    private const val KEY_ADVISOR = "advisor_name"

    fun advisorName(ctx: Context): String = sp(ctx).getString(KEY_ADVISOR, "") ?: ""

    fun setAdvisorName(ctx: Context, name: String) {
        sp(ctx).edit().putString(KEY_ADVISOR, name).apply()
    }

    fun themePalette(ctx: Context): String = sp(ctx).getString("theme_palette", "indigo") ?: "indigo"

    fun setThemePalette(ctx: Context, id: String) {
        sp(ctx).edit().putString("theme_palette", id).apply()
    }

    fun permAsked(ctx: Context): Boolean = sp(ctx).getBoolean("perm_asked", false)

    fun setPermAsked(ctx: Context) {
        sp(ctx).edit().putBoolean("perm_asked", true).apply()
    }

    fun lastReminderDay(ctx: Context): String = sp(ctx).getString("reminder_day", "") ?: ""

    fun setLastReminderDay(ctx: Context, day: String) {
        sp(ctx).edit().putString("reminder_day", day).apply()
    }

    fun monthlyTarget(ctx: Context): Int = sp(ctx).getInt("monthly_target", 600)

    fun setMonthlyTarget(ctx: Context, value: Int) {
        sp(ctx).edit().putInt("monthly_target", value).apply()
    }

    fun streak(ctx: Context): Int = sp(ctx).getInt("streak", 0)

    fun streakDay(ctx: Context): String = sp(ctx).getString("streak_day", "") ?: ""

    fun setStreak(ctx: Context, days: Int, day: String) {
        sp(ctx).edit().putInt("streak", days).putString("streak_day", day).apply()
    }

    fun nudgeDay(ctx: Context): String = sp(ctx).getString("nudge_day", "") ?: ""

    fun setNudgeDay(ctx: Context, day: String) {
        sp(ctx).edit().putString("nudge_day", day).apply()
    }

    fun gradientBar(ctx: Context): Boolean = sp(ctx).getBoolean("gradient_bar", false)

    fun setGradientBar(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean("gradient_bar", on).apply()
    }

    /** Every stored setting, as JSON - theme, card, targets, the lot. */
    fun dump(ctx: Context): org.json.JSONObject {
        val o = org.json.JSONObject()
        for ((k, v) in sp(ctx).all) o.put(k, v?.toString() ?: "")
        return o
    }

    fun restore(ctx: Context, o: org.json.JSONObject) {
        val e = sp(ctx).edit()
        for (k in o.keys()) {
            val v = o.optString(k, "")
            when {
                v == "true" || v == "false" -> e.putBoolean(k, v.toBoolean())
                v.toIntOrNull() != null -> e.putInt(k, v.toInt())
                v.toFloatOrNull() != null -> e.putFloat(k, v.toFloat())
                else -> e.putString(k, v)
            }
        }
        e.apply()
    }

    fun lastActive(ctx: Context): Long = sp(ctx).getLong("last_active", 0L)

    fun setLastActive(ctx: Context, at: Long) {
        sp(ctx).edit().putLong("last_active", at).apply()
    }

    /** Minutes of absence before the app asks for the PIN again. */
    fun lockAfterMinutes(ctx: Context): Int = sp(ctx).getInt("lock_after", 2)

    fun setLockAfterMinutes(ctx: Context, m: Int) {
        sp(ctx).edit().putInt("lock_after", m).apply()
    }

    private const val KEY_TEXT_SCALE = "text_scale"

    fun textScale(ctx: Context): Float = sp(ctx).getFloat(KEY_TEXT_SCALE, 1f)

    fun setTextScale(ctx: Context, value: Float) {
        sp(ctx).edit().putFloat(KEY_TEXT_SCALE, value).apply()
    }

    fun splashQuote(ctx: Context): Boolean = sp(ctx).getBoolean("splash_quote", true)

    fun setSplashQuote(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean("splash_quote", on).apply()
    }

    fun splashTagline(ctx: Context): Boolean = sp(ctx).getBoolean("splash_tagline", true)

    fun setSplashTagline(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean("splash_tagline", on).apply()
    }

    private const val KEY_CERT_STYLE = "cert_style"

    fun certStyle(ctx: Context): Int = sp(ctx).getInt(KEY_CERT_STYLE, 0)

    fun certVariant(ctx: Context): Int = sp(ctx).getInt("cert_variant", 0)

    fun setCertVariant(ctx: Context, variant: Int) {
        sp(ctx).edit().putInt("cert_variant", variant).apply()
    }

    fun setCertStyle(ctx: Context, style: Int) {
        sp(ctx).edit().putInt(KEY_CERT_STYLE, style).apply()
    }

    private const val KEY_CARD = "card_profile"

    fun cardProfile(ctx: Context): CardProfile {
        val raw = sp(ctx).getString(KEY_CARD, null) ?: return CardProfile()
        return runCatching {
            val o = org.json.JSONObject(raw)
            CardProfile(
                name = o.optString("name"),
                title = o.optString("title"),
                phone = o.optString("phone"),
                email = o.optString("email"),
                address = o.optString("address"),
                photoPath = o.optString("photoPath"),
                logoPath = o.optString("logoPath"),
                templateId = o.optInt("templateId", 0),
                photoScale = o.optDouble("photoScale", 1.0).toFloat(),
                nameScale = o.optDouble("nameScale", 1.0).toFloat(),
                nameBold = o.optBoolean("nameBold", true),
                nameItalic = o.optBoolean("nameItalic", false),
                fontFamily = o.optInt("fontFamily", 0),
                photoPanX = o.optDouble("photoPanX", 0.0).toFloat(),
                photoPanY = o.optDouble("photoPanY", 0.0).toFloat(),
                photoZoom = o.optDouble("photoZoom", 1.0).toFloat(),
                bodyFont = o.optInt("bodyFont", 0),
                logoScale = o.optDouble("logoScale", 1.0).toFloat(),
                logoOffsetX = o.optDouble("logoOffsetX", 0.0).toFloat(),
                logoOffsetY = o.optDouble("logoOffsetY", 0.0).toFloat(),
                textOffsetX = o.optDouble("textOffsetX", 0.0).toFloat(),
                textOffsetY = o.optDouble("textOffsetY", 0.0).toFloat(),
                titleScale = o.optDouble("titleScale", 1.0).toFloat(),
                phoneScale = o.optDouble("phoneScale", 1.0).toFloat(),
                addressScale = o.optDouble("addressScale", 1.0).toFloat()
            )
        }.getOrDefault(CardProfile())
    }

    fun setCardProfile(ctx: Context, p: CardProfile) {
        val o = org.json.JSONObject()
            .put("name", p.name).put("title", p.title).put("phone", p.phone)
            .put("email", p.email).put("address", p.address)
            .put("photoPath", p.photoPath).put("logoPath", p.logoPath)
            .put("templateId", p.templateId)
            .put("photoScale", p.photoScale.toDouble()).put("nameScale", p.nameScale.toDouble())
            .put("nameBold", p.nameBold).put("nameItalic", p.nameItalic)
            .put("fontFamily", p.fontFamily)
            .put("photoPanX", p.photoPanX.toDouble()).put("photoPanY", p.photoPanY.toDouble())
            .put("photoZoom", p.photoZoom.toDouble())
            .put("bodyFont", p.bodyFont)
            .put("logoScale", p.logoScale.toDouble())
            .put("logoOffsetX", p.logoOffsetX.toDouble())
            .put("logoOffsetY", p.logoOffsetY.toDouble())
            .put("textOffsetX", p.textOffsetX.toDouble())
            .put("textOffsetY", p.textOffsetY.toDouble())
            .put("titleScale", p.titleScale.toDouble())
            .put("phoneScale", p.phoneScale.toDouble())
            .put("addressScale", p.addressScale.toDouble())
        sp(ctx).edit().putString(KEY_CARD, o.toString()).apply()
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
