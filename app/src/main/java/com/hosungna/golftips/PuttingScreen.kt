package com.hosungna.golftips

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PuttingScreen(grainTips: List<GrainTip>, lang: Lang, units: Units) {
    val pal = LocalPalette.current
    var lengthFt by remember { mutableStateOf(10f) }
    var brk by remember { mutableStateOf(PuttBreak.LEFT) }
    var slopePct by remember { mutableStateOf(2.0) }
    var stimp by remember { mutableStateOf(10.0) }
    var pace by remember { mutableStateOf(Pace.NORMAL) }
    val scroll = rememberScrollState()

    val len = lengthFt.toDouble()
    val breakIn = if (brk == PuttBreak.STRAIGHT) 0.0 else Core.puttingBreakIn(len, slopePct, stimp, pace)
    val breakInStr = str(R.string.put_inches, rint(breakIn).toString())
    val lagR = Core.lagRadiusFt(len)
    val lagPast = Core.lagPastFt(len)
    val aimSide = Core.puttingAimSide(brk)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.put_title), color = pal.ink, fontSize = 19.sp, fontWeight = FontWeight.Black)

        // ── Speed rule ──────────────────────────────────────────────────────
        Spacer(Modifier.height(8.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                Text(str(R.string.put_speed_title), color = pal.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                Text(str(R.string.put_speed_body), color = pal.ink, fontSize = 12.5.sp, lineHeight = 18.sp)
            }
        }

        // ── High-side aim calculator ────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                Text(str(R.string.put_calc_title), color = pal.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Black)

                // Top-down diagram
                Spacer(Modifier.height(6.dp))
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    drawPuttingDiagram(pal, len, breakIn, aimSide, len * 12.0)
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    str(R.string.put_length) + ": " + len.roundToInt() + " ft",
                    color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold
                )
                Slider(
                    value = lengthFt, onValueChange = { lengthFt = it.roundToInt().toFloat() }, valueRange = 2f..60f,
                    colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.border)
                )

                Text(str(R.string.put_slope), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip(str(R.string.put_breaks_left), brk == PuttBreak.LEFT, { brk = PuttBreak.LEFT }, small = true)
                    Chip(str(R.string.put_breaks_straight), brk == PuttBreak.STRAIGHT, { brk = PuttBreak.STRAIGHT }, small = true)
                    Chip(str(R.string.put_breaks_right), brk == PuttBreak.RIGHT, { brk = PuttBreak.RIGHT }, small = true)
                }
                Spacer(Modifier.height(10.dp))
                Text(str(R.string.put_slope_label), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip(str(R.string.put_slope_slight), abs(slopePct - 1.0) < 0.01, { slopePct = 1.0 }, small = true)
                    Chip(str(R.string.put_slope_medium), abs(slopePct - 2.0) < 0.01, { slopePct = 2.0 }, small = true)
                    Chip(str(R.string.put_slope_strong), abs(slopePct - 3.5) < 0.01, { slopePct = 3.5 }, small = true)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    str(R.string.put_stimp) + ": " + "%.1f".format(stimp),
                    color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold
                )
                Slider(
                    value = stimp.toFloat(),
                    onValueChange = { stimp = (it * 2f).roundToInt() / 2.0 },
                    valueRange = 7f..13f,
                    colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.border)
                )
                Text(str(R.string.put_pace), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip(str(R.string.put_pace_firm), pace == Pace.FIRM, { pace = Pace.FIRM }, small = true)
                    Chip(str(R.string.put_pace_normal), pace == Pace.NORMAL, { pace = Pace.NORMAL }, small = true)
                    Chip(str(R.string.put_pace_die), pace == Pace.DIE, { pace = Pace.DIE }, small = true)
                }

                // Result
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(pal.primarySoft, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = when {
                                brk == PuttBreak.STRAIGHT -> str(R.string.put_result_straight)
                                aimSide > 0 -> str(R.string.put_result_aim_right, breakInStr)
                                else -> str(R.string.put_result_aim_left, breakInStr)
                            },
                            color = pal.primary, fontSize = 16.sp, fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(2.dp))
                        if (brk != PuttBreak.STRAIGHT) {
                            Text(str(R.string.put_result_break, breakInStr), color = pal.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(str(R.string.put_high_side, breakInStr), color = pal.muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ── Lag-zone guide ──────────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                Text(str(R.string.put_lag_title), color = pal.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(6.dp))
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    drawLagDiagram(pal, len, lagR)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    str(R.string.put_lag_body, len.roundToInt().toString() + " ft", lagR.roundToInt().toString() + " ft"),
                    color = pal.ink, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(str(R.string.put_lag_past, lagPast.toString() + " ft"), color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(3.dp))
                Text(str(R.string.put_lag_rule), color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }

        // ── Grain & break tips ──────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                Text(str(R.string.put_grain_title), color = pal.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Black)
                for ((i, g) in grainTips.withIndex()) {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 2.dp)
                                .background(pal.primarySoft, RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) { Text((i + 1).toString(), color = pal.primary, fontSize = 10.5.sp, fontWeight = FontWeight.Black) }
                        Spacer(Modifier.width(8.dp))
                        Text(g.text(lang), color = pal.ink, fontSize = 12.5.sp, lineHeight = 17.5.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

private fun rint(x: Double): Int = Math.round(x).toInt()

/** Top-down green: ball → hole line, aim point on the high side, and the curved break path. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPuttingDiagram(
    pal: Palette, lengthFt: Double, breakIn: Double, aimSide: Int, lengthIn: Double
) {
    val w = size.width
    val h = size.height
    drawRoundRect(pal.green.copy(alpha = 0.55f), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f))
    val ball = Offset(w * 0.12f, h * 0.5f)
    val hole = Offset(w * 0.84f, h * 0.5f)
    val span = hole.x - ball.x
    val pxPerIn = span / lengthIn.toFloat()
    val lateral = (breakIn * pxPerIn * 0.55f).toFloat().coerceAtMost(h * 0.32f)
    // aim point (aimSide +1 = right of the hole → down on screen)
    val aim = Offset(hole.x, hole.y + aimSide * lateral)
    // line ball → hole (reference)
    drawLine(pal.ink.copy(alpha = 0.35f), ball, hole, 1.2f, StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f))
    // aim line ball → aim point
    if (aimSide != 0) {
        drawLine(pal.primary, ball, aim, 2.4f, StrokeCap.Round)
        drawCircle(pal.primary, 5f, aim)
    }
    // break path: starts toward the aim point, curves back to the hole
    val ctrl = Offset(ball.x + span * 0.72f, aim.y)
    val path = Path().apply {
        moveTo(ball.x, ball.y)
        quadraticBezierTo(ctrl.x, ctrl.y, hole.x, hole.y)
    }
    drawPath(path, pal.gold, style = Stroke(2.4f, cap = StrokeCap.Round))
    // hole + flag pole
    drawCircle(Color(0xFF12241A), 7f, hole)
    drawCircle(Color(0xFFFDFBF4), 7f, hole, style = Stroke(1.5f))
    drawLine(Color(0xFFFDFBF4), hole, Offset(hole.x, hole.y - h * 0.30f), 2f, StrokeCap.Round)
    val flag = Path().apply {
        moveTo(hole.x + 1f, hole.y - h * 0.30f); lineTo(hole.x + 16f, hole.y - h * 0.24f); lineTo(hole.x + 1f, hole.y - h * 0.18f); close()
    }
    drawPath(flag, Color(0xFFD93A30))
    // ball
    drawCircle(Color.White, 5.5f, ball)
    drawCircle(pal.ink.copy(alpha = 0.5f), 5.5f, ball, style = Stroke(1.2f))
}

/** Top-down lag zone: hole with a circle of lagRadiusFt; ball at the putt length. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLagDiagram(pal: Palette, lengthFt: Double, lagR: Double) {
    val w = size.width
    val h = size.height
    drawRoundRect(pal.green.copy(alpha = 0.55f), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f))
    val totalFt = lengthFt + lagR + 4.0
    val pxPerFt = (w * 0.88f / totalFt).toFloat()
    val x0 = w * 0.06f
    val hole = Offset(x0 + lengthFt.toFloat() * pxPerFt, h * 0.5f)
    val ball = Offset(x0, h * 0.5f)
    val r = (lagR * pxPerFt).toFloat().coerceAtMost(h * 0.44f)
    drawCircle(pal.gold.copy(alpha = 0.22f), r, hole)
    drawCircle(pal.gold, r, hole, style = Stroke(2.2f))
    drawLine(pal.primary, ball, hole, 2f, StrokeCap.Round)
    drawCircle(Color(0xFF12241A), 6f, hole)
    drawLine(Color(0xFFFDFBF4), hole, Offset(hole.x, hole.y - h * 0.28f), 2f, StrokeCap.Round)
    val flag = Path().apply {
        moveTo(hole.x + 1f, hole.y - h * 0.28f); lineTo(hole.x + 15f, hole.y - h * 0.22f); lineTo(hole.x + 1f, hole.y - h * 0.16f); close()
    }
    drawPath(flag, Color(0xFFD93A30))
    drawCircle(Color.White, 5f, ball)
    drawCircle(pal.ink.copy(alpha = 0.5f), 5f, ball, style = Stroke(1.2f))
}
