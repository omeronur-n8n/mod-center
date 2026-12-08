package com.omeronur.gelisio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.AvatarCfg

/*
 * Kodla çizilen 3D (Memoji tarzı) avatar; hacim radyal gradyanlarla verilir. web/transform.js avatarSVG ile aynı geometri. Fotoğraf saklanmaz; görünüm AvatarCfg'den (ten, saç, gözlük, sakal) gelir.
 * Gövde ve yüz genişliği kiloya göre değişir (heavy: 0 = hedef kilo, 1 = başlangıç kilosu),
 * kıyafet renkleri günün kombin metninden okunur ("Koyu yeşil gömlek (önü açık) + bordo kazak" gibi).
 */

private val COLORS = listOf(
    "koyu yeşil" to 0xFF2F3B2B, "haki" to 0xFF5E6544, "zeytin" to 0xFF55603A, "yeşil" to 0xFF3E5A3A,
    "bordo" to 0xFF6A1C2C, "lacivert" to 0xFF1E2A47, "siyah" to 0xFF1A1A1D, "beyaz" to 0xFFECEAE6,
    "açık mavi" to 0xFFA9C8E6, "mavi" to 0xFF3B5B8A, "antrasit" to 0xFF3A3D42, "gri" to 0xFF6E7075,
    "pembe" to 0xFFE6A2B2, "lila" to 0xFFB6A3D6, "sarı" to 0xFFE2C25B, "ekru" to 0xFFE7DEC8, "krem" to 0xFFE7DEC8,
    "kahverengi" to 0xFF5B3A29, "camel" to 0xFFB08A5B, "kot" to 0xFF3D5A80,
)

fun clothColor(text: String, fallback: Color = Color(0xFF3A3D42)): Color {
    val t = text.lowercase(TR)
    return COLORS.firstOrNull { t.contains(it.first) }?.let { Color(it.second) } ?: fallback
}

private fun hex(s: String, def: Color) = runCatching { Color(android.graphics.Color.parseColor(s)) }.getOrDefault(def)

/** Üst giysi katmanları: taban (kazak/tişört/polo), önü açık dış katman, dışarıdaki yaka. */
data class TopLayers(val base: Color, val open: Color?, val collar: Color?, val turtle: Boolean)

fun topLayers(top: String): TopLayers {
    val parts = top.split("+").map { it.trim() }.filter { it.isNotBlank() }
    val openPart = parts.firstOrNull { it.contains("önü açık") || it.contains("mont") }
    val collarPart = parts.firstOrNull { it.contains("yaka") && it != openPart }
    val basePart = parts.firstOrNull { it != openPart && it != collarPart } ?: openPart ?: collarPart ?: top
    val turtle = basePart.contains("kazak", true) || basePart.contains("balıkçı", true)
    return TopLayers(clothColor(basePart), openPart?.let { clothColor(it) }, collarPart?.let { clothColor(it) }, turtle)
}

@Composable
fun Avatar(
    cfg: AvatarCfg,
    heavy: Float,
    top: String,
    bottom: String,
    shoes: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
) {
    val layers = topLayers(top)
    val legs = clothColor(bottom, Color(0xFF3D5A80))
    val shoe = if (shoes.contains("beyaz", true)) Color(0xFFF1F0EC) else clothColor(shoes, Color(0xFF1A1A1D))
    val skin = hex(cfg.skin, Color(0xFFE6BC9E))
    val hair = hex(cfg.hair, Color(0xFF241A16))
    Canvas(modifier.size(width = size, height = size * 1.32f)) { drawAvatar(heavy.coerceIn(0f, 1.2f), layers, legs, shoe, skin, hair, cfg) }
}

private fun lite(c: Color, k: Float) = lerp(c, Color.White, k)
private fun dark(c: Color, k: Float) = lerp(c, Color.Black, k)

private fun DrawScope.drawAvatar(h: Float, L: TopLayers, legs: Color, shoe: Color, skin: Color, hair: Color, cfg: AvatarCfg) {
    val u = size.width / 100f
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    /** SVG'deki objectBoundingBox radyal gradyanının karşılığı: sol üstten ışık, kenar koyu. */
    fun shade(c: Color, l: Float, t: Float, w: Float, hh: Float, fx: Float, fy: Float, lk: Float, dk: Float) = Brush.radialGradient(
        0f to lite(c, lk), 0.55f to c, 1f to dark(c, dk),
        center = o(l + w * fx, t + hh * fy), radius = 0.85f * maxOf(w, hh) * u,
    )
    fun path(b: Path.() -> Unit) = Path().apply(b)
    fun Path.m(x: Float, y: Float) = moveTo(x * u, y * u)
    fun Path.l(x: Float, y: Float) = lineTo(x * u, y * u)
    fun Path.q(x1: Float, y1: Float, x: Float, y: Float) = quadraticBezierTo(x1 * u, y1 * u, x * u, y * u)
    fun Path.c(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) = cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x * u, y * u)
    fun rr(brush: Brush, x: Float, y: Float, w: Float, hh: Float, r: Float) = drawRoundRect(brush, o(x, y), Size(w * u, hh * u), CornerRadius(r * u))
    fun rr(col: Color, x: Float, y: Float, w: Float, hh: Float, r: Float) = drawRoundRect(col, o(x, y), Size(w * u, hh * u), CornerRadius(r * u))
    fun ell(col: Color, x: Float, y: Float, rx: Float, ry: Float, a: Float = 1f) = drawOval(col, o(x - rx, y - ry), Size(2 * rx * u, 2 * ry * u), alpha = a)
    fun line(col: Color, path: Path, w: Float, a: Float = 1f) = drawPath(path, col, alpha = a, style = Stroke(w * u, cap = StrokeCap.Round))

    val cx = 50f
    val sw = 20f * (1 + 0.3f * h); val ww = sw * (0.82f + 0.24f * h); val bul = 0.5f + 6.5f * h
    val ty = 72f; val by = 112f
    val hw = 21f * (1 + 0.1f * h); val jaw = hw * (0.7f + 0.22f * h); val chinY = 63.5f + 2.2f * h; val hy = 12f
    val legW = 11.5f * (1 + 0.22f * h); val armW = 9.5f * (1 + 0.2f * h)
    val sleeve = L.open ?: L.base

    // Zemin gölgesi
    ell(Color.Black, cx, 128f, 26f + 6f * h, 3f, 0.28f)
    // Bacaklar + ayakkabılar
    for (d in listOf(-1, 1)) {
        val lx = if (d < 0) cx - 1 - legW else cx + 1
        rr(shade(legs, lx, by - 4, legW, 19f, 0.3f, 0.2f, 0.2f, 0.4f), lx, by - 4, legW, 19f, legW / 2.4f)
        val sx = if (d < 0) lx - 2.5f else lx - 0.5f
        rr(shade(shoe, sx, by + 11, legW + 3, 7f, 0.35f, 0.2f, 0.35f, 0.45f), sx, by + 11, legW + 3, 7f, 3.5f)
        rr(Color.White.copy(alpha = 0.25f), sx + 1.5f, by + 11.6f, legW - 1, 1.6f, 0.8f)
    }
    // Kollar + eller
    for (d in listOf(-1, 1)) {
        val ax = if (d < 0) cx - sw - armW + 3.5f else cx + sw - 3.5f
        rotate(d * 5f, o(ax + armW / 2, ty + 2)) {
            rr(shade(sleeve, ax, ty + 2, armW, 33f, 0.3f, 0.2f, 0.22f, 0.45f), ax, ty + 2, armW, 33f, armW / 2)
        }
        val hx = ax + armW / 2 + d * 2.6f; val hr = armW / 2.1f
        drawCircle(shade(skin, hx - hr, ty + 35 - hr, 2 * hr, 2 * hr, 0.35f, 0.3f, 0.25f, 0.25f), hr * u, o(hx, ty + 35))
    }
    // Gövde
    val torso = path {
        m(cx - sw + 6, ty); q(cx, ty - 4, cx + sw - 6, ty); q(cx + sw + 1, ty + 1, cx + sw, ty + 10)
        c(cx + sw + bul, ty + 24, cx + ww + bul, by - 6, cx + ww, by); q(cx, by + 5, cx - ww, by)
        c(cx - ww - bul, by - 6, cx - sw - bul, ty + 24, cx - sw, ty + 10); q(cx - sw - 1, ty + 1, cx - sw + 6, ty); close()
    }
    val tl = cx - sw - bul; val tw = 2 * (sw + bul)
    drawPath(torso, shade(L.base, tl, ty - 4, tw, by + 5 - ty + 4, 0.32f, 0.25f, 0.25f, 0.42f))
    L.open?.let { op ->
        val v = sw * 0.38f
        clipPath(torso) {
            drawPath(path { m(0f, ty - 6); l(cx - 6, ty - 6); l(cx - v, by + 6); l(0f, by + 6); close(); m(100f, ty - 6); l(cx + 6, ty - 6); l(cx + v, by + 6); l(100f, by + 6); close() },
                shade(op, tl, ty - 4, tw, by + 5 - ty + 4, 0.3f, 0.25f, 0.22f, 0.42f))
            drawPath(path { m(cx - 6, ty - 4); l(cx - 1, ty + 9); l(cx - 7.5f, ty + 6); close(); m(cx + 6, ty - 4); l(cx + 1, ty + 9); l(cx + 7.5f, ty + 6); close() }, dark(op, 0.25f))
            drawPath(path { m(cx - 6, ty - 6); l(cx - v, by + 6); m(cx + 6, ty - 6); l(cx + v, by + 6) }, dark(op, 0.45f), style = Stroke(0.7f * u))
            for (i in 0..2) drawCircle(lite(op, 0.4f), 1f * u, o(cx - v * (0.35f + i * 0.2f) - 1.6f, ty + 13 + i * 9))
        }
    }
    // Boyun + çene altı gölgesi + yaka
    val nw = 7f * (1 + 0.35f * h)
    rr(shade(skin, cx - nw, chinY - 6, nw * 2, ty - chinY + 8, 0.38f, 0.3f, 0.22f, 0.2f), cx - nw, chinY - 6, nw * 2, ty - chinY + 8, 4f)
    ell(dark(skin, 0.3f), cx, chinY + 1, nw + 1, 2.6f, 0.45f)
    if (L.turtle) rr(shade(L.base, cx - nw - 2, ty - 7, (nw + 2) * 2, 9f, 0.3f, 0.2f, 0.3f, 0.4f), cx - nw - 2, ty - 7, (nw + 2) * 2, 9f, 4.5f)
    else line(dark(L.base, 0.35f), path { m(cx - nw - 1, ty - 2); q(cx, ty + 6, cx + nw + 1, ty - 2) }, 1.6f)
    L.collar?.let { co ->
        val p = path { m(cx - nw - 2, ty - 4); l(cx - 0.5f, ty + 5); l(cx - nw - 3, ty + 4); close(); m(cx + nw + 2, ty - 4); l(cx + 0.5f, ty + 5); l(cx + nw + 3, ty + 4); close() }
        drawPath(p, lite(co, 0.1f)); drawPath(p, dark(co, 0.25f), style = Stroke(0.4f * u))
    }
    // Kulaklar
    for (d in listOf(-1, 1)) {
        val ex = cx + d * (hw + 0.8f)
        drawOval(shade(skin, ex - 4.3f, 34.8f, 8.6f, 12.4f, 0.38f, 0.3f, 0.22f, 0.2f), o(ex - 4.3f, 34.8f), Size(8.6f * u, 12.4f * u))
        ell(dark(skin, 0.2f), cx + d * (hw + 1.3f), 41.4f, 2f, 3.6f)
    }
    // Yüz
    val face = path {
        m(cx, hy); c(cx + hw * 0.98f, hy, cx + hw, hy + 14, cx + hw, hy + 27); c(cx + hw, hy + 40, cx + jaw, chinY - 3, cx, chinY)
        c(cx - jaw, chinY - 3, cx - hw, hy + 40, cx - hw, hy + 27); c(cx - hw, hy + 14, cx - hw * 0.98f, hy, cx, hy); close()
    }
    drawPath(face, shade(skin, cx - hw, hy, 2 * hw, chinY - hy, 0.38f, 0.3f, 0.22f, 0.2f))
    for (d in listOf(-1, 1)) ell(Color(0xFFE07A6A), cx + d * hw * 0.55f, 48f, 4f + 1.5f * h, 2.6f, 0.16f + 0.1f * h)
    if (cfg.beard) {
        val bb = shade(hair, cx - hw, hy + 29, 2 * hw, chinY - hy - 28, 0.5f, 0.2f, 0.12f, 0.3f)
        drawPath(path {
            m(cx - hw + 0.3f, hy + 29); c(cx - hw + 0.3f, hy + 41, cx - jaw, chinY - 2, cx, chinY + 0.8f); c(cx + jaw, chinY - 2, cx + hw - 0.3f, hy + 41, cx + hw - 0.3f, hy + 29)
            l(cx + hw - 1.6f, hy + 29.5f); c(cx + hw - 2.5f, hy + 40, cx + 9, hy + 44.5f, cx, hy + 44.8f); c(cx - 9, hy + 44.5f, cx - hw + 2.5f, hy + 40, cx - hw + 1.6f, hy + 29.5f); close()
        }, bb, alpha = 0.58f)
        drawPath(path { m(cx - 5.5f, hy + 44); q(cx, hy + 46, cx + 5.5f, hy + 44); l(cx + 4, hy + 46.5f); q(cx, hy + 48.2f, cx - 4, hy + 46.5f); close() }, bb, alpha = 0.5f)
        drawPath(path {
            m(cx - 7.5f, hy + 38.6f); q(cx - 4, hy + 35.4f, cx, hy + 36.8f); q(cx + 4, hy + 35.4f, cx + 7.5f, hy + 38.6f)
            q(cx + 4, hy + 38, cx, hy + 38.6f); q(cx - 4, hy + 38, cx - 7.5f, hy + 38.6f); close()
        }, hair, alpha = 0.6f)
    }
    // Ağız
    drawPath(path { m(cx - 4.2f, hy + 40.2f); q(cx, hy + 43.4f, cx + 4.2f, hy + 40.2f); q(cx, hy + 41.6f, cx - 4.2f, hy + 40.2f); close() }, Color(0xFF9C4B45))
    drawPath(path { m(cx - 2.5f, hy + 41.8f); q(cx, hy + 43, cx + 2.5f, hy + 41.8f) }, Color(0xFFC97C72), style = Stroke(0.6f * u))
    // Burun
    ell(dark(skin, 0.12f), cx, hy + 31, 2.9f, 2.2f)
    ell(lite(skin, 0.5f), cx - 0.7f, hy + 30.2f, 1.1f, 0.8f, 0.8f)
    // Gözler + kaşlar
    for (d in listOf(-1, 1)) {
        val ex = cx + d * 8.2f; val ey = hy + 25
        ell(Color.White, ex, ey, 3.6f, 2.9f)
        drawCircle(Color(0xFF3B2618), 2.3f * u, o(ex, ey + 0.3f))
        drawCircle(Color(0xFF1A0F0A), 1.2f * u, o(ex, ey + 0.2f))
        drawCircle(Color.White, 0.75f * u, o(ex - 0.9f, ey - 0.8f))
        drawPath(path { m(ex - 3.9f, ey - 0.6f); q(ex, ey - 4.4f, ex + 3.9f, ey - 0.6f) }, dark(skin, 0.45f), style = Stroke(0.7f * u))
        line(dark(hair, 0.2f), path { m(ex - 4.2f * d, ey - 7.2f); q(ex + 0.5f * d, ey - 8.4f, ex + 4.6f * d, ey - 6.9f) }, 2.7f)
    }
    // Saç: kısa yanlar, önden yukarı ve geriye taranmış hacimli üst
    drawPath(path {
        m(cx - hw - 0.4f, hy + 24); c(cx - hw - 1.5f, hy + 8, cx - hw + 2, hy - 2, cx - 8, hy - 6); c(cx - 6, hy - 11, cx + 4, hy - 11.5f, cx + 10, hy - 7.5f)
        c(cx + hw + 2, hy - 4, cx + hw + 2, hy + 10, cx + hw + 0.4f, hy + 24); l(cx + hw - 1.2f, hy + 17)
        c(cx + hw - 3, hy + 9, cx + 10, hy + 5.5f, cx + 2, hy + 6.5f); c(cx - 6, hy + 7.5f, cx - hw + 3, hy + 9, cx - hw + 1.2f, hy + 17); close()
    }, shade(hair, cx - hw - 1.5f, hy - 11.5f, 2 * hw + 3.5f, 35.5f, 0.4f, 0.15f, 0.3f, 0.35f))
    line(lite(hair, 0.3f), path { m(cx - 9, hy + 3); c(cx - 7, hy - 4, cx, hy - 8, cx + 8, hy - 6) }, 0.8f, 0.6f)
    line(lite(hair, 0.3f), path { m(cx - 3, hy + 3); c(cx - 1, hy - 2, cx + 6, hy - 4, cx + 13, hy - 1) }, 0.8f, 0.6f)
    // Gözlük
    if (cfg.glasses) {
        val fr = Color(0xFF4F4B47)
        for (d in listOf(-1, 1)) {
            val ex = cx + d * 8.2f; val ey = hy + 25
            drawCircle(Color(0x1ADCEBFF), 6.6f * u, o(ex, ey))
            drawCircle(fr, 6.6f * u, o(ex, ey), style = Stroke(0.9f * u))
            line(Color.White, path { m(ex - 4.2f, ey - 3); q(ex - 2.5f, ey - 5, ex, ey - 5.2f) }, 0.7f, 0.55f)
            drawLine(fr, o(cx + d * 14.8f, ey - 0.6f), o(cx + d * (hw + 0.5f), ey - 1.5f), 0.8f * u)
        }
        drawPath(path { m(cx - 1.6f, hy + 24.2f); q(cx, hy + 22.8f, cx + 1.6f, hy + 24.2f) }, fr, style = Stroke(0.8f * u))
    }
}
