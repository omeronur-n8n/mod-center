package com.omeronur.gelisio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.ui.theme.Hue
import kotlin.math.cos
import kotlin.math.sin

/** Gelisio "G" işareti; renkleri akan temadan okur, yani ton değiştikçe logo da değişir. */
@Composable
fun GelisioLogo(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val light = Hue.soft()
    val main = Hue.accent()
    val deep = Hue.accentDeep()
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val w = s * 0.15f
        val r = s * 0.33f
        val c = Offset(s * 0.46f, s * 0.54f)
        val brush = Brush.linearGradient(listOf(main.copy(alpha = 1f), main, deep), start = Offset(0f, 0f), end = Offset(s, s))
        // Açıklık sağ üstte: 3 yönünden saat yönünde 312° yay.
        drawArc(brush, startAngle = 0f, sweepAngle = 312f, useCenter = false,
            topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
        // Yatay kol: merkezden sağ kenara.
        drawLine(brush, Offset(c.x + r * 0.05f, c.y), Offset(c.x + r, c.y), w, cap = StrokeCap.Round)
        // Nokta: açıklığın üstünde.
        val a = Math.toRadians(-44.0)
        drawCircle(light, w * 0.55f, Offset(c.x + (r + w * 0.95f) * cos(a).toFloat(), c.y + (r + w * 0.95f) * sin(a).toFloat()))
    }
}
