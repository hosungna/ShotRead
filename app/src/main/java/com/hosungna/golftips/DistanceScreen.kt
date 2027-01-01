package com.hosungna.golftips

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Distance tab UI state (kept at the app root so switching tabs keeps the photo and pins). */
data class DistUi(
    val bitmap: Bitmap? = null,
    val isSample: Boolean = false,
    val topX: Float = 0.5f,
    val topY: Float = 0.44f,
    val baseX: Float = 0.5f,
    val baseY: Float = 0.4638f,
    val lensIdx: Int = Core.SAMPLE_LENS_INDEX,
    val slopeDeg: Double = 0.0,
    val slopeOn: Boolean = false,
    val zoom: Float = 1f,
    val activePin: Int = 1
)

/** Built-in 140 yd sample scene (1080×1440 portrait, flagstick span = Core.sampleMarkerSpanPx()). */
object SampleScene {
    fun make(): Bitmap {
        val w = Core.SAMPLE_IMAGE_W
        val h = Core.SAMPLE_IMAGE_H
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Sky
        p.shader = LinearGradient(0f, 0f, 0f, h * 0.40f, 0xFF9FD2E4.toInt(), 0xFFE4F1EC.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h * 0.40f, p)
        p.shader = null

        // Sun glow
        p.shader = RadialGradient(w * 0.82f, h * 0.10f, w * 0.35f, 0x55FFF6D8, 0x00FFF6D8, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h * 0.40f, p)
        p.shader = null

        // Distant tree line
        p.color = 0xFF3F6E4C.toInt()
        c.drawRect(0f, h * 0.335f, w.toFloat(), h * 0.40f, p)
        for (i in 0..17) {
            val cx = w * (i + 0.5f) / 18f
            val r = w * (0.045f + 0.02f * ((i * 7) % 3))
            c.drawCircle(cx, h * 0.335f, r, p)
        }

        // Fairway
        p.shader = LinearGradient(0f, h * 0.38f, 0f, h.toFloat(), 0xFF84BC6A.toInt(), 0xFF3D7F45.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, h * 0.38f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Mowing stripes
        p.color = 0x18FFFFFF
        var sy = h * 0.40f
        var idx = 0
        while (sy < h) {
            val band = h * 0.035f * (1f + (sy - h * 0.40f) / h * 1.4f)
            if (idx % 2 == 0) c.drawRect(0f, sy, w.toFloat(), sy + band, p)
            sy += band
            idx++
        }

        // Green (ellipse) around the hole, at 0.44h
        p.color = 0xFF9ED77F.toInt()
        c.drawOval(w * 0.24f, h * 0.418f, w * 0.88f, h * 0.470f, p)
        p.color = 0xFF7CBF69.toInt()
        c.drawOval(w * 0.30f, h * 0.425f, w * 0.82f, h * 0.465f, p)

        // Bunker left-front
        p.color = 0xFFEAD9A8.toInt()
        c.drawOval(w * 0.07f, h * 0.52f, w * 0.27f, h * 0.575f, p)
        p.color = 0xFFC9B27A.toInt()
        c.drawOval(w * 0.10f, h * 0.532f, w * 0.24f, h * 0.565f, p)

        // Flagstick (exact span for 140 yd with the 2× chip)
        val span = Core.sampleMarkerSpanPx().toFloat()
        val topY = 0.44f * h
        val baseY = topY + span
        val poleX = w * 0.5f
        p.color = 0x66000000
        c.drawRect(poleX + 1.5f, topY + 2f, poleX + 4.5f, baseY + 2f, p)
        p.color = 0xFFF8F7F2.toInt()
        c.drawRect(poleX - 1.2f, topY, poleX + 1.2f, baseY, p)
        // Red pennant
        p.color = 0xFFD93A30.toInt()
        val pennant = android.graphics.Path().apply {
            moveTo(poleX + 1f, topY - 1f)
            lineTo(poleX + 20f, topY + 5f)
            lineTo(poleX + 1f, topY + 11f)
            close()
        }
        c.drawPath(pennant, p)
        // Hole
        p.color = 0xFF13231A.toInt()
        c.drawOval(poleX - 7f, baseY - 2.5f, poleX + 7f, baseY + 2.5f, p)

        // Caption
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt(); textSize = 34f; typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        c.drawText("SAMPLE · 140 yd (2× lens)", w * 0.06f, h * 0.965f, tp)
        return bmp
    }
}

@Composable
fun DistanceScreen(
    ui: DistUi,
    settings: AppSettings,
    onUi: (DistUi) -> Unit,
    onCalibrate: (String, Double) -> Unit,
    onClearCalibration: (String) -> Unit,
    onUseDistance: (Double, Double, Boolean) -> Unit
) {
    val pal = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val units = settings.units
    var photoError by remember { mutableStateOf(false) }
    var showCal by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(Unit) {
        if (ui.bitmap == null) {
            val bmp = withContext(Dispatchers.Default) { SampleScene.make() }
            onUi(ui.copy(bitmap = bmp, isSample = true, lensIdx = Core.SAMPLE_LENS_INDEX, zoom = 1f))
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeSampled(context, uri, 1440) }
                if (bmp == null) {
                    photoError = true
                } else {
                    photoError = false
                    onUi(
                        ui.copy(
                            bitmap = bmp, isSample = false,
                            topX = 0.5f, topY = 0.42f, baseX = 0.5f, baseY = 0.48f,
                            lensIdx = 0, zoom = 1f, activePin = 1
                        )
                    )
                }
            }
        }
    }

    val bmp = ui.bitmap
    val lensKey = Core.LENS_KEYS.getOrElse(ui.lensIdx) { "1x" }
    val calFactor = settings.calibration[lensKey]
    var straightM: Double? = null
    var range: Pair<Double, Double>? = null
    var playsM: Double? = null
    if (bmp != null) {
        val vfov = Core.verticalVfovForImage(
            Core.vfovForZoom(Core.DEFAULT_LONG_VFOV_DEG, Core.LENS_ZOOMS.getOrElse(ui.lensIdx) { 1.0 }),
            bmp.width, bmp.height
        )
        val markerPx = abs(ui.baseY - ui.topY) * bmp.height
        val s = Core.straightDistanceM(markerPx.toDouble(), bmp.height, vfov, Core.DEFAULT_FLAG_HEIGHT_M, calFactor ?: 1.0)
        straightM = s
        if (s != null) {
            range = Core.uncertaintyRangeM(
                markerPx.toDouble(), bmp.height, vfov, Core.DEFAULT_FLAG_HEIGHT_M, calFactor ?: 1.0, calFactor != null
            )
            playsM = if (ui.slopeOn) Core.playsLikeM(s, ui.slopeDeg) else s
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.dist_title), color = pal.ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(str(R.string.dist_sub), color = pal.muted, fontSize = 12.5.sp, lineHeight = 18.sp)

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    scope.launch {
                        val sbmp = withContext(Dispatchers.Default) { SampleScene.make() }
                        photoError = false
                        onUi(ui.copy(bitmap = sbmp, isSample = true, lensIdx = Core.SAMPLE_LENS_INDEX, zoom = 1f,
                            topX = 0.5f, topY = 0.44f, baseX = 0.5f, baseY = 0.44f + (Core.sampleMarkerSpanPx() / Core.SAMPLE_IMAGE_H).toFloat()))
                    }
                },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.primary, contentColor = pal.onPrimary)
            ) { Text(str(R.string.dist_sample), fontSize = 13.5.sp, fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, pal.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = pal.primary, containerColor = pal.card)
            ) { Text(str(R.string.dist_pick), fontSize = 13.5.sp, fontWeight = FontWeight.Bold) }
        }
        if (photoError) {
            Text(str(R.string.dist_photo_error), color = pal.danger, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }

        // ── Marker view ─────────────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        if (bmp != null) {
            val imgW = bmp.width.toFloat()
            val imgH = bmp.height.toFloat()
            val img = remember(bmp) { bmp.asImageBitmap() }
            val pinTop = str(R.string.dist_pin_top)
            val pinBase = str(R.string.dist_pin_base)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(pal.cardDeep)
                    .border(1.dp, pal.border, RoundedCornerShape(18.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bmp, ui.zoom, ui.activePin) {
                            detectTapGestures { off ->
                                val t = transform(size.width.toFloat(), size.height.toFloat(), imgW, imgH, ui, ui.zoom)
                                val nx = ((off.x - t.left) / t.w).coerceIn(0f, 1f)
                                val ny = ((off.y - t.top) / t.h).coerceIn(0f, 1f)
                                val next = if (ui.activePin == 0) {
                                    ui.copy(topX = nx, topY = ny, activePin = 1)
                                } else {
                                    ui.copy(baseX = nx, baseY = ny, activePin = 0)
                                }
                                onUi(next)
                            }
                        }
                        .pointerInput(bmp, ui) {
                            var startActive = ui.activePin
                            detectDragGestures(
                                onDragStart = { off ->
                                    val t = transform(size.width.toFloat(), size.height.toFloat(), imgW, imgH, ui, ui.zoom)
                                    val tx = t.left + ui.topX * t.w
                                    val ty = t.top + ui.topY * t.h
                                    val bx = t.left + ui.baseX * t.w
                                    val by = t.top + ui.baseY * t.h
                                    val dTop = (off.x - tx) * (off.x - tx) + (off.y - ty) * (off.y - ty)
                                    val dBase = (off.x - bx) * (off.x - bx) + (off.y - by) * (off.y - by)
                                    startActive = if (dTop < dBase) 0 else 1
                                    onUi(ui.copy(activePin = startActive))
                                },
                                onDrag = { change, drag ->
                                    change.consume()
                                    val t = transform(size.width.toFloat(), size.height.toFloat(), imgW, imgH, ui, ui.zoom)
                                    val dnx = drag.x / t.w
                                    val dny = drag.y / t.h
                                    onUi(
                                        if (startActive == 0) {
                                            ui.copy(activePin = 0, topX = (ui.topX + dnx).coerceIn(0f, 1f), topY = (ui.topY + dny).coerceIn(0f, 1f))
                                        } else {
                                            ui.copy(activePin = 1, baseX = (ui.baseX + dnx).coerceIn(0f, 1f), baseY = (ui.baseY + dny).coerceIn(0f, 1f))
                                        }
                                    )
                                }
                            )
                        }
                ) {
                    val t = transform(size.width, size.height, imgW, imgH, ui, ui.zoom)
                    drawImage(
                        image = img,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(t.left.roundToInt(), t.top.roundToInt()),
                        dstSize = IntSize(t.w.roundToInt().coerceAtLeast(1), t.h.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.High
                    )
                    val tx = t.left + ui.topX * t.w
                    val ty = t.top + ui.topY * t.h
                    val bx = t.left + ui.baseX * t.w
                    val by = t.top + ui.baseY * t.h
                    // dashed span
                    drawLine(
                        pal.gold, Offset(tx, ty), Offset(bx, by), 1.6.dp.toPx(), StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                    )
                    // pins
                    for ((i, pt) in listOf(Offset(tx, ty), Offset(bx, by)).withIndex()) {
                        val active = ui.activePin == i
                        drawCircle(Color(0x66000000), (if (active) 9.dp else 7.dp).toPx(), pt + Offset(0f, 1.5.dp.toPx()))
                        drawCircle(if (i == 0) pal.primary else pal.gold, (if (active) 7.5.dp else 6.dp).toPx(), pt)
                        drawCircle(Color.White, (if (active) 3.5.dp else 2.5.dp).toPx(), pt)
                        if (active) drawCircle(Color.White, 11.5.dp.toPx(), pt, style = Stroke(1.6.dp.toPx()))
                    }
                    // loupe (magnifier) at top-right around the active pin
                    val ax = t.left + (if (ui.activePin == 0) ui.topX else ui.baseX) * t.w
                    val ay = t.top + (if (ui.activePin == 0) ui.topY else ui.baseY) * t.h
                    val r = 50.dp.toPx()
                    val c = Offset(size.width - r - 12.dp.toPx(), r + 12.dp.toPx())
                    drawCircle(pal.card, r + 3.dp.toPx(), c)
                    val circle = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
                    val halfSrc = (r / t.w * imgW) / 3f
                    val sx = (ax / size.width) * 0f + ((if (ui.activePin == 0) ui.topX else ui.baseX) * imgW)
                    val syy = (if (ui.activePin == 0) ui.topY else ui.baseY) * imgH
                    val srcL = (sx - halfSrc).coerceIn(0f, imgW)
                    val srcT = (syy - halfSrc).coerceIn(0f, imgH)
                    val srcSz = (halfSrc * 2f).coerceAtMost(min(srcL + halfSrc * 2f, imgW) - srcL)
                    if (srcSz > 4f) {
                        clipPath(circle) {
                            drawImage(
                                image = img,
                                srcOffset = IntOffset(srcL.roundToInt(), srcT.roundToInt()),
                                srcSize = IntSize(srcSz.roundToInt().coerceAtLeast(1), srcSz.roundToInt().coerceAtLeast(1)),
                                dstOffset = IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()),
                                dstSize = IntSize((r * 2).roundToInt(), (r * 2).roundToInt()),
                                filterQuality = FilterQuality.High
                            )
                        }
                    }
                    drawCircle(pal.gold, r, c, style = Stroke(2.dp.toPx()))
                    drawLine(pal.gold, Offset(c.x - 10.dp.toPx(), c.y), Offset(c.x + 10.dp.toPx(), c.y), 1.2.dp.toPx())
                    drawLine(pal.gold, Offset(c.x, c.y - 10.dp.toPx()), Offset(c.x, c.y + 10.dp.toPx()), 1.2.dp.toPx())
                    // Pin labels
                    drawTag(pinTop, tx, ty - 22.dp.toPx(), if (ui.activePin == 0) pal.primary else pal.muted)
                    drawTag(pinBase, bx, by + 24.dp.toPx(), if (ui.activePin == 1) pal.primary else pal.muted)
                }
            }

            // ── Zoom + nudge controls ───────────────────────────────────────
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str(R.string.dist_zoom), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Chip(str(R.string.dist_zoom_fit), ui.zoom <= 1.01f, { onUi(ui.copy(zoom = 1f)) }, small = true)
                Chip("2×", abs(ui.zoom - 2f) < 0.01f, { onUi(ui.copy(zoom = 2f)) }, small = true)
                Chip("4×", abs(ui.zoom - 4f) < 0.01f, { onUi(ui.copy(zoom = 4f)) }, small = true)
                Spacer(Modifier.weight(1f))
                Chip(pinTop, ui.activePin == 0, { onUi(ui.copy(activePin = 0)) }, small = true)
                Chip(pinBase, ui.activePin == 1, { onUi(ui.copy(activePin = 1)) }, small = true)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str(R.string.dist_nudge), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                val dx = 1f / imgW
                val dy = 1f / imgH
                fun nudge(sdx: Float, sdy: Float) {
                    onUi(
                        if (ui.activePin == 0) ui.copy(topX = (ui.topX + sdx).coerceIn(0f, 1f), topY = (ui.topY + sdy).coerceIn(0f, 1f))
                        else ui.copy(baseX = (ui.baseX + sdx).coerceIn(0f, 1f), baseY = (ui.baseY + sdy).coerceIn(0f, 1f))
                    )
                }
                NudgeButton("←") { nudge(-dx, 0f) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NudgeButton("↑") { nudge(0f, -dy) }
                    NudgeButton("↓") { nudge(0f, dy) }
                }
                NudgeButton("→") { nudge(dx, 0f) }
            }
            Text(str(R.string.dist_hint), color = pal.muted, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 6.dp))
        }

        // ── Result card ─────────────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (straightM == null || playsM == null) {
                    Text(str(R.string.dist_need_both), color = pal.muted, fontSize = 13.sp)
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text(str(R.string.dist_straight), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(Core.dispDist(Core.mToYd(straightM), units), color = pal.ink, fontSize = 34.sp, fontWeight = FontWeight.Black)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(str(R.string.dist_plays), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                Core.dispDist(Core.mToYd(playsM), units),
                                color = pal.primary, fontSize = 22.sp, fontWeight = FontWeight.Black
                            )
                        }
                    }
                    val r = range
                    if (r != null) {
                        Text(
                            str(R.string.dist_range) + "  " + Core.dispDist(Core.mToYd(r.first), units) + " – " + Core.dispDist(Core.mToYd(r.second), units),
                            color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onUseDistance(straightM, ui.slopeDeg, ui.slopeOn) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.gold, contentColor = pal.onGold)
                    ) {
                        Text(str(R.string.dist_use), fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // ── Lens + calibration ──────────────────────────────────────────────
        SectionLabel(str(R.string.dist_lens))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((i, key) in Core.LENS_KEYS.withIndex()) {
                Chip(text = key.replace("x", "×"), selected = ui.lensIdx == i, onClick = { onUi(ui.copy(lensIdx = i, zoom = 1f)) }, small = true)
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (calFactor != null) str(R.string.cal_active, Core.roundTo(calFactor, 3).toString())
                else str(R.string.cal_none),
                color = if (calFactor != null) pal.primary else pal.muted,
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold
            )
            Chip(str(R.string.cal_button), false, { showCal = true }, small = true)
        }

        // ── Slope ───────────────────────────────────────────────────────────
        SectionLabel(str(R.string.dist_slope_title))
        CardBox {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Chip(
                        text = if (ui.slopeOn) "%.1f°".format(abs(ui.slopeDeg)) else str(R.string.dist_slope_off),
                        selected = ui.slopeOn,
                        onClick = { onUi(ui.copy(slopeOn = !ui.slopeOn)) },
                        small = true
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            !ui.slopeOn -> str(R.string.dist_slope_off)
                            abs(ui.slopeDeg) < 0.25 -> str(R.string.dist_slope_level)
                            ui.slopeDeg > 0 -> "▲ " + "%.1f°".format(ui.slopeDeg)
                            else -> "▼ " + "%.1f°".format(abs(ui.slopeDeg))
                        },
                        color = pal.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = ui.slopeDeg.toFloat(),
                    onValueChange = { onUi(ui.copy(slopeDeg = Core.roundTo(it.toDouble(), 1), slopeOn = true)) },
                    valueRange = -DIST_SLOPE_MAX_DEG.toFloat()..DIST_SLOPE_MAX_DEG.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.border
                    )
                )
            }
        }

        Text(
            str(R.string.dist_note),
            color = pal.muted, fontSize = 10.5.sp, lineHeight = 15.sp,
            modifier = Modifier.padding(top = 10.dp, bottom = 26.dp)
        )
    }

    if (showCal && bmp != null) {
        CalibrationDialog(
            units = units,
            currentFactor = calFactor,
            onDismiss = { showCal = false },
            onClear = { onClearCalibration(lensKey); showCal = false },
            onSave = { knownM ->
                val vfov = Core.verticalVfovForImage(
                    Core.vfovForZoom(Core.DEFAULT_LONG_VFOV_DEG, Core.LENS_ZOOMS.getOrElse(ui.lensIdx) { 1.0 }),
                    bmp.width, bmp.height
                )
                val markerPx = abs(ui.baseY - ui.topY) * bmp.height
                val raw = Core.rawDistanceM(markerPx.toDouble(), bmp.height, vfov, Core.DEFAULT_FLAG_HEIGHT_M)
                val factor = Core.calibrationFactor(raw, knownM)
                if (factor != null) {
                    onCalibrate(lensKey, factor)
                    showCal = false
                }
            }
        )
    }
}

private data class ImgTransform(val left: Float, val top: Float, val w: Float, val h: Float)

private fun transform(cw: Float, ch: Float, imgW: Float, imgH: Float, ui: DistUi, zoom: Float): ImgTransform {
    val fit = min(cw / imgW, ch / imgH)
    val w0 = imgW * fit
    val h0 = imgH * fit
    val left0 = (cw - w0) / 2f
    val top0 = (ch - h0) / 2f
    if (zoom <= 1.0001f) return ImgTransform(left0, top0, w0, h0)
    val w1 = w0 * zoom
    val h1 = h0 * zoom
    val fx = if (ui.activePin == 0) ui.topX else ui.baseX
    val fy = if (ui.activePin == 0) ui.topY else ui.baseY
    return ImgTransform(cw / 2f - fx * w1, ch / 2f - fy * h1, w1, h1)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTag(text: String, cx: Float, cy: Float, bg: Color) {
    val tp = android.graphics.Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 26f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val w = tp.measureText(text) + 22f
    val h = 36f
    val rect = android.graphics.RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg.copy(alpha = 0.92f).let { android.graphics.Color.argb((it.alpha * 255).toInt(), (it.red * 255).toInt(), (it.green * 255).toInt(), (it.blue * 255).toInt()) } }
    drawContext.canvas.nativeCanvas.drawRoundRect(rect, 18f, 18f, p)
    drawContext.canvas.nativeCanvas.drawText(text, cx, cy + 9f, tp)
}

@Composable
private fun NudgeButton(label: String, onClick: () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Black) }
}

@Composable
private fun CalibrationDialog(
    units: Units,
    currentFactor: Double?,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onSave: (Double) -> Unit
) {
    val pal = LocalPalette.current
    var text by remember { mutableStateOf(if (units == Units.M) "91" else "100") }
    var invalid by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.card,
        titleContentColor = pal.ink,
        textContentColor = pal.ink,
        title = { Text(str(R.string.cal_title), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(str(R.string.cal_body), color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(10.dp))
                Text(str(R.string.cal_known, Core.unitLabel(units).let { if (units == Units.YD) "yd" else "m" }), color = pal.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; invalid = false },
                    singleLine = true,
                    isError = invalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
                        focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border, cursorColor = pal.primary
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (currentFactor != null) str(R.string.cal_active, Core.roundTo(currentFactor, 3).toString()) else str(R.string.cal_none),
                    color = if (currentFactor != null) pal.primary else pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold
                )
                if (invalid) {
                    Spacer(Modifier.height(4.dp))
                    Text(str(R.string.cal_invalid, Core.unitLabel(units)), color = pal.danger, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = text.replace(',', '.').toDoubleOrNull()
                if (v == null || v < 10.0 || v > 400.0) {
                    invalid = true
                } else {
                    onSave(if (units == Units.YD) Core.ydToM(v) else v)
                }
            }) { Text(str(R.string.cal_save), color = pal.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            Row {
                if (currentFactor != null) {
                    TextButton(onClick = onClear) { Text(str(R.string.cal_clear), color = pal.danger, fontSize = 13.sp) }
                }
                TextButton(onClick = onDismiss) { Text(str(R.string.cancel), color = pal.muted) }
            }
        }
    )
}

private fun decodeSampled(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return null
        var sample = 1
        while (maxOf(w, h) / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Throwable) {
        null
    }
}
