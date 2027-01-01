package com.hosungna.golftips

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

@Composable
@ReadOnlyComposable
fun slopeDirLabel(d: SlopeDir): String = when (d) {
    SlopeDir.LEVEL -> str(R.string.slope_level)
    SlopeDir.UP -> str(R.string.slope_up)
    SlopeDir.DOWN -> str(R.string.slope_down)
}

@Composable
@ReadOnlyComposable
fun sevLabel(s: Severity): String = when (s) {
    Severity.LIGHT -> str(R.string.sev_light)
    Severity.MEDIUM -> str(R.string.sev_medium)
    Severity.HEAVY -> str(R.string.sev_heavy)
}

@Composable
@ReadOnlyComposable
fun surfaceLabel(s: Surface): String = when (s) {
    Surface.FAIRWAY -> str(R.string.surf_fairway)
    Surface.ROUGH -> str(R.string.surf_rough)
    Surface.DEEP_ROUGH -> str(R.string.surf_deep)
    Surface.BUNKER -> str(R.string.surf_bunker)
    Surface.HARDPAN -> str(R.string.surf_hardpan)
}

@Composable
@ReadOnlyComposable
fun sideHillLabel(s: SideHill): String = when (s) {
    SideHill.FLAT -> str(R.string.side_flat)
    SideHill.ABOVE -> str(R.string.side_above)
    SideHill.BELOW -> str(R.string.side_below)
}

@Composable
@ReadOnlyComposable
fun pinDepthLabel(d: PinDepth): String = when (d) {
    PinDepth.FRONT -> str(R.string.pin_front)
    PinDepth.MID -> str(R.string.pin_mid)
    PinDepth.BACK -> str(R.string.pin_back)
}

@Composable
@ReadOnlyComposable
fun pinSideLabel(s: PinSide): String = when (s) {
    PinSide.CENTER -> str(R.string.pin_center)
    PinSide.LEFT -> str(R.string.pin_left)
    PinSide.RIGHT -> str(R.string.pin_right)
}

@Composable
@ReadOnlyComposable
fun windDirLabel(d: WindDir): String = when (d) {
    WindDir.CALM -> str(R.string.wind_calm)
    WindDir.HEAD -> str(R.string.wind_head)
    WindDir.TAIL -> str(R.string.wind_tail)
    WindDir.FROM_LEFT -> str(R.string.wind_from_left)
    WindDir.FROM_RIGHT -> str(R.string.wind_from_right)
}

@Composable
@ReadOnlyComposable
fun windSpeedLabel(mph: Int): String = when {
    mph <= 5 -> str(R.string.wind_5)
    mph <= 10 -> str(R.string.wind_10)
    else -> str(R.string.wind_15)
}

@Composable
@ReadOnlyComposable
fun hazardLabel(h: Hazard): String = when (h) {
    Hazard.NONE -> str(R.string.hazard_none)
    Hazard.FRONT -> str(R.string.hazard_front)
    Hazard.LEFT -> str(R.string.hazard_left)
    Hazard.RIGHT -> str(R.string.hazard_right)
    Hazard.LONG -> str(R.string.hazard_long)
}

@Composable
@ReadOnlyComposable
fun ballPosLabel(b: BallPos): String = when (b) {
    BallPos.CENTER -> str(R.string.ball_center)
    BallPos.FORWARD -> str(R.string.ball_forward)
    BallPos.BACK -> str(R.string.ball_back)
    BallPos.CHOKE_TALL -> str(R.string.ball_choke_tall)
    BallPos.BEND_KNEE -> str(R.string.ball_bend_knee)
    BallPos.BUNKER -> str(R.string.ball_bunker)
    BallPos.ROUGH_BACK -> str(R.string.ball_rough_back)
    BallPos.DEEP_BACK -> str(R.string.ball_deep_back)
    BallPos.HARDPAN_BACK -> str(R.string.ball_hardpan_back)
}

@Composable
@ReadOnlyComposable
fun thoughtLabel(t: ThoughtKey, side: Int): String = when (t) {
    ThoughtKey.DEFAULT -> str(R.string.thought_default)
    ThoughtKey.UPHILL -> str(R.string.thought_uphill)
    ThoughtKey.DOWNHILL -> str(R.string.thought_downhill)
    ThoughtKey.ABOVE -> str(R.string.thought_above)
    ThoughtKey.BELOW -> str(R.string.thought_below)
    ThoughtKey.HEAD -> str(R.string.thought_head)
    ThoughtKey.TAIL -> str(R.string.thought_tail)
    ThoughtKey.CROSS -> if (side >= 0) str(R.string.thought_cross_right) else str(R.string.thought_cross_left)
    ThoughtKey.BUNKER -> str(R.string.thought_bunker)
    ThoughtKey.DEEP -> str(R.string.thought_deep)
    ThoughtKey.ROUGH -> str(R.string.thought_rough)
    ThoughtKey.HARDPAN -> str(R.string.thought_hardpan)
    ThoughtKey.HAZARD_FRONT -> str(R.string.thought_hazard_front)
}

@Composable
@ReadOnlyComposable
fun missLabel(m: MissKey): String = when (m) {
    MissKey.DEFAULT -> str(R.string.miss_default)
    MissKey.SHORT -> str(R.string.miss_short)
    MissKey.LONG -> str(R.string.miss_long)
    MissKey.LEFT -> str(R.string.miss_left)
    MissKey.RIGHT -> str(R.string.miss_right)
    MissKey.FRONT_HAZARD -> str(R.string.miss_front_hazard)
    MissKey.LONG_HAZARD -> str(R.string.miss_long_hazard)
    MissKey.LEFT_HAZARD -> str(R.string.miss_left_hazard)
    MissKey.RIGHT_HAZARD -> str(R.string.miss_right_hazard)
    MissKey.THIN -> str(R.string.miss_thin)
    MissKey.FAT -> str(R.string.miss_fat)
    MissKey.WIND_SHORT -> str(R.string.miss_wind_short)
    MissKey.WIND_LONG -> str(R.string.miss_wind_long)
}

@Composable
@ReadOnlyComposable
fun clubNoteLabel(note: ClubNote, deltaYd: Double, units: Units): String = when (note) {
    ClubNote.FULL -> str(R.string.club_full)
    ClubNote.SOFT -> str(R.string.club_soft, Core.dispDist(kotlin.math.abs(deltaYd), units))
    ClubNote.HALF -> str(R.string.club_half)
    ClubNote.HARD -> str(R.string.club_hard)
    ClubNote.NONE -> str(R.string.club_none)
}

/** "L 3yd" / "R 2m" / "at the pin". */
@Composable
@ReadOnlyComposable
fun aimShort(aimYd: Double, units: Units): String {
    val mag = Core.dispAbs(aimYd, units)
    if (mag < 1) return str(R.string.aim_at_val)
    val v = mag.toString() + Core.unitLabel(units)
    return if (aimYd < 0) str(R.string.aim_left_val, v) else str(R.string.aim_right_val, v)
}

/** "Aim L 3yd" / "Aim R 2m" / "At the pin". */
@Composable
@ReadOnlyComposable
fun aimFull(aimYd: Double, units: Units): String {
    val mag = Core.dispAbs(aimYd, units)
    if (mag < 1) return str(R.string.aim_pin)
    val v = mag.toString() + Core.unitLabel(units)
    return if (aimYd < 0) str(R.string.aim_left, v) else str(R.string.aim_right, v)
}

@Composable
@ReadOnlyComposable
fun landingLabel(offsetYd: Double, units: Units): String {
    val mag = Core.dispAbs(offsetYd, units)
    if (mag < 1) return str(R.string.land_at)
    val v = mag.toString() + Core.unitLabel(units)
    return if (offsetYd < 0) str(R.string.land_short, v) else str(R.string.land_long, v)
}

@Composable
@ReadOnlyComposable
fun catLabel(cat: String): String = when (cat) {
    "driving" -> str(R.string.tip_cat_driving)
    "irons" -> str(R.string.tip_cat_irons)
    "wedges" -> str(R.string.tip_cat_wedges)
    "sand" -> str(R.string.tip_cat_sand)
    "putting" -> str(R.string.tip_cat_putting)
    "course" -> str(R.string.tip_cat_course)
    else -> str(R.string.tip_cat_all)
}
