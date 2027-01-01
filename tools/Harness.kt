import com.hosungna.golftips.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Compiled-Kotlin JVM unit tests for ShotRead's Core (Core.kt, Models.kt).
 * Run:  sh golftips-repo/tools/run_kotlin_harness.sh
 */

var pass = 0
var fail = 0

fun chk(name: String, ok: Boolean, detail: String = "") {
    if (ok) pass++ else { fail++; println("FAIL $name $detail") }
}

fun near(name: String, a: Double, b: Double, tol: Double = 1e-9) {
    chk(name, abs(a - b) <= tol, "$a vs $b")
}

fun eq(name: String, a: String, b: String) = chk(name, a == b, "$a vs $b")

fun main() {
    val bag = Core.DEFAULT_BAG

    // ── Enum names (must match the iOS Core.swift raw values) ───────────────
    eq("SlopeDir", SlopeDir.values().joinToString(",", transform = { it.name }), "LEVEL,UP,DOWN")
    eq("Severity", Severity.values().joinToString(",", transform = { it.name }), "LIGHT,MEDIUM,HEAVY")
    eq("SideHill", SideHill.values().joinToString(",", transform = { it.name }), "FLAT,ABOVE,BELOW")
    eq("Surface", Surface.values().joinToString(",", transform = { it.name }), "FAIRWAY,ROUGH,DEEP_ROUGH,BUNKER,HARDPAN")
    eq("PinDepth", PinDepth.values().joinToString(",", transform = { it.name }), "FRONT,MID,BACK")
    eq("PinSide", PinSide.values().joinToString(",", transform = { it.name }), "CENTER,LEFT,RIGHT")
    eq("WindDir", WindDir.values().joinToString(",", transform = { it.name }), "CALM,HEAD,TAIL,FROM_LEFT,FROM_RIGHT")
    eq("Hazard", Hazard.values().joinToString(",", transform = { it.name }), "NONE,FRONT,LEFT,RIGHT,LONG")
    eq("ClubNote", ClubNote.values().joinToString(",", transform = { it.name }), "FULL,SOFT,HALF,HARD,NONE")
    eq("BallPos", BallPos.values().joinToString(",", transform = { it.name }), "CENTER,FORWARD,BACK,CHOKE_TALL,BEND_KNEE,BUNKER,ROUGH_BACK,DEEP_BACK,HARDPAN_BACK")

    // ── Default advice ──────────────────────────────────────────────────────
    val st0 = Core.defaultAdvice(Hand.RIGHT)
    val r0 = Core.advice(st0, bag)
    near("default play 150", r0.playsLikeYd, 150.0)
    eq("default club", r0.club, "7i")
    chk("default note FULL", r0.clubNote == ClubNote.FULL, r0.clubNote.name)
    near("default carry 150", r0.clubCarryYd, 150.0)
    near("default aim 0", r0.aimYd, 0.0)
    near("default land 0", r0.landingOffsetYd, 0.0)
    chk("default ball CENTER", r0.ballPos == BallPos.CENTER, r0.ballPos.name)
    chk("default thought DEFAULT", r0.thought == ThoughtKey.DEFAULT, r0.thought.name)
    chk("default miss DEFAULT", r0.miss == MissKey.DEFAULT, r0.miss.name)
    chk("default breakdown 2 lines", r0.breakdown.size == 2, r0.breakdown.toString())
    chk("breakdown PIN then PLAYS", r0.breakdown[0].key == BreakKey.PIN && r0.breakdown[1].key == BreakKey.PLAYS)

    // ── Slope ───────────────────────────────────────────────────────────────
    near("slope deg LIGHT", Core.slopeDegrees(Severity.LIGHT), 3.0)
    near("slope deg MEDIUM", Core.slopeDegrees(Severity.MEDIUM), 6.0)
    near("slope deg HEAVY", Core.slopeDegrees(Severity.HEAVY), 10.0)
    near("uphill 6 adj", Core.slopeAdjYd(150.0, SlopeDir.UP, Severity.MEDIUM),
        150 * cos(Math.toRadians(6.0)) + 150 * sin(Math.toRadians(6.0)) - 150, 1e-9)
    near("downhill 6 adj", Core.slopeAdjYd(150.0, SlopeDir.DOWN, Severity.MEDIUM),
        150 * cos(Math.toRadians(6.0)) - 0.7 * 150 * sin(Math.toRadians(6.0)) - 150, 1e-9)
    near("slope level 0", Core.slopeAdjYd(150.0, SlopeDir.LEVEL, Severity.HEAVY), 0.0)
    val rUp = Core.advice(st0.copy(slopeDir = SlopeDir.UP, slopeSev = Severity.MEDIUM), bag)
    near("uphill plays", rUp.playsLikeYd, 150.0 + Core.slopeAdjYd(150.0, SlopeDir.UP, Severity.MEDIUM))
    eq("uphill club 5i", rUp.club, "5i")
    chk("uphill note FULL", rUp.clubNote == ClubNote.FULL, rUp.clubNote.name)
    chk("uphill ball FORWARD?", rUp.ballPos == BallPos.FORWARD, rUp.ballPos.name)
    chk("uphill thought UPHILL", rUp.thought == ThoughtKey.UPHILL, rUp.thought.name)
    chk("uphill miss SHORT", rUp.miss == MissKey.SHORT, rUp.miss.name)
    chk("uphill breakdown has SLOPE", rUp.breakdown.any { it.key == BreakKey.SLOPE })
    val rDown = Core.advice(st0.copy(slopeDir = SlopeDir.DOWN, slopeSev = Severity.MEDIUM), bag)
    chk("downhill ball BACK", rDown.ballPos == BallPos.BACK, rDown.ballPos.name)
    chk("downhill miss LONG", rDown.miss == MissKey.LONG, rDown.miss.name)

    // ── Wind ────────────────────────────────────────────────────────────────
    chk("wind speed 3→5", Core.windSpeedMph(3) == 5)
    chk("wind speed 7→10", Core.windSpeedMph(7) == 10)
    chk("wind speed 30→15", Core.windSpeedMph(30) == 15)
    near("wind head 10", Core.windAdjYd(150.0, WindDir.HEAD, 10), 9.75)
    near("wind tail 10", Core.windAdjYd(150.0, WindDir.TAIL, 10), -6.0)
    near("wind head 15", Core.windAdjYd(150.0, WindDir.HEAD, 15), 0.0065 * 15 * 150, 1e-9)
    near("wind cross 0 distance", Core.windAdjYd(150.0, WindDir.FROM_LEFT, 10), 0.0)
    near("aim from left 10mph", Core.aimWindYd(150.0, WindDir.FROM_LEFT, 10), -6.75)
    near("aim from right 10mph", Core.aimWindYd(150.0, WindDir.FROM_RIGHT, 10), 6.75)
    near("aim from left 5mph", Core.aimWindYd(150.0, WindDir.FROM_LEFT, 5), -3.375)
    val rHead = Core.advice(st0.copy(windDir = WindDir.HEAD, windSpeed = 10), bag)
    near("headwind plays 159.75", rHead.playsLikeYd, 159.75)
    chk("headwind thought HEAD", rHead.thought == ThoughtKey.HEAD, rHead.thought.name)
    chk("headwind miss WIND_SHORT", rHead.miss == MissKey.WIND_SHORT, rHead.miss.name)
    val rCross = Core.advice(st0.copy(windDir = WindDir.FROM_LEFT, windSpeed = 10), bag)
    near("crosswind plays unchanged", rCross.playsLikeYd, 150.0)
    near("crosswind aim −6.75", rCross.aimYd, -6.75)
    chk("crosswind thought CROSS", rCross.thought == ThoughtKey.CROSS, rCross.thought.name)
    chk("crosswind thoughtSide +1", rCross.thoughtSide == 1, rCross.thoughtSide.toString())
    chk("crosswind miss RIGHT", rCross.miss == MissKey.RIGHT, rCross.miss.name)
    chk("crosswind breakdown AIM_WIND + AIM_TOTAL", rCross.breakdown.any { it.key == BreakKey.AIM_WIND } && rCross.breakdown.any { it.key == BreakKey.AIM_TOTAL })
    val rCrossR = Core.advice(st0.copy(windDir = WindDir.FROM_RIGHT, windSpeed = 5), bag)
    chk("from right thoughtSide −1", rCrossR.thoughtSide == -1, rCrossR.thoughtSide.toString())
    chk("from right miss LEFT", rCrossR.miss == MissKey.LEFT, rCrossR.miss.name)

    // ── Surface ─────────────────────────────────────────────────────────────
    near("rough +4%", Core.surfaceFactor(Surface.ROUGH) * 150.0, 6.0)
    near("deep +10%", Core.surfaceFactor(Surface.DEEP_ROUGH) * 150.0, 15.0)
    near("bunker +15%", Core.surfaceFactor(Surface.BUNKER) * 150.0, 22.5)
    near("hardpan −4%", Core.surfaceFactor(Surface.HARDPAN) * 150.0, -6.0)
    val rBunker = Core.advice(st0.copy(surface = Surface.BUNKER), bag)
    chk("bunker ball BUNKER", rBunker.ballPos == BallPos.BUNKER, rBunker.ballPos.name)
    chk("bunker thought BUNKER", rBunker.thought == ThoughtKey.BUNKER, rBunker.thought.name)
    chk("bunker miss THIN", rBunker.miss == MissKey.THIN, rBunker.miss.name)
    val rDeep = Core.advice(st0.copy(surface = Surface.DEEP_ROUGH), bag)
    chk("deep ball DEEP_BACK", rDeep.ballPos == BallPos.DEEP_BACK, rDeep.ballPos.name)
    chk("deep miss FAT", rDeep.miss == MissKey.FAT, rDeep.miss.name)
    val rRough = Core.advice(st0.copy(surface = Surface.ROUGH), bag)
    chk("rough ball ROUGH_BACK", rRough.ballPos == BallPos.ROUGH_BACK, rRough.ballPos.name)
    val rHard = Core.advice(st0.copy(surface = Surface.HARDPAN), bag)
    chk("hardpan ball HARDPAN_BACK", rHard.ballPos == BallPos.HARDPAN_BACK, rHard.ballPos.name)
    chk("hardpan thought HARDPAN", rHard.thought == ThoughtKey.HARDPAN, rHard.thought.name)

    // ── Elevation & temperature ─────────────────────────────────────────────
    near("elev off 0", Core.advice(st0, bag).elevAdjYd, 0.0)
    near("elev 1500 on −2.25", Core.advice(st0.copy(elevTempOn = true), bag).elevAdjYd, -2.25)
    near("elev 5000 on −7.5", Core.advice(st0.copy(elevTempOn = true, elevationFt = 5000, tempF = 70), bag).elevAdjYd, -7.5)
    near("temp 55 → +2.25", Core.advice(st0.copy(elevTempOn = true, elevationFt = 0, tempF = 55), bag).tempAdjYd, 2.25)
    near("temp 85 → −2.25", Core.advice(st0.copy(elevTempOn = true, elevationFt = 0, tempF = 85), bag).tempAdjYd, -2.25)
    near("elev clamp 20000 → −15", Core.advice(st0.copy(elevTempOn = true, elevationFt = 20000, tempF = 70), bag).elevAdjYd, -15.0)
    near("temp clamp 200→120 → −7.5", Core.advice(st0.copy(elevTempOn = true, elevationFt = 0, tempF = 200), bag).tempAdjYd, -0.01 * 5.0 * 150.0, 1e-9)

    // ── Hazard & landing ────────────────────────────────────────────────────
    val rHazF = Core.advice(st0.copy(hazard = Hazard.FRONT), bag)
    near("hazard front +3", rHazF.hazardAdjYd, 3.0)
    near("hazard front land +2", rHazF.landingOffsetYd, 2.0)
    chk("hazard front thought", rHazF.thought == ThoughtKey.HAZARD_FRONT, rHazF.thought.name)
    chk("hazard front miss", rHazF.miss == MissKey.FRONT_HAZARD, rHazF.miss.name)
    near("hazard left aim +4", Core.advice(st0.copy(hazard = Hazard.LEFT), bag).aimYd, 4.0)
    near("hazard right aim −4", Core.advice(st0.copy(hazard = Hazard.RIGHT), bag).aimYd, -4.0)
    near("hazard long −3", Core.advice(st0.copy(hazard = Hazard.LONG), bag).hazardAdjYd, -3.0)
    near("land front pin −2", Core.advice(st0.copy(pinDepth = PinDepth.FRONT), bag).landingOffsetYd, -2.0)
    near("land back pin +2", Core.advice(st0.copy(pinDepth = PinDepth.BACK), bag).landingOffsetYd, 2.0)
    near("land front pin + front hazard 0", Core.advice(st0.copy(pinDepth = PinDepth.FRONT, hazard = Hazard.FRONT), bag).landingOffsetYd, 0.0)
    near("land back pin + front hazard +4", Core.advice(st0.copy(pinDepth = PinDepth.BACK, hazard = Hazard.FRONT), bag).landingOffsetYd, 4.0)

    // ── Pin side + sidehill + RH/LH flip ────────────────────────────────────
    near("pin left aim −3", Core.advice(st0.copy(pinSide = PinSide.LEFT), bag).aimYd, -3.0)
    near("pin right aim +3", Core.advice(st0.copy(pinSide = PinSide.RIGHT), bag).aimYd, 3.0)
    near("RH above light +2.5", Core.advice(st0.copy(sideHill = SideHill.ABOVE, sideSev = Severity.LIGHT), bag).aimYd, 2.5)
    near("RH above heavy +7.5", Core.advice(st0.copy(sideHill = SideHill.ABOVE, sideSev = Severity.HEAVY), bag).aimYd, 7.5)
    near("RH below medium −5", Core.advice(st0.copy(sideHill = SideHill.BELOW, sideSev = Severity.MEDIUM), bag).aimYd, -5.0)
    near("LH above light −2.5", Core.advice(st0.copy(sideHill = SideHill.ABOVE, sideSev = Severity.LIGHT, hand = Hand.LEFT), bag).aimYd, -2.5)
    near("LH below heavy +7.5", Core.advice(st0.copy(sideHill = SideHill.BELOW, sideSev = Severity.HEAVY, hand = Hand.LEFT), bag).aimYd, 7.5)
    near("LH crosswind unchanged", Core.advice(st0.copy(windDir = WindDir.FROM_LEFT, windSpeed = 10, hand = Hand.LEFT), bag).aimYd, -6.75)
    near("LH pin-left unchanged", Core.advice(st0.copy(pinSide = PinSide.LEFT, hand = Hand.LEFT), bag).aimYd, -3.0)
    val rSide = Core.advice(st0.copy(sideHill = SideHill.ABOVE, sideSev = Severity.MEDIUM), bag)
    chk("above ball CHOKE_TALL", rSide.ballPos == BallPos.CHOKE_TALL, rSide.ballPos.name)
    chk("above thought ABOVE", rSide.thought == ThoughtKey.ABOVE, rSide.thought.name)
    val rSideB = Core.advice(st0.copy(sideHill = SideHill.BELOW, sideSev = Severity.MEDIUM), bag)
    chk("below ball BEND_KNEE", rSideB.ballPos == BallPos.BEND_KNEE, rSideB.ballPos.name)
    chk("below thought BELOW", rSideB.thought == ThoughtKey.BELOW, rSideB.thought.name)

    // All aim pieces add up
    val rAll = Core.advice(
        st0.copy(windDir = WindDir.FROM_LEFT, windSpeed = 10, sideHill = SideHill.ABOVE, sideSev = Severity.MEDIUM,
            pinSide = PinSide.RIGHT, hazard = Hazard.LEFT), bag
    )
    near("combined aim", rAll.aimYd, -6.75 + 5.0 + 3.0 + 4.0)

    // ── Combined scenario ───────────────────────────────────────────────────
    val stC = st0.copy(
        pinYd = 150.0, slopeDir = SlopeDir.UP, slopeSev = Severity.MEDIUM,
        windDir = WindDir.HEAD, windSpeed = 10, surface = Surface.ROUGH,
        elevTempOn = true, elevationFt = 1500, tempF = 55
    )
    val rC = Core.advice(stC, bag)
    val expected = 150 + Core.slopeAdjYd(150.0, SlopeDir.UP, Severity.MEDIUM) + 9.75 + 6.0 - 2.25 + 2.25
    near("combined plays", rC.playsLikeYd, expected, 1e-9)
    eq("combined club 3i", rC.club, "3i")
    near("combined total adj", rC.totalAdjYd, expected - 150, 1e-9)
    val keys = rC.breakdown.map { it.key }
    chk("combined breakdown order", keys == listOf(BreakKey.PIN, BreakKey.SLOPE, BreakKey.WIND, BreakKey.SURFACE, BreakKey.ELEVATION, BreakKey.TEMP, BreakKey.PLAYS),
        keys.toString())

    // Pin clamping
    near("pin clamp low", Core.advice(st0.copy(pinYd = 2.0), bag).pinYd, 10.0)
    near("pin clamp high", Core.advice(st0.copy(pinYd = 999.0), bag).pinYd, 400.0)

    // ── Club recommendation ─────────────────────────────────────────────────
    eq("club 150 → 7i", Core.recommendClub(150.0, bag)!!.code, "7i")
    eq("club 154 tie → 6i (longer)", Core.recommendClub(154.0, bag)!!.code, "6i")
    eq("club 160 → 6i", Core.recommendClub(160.0, bag)!!.code, "6i")
    eq("club 100 → GW", Core.recommendClub(100.0, bag)!!.code, "GW")
    eq("club 300 → D", Core.recommendClub(300.0, bag)!!.code, "D")
    eq("club 20 → LW", Core.recommendClub(20.0, bag)!!.code, "LW")
    chk("empty bag null", Core.recommendClub(100.0, emptyList()) == null)
    chk("all inactive null", Core.recommendClub(100.0, bag.map { it.copy(active = false) }) == null)
    val bagNo6 = bag.map { if (it.code == "6i") it.copy(active = false) else it }
    eq("inactive 6i skipped (160 → 5i)", Core.recommendClub(160.0, bagNo6)!!.code, "5i")
    chk("14 default clubs", bag.size == 14)
    eq("bag first/last", bag.first().code + "/" + bag.last().code, "D/LW")
    chk("note FULL ±3", Core.clubNoteFor(150.0, 150.0) == ClubNote.FULL && Core.clubNoteFor(147.0, 150.0) == ClubNote.FULL)
    chk("note SOFT 4 off", Core.clubNoteFor(146.0, 150.0) == ClubNote.SOFT)
    chk("note SOFT ratio 0.75 boundary", Core.clubNoteFor(67.5, 90.0) == ClubNote.SOFT)
    chk("note HALF ratio < 0.75", Core.clubNoteFor(60.0, 90.0) == ClubNote.HALF)
    chk("note HARD", Core.clubNoteFor(160.0, 150.0) == ClubNote.HARD)
    chk("note NONE zero carry", Core.clubNoteFor(100.0, 0.0) == ClubNote.NONE)

    // ── Units & formatting ──────────────────────────────────────────────────
    near("ydToM 150", Core.ydToM(150.0), 137.16, 1e-9)
    near("mToYd 137.16", Core.mToYd(137.16), 150.0, 1e-6)
    eq("dispDist 150yd", Core.dispDist(150.0, Units.YD), "150yd")
    eq("dispDist 150 in m", Core.dispDist(150.0, Units.M), "137m")
    eq("dispDist 140yd", Core.dispDist(140.0, Units.YD), "140yd")
    eq("signed +9", Core.signed(9.0, Units.YD), "+9")
    eq("signed −12", Core.signed(-12.0, Units.YD), "-12")
    eq("signed 0.4 → 0", Core.signed(0.4, Units.YD), "0")
    eq("signed −6yd in m", Core.signed(-6.0, Units.M), "-5")
    eq("signed +15yd in m", Core.signed(15.0, Units.M), "+14")
    eq("signedWithUnit", Core.signedWithUnit(9.0, Units.YD), "+9 yd")
    eq("dispAbs 139yd m", Core.dispAbs(139.0, Units.M).toString(), "127")
    eq("dispDist 22.5yd", Core.dispDist(22.5, Units.YD), "23yd")

    // ── Quick Pick presets ──────────────────────────────────────────────────
    val p1 = Core.applyPreset(st0, "green_rough")
    near("preset green_rough pin", p1.pinYd, 30.0); chk("preset green_rough surface", p1.surface == Surface.ROUGH)
    val p2 = Core.applyPreset(st0, "below_front")
    near("preset below_front pin", p2.pinYd, 140.0)
    chk("preset below_front side", p2.sideHill == SideHill.BELOW && p2.sideSev == Severity.MEDIUM && p2.pinDepth == PinDepth.FRONT)
    val r2 = Core.advice(p2, bag)
    near("preset below_front aim −5", r2.aimYd, -5.0)
    near("preset below_front plays 140", r2.playsLikeYd, 140.0)
    near("preset below_front land −2", r2.landingOffsetYd, -2.0)
    eq("preset below_front club 8i", r2.club, "8i")
    val p3 = Core.applyPreset(st0, "bunker20")
    near("preset bunker20 pin", p3.pinYd, 20.0); chk("preset bunker20 surf", p3.surface == Surface.BUNKER)
    val r3 = Core.advice(p3, bag)
    near("bunker20 plays 23", r3.playsLikeYd, 23.0)
    eq("bunker20 club LW", r3.club, "LW")
    chk("bunker20 note HALF", r3.clubNote == ClubNote.HALF, r3.clubNote.name)
    val p4 = Core.applyPreset(st0, "back_down")
    near("preset back_down pin", p4.pinYd, 165.0)
    chk("preset back_down flags", p4.pinDepth == PinDepth.BACK && p4.slopeDir == SlopeDir.DOWN && p4.slopeSev == Severity.MEDIUM)
    val r4 = Core.advice(p4, bag)
    near("back_down plays", r4.playsLikeYd, 165 + Core.slopeAdjYd(165.0, SlopeDir.DOWN, Severity.MEDIUM))
    val p5 = Core.applyPreset(st0, "uphill_head")
    near("preset uphill_head pin", p5.pinYd, 155.0)
    chk("preset uphill_head flags", p5.slopeDir == SlopeDir.UP && p5.windDir == WindDir.HEAD && p5.windSpeed == 10)
    val r5 = Core.advice(p5, bag)
    near("uphill_head plays", r5.playsLikeYd, 155 + Core.slopeAdjYd(155.0, SlopeDir.UP, Severity.MEDIUM) + 0.0065 * 10 * 155)
    val p6 = Core.applyPreset(st0, "front_hazard")
    near("preset front_hazard pin", p6.pinYd, 145.0)
    chk("preset front_hazard flags", p6.pinDepth == PinDepth.FRONT && p6.hazard == Hazard.FRONT)
    val r6 = Core.advice(p6, bag)
    near("front_hazard plays 148", r6.playsLikeYd, 148.0)
    near("front_hazard land 0", r6.landingOffsetYd, 0.0)
    // presets keep hand preference
    val pLH = Core.applyPreset(st0.copy(hand = Hand.LEFT), "below_front")
    chk("preset keeps hand", pLH.hand == Hand.LEFT)
    near("preset below_front LH aim +5", Core.advice(pLH, bag).aimYd, 5.0)
    chk("6 preset ids", Core.PRESET_IDS.size == 6)

    // ── PinRange distance math ──────────────────────────────────────────────
    near("vfovFromFocal35 26", Core.vfovFromFocal35(26.0), 67.309, 0.01)
    near("vfovForZoom 70×2", Core.vfovForZoom(70.0, 2.0), 38.5909, 0.01)
    near("vfovForZoom 70×3", Core.vfovForZoom(70.0, 3.0), 26.2756, 0.01)
    near("verticalVfov landscape", Core.verticalVfovForImage(70.0, 1600, 1200), 55.42, 0.05)
    near("verticalVfov portrait", Core.verticalVfovForImage(70.0, 1080, 1440), 70.0, 1e-9)
    near("focalPx(4000,70)", Core.focalPx(4000, 70.0), 2000.0 / kotlin.math.tan(Math.toRadians(35.0)), 1e-6)
    val d = Core.rawDistanceM(53.0, 4000, 70.0, 2.1336)!!
    near("raw 53px → 125.75 yd", Core.mToYd(d), 125.75, 0.05)
    chk("raw <2px null", Core.rawDistanceM(1.5, 4000, 70.0, 2.1336) == null)
    near("straight ×1.05", Core.straightDistanceM(53.0, 4000, 70.0, 2.1336, 1.05)!!, d * 1.05, 1e-9)
    near("cal clamp 0.1 → 0.5", Core.straightDistanceM(53.0, 4000, 70.0, 2.1336, 0.1)!!, d * 0.5, 1e-9)
    val rg = Core.uncertaintyRangeM(53.0, 4000, 70.0, 2.1336, 1.0, false)!!
    chk("range ordered", rg.first < d && d < rg.second)
    chk("uncal rel low 6-8%", (d - rg.first) / d > 0.06 && (d - rg.first) / d < 0.08, ((d - rg.first) / d).toString())
    chk("uncal rel high 7-10%", (rg.second - d) / d > 0.07 && (rg.second - d) / d < 0.10)
    val rgc = Core.uncertaintyRangeM(53.0, 4000, 70.0, 2.1336, 1.0, true)!!
    chk("calibrated tighter", (d - rgc.first) < (d - rg.first) && (rgc.second - d) < (rg.second - d))
    near("plays level", Core.playsLikeM(100.0, 0.0), 100.0, 1e-12)
    near("plays up 10°", Core.playsLikeM(100.0, 10.0), 100 * cos(Math.toRadians(10.0)) + 100 * sin(Math.toRadians(10.0)), 1e-9)
    near("plays down 10°", Core.playsLikeM(100.0, -10.0), 100 * cos(Math.toRadians(10.0)) - 0.7 * 100 * sin(Math.toRadians(10.0)), 1e-9)
    near("plays clamp 30→20", Core.playsLikeM(100.0, 30.0), Core.playsLikeM(100.0, 20.0), 1e-12)
    val known = Core.ydToM(100.0)
    val f = Core.calibrationFactor(d, known)!!
    near("calibrated reads 100 yd", Core.mToYd(Core.straightDistanceM(53.0, 4000, 70.0, 2.1336, f)!!), 100.0, 1e-6)

    // Sample 140 yd scene
    val span = Core.sampleMarkerSpanPx()
    near("sample span ~34.27 px", span, 34.27, 0.02)
    val v2 = Core.vfovForZoom(70.0, 2.0)
    near("sample scene → 140 yd", Core.mToYd(Core.rawDistanceM(span, 1440, v2, 2.1336)!!), 140.0, 1e-6)
    eq("sample lens 2x", Core.LENS_KEYS[Core.SAMPLE_LENS_INDEX], "2x")
    eq("lens keys", Core.LENS_KEYS.joinToString(","), "1x,2x,3x")

    // Distance → Advice transfer
    val base = st0.copy(slopeDir = SlopeDir.DOWN, slopeSev = Severity.HEAVY, hand = Hand.LEFT)
    val t1 = Core.adviceFromDistance(base, Core.ydToM(140.0), 0.0, false)
    near("transfer pin 140", t1.pinYd, 140.0, 0.05)
    chk("transfer slope LEVEL", t1.slopeDir == SlopeDir.LEVEL)
    chk("transfer keeps hand", t1.hand == Hand.LEFT)
    val t2 = Core.adviceFromDistance(base, Core.ydToM(140.0), 5.0, true)
    chk("transfer 5° UP MEDIUM", t2.slopeDir == SlopeDir.UP && t2.slopeSev == Severity.MEDIUM)
    val t3 = Core.adviceFromDistance(base, Core.ydToM(140.0), -9.0, true)
    chk("transfer −9° DOWN HEAVY", t3.slopeDir == SlopeDir.DOWN && t3.slopeSev == Severity.HEAVY)
    val t4 = Core.adviceFromDistance(base, Core.ydToM(140.0), 2.0, true)
    chk("transfer 2° UP LIGHT", t4.slopeDir == SlopeDir.UP && t4.slopeSev == Severity.LIGHT)
    val t5 = Core.adviceFromDistance(base, Core.ydToM(140.0), 1.0, true)
    chk("transfer 1° LEVEL", t5.slopeDir == SlopeDir.LEVEL)
    val t6 = Core.adviceFromDistance(base, Core.ydToM(140.0), 8.0, false)
    chk("transfer slope off LEVEL", t6.slopeDir == SlopeDir.LEVEL)
    near("transfer clamp 400", Core.adviceFromDistance(base, 9000.0, 0.0, false).pinYd, 400.0)
    eq("transfer 140 → 8i", Core.advice(t1, bag).club, "8i")

    // ── Chipping math ───────────────────────────────────────────────────────
    near("chip carry 25%", Core.chipCarryYd(25.0, 25), 6.25)
    near("chip roll 25%", Core.chipRollYd(25.0, 25), 18.75)
    near("chip carry 80%", Core.chipCarryYd(25.0, 80), 20.0)
    for (pct in listOf(10, 25, 30, 50, 60, 80, 95)) {
        near("carry+roll=total $pct", Core.chipCarryYd(25.0, pct) + Core.chipRollYd(25.0, pct), 25.0)
    }
    val p0 = Core.chipBallPos(25.0, 25, 0.05, 2, 0.0)
    near("chip t=0 x", p0.first, 0.0); near("chip t=0 h", p0.second, 0.0)
    val pl = Core.chipBallPos(25.0, 25, 0.05, 2, 0.5)
    near("chip landing x=carry", pl.first, 6.25); near("chip landing h=0", pl.second, 0.0)
    val pm = Core.chipBallPos(25.0, 25, 0.05, 2, 0.25)
    near("chip peak height", pm.second, 25.0 * 0.05); near("chip mid x", pm.first, 3.125)
    val p1e = Core.chipBallPos(25.0, 25, 0.05, 2, 1.0)
    near("chip t=1 x=total", p1e.first, 25.0); near("chip t=1 h=0", p1e.second, 0.0)
    near("chip clamp t<0", Core.chipBallPos(25.0, 80, 0.16, 1, -1.0).first, 0.0)
    near("chip clamp t>1", Core.chipBallPos(25.0, 80, 0.16, 1, 2.0).first, 25.0)
    var prevX = -1.0
    for (i in 0..100) {
        val x = Core.chipBallPos(25.0, 80, 0.16, 1, i / 100.0).first
        chk("chip x monotonic $i", x >= prevX - 1e-12)
        prevX = x
    }
    chk("high soft peaks higher", Core.chipBallPos(25.0, 80, 0.16, 1, 0.25).second > Core.chipBallPos(25.0, 25, 0.05, 2, 0.25).second)
    chk("5 step poses ascending", Core.STEP_POSES.size == 5 && Core.STEP_POSES.zipWithNext().all { it.first < it.second })
    near("impact pose 0.42", Core.IMPACT_POSE, 0.42)

    // ── Putting math ────────────────────────────────────────────────────────
    near("break 10ft 2% stimp10 normal", Core.puttingBreakIn(10.0, 2.0, 10.0, Pace.NORMAL), 16.0)
    near("break firm ×0.85", Core.puttingBreakIn(10.0, 2.0, 10.0, Pace.FIRM), 13.6)
    near("break die ×1.15", Core.puttingBreakIn(10.0, 2.0, 10.0, Pace.DIE), 18.4)
    near("break stimp 12", Core.puttingBreakIn(10.0, 2.0, 12.0, Pace.NORMAL), 19.2)
    near("break stimp 8", Core.puttingBreakIn(10.0, 2.0, 8.0, Pace.NORMAL), 12.8)
    near("break 30ft 1%", Core.puttingBreakIn(30.0, 1.0, 10.0, Pace.NORMAL), 24.0)
    near("break 20ft 3.5% stimp11", Core.puttingBreakIn(20.0, 3.5, 11.0, Pace.NORMAL), 20 * 3.5 * 0.8 * 1.1, 1e-9)
    near("break linear in length", Core.puttingBreakIn(20.0, 2.0, 10.0, Pace.NORMAL), 2 * Core.puttingBreakIn(10.0, 2.0, 10.0, Pace.NORMAL))
    near("break clamp len low", Core.puttingBreakIn(0.5, 2.0, 10.0, Pace.NORMAL), Core.puttingBreakIn(2.0, 2.0, 10.0, Pace.NORMAL))
    near("break clamp len high", Core.puttingBreakIn(200.0, 2.0, 10.0, Pace.NORMAL), Core.puttingBreakIn(60.0, 2.0, 10.0, Pace.NORMAL))
    near("break clamp stimp 13", Core.puttingBreakIn(10.0, 2.0, 20.0, Pace.NORMAL), Core.puttingBreakIn(10.0, 2.0, 13.0, Pace.NORMAL))
    near("break clamp stimp 7", Core.puttingBreakIn(10.0, 2.0, 1.0, Pace.NORMAL), Core.puttingBreakIn(10.0, 2.0, 7.0, Pace.NORMAL))
    near("break slope clamp 5", Core.puttingBreakIn(10.0, 9.0, 10.0, Pace.NORMAL), Core.puttingBreakIn(10.0, 5.0, 10.0, Pace.NORMAL))
    near("break slope 0", Core.puttingBreakIn(10.0, 0.0, 10.0, Pace.NORMAL), 0.0)
    chk("lag radius 10 = 1", Core.lagRadiusFt(10.0) == 1.0)
    chk("lag radius 10.1 = 2", Core.lagRadiusFt(10.1) == 2.0)
    chk("lag radius 20 = 2", Core.lagRadiusFt(20.0) == 2.0)
    chk("lag radius 21 = 3", Core.lagRadiusFt(21.0) == 3.0)
    chk("lag past 10 = 0.5", Core.lagPastFt(10.0) == 0.5)
    chk("lag past 20 = 1.0", Core.lagPastFt(20.0) == 1.0)
    chk("lag past 30 = 1.5", Core.lagPastFt(30.0) == 1.5)
    chk("aim side break LEFT → right +1", Core.puttingAimSide(PuttBreak.LEFT) == 1)
    chk("aim side break RIGHT → left −1", Core.puttingAimSide(PuttBreak.RIGHT) == -1)
    chk("aim side straight 0", Core.puttingAimSide(PuttBreak.STRAIGHT) == 0)

    // ── Defaults ────────────────────────────────────────────────────────────
    val ds = Core.defaultSettings(Lang.KO)
    chk("default settings lang", ds.lang == Lang.KO && ds.units == Units.YD && !ds.sunlight && ds.hand == Hand.RIGHT)
    chk("default settings empty favourites", ds.favTipIds.isEmpty() && ds.savedShots.isEmpty() && ds.tipNotes.isEmpty())
    chk("default bag 14", ds.bag.size == 14)

    println("KOTLIN JVM HARNESS RESULT: $pass passed, $fail failed")
    if (fail > 0) System.exit(1)
}
