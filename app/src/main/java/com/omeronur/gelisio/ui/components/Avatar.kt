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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.AvatarCfg

/*
 * Kodla çizilen avatar. Fotoğraf saklanmaz; görünüm AvatarCfg'den (ten, saç, gözlük, sakal) gelir.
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
    val skin = hex(cfg.skin, Color(0xFFE8BFA3))
    val hair = hex(cfg.hair, Color(0xFF3B2A22))
    Canvas(modifier.size(width = size, height = size * 1.45f)) { drawAvatar(heavy.coerceIn(0f, 1f), layers, legs, shoe, skin, hair, cfg) }
}

private fun DrawScope.drawAvatar(h: Float, L: TopLayers, legs: Color, shoe: Color, skin: Color, hair: Color, cfg: AvatarCfg) {
    val w = size.width
    val cx = w / 2
    val u = w / 100f // birim
    val body = 1f + 0.30f * h // gövde genişliği çarpanı
    val face = 1f + 0.12f * h

    // Zemin gölgesi
    drawOval(Color(0x33000000), Offset(cx - 34 * u * body, 141 * u), Size(68 * u * body, 6 * u))

    // Bacaklar
    val legW = 15 * u * (1f + 0.25f * h)
    val gap = 3 * u
    drawRoundRect(legs, Offset(cx - gap / 2 - legW, 96 * u), Size(legW, 42 * u), CornerRadius(5 * u))
    drawRoundRect(legs, Offset(cx + gap / 2, 96 * u), Size(legW, 42 * u), CornerRadius(5 * u))
    // Ayakkabılar
    drawRoundRect(shoe, Offset(cx - gap / 2 - legW - 2 * u, 136 * u), Size(legW + 5 * u, 7 * u), CornerRadius(3.5f * u))
    drawRoundRect(shoe, Offset(cx + gap / 2 - 1 * u, 136 * u), Size(legW + 5 * u, 7 * u), CornerRadius(3.5f * u))

    // Gövde
    val tw = 46 * u * body
    val torso = Rect(cx - tw / 2, 58 * u, cx + tw / 2, 102 * u)
    val sleeve = L.open ?: L.base
    // Kollar
    val armW = 11 * u * (1f + 0.2f * h)
    drawRoundRect(sleeve, Offset(torso.left - armW + 2 * u, 60 * u), Size(armW, 38 * u), CornerRadius(5 * u))
    drawRoundRect(sleeve, Offset(torso.right - 2 * u, 60 * u), Size(armW, 38 * u), CornerRadius(5 * u))
    drawCircle(skin, armW / 2.2f, Offset(torso.left - armW / 2 + 2 * u, 99 * u))
    drawCircle(skin, armW / 2.2f, Offset(torso.right + armW / 2 - 2 * u, 99 * u))
    // Taban giysi
    drawRoundRect(L.base, torso.topLeft, torso.size, CornerRadius(12 * u, 12 * u))
    // Boyun
    drawRoundRect(skin, Offset(cx - 6 * u * face, 50 * u), Size(12 * u * face, 10 * u), CornerRadius(3 * u))
    // Balıkçı / bisiklet yaka
    if (L.turtle) drawRoundRect(L.base, Offset(cx - 8 * u * face, 54 * u), Size(16 * u * face, 8 * u), CornerRadius(3 * u))
    // Dışarıdaki gömlek yakası
    L.collar?.let { c ->
        val p = Path().apply {
            moveTo(cx - 9 * u, 57 * u); lineTo(cx - 1 * u, 64 * u); lineTo(cx - 10 * u, 64 * u); close()
            moveTo(cx + 9 * u, 57 * u); lineTo(cx + 1 * u, 64 * u); lineTo(cx + 10 * u, 64 * u); close()
        }
        drawPath(p, c)
    }
    // Önü açık dış katman: iki panel + yakalar, ortada taban görünür
    L.open?.let { o ->
        val panel = tw * 0.34f
        drawRoundRect(o, Offset(torso.left, torso.top), Size(panel, torso.height), CornerRadius(12 * u, 12 * u))
        drawRoundRect(o, Offset(torso.right - panel, torso.top), Size(panel, torso.height), CornerRadius(12 * u, 12 * u))
        val lapel = Path().apply {
            moveTo(torso.left + panel, torso.top); lineTo(torso.left + panel + 4 * u, torso.top + 12 * u); lineTo(torso.left + panel - 3 * u, torso.top + 8 * u); close()
            moveTo(torso.right - panel, torso.top); lineTo(torso.right - panel - 4 * u, torso.top + 12 * u); lineTo(torso.right - panel + 3 * u, torso.top + 8 * u); close()
        }
        drawPath(lapel, o.copy(alpha = 0.85f))
        // Düğmeler
        for (i in 0..2) drawCircle(Color(0x66FFFFFF), 1.1f * u, Offset(torso.left + panel - 3 * u, torso.top + (16 + i * 9) * u))
    }

    // Baş
    val fw = 32 * u * face
    val fh = 38 * u
    val head = Rect(cx - fw / 2, 14 * u, cx + fw / 2, 14 * u + fh)
    // Kulaklar
    drawOval(skin, Offset(head.left - 3 * u, 31 * u), Size(6 * u, 9 * u))
    drawOval(skin, Offset(head.right - 3 * u, 31 * u), Size(6 * u, 9 * u))
    drawOval(skin, head.topLeft, head.size)
    // Sakal: çene ve yanaklar
    if (cfg.beard) {
        val beard = Path().apply {
            moveTo(head.left + 1 * u, 33 * u)
            quadraticBezierTo(head.left + 1 * u, head.bottom + 4 * u, cx, head.bottom + 3 * u)
            quadraticBezierTo(head.right - 1 * u, head.bottom + 4 * u, head.right - 1 * u, 33 * u)
            lineTo(head.right - 4 * u, 34 * u)
            quadraticBezierTo(cx + 10 * u, 43 * u, cx, 44 * u)
            quadraticBezierTo(cx - 10 * u, 43 * u, head.left + 4 * u, 34 * u)
            close()
        }
        drawPath(beard, hair.copy(alpha = 0.92f))
        // Bıyık
        drawRoundRect(hair, Offset(cx - 7 * u, 40 * u), Size(14 * u, 2.6f * u), CornerRadius(1.3f * u))
        // Ağız
        drawLine(Color(0xFFB07A6A), Offset(cx - 3.5f * u, 44.2f * u), Offset(cx + 3.5f * u, 44.2f * u), 1.2f * u, StrokeCap.Round)
    } else {
        drawArc(Color(0xFFB07A6A), 20f, 140f, false, Offset(cx - 5 * u, 39 * u), Size(10 * u, 6 * u), style = Stroke(1.2f * u, cap = StrokeCap.Round))
    }
    // Saç: kısa yanlar, üstü yana taranmış
    val hairPath = Path().apply {
        moveTo(head.left - 0.5f * u, 30 * u)
        quadraticBezierTo(head.left - 1 * u, 12 * u, cx - 2 * u, 10.5f * u)
        quadraticBezierTo(head.right + 4 * u, 10 * u, head.right + 0.5f * u, 28 * u)
        lineTo(head.right - 1.5f * u, 22 * u)
        quadraticBezierTo(cx + 6 * u, 17 * u, cx - 8 * u, 19.5f * u)
        quadraticBezierTo(head.left + 4 * u, 21 * u, head.left + 2 * u, 30 * u)
        close()
    }
    drawPath(hairPath, hair)
    // Kaşlar
    drawLine(hair, Offset(cx - 11 * u, 25.5f * u), Offset(cx - 4 * u, 24.8f * u), 1.8f * u, StrokeCap.Round)
    drawLine(hair, Offset(cx + 4 * u, 24.8f * u), Offset(cx + 11 * u, 25.5f * u), 1.8f * u, StrokeCap.Round)
    // Gözler
    drawCircle(Color(0xFF3A2A22), 1.4f * u, Offset(cx - 7 * u, 29.5f * u))
    drawCircle(Color(0xFF3A2A22), 1.4f * u, Offset(cx + 7 * u, 29.5f * u))
    // Burun
    drawLine(Color(0x55A0705C), Offset(cx, 30 * u), Offset(cx - 1 * u, 36 * u), 1f * u, StrokeCap.Round)
    // Gözlük: ince yuvarlak metal çerçeve
    if (cfg.glasses) {
        val frame = Color(0xFFC9B79C)
        drawCircle(frame, 5.6f * u, Offset(cx - 7 * u, 29.5f * u), style = Stroke(0.9f * u))
        drawCircle(frame, 5.6f * u, Offset(cx + 7 * u, 29.5f * u), style = Stroke(0.9f * u))
        drawCircle(Color(0x18FFFFFF), 5.2f * u, Offset(cx - 7 * u, 29.5f * u))
        drawCircle(Color(0x18FFFFFF), 5.2f * u, Offset(cx + 7 * u, 29.5f * u))
        drawLine(frame, Offset(cx - 1.4f * u, 29 * u), Offset(cx + 1.4f * u, 29 * u), 0.8f * u)
        drawLine(frame, Offset(cx - 12.6f * u, 29 * u), Offset(head.left + 0.5f * u, 28 * u), 0.8f * u)
        drawLine(frame, Offset(cx + 12.6f * u, 29 * u), Offset(head.right - 0.5f * u, 28 * u), 0.8f * u)
    }
    // Hafif ışık (cam hissi)
    drawOval(Brush.radialGradient(listOf(Color(0x22FFFFFF), Color.Transparent), center = Offset(cx - 6 * u, 20 * u), radius = 14 * u), Offset(head.left, head.top), Size(fw * 0.7f, fh * 0.5f))
}
