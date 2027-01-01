package com.hosungna.golftips

import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import java.util.Locale

/**
 * ShotRead pure logic — advice engine (lie / slope / wind / surface / elevation / temperature /
 * hazard / My Bag), PinRange flagstick distance math, chipping trajectory math and putting
 * break / lag math.
 *
 * Pure Kotlin only (no android.* / org.json) so it runs in the JVM unit-test harness
 * (tools/Harness.kt). Mirrored 1:1 in tools/logic_test.py (Python) and GolfTips/Core.swift (iOS).
 * Keep all three in sync.
 */

enum class Lang { EN, KO }
enum class Units { YD, M }
enum class Hand { RIGHT, LEFT }
enum class SlopeDir { LEVEL, UP, DOWN }
enum class Severity { LIGHT, MEDIUM, HEAVY }
enum class SideHill { FLAT, ABOVE, BELOW }
enum class Surface { FAIRWAY, ROUGH, DEEP_ROUGH, BUNKER, HARDPAN }
enum class PinDepth { FRONT, MID, BACK }
enum class PinSide { CENTER, LEFT, RIGHT }
enum class WindDir { CALM, HEAD, TAIL, FROM_LEFT, FROM_RIGHT }
enum class Hazard { NONE, FRONT, LEFT, RIGHT, LONG }
enum class ClubNote { FULL, SOFT, HALF, HARD, NONE }
enum class BallPos { CENTER, FORWARD, BACK, CHOKE_TALL, BEND_KNEE, BUNKER, ROUGH_BACK, DEEP_BACK, HARDPAN_BACK }
enum class ThoughtKey { DEFAULT, UPHILL, DOWNHILL, ABOVE, BELOW, HEAD, TAIL, CROSS, BUNKER, DEEP, ROUGH, HARDPAN, HAZARD_FRONT }
enum class MissKey { DEFAULT, SHORT, LONG, LEFT, RIGHT, FRONT_HAZARD, LONG_HAZARD, LEFT_HAZARD, RIGHT_HAZARD, THIN, FAT, WIND_SHORT, WIND_LONG }
enum class BreakKey { PIN, SLOPE, WIND, SURFACE, ELEVATION, TEMP, HAZARD, PLAYS, AIM_WIND, AIM_SIDEHILL, AIM_PIN, AIM_HAZARD, AIM_TOTAL }
enum class PuttBreak { STRAIGHT, LEFT, RIGHT }
enum class Pace { FIRM, NORMAL, DIE }

/** One club in My Bag. Carry distance is stored in yards (canonical). */
data class BagClub(val code: String, val carryYd: Double, val active: Boolean = true)

/** Everything selected on the Advice tab. */
data class AdviceState(
    val pinYd: Double = 150.0,
    val slopeDir: SlopeDir = SlopeDir.LEVEL,
    val slopeSev: Severity = Severity.MEDIUM,
    val sideHill: SideHill = SideHill.FLAT,
    val sideSev: Severity = Severity.LIGHT,
    val surface: Surface = Surface.FAIRWAY,
    val pinDepth: PinDepth = PinDepth.MID,
    val pinSide: PinSide = PinSide.CENTER,
    val windDir: WindDir = WindDir.CALM,
    val windSpeed: Int = 10,
    val hazard: Hazard = Hazard.NONE,
    val elevTempOn: Boolean = false,
    val elevationFt: Int = 1500,
    val tempF: Int = 70,
    val hand: Hand = Hand.RIGHT
)

data class BreakLine(val key: BreakKey, val valueYd: Double)

data class AdviceResult(
    val pinYd: Double,
    val playsLikeYd: Double,
    val slopeAdjYd: Double,
    val windAdjYd: Double,
    val surfaceAdjYd: Double,
    val elevAdjYd: Double,
    val tempAdjYd: Double,
    val hazardAdjYd: Double,
    val totalAdjYd: Double,
    val club: String,
    val clubCarryYd: Double,
    val clubNote: ClubNote,
    val clubDeltaYd: Double,
    val aimYd: Double,
    val aimWindYd: Double,
    val aimSideHillYd: Double,
    val aimPinSideYd: Double,
    val aimHazardYd: Double,
    val landingOffsetYd: Double,
    val ballPos: BallPos,
    val thought: ThoughtKey,
    val thoughtSide: Int,
    val miss: MissKey,
    val breakdown: List<BreakLine>
)

/** A saved shot note (Advice tab → Saved tab). */
data class SavedShot(
    val id: String,
    val createdAt: Long,
    val state: AdviceState,
    val note: String,
    val playsLikeYd: Double,
    val club: String,
    val aimYd: Double
)

data class AppSettings(
    val lang: Lang,
    val units: Units,
    val sunlight: Boolean,
    val hand: Hand,
    val bag: List<BagClub>,
    val favTipIds: List<String>,
    val tipNotes: Map<String, String>,
    val savedShots: List<SavedShot>,
    val calibration: Map<String, Double>
)

object Core {

    // ── Constant tables ──────────────────────────────────────────────────────

    const val YARDS_PER_METER = 1.0936133
    const val METERS_PER_YARD = 0.9144

    /** Slope severity → degrees. */
    const val SLOPE_LIGHT_DEG = 3.0
    const val SLOPE_MEDIUM_DEG = 6.0
    const val SLOPE_HEAVY_DEG = 10.0

    /** Plays-like slope factors (same model as PinRange): uphill ×1.0, downhill ×0.7 of Δh. */
    const val UPHILL_FACTOR = 1.0
    const val DOWNHILL_FACTOR = 0.7

    /** Wind: headwind +0.65% per mph, tailwind −0.40% per mph of the pin distance. */
    const val WIND_HEAD_PER_MPH = 0.0065
    const val WIND_TAIL_PER_MPH = 0.0040

    /** Crosswind aim shift: 0.45% of the pin distance per mph. */
    const val CROSSWIND_AIM_PER_MPH = 0.0045

    /** Sidehill aim magnitudes (yd) for LIGHT / MEDIUM / HEAVY (RH: above feet → aim right). */
    const val SIDEHILL_LIGHT_YD = 2.5
    const val SIDEHILL_MEDIUM_YD = 5.0
    const val SIDEHILL_HEAVY_YD = 7.5

    /** Pin side aim shift (yd) and hazard keep-away aim shift (yd). */
    const val PIN_SIDE_YD = 3.0
    const val HAZARD_AIM_YD = 4.0

    /** Front hazard: take 3 yd more (carry it); long hazard: 3 yd less. */
    const val HAZARD_FRONT_YD = 3.0
    const val HAZARD_LONG_YD = -3.0

    /** Landing target offsets relative to the pin (yd, − = short). */
    const val LAND_FRONT_YD = -2.0
    const val LAND_BACK_YD = 2.0

    /** Elevation: −1% per 1,000 ft (thinner air → flies farther). */
    const val ELEV_PER_1000FT = 0.01
    /** Temperature: +1% per 10°F below 70°F (colder air → needs more club). */
    const val TEMP_PER_10F = 0.01
    const val TEMP_REF_F = 70

    /** Club note thresholds. */
    const val CLUB_FULL_TOL_YD = 3.0
    const val CLUB_SOFT_RATIO = 0.75

    const val MIN_PIN_YD = 10.0
    const val MAX_PIN_YD = 400.0
    const val MIN_ELEV_FT = 0
    const val MAX_ELEV_FT = 10000
    const val MIN_TEMP_F = 20
    const val MAX_TEMP_F = 120

    /** Default 14-club bag (Driver → Lob Wedge), carry yards. */
    val DEFAULT_BAG: List<BagClub> = listOf(
        BagClub("D", 240.0), BagClub("3W", 215.0), BagClub("5W", 200.0), BagClub("3i", 185.0),
        BagClub("4i", 175.0), BagClub("5i", 165.0), BagClub("6i", 158.0), BagClub("7i", 150.0),
        BagClub("8i", 140.0), BagClub("9i", 130.0), BagClub("PW", 120.0), BagClub("GW", 105.0),
        BagClub("SW", 90.0), BagClub("LW", 70.0)
    )
    const val MAX_BAG_DISTANCE = 400.0

    val PRESET_IDS: List<String> = listOf(
        "green_rough", "below_front", "bunker20", "back_down", "uphill_head", "front_hazard"
    )

    // ── Units & formatting ──────────────────────────────────────────────────

    fun ydToM(y: Double): Double = y * METERS_PER_YARD
    fun mToYd(m: Double): Double = m / METERS_PER_YARD
    fun mToFt(m: Double): Double = m * 3.2808399
    fun ftToM(ft: Double): Double = ft / 3.2808399

    fun roundInt(x: Double): Int = Math.round(x).toInt()

    fun roundTo(x: Double, decimals: Int): Double {
        var f = 1.0
        repeat(decimals) { f *= 10.0 }
        return Math.round(x * f) / f
    }

    /** Signed rounded value in the display unit (+ adds an explicit plus sign). */
    fun signed(yards: Double, units: Units): String {
        val v = if (units == Units.YD) yards else ydToM(yards)
        val r = roundInt(v)
        return if (r > 0) "+$r" else if (r < 0) "$r" else "0"
    }

    /** Absolute value in display units rounded to whole numbers. */
    fun dispAbs(yards: Double, units: Units): Int = roundInt(abs(if (units == Units.YD) yards else ydToM(yards)))

    /** Plain string, no sign, in the display unit (yards or metres). */
    fun dispStr(yards: Double, units: Units): String = dispAbs(yards, units).toString()

    /** "150yd" / "137m". */
    fun dispDist(yards: Double, units: Units): String = dispAbs(yards, units).toString() + unitLabel(units)

    fun unitLabel(units: Units): String = if (units == Units.YD) "yd" else "m"

    /** Signed breakdown value with unit: "+9 yd" / "−6 m". */
    fun signedWithUnit(yards: Double, units: Units): String = signed(yards, units) + " " + unitLabel(units)

    // ── Advice engine ────────────────────────────────────────────────────────

    fun slopeDegrees(sev: Severity): Double = when (sev) {
        Severity.LIGHT -> SLOPE_LIGHT_DEG
        Severity.MEDIUM -> SLOPE_MEDIUM_DEG
        Severity.HEAVY -> SLOPE_HEAVY_DEG
    }

    /** Slope-only plays-like adjustment (yd) relative to the flat pin distance. */
    fun slopeAdjYd(pinYd: Double, dir: SlopeDir, sev: Severity): Double {
        if (dir == SlopeDir.LEVEL || pinYd <= 0.0) return 0.0
        val th = Math.toRadians(slopeDegrees(sev))
        val h = pinYd * cos(th)
        val dh = pinYd * sin(th)
        val plays = if (dir == SlopeDir.UP) h + dh * UPHILL_FACTOR else h - dh * DOWNHILL_FACTOR
        return plays - pinYd
    }

    fun windSpeedMph(speed: Int): Int = when {
        speed <= 5 -> 5
        speed <= 10 -> 10
        else -> 15
    }

    fun windAdjYd(pinYd: Double, dir: WindDir, mph: Int): Double = when (dir) {
        WindDir.HEAD -> WIND_HEAD_PER_MPH * mph * pinYd
        WindDir.TAIL -> -WIND_TAIL_PER_MPH * mph * pinYd
        else -> 0.0
    }

    fun surfaceFactor(s: Surface): Double = when (s) {
        Surface.FAIRWAY -> 0.0
        Surface.ROUGH -> 0.04
        Surface.DEEP_ROUGH -> 0.10
        Surface.BUNKER -> 0.15
        Surface.HARDPAN -> -0.04
    }

    fun elevAdjYd(pinYd: Double, on: Boolean, elevationFt: Int): Double {
        if (!on) return 0.0
        val ft = min(max(elevationFt, MIN_ELEV_FT), MAX_ELEV_FT)
        return -ELEV_PER_1000FT * (ft / 1000.0) * pinYd
    }

    fun tempAdjYd(pinYd: Double, on: Boolean, tempF: Int): Double {
        if (!on) return 0.0
        val tf = min(max(tempF, MIN_TEMP_F), MAX_TEMP_F)
        return TEMP_PER_10F * ((TEMP_REF_F - tf) / 10.0) * pinYd
    }

    fun hazardAdjYd(h: Hazard): Double = when (h) {
        Hazard.FRONT -> HAZARD_FRONT_YD
        Hazard.LONG -> HAZARD_LONG_YD
        else -> 0.0
    }

    fun sidehillMagYd(sev: Severity): Double = when (sev) {
        Severity.LIGHT -> SIDEHILL_LIGHT_YD
        Severity.MEDIUM -> SIDEHILL_MEDIUM_YD
        Severity.HEAVY -> SIDEHILL_HEAVY_YD
    }

    /** Signed aim shift (yd): negative = left, positive = right. */
    fun aimWindYd(pinYd: Double, dir: WindDir, mph: Int): Double = when (dir) {
        WindDir.FROM_LEFT -> -CROSSWIND_AIM_PER_MPH * mph * pinYd
        WindDir.FROM_RIGHT -> CROSSWIND_AIM_PER_MPH * mph * pinYd
        else -> 0.0
    }

    /** Sidehill aim (yd). RH: ball above feet flies left → aim right (+); below feet → aim left (−). LH mirrors. */
    fun aimSideHillYd(sideHill: SideHill, sev: Severity, hand: Hand): Double {
        if (sideHill == SideHill.FLAT) return 0.0
        val mag = sidehillMagYd(sev)
        val rh = if (sideHill == SideHill.ABOVE) mag else -mag
        return if (hand == Hand.RIGHT) rh else -rh
    }

    fun aimPinSideYd(side: PinSide): Double = when (side) {
        PinSide.LEFT -> -PIN_SIDE_YD
        PinSide.RIGHT -> PIN_SIDE_YD
        else -> 0.0
    }

    fun aimHazardYd(h: Hazard): Double = when (h) {
        Hazard.LEFT -> HAZARD_AIM_YD
        Hazard.RIGHT -> -HAZARD_AIM_YD
        else -> 0.0
    }

    /** Landing target offset relative to the pin (yd, − = short). */
    fun landingOffsetYd(pinDepth: PinDepth, hazard: Hazard): Double {
        val depth = when (pinDepth) {
            PinDepth.FRONT -> LAND_FRONT_YD
            PinDepth.MID -> 0.0
            PinDepth.BACK -> LAND_BACK_YD
        }
        val haz = when (hazard) {
            Hazard.FRONT -> 2.0
            Hazard.LONG -> -2.0
            else -> 0.0
        }
        return depth + haz
    }

    /** Nearest active club to [playsLikeYd]; tie → the longer club. Null when no active clubs. */
    fun recommendClub(playsLikeYd: Double, bag: List<BagClub>): BagClub? {
        val active = bag.filter { it.active && it.carryYd > 0.0 }
        if (active.isEmpty() || playsLikeYd <= 0.0) return null
        return active.minWithOrNull(compareBy({ abs(it.carryYd - playsLikeYd) }, { -it.carryYd }))
    }

    fun clubNoteFor(playsLikeYd: Double, carryYd: Double): ClubNote {
        if (carryYd <= 0.0 || playsLikeYd <= 0.0) return ClubNote.NONE
        val delta = carryYd - playsLikeYd
        return when {
            abs(delta) <= CLUB_FULL_TOL_YD -> ClubNote.FULL
            delta > CLUB_FULL_TOL_YD && playsLikeYd / carryYd >= CLUB_SOFT_RATIO -> ClubNote.SOFT
            delta > CLUB_FULL_TOL_YD -> ClubNote.HALF
            else -> ClubNote.HARD
        }
    }

    fun advice(state: AdviceState, bag: List<BagClub>): AdviceResult {
        val pin = min(max(state.pinYd, MIN_PIN_YD), MAX_PIN_YD)
        val mph = windSpeedMph(state.windSpeed)
        val slopeAdj = slopeAdjYd(pin, state.slopeDir, state.slopeSev)
        val windAdj = windAdjYd(pin, state.windDir, mph)
        val surfAdj = surfaceFactor(state.surface) * pin
        val elevAdj = elevAdjYd(pin, state.elevTempOn, state.elevationFt)
        val tempAdj = tempAdjYd(pin, state.elevTempOn, state.tempF)
        val hazAdj = hazardAdjYd(state.hazard)
        val plays = max(1.0, pin + slopeAdj + windAdj + surfAdj + elevAdj + tempAdj + hazAdj)

        val club = recommendClub(plays, bag)
        val clubCode = club?.code ?: ""
        val carry = club?.carryYd ?: 0.0
        val note = if (club == null) ClubNote.NONE else clubNoteFor(plays, carry)

        val aimWind = aimWindYd(pin, state.windDir, mph)
        val aimSide = aimSideHillYd(state.sideHill, state.sideSev, state.hand)
        val aimPin = aimPinSideYd(state.pinSide)
        val aimHaz = aimHazardYd(state.hazard)
        val aim = aimWind + aimSide + aimPin + aimHaz

        val land = landingOffsetYd(state.pinDepth, state.hazard)

        val ball = when {
            state.surface == Surface.BUNKER -> BallPos.BUNKER
            state.surface == Surface.DEEP_ROUGH -> BallPos.DEEP_BACK
            state.surface == Surface.ROUGH -> BallPos.ROUGH_BACK
            state.surface == Surface.HARDPAN -> BallPos.HARDPAN_BACK
            state.sideHill == SideHill.ABOVE -> BallPos.CHOKE_TALL
            state.sideHill == SideHill.BELOW -> BallPos.BEND_KNEE
            state.slopeDir == SlopeDir.UP -> BallPos.FORWARD
            state.slopeDir == SlopeDir.DOWN -> BallPos.BACK
            else -> BallPos.CENTER
        }

        val cross = state.windDir == WindDir.FROM_LEFT || state.windDir == WindDir.FROM_RIGHT
        val thought = when {
            state.hazard == Hazard.FRONT -> ThoughtKey.HAZARD_FRONT
            state.surface == Surface.BUNKER -> ThoughtKey.BUNKER
            state.surface == Surface.DEEP_ROUGH -> ThoughtKey.DEEP
            state.surface == Surface.HARDPAN -> ThoughtKey.HARDPAN
            cross -> ThoughtKey.CROSS
            state.windDir == WindDir.HEAD -> ThoughtKey.HEAD
            state.windDir == WindDir.TAIL -> ThoughtKey.TAIL
            state.slopeDir == SlopeDir.UP -> ThoughtKey.UPHILL
            state.slopeDir == SlopeDir.DOWN -> ThoughtKey.DOWNHILL
            state.sideHill == SideHill.ABOVE -> ThoughtKey.ABOVE
            state.sideHill == SideHill.BELOW -> ThoughtKey.BELOW
            state.surface == Surface.ROUGH -> ThoughtKey.ROUGH
            else -> ThoughtKey.DEFAULT
        }
        // For a crosswind thought: +1 = start the ball right of the pin (wind from the left).
        val thoughtSide = if (state.windDir == WindDir.FROM_LEFT) 1 else if (state.windDir == WindDir.FROM_RIGHT) -1 else 0

        val miss = when {
            state.hazard == Hazard.FRONT -> MissKey.FRONT_HAZARD
            state.hazard == Hazard.LONG -> MissKey.LONG_HAZARD
            state.hazard == Hazard.LEFT -> MissKey.LEFT_HAZARD
            state.hazard == Hazard.RIGHT -> MissKey.RIGHT_HAZARD
            state.surface == Surface.BUNKER -> MissKey.THIN
            state.surface == Surface.DEEP_ROUGH -> MissKey.FAT
            cross -> if (state.windDir == WindDir.FROM_LEFT) MissKey.RIGHT else MissKey.LEFT
            state.windDir == WindDir.HEAD -> MissKey.WIND_SHORT
            state.windDir == WindDir.TAIL -> MissKey.WIND_LONG
            state.slopeDir == SlopeDir.DOWN -> MissKey.LONG
            state.slopeDir == SlopeDir.UP -> MissKey.SHORT
            else -> MissKey.DEFAULT
        }

        val lines = mutableListOf<BreakLine>()
        lines.add(BreakLine(BreakKey.PIN, pin))
        if (abs(slopeAdj) >= 0.05) lines.add(BreakLine(BreakKey.SLOPE, slopeAdj))
        if (abs(windAdj) >= 0.05) lines.add(BreakLine(BreakKey.WIND, windAdj))
        if (abs(surfAdj) >= 0.05) lines.add(BreakLine(BreakKey.SURFACE, surfAdj))
        if (abs(elevAdj) >= 0.05) lines.add(BreakLine(BreakKey.ELEVATION, elevAdj))
        if (abs(tempAdj) >= 0.05) lines.add(BreakLine(BreakKey.TEMP, tempAdj))
        if (abs(hazAdj) >= 0.05) lines.add(BreakLine(BreakKey.HAZARD, hazAdj))
        lines.add(BreakLine(BreakKey.PLAYS, plays))
        if (abs(aimWind) >= 0.05) lines.add(BreakLine(BreakKey.AIM_WIND, aimWind))
        if (abs(aimSide) >= 0.05) lines.add(BreakLine(BreakKey.AIM_SIDEHILL, aimSide))
        if (abs(aimPin) >= 0.05) lines.add(BreakLine(BreakKey.AIM_PIN, aimPin))
        if (abs(aimHaz) >= 0.05) lines.add(BreakLine(BreakKey.AIM_HAZARD, aimHaz))
        if (abs(aim) >= 0.05) lines.add(BreakLine(BreakKey.AIM_TOTAL, aim))

        return AdviceResult(
            pinYd = pin,
            playsLikeYd = plays,
            slopeAdjYd = slopeAdj,
            windAdjYd = windAdj,
            surfaceAdjYd = surfAdj,
            elevAdjYd = elevAdj,
            tempAdjYd = tempAdj,
            hazardAdjYd = hazAdj,
            totalAdjYd = plays - pin,
            club = clubCode,
            clubCarryYd = carry,
            clubNote = note,
            clubDeltaYd = carry - plays,
            aimYd = aim,
            aimWindYd = aimWind,
            aimSideHillYd = aimSide,
            aimPinSideYd = aimPin,
            aimHazardYd = aimHaz,
            landingOffsetYd = land,
            ballPos = ball,
            thought = thought,
            thoughtSide = thoughtSide,
            miss = miss,
            breakdown = lines
        )
    }

    /** Applies one of the six Quick Pick presets, keeping units/hand/elevation-temp preferences. */
    fun applyPreset(state: AdviceState, presetId: String): AdviceState {
        val base = state.copy(
            slopeDir = SlopeDir.LEVEL, slopeSev = Severity.MEDIUM,
            sideHill = SideHill.FLAT, sideSev = Severity.LIGHT,
            surface = Surface.FAIRWAY,
            pinDepth = PinDepth.MID, pinSide = PinSide.CENTER,
            windDir = WindDir.CALM, windSpeed = 10,
            hazard = Hazard.NONE
        )
        return when (presetId) {
            "green_rough" -> base.copy(pinYd = 30.0, surface = Surface.ROUGH)
            "below_front" -> base.copy(
                pinYd = 140.0, sideHill = SideHill.BELOW, sideSev = Severity.MEDIUM,
                pinDepth = PinDepth.FRONT
            )
            "bunker20" -> base.copy(pinYd = 20.0, surface = Surface.BUNKER)
            "back_down" -> base.copy(
                pinYd = 165.0, pinDepth = PinDepth.BACK,
                slopeDir = SlopeDir.DOWN, slopeSev = Severity.MEDIUM
            )
            "uphill_head" -> base.copy(
                pinYd = 155.0, slopeDir = SlopeDir.UP, slopeSev = Severity.MEDIUM,
                windDir = WindDir.HEAD, windSpeed = 10
            )
            "front_hazard" -> base.copy(
                pinYd = 145.0, pinDepth = PinDepth.FRONT, hazard = Hazard.FRONT
            )
            else -> base
        }
    }

    /** Default Advice state. */
    fun defaultAdvice(hand: Hand): AdviceState = AdviceState(hand = hand)

    // ── PinRange distance math (flagstick photo) ─────────────────────────────

    const val DEFAULT_FLAG_HEIGHT_M = 2.1336
    const val DEFAULT_LONG_VFOV_DEG = 70.0
    const val FOCAL35_HALF_LONG_MM = 17.31
    const val ASPECT_SHORT_OVER_LONG = 0.75
    const val TAP_ERROR_PX = 1.0
    const val FOV_ERROR_BASE = 0.03
    const val FOV_ERROR_CALIBRATED = 0.015
    const val LONG_RANGE_YD = 120.0
    const val LONG_RANGE_EXTRA = 0.04
    const val MAX_SLOPE_DEG = 20.0
    const val MIN_MARKER_PX = 2.0
    const val MIN_CAL = 0.5
    const val MAX_CAL = 2.0

    /** Lens chips relative to the phone's main 1× camera. */
    val LENS_KEYS: List<String> = listOf("1x", "2x", "3x")
    val LENS_ZOOMS: List<Double> = listOf(1.0, 2.0, 3.0)

    fun vfovFromFocal35(focal35Mm: Double): Double {
        if (focal35Mm <= 0.0) return DEFAULT_LONG_VFOV_DEG
        return Math.toDegrees(2.0 * atan(FOCAL35_HALF_LONG_MM / focal35Mm))
    }

    fun vfovShortFromLong(longVfovDeg: Double): Double =
        Math.toDegrees(2.0 * atan(tan(Math.toRadians(longVfovDeg) / 2.0) * ASPECT_SHORT_OVER_LONG))

    fun verticalVfovForImage(longVfovDeg: Double, imageW: Int, imageH: Int): Double =
        if (imageH >= imageW) longVfovDeg else vfovShortFromLong(longVfovDeg)

    fun vfovForZoom(baseVfovDeg: Double, zoom: Double): Double {
        if (zoom <= 0.0) return baseVfovDeg
        return Math.toDegrees(2.0 * atan(tan(Math.toRadians(baseVfovDeg) / 2.0) / zoom))
    }

    fun focalPx(imageHeightPx: Int, vfovDeg: Double): Double =
        (imageHeightPx / 2.0) / tan(Math.toRadians(vfovDeg) / 2.0)

    fun rawDistanceM(markerPx: Double, imageHeightPx: Int, vfovDeg: Double, flagHeightM: Double): Double? {
        if (markerPx < MIN_MARKER_PX || imageHeightPx <= 0 || vfovDeg <= 0.0 || flagHeightM <= 0.0) return null
        return flagHeightM * focalPx(imageHeightPx, vfovDeg) / markerPx
    }

    fun clampCal(factor: Double): Double = min(max(factor, MIN_CAL), MAX_CAL)

    fun straightDistanceM(
        markerPx: Double, imageHeightPx: Int, vfovDeg: Double, flagHeightM: Double, calFactor: Double
    ): Double? {
        val raw = rawDistanceM(markerPx, imageHeightPx, vfovDeg, flagHeightM) ?: return null
        return raw * clampCal(calFactor)
    }

    /** (low, high) uncertainty range in metres around the calibrated straight distance. */
    fun uncertaintyRangeM(
        markerPx: Double, imageHeightPx: Int, vfovDeg: Double, flagHeightM: Double,
        calFactor: Double, calibrated: Boolean
    ): Pair<Double, Double>? {
        val mid = straightDistanceM(markerPx, imageHeightPx, vfovDeg, flagHeightM, calFactor) ?: return null
        val cal = clampCal(calFactor)
        val fovErr = if (calibrated) FOV_ERROR_CALIBRATED else FOV_ERROR_BASE
        val pClose = markerPx + 2.0 * TAP_ERROR_PX
        val pFar = max(MIN_MARKER_PX, markerPx - 2.0 * TAP_ERROR_PX)
        val dClose = flagHeightM * focalPx(imageHeightPx, vfovDeg * (1.0 + fovErr)) / pClose * cal
        val dFar = flagHeightM * focalPx(imageHeightPx, vfovDeg * (1.0 - fovErr)) / pFar * cal
        val dYards = mToYd(mid)
        val extra = max(0.0, dYards - LONG_RANGE_YD) / LONG_RANGE_YD * LONG_RANGE_EXTRA
        val low = min(dClose * (1.0 - extra), mid)
        val high = max(dFar * (1.0 + extra), mid)
        return Pair(low, high)
    }

    fun clampSlope(deg: Double): Double = min(max(deg, -MAX_SLOPE_DEG), MAX_SLOPE_DEG)

    /** Horizontal distance d·cosθ and signed elevation change d·sinθ (metres). */
    fun slopeComponents(distanceM: Double, slopeDeg: Double): Pair<Double, Double> {
        val th = Math.toRadians(clampSlope(slopeDeg))
        return Pair(distanceM * cos(th), distanceM * sin(th))
    }

    /** Simple golf Plays Like estimate for the Distance tab (same model as PinRange). */
    fun playsLikeM(distanceM: Double, slopeDeg: Double): Double {
        val (h, dh) = slopeComponents(distanceM, slopeDeg)
        val factor = if (dh >= 0.0) UPHILL_FACTOR else DOWNHILL_FACTOR
        return h + dh * factor
    }

    fun calibrationFactor(rawM: Double?, knownM: Double): Double? {
        if (rawM == null || rawM <= 0.0 || knownM <= 0.0) return null
        return clampCal(knownM / rawM)
    }

    /**
     * Distance tab → Advice tab. Sends the straight-line distance (pin yards) and maps the
     * measured slope onto the nearest Advice slope chip so the slope is never counted twice.
     */
    fun adviceFromDistance(base: AdviceState, straightM: Double, slopeDeg: Double, slopeOn: Boolean): AdviceState {
        val pinYd = roundTo(min(max(mToYd(straightM), MIN_PIN_YD), MAX_PIN_YD), 1)
        var st = base.copy(pinYd = pinYd, slopeDir = SlopeDir.LEVEL)
        if (slopeOn && abs(slopeDeg) >= 1.5) {
            val sev = when {
                abs(slopeDeg) < 4.5 -> Severity.LIGHT
                abs(slopeDeg) < 8.0 -> Severity.MEDIUM
                else -> Severity.HEAVY
            }
            st = st.copy(slopeDir = if (slopeDeg > 0.0) SlopeDir.UP else SlopeDir.DOWN, slopeSev = sev)
        }
        return st
    }

    /** Sample 140 yd scene: portrait image 1080×1440, lens 2× (vfov ≈ 38.59°), flagstick span px. */
    const val SAMPLE_IMAGE_W = 1080
    const val SAMPLE_IMAGE_H = 1440
    const val SAMPLE_LENS_INDEX = 1          // "2x"
    const val SAMPLE_TARGET_YD = 140.0

    /** Pixel span of the flagstick in the sample scene that yields 140 yd with the 2× chip. */
    fun sampleMarkerSpanPx(): Double {
        val vfov = vfovForZoom(DEFAULT_LONG_VFOV_DEG, LENS_ZOOMS[SAMPLE_LENS_INDEX])
        val fpx = focalPx(SAMPLE_IMAGE_H, vfov)
        return DEFAULT_FLAG_HEIGHT_M * fpx / ydToM(SAMPLE_TARGET_YD)
    }

    // ── Chipping animation math ──────────────────────────────────────────────

    fun chipCarryYd(totalYd: Double, carryPct: Int): Double = totalYd * carryPct / 100.0
    fun chipRollYd(totalYd: Double, carryPct: Int): Double = totalYd - chipCarryYd(totalYd, carryPct)

    /**
     * Ball position at normalized time t ∈ [0,1] after impact (t = 0.5 is the landing point).
     * Flight [0,0.5]: parabola peaking at totalYd·peakFrac. Roll [0.5,1]: ease-out with
     * decaying bounces. Returns (distance yd, height yd).
     */
    fun chipBallPos(totalYd: Double, carryPct: Int, peakFrac: Double, bounces: Int, t: Double): Pair<Double, Double> {
        val tt = min(max(t, 0.0), 1.0)
        val carry = chipCarryYd(totalYd, carryPct)
        val roll = totalYd - carry
        val peak = totalYd * peakFrac
        if (tt <= 0.5) {
            val u = tt / 0.5
            return Pair(carry * u, 4.0 * peak * u * (1.0 - u))
        }
        val v = (tt - 0.5) / 0.5
        val ease = 1.0 - (1.0 - v) * (1.0 - v)
        val x = carry + roll * ease
        val amp = peak * 0.18
        val b = max(1, bounces)
        val h = amp * abs(sin(Math.PI * v * b)) * (1.0 - v) * (1.0 - v)
        return Pair(x, h)
    }

    /** Checkpoint poses (animation progress 0..1) for the 5 steps. */
    val STEP_POSES: List<Double> = listOf(0.04, 0.24, 0.42, 0.60, 0.84)
    /** Impact happens at this fraction of the full cycle. */
    const val IMPACT_POSE = 0.42

    // ── Putting math ─────────────────────────────────────────────────────────

    const val PUTT_MIN_FT = 2.0
    const val PUTT_MAX_FT = 60.0
    const val STIMP_MIN = 7.0
    const val STIMP_MAX = 13.0

    fun paceFactor(p: Pace): Double = when (p) {
        Pace.FIRM -> 0.85
        Pace.NORMAL -> 1.0
        Pace.DIE -> 1.15
    }

    /**
     * Break in inches for a sidehill putt:
     *   length_ft × slope_% × 0.8 × (stimp / 10) × paceFactor
     * Clamped length 2–60 ft, slope 0–5 %, stimp 7–13.
     */
    fun puttingBreakIn(lengthFt: Double, slopePct: Double, stimp: Double, pace: Pace): Double {
        val len = min(max(lengthFt, PUTT_MIN_FT), PUTT_MAX_FT)
        val sl = min(max(slopePct, 0.0), 5.0)
        val st = min(max(stimp, STIMP_MIN), STIMP_MAX)
        return len * sl * 0.8 * (st / 10.0) * paceFactor(pace)
    }

    /** Lag-zone radius around the hole (ft): 1 ft for short putts, 2 ft mid, 3 ft for lags. */
    fun lagRadiusFt(lengthFt: Double): Double = when {
        lengthFt <= 10.0 -> 1.0
        lengthFt <= 20.0 -> 2.0
        else -> 3.0
    }

    /** Recommended leave distance past the hole (ft) — die it just past the cup. */
    fun lagPastFt(lengthFt: Double): Double = when {
        lengthFt <= 10.0 -> 0.5
        lengthFt <= 20.0 -> 1.0
        else -> 1.5
    }

    /** Break direction → which side to aim ("high side" = opposite the break), in inches. */
    fun puttingAimSide(brk: PuttBreak): Int = when (brk) {
        PuttBreak.LEFT -> 1    // ball breaks left → aim right
        PuttBreak.RIGHT -> -1  // ball breaks right → aim left
        PuttBreak.STRAIGHT -> 0
    }

    // ── Defaults ─────────────────────────────────────────────────────────────

    fun defaultSettings(lang: Lang): AppSettings = AppSettings(
        lang = lang,
        units = Units.YD,
        sunlight = false,
        hand = Hand.RIGHT,
        bag = DEFAULT_BAG,
        favTipIds = emptyList(),
        tipNotes = emptyMap(),
        savedShots = emptyList(),
        calibration = emptyMap()
    )

    fun formatStamp(ms: Long, lang: Lang): String {
        val pattern = if (lang == Lang.KO) "M월 d일 a h:mm" else "MMM d, h:mm a"
        val locale = if (lang == Lang.KO) Locale.KOREA else Locale.US
        return java.text.SimpleDateFormat(pattern, locale).format(java.util.Date(ms))
    }
}
