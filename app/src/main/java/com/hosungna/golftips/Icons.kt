package com.hosungna.golftips

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Small hand-drawn vector glyphs: 6 tab icons and 6 tip-category icons (no icon fonts).
 * kinds: 0 flag (advice), 1 ruler (distance), 2 chip arc, 3 putting hole, 4 book (tips), 5 star (saved)
 */
@Composable
fun Glyph(kind: Int, tint: Color, modifier: Modifier = Modifier, filled: Boolean = false) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = maxOf(1.4f, w * 0.085f)
        when (kind) {
            0 -> { // flag on a green mound
                drawOval(tint.copy(alpha = 0.18f), Offset(w * 0.08f, h * 0.70f), Size(w * 0.84f, h * 0.22f))
                drawLine(tint, Offset(w * 0.34f, h * 0.88f), Offset(w * 0.34f, h * 0.12f), sw, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.36f, h * 0.12f); lineTo(w * 0.86f, h * 0.27f); lineTo(w * 0.36f, h * 0.46f); close()
                }
                drawPath(p, tint)
            }
            1 -> { // ruler
                val r = CornerRadius(w * 0.12f)
                drawRoundRect(tint, Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f), r, style = Stroke(sw))
                for (i in 1..4) {
                    val x = w * (0.10f + 0.80f * i / 5f)
                    val top = h * 0.32f
                    val len = if (i % 2 == 0) h * 0.18f else h * 0.11f
                    drawLine(tint, Offset(x, top), Offset(x, top + len), sw * 0.8f, StrokeCap.Round)
                }
            }
            2 -> { // chipping: ball hopping over an arc into a ring
                drawArc(tint, 180f, 180f, false, Offset(w * 0.08f, h * 0.42f), Size(w * 0.70f, h * 0.56f), style = Stroke(sw, cap = StrokeCap.Round))
                drawCircle(tint, w * 0.10f, Offset(w * 0.20f, h * 0.72f))
                drawOval(tint, Offset(w * 0.62f, h * 0.74f), Size(w * 0.30f, h * 0.14f), style = Stroke(sw * 0.8f))
            }
            3 -> { // putting hole with flag pin
                drawOval(tint, Offset(w * 0.20f, h * 0.66f), Size(w * 0.60f, h * 0.22f))
                drawLine(tint, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.12f), sw, StrokeCap.Round)
                val p = Path().apply { moveTo(w * 0.52f, h * 0.12f); lineTo(w * 0.84f, h * 0.24f); lineTo(w * 0.52f, h * 0.38f); close() }
                drawPath(p, tint)
                drawCircle(tint, w * 0.10f, Offset(w * 0.14f, h * 0.52f))
            }
            4 -> { // open book
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.22f); lineTo(w * 0.48f, h * 0.30f); lineTo(w * 0.48f, h * 0.84f); lineTo(w * 0.12f, h * 0.76f); close()
                }
                drawPath(p, if (filled) tint else tint.copy(alpha = 0.25f))
                drawPath(p, tint, style = Stroke(sw))
                val q = Path().apply {
                    moveTo(w * 0.88f, h * 0.22f); lineTo(w * 0.52f, h * 0.30f); lineTo(w * 0.52f, h * 0.84f); lineTo(w * 0.88f, h * 0.76f); close()
                }
                drawPath(q, if (filled) tint else tint.copy(alpha = 0.25f))
                drawPath(q, tint, style = Stroke(sw))
            }
            else -> { // star
                val cx = w * 0.5f
                val cy = h * 0.52f
                val rOut = w * 0.42f
                val rIn = rOut * 0.44f
                val p = Path()
                for (i in 0 until 10) {
                    val ang = Math.toRadians(-90.0 + i * 36.0)
                    val r = if (i % 2 == 0) rOut else rIn
                    val x = cx + (r * Math.cos(ang)).toFloat()
                    val y = cy + (r * Math.sin(ang)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                if (filled) drawPath(p, tint) else drawPath(p, tint, style = Stroke(sw))
            }
        }
    }
}

/** Tip category → glyph kind. */
fun categoryGlyph(cat: String): Int = when (cat) {
    "driving" -> 1
    "irons" -> 2
    "wedges" -> 2
    "sand" -> 3
    "putting" -> 3
    else -> 0
}
