package com.hosungna.golftips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AdviceScreen(
    state: AdviceState,
    result: AdviceResult,
    settings: AppSettings,
    onState: (AdviceState) -> Unit,
    onBagClick: () -> Unit,
    onSaveShot: (String) -> Unit
) {
    val pal = LocalPalette.current
    val units = settings.units
    var whyOpen by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp)
    ) {
        // ── Quick picks ─────────────────────────────────────────────────────
        SectionLabel(str(R.string.advice_presets))
        QuickPresetRows(onPick = { id -> onState(Core.applyPreset(state, id)) }, onReset = {
            onState(Core.defaultAdvice(state.hand))
        })

        // ── Pin distance ────────────────────────────────────────────────────
        SectionLabel(str(R.string.pin_distance))
        CardBox {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton("-10") { onState(state.copy(pinYd = (state.pinYd - 10.0).coerceIn(Core.MIN_PIN_YD, 320.0))) }
                    Spacer(Modifier.width(6.dp))
                    StepButton("-5") { onState(state.copy(pinYd = (state.pinYd - 5.0).coerceIn(Core.MIN_PIN_YD, 320.0))) }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                Core.dispAbs(state.pinYd, units).toString(),
                                color = pal.ink, fontSize = 32.sp, fontWeight = FontWeight.Black
                            )
                            Text(
                                " " + Core.unitLabel(units),
                                color = pal.muted, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        if (units == Units.YD) {
                            Text(
                                str(R.string.approx_m, Core.dispAbs(state.pinYd, Units.M).toString()),
                                color = pal.muted, fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    StepButton("+5") { onState(state.copy(pinYd = (state.pinYd + 5.0).coerceIn(Core.MIN_PIN_YD, 320.0))) }
                    Spacer(Modifier.width(6.dp))
                    StepButton("+10") { onState(state.copy(pinYd = (state.pinYd + 10.0).coerceIn(Core.MIN_PIN_YD, 320.0))) }
                }
                Slider(
                    value = state.pinYd.toFloat().coerceIn(10f, 320f),
                    onValueChange = { onState(state.copy(pinYd = Core.roundTo(it.toDouble(), 0))) },
                    valueRange = 10f..320f,
                    colors = SliderDefaults.colors(
                        thumbColor = pal.primary, activeTrackColor = pal.primary,
                        inactiveTrackColor = pal.border, activeTickColor = pal.card, inactiveTickColor = pal.border
                    )
                )
            }
        }

        // ── Combined advice card ────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        AdviceCard(
            state = state, result = result, units = units,
            whyOpen = whyOpen, onToggleWhy = { whyOpen = !whyOpen },
            note = note, onNote = { note = it },
            onSave = { onSaveShot(note.trim()); note = "" }
        )

        // ── Slope ───────────────────────────────────────────────────────────
        SectionLabel(str(R.string.slope_label))
        ChipFlow(
            options = listOf(SlopeDir.LEVEL, SlopeDir.UP, SlopeDir.DOWN),
            label = { slopeDirLabel(it) },
            selected = { state.slopeDir == it },
            onPick = { onState(state.copy(slopeDir = it)) }
        )
        if (state.slopeDir != SlopeDir.LEVEL) {
            Spacer(Modifier.height(6.dp))
            ChipFlow(
                options = listOf(Severity.LIGHT, Severity.MEDIUM, Severity.HEAVY),
                label = { sevLabel(it) },
                selected = { state.slopeSev == it },
                onPick = { onState(state.copy(slopeSev = it)) },
                small = true
            )
        }

        // ── Sidehill ────────────────────────────────────────────────────────
        SectionLabel(str(R.string.sidehill_label))
        ChipFlow(
            options = listOf(SideHill.FLAT, SideHill.ABOVE, SideHill.BELOW),
            label = { sideHillLabel(it) },
            selected = { state.sideHill == it },
            onPick = { onState(state.copy(sideHill = it)) }
        )
        if (state.sideHill != SideHill.FLAT) {
            Spacer(Modifier.height(6.dp))
            ChipFlow(
                options = listOf(Severity.LIGHT, Severity.MEDIUM, Severity.HEAVY),
                label = { sevLabel(it) },
                selected = { state.sideSev == it },
                onPick = { onState(state.copy(sideSev = it)) },
                small = true
            )
        }

        // ── Surface ─────────────────────────────────────────────────────────
        SectionLabel(str(R.string.surface_label))
        ChipFlow(
            options = Surface.values().toList(),
            label = { surfaceLabel(it) },
            selected = { state.surface == it },
            onPick = { onState(state.copy(surface = it)) }
        )

        // ── Pin position ────────────────────────────────────────────────────
        SectionLabel(str(R.string.pin_label))
        ChipFlow(
            options = listOf(PinDepth.FRONT, PinDepth.MID, PinDepth.BACK),
            label = { pinDepthLabel(it) },
            selected = { state.pinDepth == it },
            onPick = { onState(state.copy(pinDepth = it)) }
        )
        Spacer(Modifier.height(6.dp))
        ChipFlow(
            options = listOf(PinSide.CENTER, PinSide.LEFT, PinSide.RIGHT),
            label = { pinSideLabel(it) },
            selected = { state.pinSide == it },
            onPick = { onState(state.copy(pinSide = it)) },
            small = true
        )

        // ── Wind ────────────────────────────────────────────────────────────
        SectionLabel(str(R.string.wind_label))
        ChipFlow(
            options = listOf(WindDir.CALM, WindDir.HEAD, WindDir.TAIL, WindDir.FROM_LEFT, WindDir.FROM_RIGHT),
            label = { windDirLabel(it) },
            selected = { state.windDir == it },
            onPick = { onState(state.copy(windDir = it)) }
        )
        if (state.windDir != WindDir.CALM) {
            Spacer(Modifier.height(6.dp))
            ChipFlow(
                options = listOf(5, 10, 15),
                label = { windSpeedLabel(it) },
                selected = { Core.windSpeedMph(state.windSpeed) == it },
                onPick = { onState(state.copy(windSpeed = it)) },
                small = true
            )
        }

        // ── Hazard ──────────────────────────────────────────────────────────
        SectionLabel(str(R.string.hazard_label))
        ChipFlow(
            options = Hazard.values().toList(),
            label = { hazardLabel(it) },
            selected = { state.hazard == it },
            onPick = { onState(state.copy(hazard = it)) }
        )

        // ── Elevation & temperature toggle ──────────────────────────────────
        SectionLabel(str(R.string.elev_temp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Chip(
                text = str(R.string.elev_temp),
                selected = state.elevTempOn,
                onClick = { onState(state.copy(elevTempOn = !state.elevTempOn)) }
            )
        }
        if (state.elevTempOn) {
            Spacer(Modifier.height(8.dp))
            StepperRow(
                label = str(R.string.elevation_label),
                value = state.elevationFt.toString(),
                onMinus = { onState(state.copy(elevationFt = (state.elevationFt - 500).coerceIn(Core.MIN_ELEV_FT, Core.MAX_ELEV_FT))) },
                onPlus = { onState(state.copy(elevationFt = (state.elevationFt + 500).coerceIn(Core.MIN_ELEV_FT, Core.MAX_ELEV_FT))) }
            )
            Spacer(Modifier.height(6.dp))
            StepperRow(
                label = str(R.string.temp_label),
                value = state.tempF.toString(),
                onMinus = { onState(state.copy(tempF = (state.tempF - 5).coerceIn(Core.MIN_TEMP_F, Core.MAX_TEMP_F))) },
                onPlus = { onState(state.copy(tempF = (state.tempF + 5).coerceIn(Core.MIN_TEMP_F, Core.MAX_TEMP_F))) }
            )
        }

        // ── My Bag ──────────────────────────────────────────────────────────
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onBagClick,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, pal.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = pal.primary, containerColor = pal.card)
        ) {
            Text(str(R.string.bag_button) + "  ·  " + settings.bag.count { it.active }, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun QuickPresetRows(onPick: (String) -> Unit, onReset: () -> Unit) {
    val pal = LocalPalette.current
    val labels = listOf(
        "green_rough" to R.string.preset_green_rough,
        "below_front" to R.string.preset_below_front,
        "bunker20" to R.string.preset_bunker20,
        "back_down" to R.string.preset_back_down,
        "uphill_head" to R.string.preset_uphill_head,
        "front_hazard" to R.string.preset_front_hazard
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(str(labels[0].second), false, { onPick(labels[0].first) }, small = true)
            Chip(str(labels[1].second), false, { onPick(labels[1].first) }, small = true)
            Chip(str(labels[2].second), false, { onPick(labels[2].first) }, small = true)
            Chip(str(labels[3].second), false, { onPick(labels[3].first) }, small = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip(str(labels[4].second), false, { onPick(labels[4].first) }, small = true)
            Chip(str(labels[5].second), false, { onPick(labels[5].first) }, small = true)
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onReset)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("↺ " + str(R.string.reset), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(pal.cardDeep)
            .border(1.dp, pal.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = pal.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StepperRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val pal = LocalPalette.current
    CardBox {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = pal.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            StepButton("−", onMinus)
            Text(value, color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.width(64.dp))
            StepButton("+", onPlus)
        }
    }
}

@Composable
private fun AdviceCard(
    state: AdviceState,
    result: AdviceResult,
    units: Units,
    whyOpen: Boolean,
    onToggleWhy: () -> Unit,
    note: String,
    onNote: (String) -> Unit,
    onSave: () -> Unit
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
    ) {
        // Header band
        Column(
            Modifier
                .fillMaxWidth()
                .background(pal.primary)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = Core.dispDist(state.pinYd, units) + "  ·  " +
                    (if (result.club.isNotEmpty()) result.club else "—") + "  ·  " + aimShort(result.aimYd, units),
                color = pal.gold,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = (if (result.club.isNotEmpty()) result.club else "—") + " · " + clubNoteLabel(result.clubNote, result.clubDeltaYd, units),
                color = pal.onPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 27.sp
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (result.club.isNotEmpty()) {
                    str(
                        R.string.club_desc, result.club,
                        Core.dispDist(result.clubCarryYd, units), Core.dispDist(result.playsLikeYd, units)
                    )
                } else str(R.string.club_none),
                color = pal.onPrimary.copy(alpha = 0.85f),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    str(R.string.card_plays_like, Core.dispDist(result.playsLikeYd, units)),
                    color = pal.primary, fontSize = 18.sp, fontWeight = FontWeight.Black
                )
                Spacer(Modifier.weight(1f))
                Text(
                    aimFull(result.aimYd, units),
                    color = pal.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pal.primarySoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            HairLine()
            AdviceItemRow(0, str(R.string.sec_target), landingLabel(result.landingOffsetYd, units))
            AdviceItemRow(3, str(R.string.sec_ball), ballPosLabel(result.ballPos))
            AdviceItemRow(2, str(R.string.sec_thought), thoughtLabel(result.thought, result.thoughtSide))

            // Biggest miss highlight
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.primarySoft)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text("⚠ " + str(R.string.sec_miss), color = pal.danger, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(2.dp))
                Text(missLabel(result.miss), color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)
            }

            // Note + Save
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = onNote,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                placeholder = { Text(str(R.string.note_hint), fontSize = 12.sp, color = pal.muted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
                    focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border,
                    cursorColor = pal.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.primary, contentColor = pal.onPrimary)
            ) {
                Text(str(R.string.save_shot), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            // Why this calculation?
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleWhy)
                    .padding(vertical = 9.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(str(R.string.why_title), color = pal.primary, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text(if (whyOpen) "▾ " + str(R.string.why_hide) else "▸", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (whyOpen) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.cardDeep)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    for (line in result.breakdown) {
                        BreakdownRow(line, state, units)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdviceItemRow(icon: Int, label: String, value: String) {
    val pal = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Glyph(icon, pal.primary, Modifier.width(18.dp).height(18.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(value, color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun BreakdownRow(line: BreakLine, state: AdviceState, units: Units) {
    val pal = LocalPalette.current
    val label: String
    val value: String
    val bold = line.key == BreakKey.PLAYS || line.key == BreakKey.PIN || line.key == BreakKey.AIM_TOTAL
    when (line.key) {
        BreakKey.PIN -> { label = str(R.string.bk_pin); value = Core.dispDist(line.valueYd, units) }
        BreakKey.SLOPE -> {
            label = str(R.string.bk_slope, slopeDirLabel(state.slopeDir) + " · " + sevLabel(state.slopeSev))
            value = Core.signedWithUnit(line.valueYd, units)
        }
        BreakKey.WIND -> {
            label = str(R.string.bk_wind, windDirLabel(state.windDir) + " " + windSpeedLabel(Core.windSpeedMph(state.windSpeed)))
            value = Core.signedWithUnit(line.valueYd, units)
        }
        BreakKey.SURFACE -> { label = str(R.string.bk_surface, surfaceLabel(state.surface)); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.ELEVATION -> { label = str(R.string.bk_elev, state.elevationFt.toString()); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.TEMP -> { label = str(R.string.bk_temp, state.tempF.toString()); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.HAZARD -> { label = str(R.string.bk_hazard, hazardLabel(state.hazard)); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.PLAYS -> { label = str(R.string.bk_plays); value = Core.dispDist(line.valueYd, units) }
        BreakKey.AIM_WIND -> { label = str(R.string.bk_aim_wind); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.AIM_SIDEHILL -> { label = str(R.string.bk_aim_sidehill); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.AIM_PIN -> { label = str(R.string.bk_aim_pin); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.AIM_HAZARD -> { label = str(R.string.bk_aim_hazard); value = Core.signedWithUnit(line.valueYd, units) }
        BreakKey.AIM_TOTAL -> { label = str(R.string.bk_aim_total); value = aimShort(line.valueYd, units) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = if (bold) pal.ink else pal.muted, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Text(value, color = if (bold) pal.primary else pal.ink, fontSize = 12.5.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.SemiBold)
    }
}
