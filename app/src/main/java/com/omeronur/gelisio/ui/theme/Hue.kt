package com.omeronur.gelisio.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.Color
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.sin

/**
 * Çaktırmadan sürekli değişen tema rengi. Ton her 4 saniyede ~1,2° kayar: bir tur ~20 dakika
 * (vişne → lavanta → deniz mavisi → yeşil → amber → vişne). Doygunluk düşük, parlaklık sabit.
 * 21:00–06:00 arası ton sıcak bantta (bordo ↔ amber) salınır, maviye girmez.
 */
object Hue {
    const val START = 349f
    val h = mutableFloatStateOf(START)
    @Volatile var frozen = false
    private var ticks = 0

    private fun norm(x: Float) = ((x % 360f) + 360f) % 360f

    /** a'dan b'ye en kısa yönde en fazla max derece ilerler. */
    private fun approach(a: Float, b: Float, max: Float): Float {
        var d = norm(b - a); if (d > 180f) d -= 360f
        return norm(a + d.coerceIn(-max, max))
    }

    fun isNight(t: LocalTime = LocalTime.now()) = t.hour >= 21 || t.hour < 6

    fun step(ctx: Context, secs: Float = 4f) {
        if (frozen) return
        val cur = h.floatValue
        val perSec = 360f / 1200f
        val next = if (isNight()) {
            // Sıcak bant: 5° ± 30°, 20 dakikalık salınım
            val target = norm(5f + 30f * sin((System.currentTimeMillis() / 1000.0 / 1200.0 * 2 * Math.PI).toFloat()))
            approach(cur, target, perSec * secs)
        } else norm(cur - perSec * secs)
        h.floatValue = next
        if (++ticks % 15 == 0) save(ctx)
    }

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences("gelisio_theme", Context.MODE_PRIVATE)
        h.floatValue = p.getFloat("hue", START)
        frozen = p.getBoolean("frozen", false)
    }

    fun save(ctx: Context) {
        ctx.getSharedPreferences("gelisio_theme", Context.MODE_PRIVATE).edit().putFloat("hue", h.floatValue).putBoolean("frozen", frozen).apply()
    }

    fun setFrozen(ctx: Context, v: Boolean) { frozen = v; save(ctx) }

    /** Saklanan tonu okur (widget, bildirim gibi Compose dışı yerler için). */
    fun saved(ctx: Context): Float = ctx.getSharedPreferences("gelisio_theme", Context.MODE_PRIVATE).getFloat("hue", START)

    /**
     * Sarı-yeşil bölgede (60–160°) göz parlaklığı daha yüksek algılar; açıklığı biraz düşürerek
     * tüm tonlarda eşit parlaklık hissi korunur.
     */
    private fun lightFix(hue: Float): Float {
        val d = abs(norm(hue - 100f).let { if (it > 180f) 360f - it else it })
        return if (d < 60f) -0.06f * (1f - d / 60f) else 0f
    }

    fun accent(hue: Float = h.floatValue) = Color.hsl(hue, 0.50f, 0.60f + lightFix(hue))
    fun accentDeep(hue: Float = h.floatValue) = Color.hsl(hue, 0.48f, 0.34f + lightFix(hue) / 2)
    fun soft(hue: Float = h.floatValue) = Color.hsl(norm(hue + 12f), 0.55f, 0.80f + lightFix(hue) / 2)
    fun bgTop(hue: Float = h.floatValue) = Color.hsl(hue, 0.38f, 0.10f)
    fun bgBottom(hue: Float = h.floatValue) = Color.hsl(hue, 0.30f, 0.035f)
    fun surfaceVariant(hue: Float = h.floatValue) = Color.hsl(hue, 0.30f, 0.16f)
    fun surfaceHigh(hue: Float = h.floatValue) = Color.hsl(hue, 0.32f, 0.11f)
}
