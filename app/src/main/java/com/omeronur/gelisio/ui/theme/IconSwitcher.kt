package com.omeronur.gelisio.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import kotlin.math.abs

/**
 * Ana ekran simgesini akan renge en yakın varyanta çeker.
 * Android simgeyi canlı boyayamaz: 6 hazır renk var (LauncherH0–H5), yalnızca biri açık tutulur.
 * Geçiş uygulama arka plana geçerken ve en fazla saatte bir yapılır; çoğu başlatıcı simgeyi birkaç saniyede yeniler.
 */
object IconSwitcher {
    /** Manifest'teki LauncherH0..H5 ile aynı sıra; ic_launcher_h{n} bu tonlardan üretildi. */
    val HUES = floatArrayOf(349f, 49f, 109f, 169f, 229f, 289f)
    private const val PREFS = "gelisio_theme"
    private const val KEY_ON = "icon_follow"
    private const val KEY_CUR = "icon_idx"
    private const val KEY_AT = "icon_at"
    private const val MIN_GAP_MS = 60 * 60 * 1000L

    fun enabled(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ON, true)

    fun setEnabled(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ON, on).apply()
        // Kapatınca klasik vişne simgeye dön.
        if (!on) switchTo(ctx, 0, force = true)
    }

    fun nearest(h: Float): Int {
        fun dist(a: Float, b: Float): Float { val d = abs(((a - b) % 360f + 360f) % 360f); return minOf(d, 360f - d) }
        return HUES.indices.minBy { dist(h, HUES[it]) }
    }

    /** Arka plana geçerken çağrılır. */
    fun follow(ctx: Context, h: Float) {
        if (!enabled(ctx)) return
        switchTo(ctx, nearest(h), force = false)
    }

    private fun alias(ctx: Context, i: Int) = ComponentName(ctx.packageName, "com.omeronur.gelisio.LauncherH$i")

    private fun switchTo(ctx: Context, idx: Int, force: Boolean) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cur = prefs.getInt(KEY_CUR, 0)
        if (cur == idx) return
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_AT, 0L) < MIN_GAP_MS) return
        val pm = ctx.packageManager
        runCatching {
            // Önce yenisini aç, sonra eskisini kapat: arada simgesiz an olmasın.
            pm.setComponentEnabledSetting(alias(ctx, idx), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            HUES.indices.filter { it != idx }.forEach {
                pm.setComponentEnabledSetting(alias(ctx, it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
            prefs.edit().putInt(KEY_CUR, idx).putLong(KEY_AT, now).apply()
        }.onFailure { com.omeronur.gelisio.CrashLog.note(ctx, "IconSwitcher", it as? Exception ?: RuntimeException(it)) }
    }
}
