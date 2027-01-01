package com.hosungna.golftips

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private const val CHIP_TOTAL_YD = 25.0
private const val CHIP_CYCLE_S = 3.6f

@Composable
fun ChippingScreen(content: Content, lang: Lang, units: Units) {
    val pal = LocalPalette.current
    val types = content.chipTypes
    if (types.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("…", color = pal.muted) }
        return
    }
    val bumpIdx = types.indexOfFirst { it.id == "bump" }.coerceAtLeast(0)
    val highIdx = types.indexOfFirst { it.id == "high" }.coerceAtLeast(1)
    var compareBoth by remember { mutableStateOf(true) }
    var selectedType by remember { mutableStateOf(bumpIdx) }
    var playing by remember { mutableStateOf(true) }
    var slowMo by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var step by remember { mutableStateOf(0) }
    val scroll = rememberScrollState()

    fun derivedStep(p: Float): Int {
        var s = 0
        for (i in Core.STEP_POSES.indices) if (p >= Core.STEP_POSES[i].toFloat() - 0.005f) s = i
        return s
    }

    LaunchedEffect(playing, slowMo) {
        if (!playing) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            val speed = if (slowMo) 0.5f else 1f
            progress = (progress + dt * speed / CHIP_CYCLE_S) % 1f
            step = derivedStep(progress)
        }
    }

    val shownStep = if (playing) derivedStep(progress) else step
    val instrType = types.getOrElse(selectedType) { types[0] }
    val stepNames = listOf(
        R.string.chip_step_setup, R.string.chip_step_backswing, R.string.chip_step_impact,
        R.string.chip_step_follow, R.string.chip_step_finish
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.chip_title), color = pal.ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(str(R.string.chip_sub), color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 3.dp))

        // ── Playback controls ───────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            if (playing) {
                                step = derivedStep(progress)
                                playing = false
                            } else {
                                playing = true
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.primary, contentColor = pal.onPrimary),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text((if (playing) "⏸ " else "▶ ") + str(if (playing) R.string.chip_pause else R.string.chip_play), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                    Chip("◔ " + str(R.string.chip_slowmo), slowMo, { slowMo = !slowMo }, small = true)
                    Chip("⏭ " + str(R.string.chip_frame), false, {
                        playing = false
                        val next = ((derivedStep(progress) + 1) % 5)
                        step = next
                        progress = Core.STEP_POSES[next].toFloat()
                    }, small = true)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val stepNames = listOf(
                        R.string.chip_step_setup, R.string.chip_step_backswing, R.string.chip_step_impact,
                        R.string.chip_step_follow, R.string.chip_step_finish
                    )
                    for (i in 0..4) {
                        Chip(
                            text = (i + 1).toString() + ". " + str(stepNames[i]),
                            selected = shownStep == i,
                            onClick = {
                                step = i
                                playing = false
                                progress = Core.STEP_POSES[i].toFloat()
                            },
                            small = true
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    str(stepNames[shownStep]) + " — " + instrType.steps.getOrNull(shownStep)?.length(lang).orEmpty(),
                    color = pal.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp
                )
                Slider(
                    value = progress.coerceIn(0f, 1f),
                    onValueChange = {
                        playing = false
                        progress = it
                        step = derivedStep(it)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.border
                    )
                )
            }
        }

        // ── View switch: Both / Bump-and-Run / High Soft ────────────────────
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(str(R.string.chip_view_both), compareBoth, { compareBoth = true })
            Chip(str(R.string.chip_view_run), !compareBoth && selectedType == bumpIdx, { compareBoth = false; selectedType = bumpIdx })
            Chip(str(R.string.chip_view_high), !compareBoth && selectedType == highIdx, { compareBoth = false; selectedType = highIdx })
        }

        // ── 7 chip shot types ───────────────────────────────────────────────
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.chip_types_label), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for ((i, t) in types.withIndex()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selectedType == i && !compareBoth) pal.primary else pal.card)
                        .border(1.dp, if (selectedType == i && !compareBoth) pal.primary else pal.border, RoundedCornerShape(50))
                        .clickable { selectedType = i; compareBoth = false }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        t.name(lang),
                        color = if (selectedType == i && !compareBoth) pal.onPrimary else pal.ink,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(6.dp))
                    RiskDots(t.risk)
                }
            }
        }

        // ── Animation panel(s) ──────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        if (compareBoth && types.size >= 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipPanel(types[bumpIdx], progress, Modifier.weight(1f), lang, units)
                ChipPanel(types[highIdx], progress, Modifier.weight(1f), lang, units)
            }
        } else {
            ChipPanel(instrType, progress, Modifier.fillMaxWidth(), lang, units)
        }

        // ── Verdict (Both view) ─────────────────────────────────────────────
        if (compareBoth) {
            Spacer(Modifier.height(10.dp))
            CardBox {
                Column(Modifier.padding(14.dp)) {
                    Text(str(R.string.chip_verdict_title), color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(4.dp))
                    Text(str(R.string.chip_verdict_body), color = pal.ink, fontSize = 12.5.sp, lineHeight = 18.sp)
                }
            }
        }

        // ── 5-step instruction ──────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                Text(
                    str(R.string.chip_how_title) + " · " + instrType.name(lang),
                    color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    str(R.string.chip_best_for) + ": " + instrType.best(lang),
                    color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RiskDots(instrType.risk)
                    Text(str(R.string.chip_risk, instrType.risk) + "  ·  " + str(R.string.chip_club, instrType.club(lang)), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val stepNames = listOf(
                        R.string.chip_step_setup, R.string.chip_step_backswing, R.string.chip_step_impact,
                        R.string.chip_step_follow, R.string.chip_step_finish
                    )
                    for (i in 0..4) {
                        Chip(
                            text = (i + 1).toString(),
                            selected = shownStep == i,
                            onClick = {
                                step = i
                                playing = false
                                progress = Core.STEP_POSES[i].toFloat()
                            },
                            small = true
                        )
                    }
                    Text(str(stepNames[shownStep]), color = pal.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
                }

                val st = instrType.steps.getOrNull(shownStep)
                if (st != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(str(R.string.chip_checklist), color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    for (b in st.check(lang)) {
                        Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.Top) {
                            Text("•", color = pal.primary, fontSize = 13.sp, fontWeight = FontWeight.Black)
                            Spacer(Modifier.width(6.dp))
                            Text(b, color = pal.ink, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoBlock(str(R.string.chip_swing_length), st.length(lang))
                    InfoBlock(str(R.string.chip_landing_spot), st.landing(lang))
                    InfoBlock(str(R.string.chip_fault), st.fault(lang), isFault = true)
                    InfoBlock(str(R.string.chip_fix), st.fix(lang))
                    InfoBlock(str(R.string.chip_drill), st.drill(lang))
                }
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun InfoBlock(label: String, text: String, isFault: Boolean = false) {
    val pal = LocalPalette.current
    Column(Modifier.padding(top = 5.dp)) {
        Text(label, color = if (isFault) pal.danger else pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text, color = pal.ink, fontSize = 12.5.sp, lineHeight = 17.5.sp)
    }
}

@Composable
private fun ChipPanel(type: ChipType, progress: Float, modifier: Modifier, lang: Lang, units: Units) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    val carryYd = Core.chipCarryYd(CHIP_TOTAL_YD, type.carryPct)
    val rollYd = Core.chipRollYd(CHIP_TOTAL_YD, type.carryPct)
    Column(
        modifier
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            drawChipScene(type, progress, pal)
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(type.name(lang), color = pal.primary, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(2.dp))
            Text(
                str(R.string.chip_carry_roll, Core.dispDist(carryYd, units), Core.dispDist(rollYd, units)),
                color = pal.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Bold
            )
            Text(
                str(R.string.chip_ratio, type.carryPct, type.rollPct()),
                color = pal.primary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            // carry vs roll bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(pal.cardDeep)
            ) {
                Box(Modifier.weight(type.carryPct.coerceAtLeast(1).toFloat()).fillMaxSize().background(pal.primary))
                Box(Modifier.weight(type.rollPct().coerceAtLeast(1).toFloat()).fillMaxSize().background(pal.gold))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                str(R.string.chip_club, type.club(lang)) + " · " + str(R.string.chip_landing_ring, Core.dispDist(carryYd, units)) +
                    " · " + str(R.string.chip_total, Core.dispDist(CHIP_TOTAL_YD, units)),
                color = pal.muted, fontSize = 10.5.sp, lineHeight = 14.sp
            )
        }
    }
}

/** Side-view scene: sky, fairway, golfer (pose follows progress), flag, landing ring, trajectory. */
private fun DrawScope.drawChipScene(type: ChipType, progress: Float, pal: Palette) {
    val w = size.width
    val h = size.height
    val groundY = h * 0.80f
    // Sky
    drawRect(brush = Brush.verticalGradient(listOf(pal.skyTop, pal.skyBottom), startY = 0f, endY = groundY), size = Size(w, groundY))
    // Distant hills
    drawOval(pal.fair.copy(alpha = 0.45f), Offset(-w * 0.25f, groundY - h * 0.20f), Size(w * 0.85f, h * 0.30f))
    drawOval(pal.fair.copy(alpha = 0.55f), Offset(w * 0.45f, groundY - h * 0.16f), Size(w * 0.85f, h * 0.26f))
    // Fairway ground
    val pxPerYd = (w * 0.80f) / CHIP_TOTAL_YD.toFloat()
    val x0 = w * 0.10f
    val greenStartX = x0 + pxPerYd * 12f
    drawRect(brush = Brush.verticalGradient(listOf(pal.fair, pal.fairDark), startY = groundY, endY = h), topLeft = Offset(0f, groundY), size = Size(w, h - groundY))
    // Mowing stripes
    var sx = 0f
    var i = 0
    while (sx < w) {
        if (i % 2 == 0) drawRect(Color(0x16FFFFFF), Offset(sx, groundY), Size(w * 0.07f, h - groundY))
        sx += w * 0.07f
        i++
    }
    // Green
    drawRect(pal.green, Offset(greenStartX, groundY - h * 0.005f), Size(w - greenStartX, h * 0.02f))
    drawRect(pal.green.copy(alpha = 0.55f), Offset(greenStartX, groundY), Size(w - greenStartX, h - groundY))

    val yScale = pxPerYd * 1.5f
    val holeX = x0 + pxPerYd * CHIP_TOTAL_YD.toFloat()

    // Flagstick at the hole
    drawLine(pal.ink.copy(alpha = 0.25f), Offset(holeX + 1.5f, groundY), Offset(holeX + 1.5f, groundY - h * 0.34f), 3f)
    drawLine(Color(0xFFFDFBF4), Offset(holeX, groundY), Offset(holeX, groundY - h * 0.34f), 2.2f, StrokeCap.Round)
    val flag = Path().apply {
        moveTo(holeX + 1f, groundY - h * 0.34f)
        lineTo(holeX + w * 0.11f, groundY - h * 0.30f)
        lineTo(holeX + 1f, groundY - h * 0.255f)
        close()
    }
    drawPath(flag, Color(0xFFD93A30))
    drawOval(Color(0xFF12241A), Offset(holeX - 4f, groundY - 2.5f), Size(8f, 5f))

    // Landing ring
    val carryX = x0 + pxPerYd * Core.chipCarryYd(CHIP_TOTAL_YD, type.carryPct).toFloat()
    drawOval(
        pal.gold, Offset(carryX - pxPerYd * 1.2f, groundY - 3f), Size(pxPerYd * 2.4f, 7f),
        style = Stroke(1.6f)
    )
    drawOval(pal.gold.copy(alpha = 0.25f), Offset(carryX - 3f, groundY - 1.5f), Size(6f, 3.5f))

    // Trajectory: faint full path + solid travelled path
    val steps = 60
    fun ballAt(t: Float): Offset {
        val (xd, yd) = Core.chipBallPos(CHIP_TOTAL_YD, type.carryPct, type.peakFrac(), type.bounces, t.toDouble())
        return Offset(x0 + pxPerYd * xd.toFloat(), groundY - 3f - yScale * yd.toFloat())
    }
    val full = Path()
    for (k in 0..steps) {
        val p = ballAt(k / steps.toFloat())
        if (k == 0) full.moveTo(p.x, p.y) else full.lineTo(p.x, p.y)
    }
    drawPath(
        full, pal.gold.copy(alpha = 0.55f),
        style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f))
    )

    // Ball time from progress: before impact the ball waits at the start; after impact it flies & rolls.
    val impact = Core.IMPACT_POSE.toFloat()
    val ballT = if (progress <= impact) 0f else ((progress - impact) / (1f - impact)).coerceIn(0f, 1f)
    val ball = ballAt(ballT)
    if (ballT > 0f) {
        val travelled = Path()
        val n = (steps * ballT).toInt().coerceAtLeast(1)
        for (k in 0..n) {
            val p = ballAt(k / steps.toFloat())
            if (k == 0) travelled.moveTo(p.x, p.y) else travelled.lineTo(p.x, p.y)
        }
        drawPath(travelled, pal.primary, style = Stroke(2.4f, cap = StrokeCap.Round))
    }
    // Ball shadow + ball
    drawOval(Color(0x33000000), Offset(ball.x - 4f, groundY - 1.5f), Size(8f, 3.5f))
    drawCircle(Color.White, 4.2f, ball)
    drawCircle(pal.ink.copy(alpha = 0.5f), 4.2f, ball, style = Stroke(1f))

    // Golfer (side view, facing right) — pose follows progress
    val gx = w * 0.075f + pxPerYd * 0.5f
    drawGolfer(gx, groundY, h * 0.46f, poseAngle(progress), type.loftDeg.toFloat(), pal)

    // Landing "bounce/check" marker sparkle once landed
    if (ballT >= 0.5f) {
        val r = (6f + 5f * ((ballT - 0.5f) * 6f % 1f))
        drawCircle(pal.gold.copy(alpha = 0.5f * (1f - ((ballT - 0.5f) * 2f).coerceIn(0f, 1f))), r, Offset(carryX, groundY - 3f), style = Stroke(1.2f))
    }
}

private fun poseAngle(progress: Float): Float {
    // arm angle in degrees from straight down; negative = swung back/up
    val keys = floatArrayOf(0f, 0.24f, 0.42f, 0.60f, 0.84f, 1.0f)
    val vals = floatArrayOf(0f, -62f, 8f, 48f, 84f, 84f)
    val p = progress.coerceIn(0f, 1f)
    for (i in 0 until keys.size - 1) {
        if (p <= keys[i + 1]) {
            val f = (p - keys[i]) / (keys[i + 1] - keys[i])
            return vals[i] + (vals[i + 1] - vals[i]) * f
        }
    }
    return vals.last()
}

private fun DrawScope.drawGolfer(gx: Float, groundY: Float, bodyH: Float, armDeg: Float, loftDeg: Float, pal: Palette) {
    val hip = Offset(gx, groundY - bodyH * 0.46f)
    val shoulder = Offset(gx + bodyH * 0.05f, groundY - bodyH * 0.82f)
    val head = Offset(shoulder.x + bodyH * 0.04f, shoulder.y - bodyH * 0.11f)
    val legW = bodyH * 0.09f
    val ink = pal.ink
    // Legs
    drawLine(ink, hip, Offset(gx - legW, groundY), bodyH * 0.085f, StrokeCap.Round)
    drawLine(ink, hip, Offset(gx + legW * 1.1f, groundY), bodyH * 0.085f, StrokeCap.Round)
    // Shoes
    drawLine(ink, Offset(gx - legW * 1.25f, groundY), Offset(gx - legW * 0.55f, groundY), bodyH * 0.05f, StrokeCap.Round)
    drawLine(ink, Offset(gx + legW * 0.7f, groundY), Offset(gx + legW * 1.5f, groundY), bodyH * 0.05f, StrokeCap.Round)
    // Torso (shirt)
    drawLine(pal.primary, hip, shoulder, bodyH * 0.16f, StrokeCap.Round)
    // Head + cap
    drawCircle(Color(0xFFE9C9A8), bodyH * 0.085f, head)
    drawArc(pal.primaryDeep, 180f, 180f, true, Offset(head.x - bodyH * 0.09f, head.y - bodyH * 0.10f), Size(bodyH * 0.18f, bodyH * 0.16f))
    drawLine(pal.primaryDeep, Offset(head.x + bodyH * 0.03f, head.y - bodyH * 0.04f), Offset(head.x + bodyH * 0.14f, head.y - bodyH * 0.03f), bodyH * 0.03f, StrokeCap.Round)
    // Arms
    val a = Math.toRadians(armDeg.toDouble())
    val armLen = bodyH * 0.44f
    val hand = Offset(shoulder.x + (armLen * kotlin.math.sin(a)).toFloat(), shoulder.y + (armLen * kotlin.math.cos(a)).toFloat())
    drawLine(pal.primary, shoulder, hand, bodyH * 0.075f, StrokeCap.Round)
    drawCircle(Color(0xFFE9C9A8), bodyH * 0.045f, hand)
    // Club: shaft from hand; when armDeg ~ 0 the club points down-forward to the ball
    val clubDeg = armDeg * 0.55f + 30f
    val c = Math.toRadians(clubDeg.toDouble())
    val clubLen = bodyH * 0.62f
    val headPt = Offset(hand.x + (clubLen * kotlin.math.sin(c)).toFloat(), hand.y + (clubLen * kotlin.math.cos(c)).toFloat())
    drawLine(ink, hand, headPt, bodyH * 0.035f, StrokeCap.Round)
    // Club head (lofted wedge): a short thick bar tilted by the loft
    val loft = Math.toRadians((clubDeg + 90.0 - loftDeg).toDouble())
    val hl = bodyH * 0.11f
    val h1 = Offset(headPt.x - (hl * kotlin.math.cos(loft)).toFloat(), headPt.y - (hl * kotlin.math.sin(loft)).toFloat())
    val h2 = Offset(headPt.x + (hl * kotlin.math.cos(loft)).toFloat(), headPt.y + (hl * kotlin.math.sin(loft)).toFloat())
    drawLine(pal.gold, h1, h2, bodyH * 0.06f, StrokeCap.Round)
}
