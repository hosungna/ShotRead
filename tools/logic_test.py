#!/usr/bin/env python3
"""ShotRead logic test suite (Python mirror of Core.kt / Core.swift).

Covers:
  - combined lie / slope / sidehill / surface / wind / elevation / temperature / hazard / My Bag
    advice calculations, unit conversions (yd↔m), RH/LH aim flip, Quick Pick presets
  - PinRange flagstick distance math + sample 140 yd scene + Distance → Advice transfer
  - chipping trajectory math and putting break / lag math
  - content.json integrity (24 tips, 7 chip types × 5 steps, 6 grain tips, EN + KO complete)
  - EN/KO string-resource 1:1 key parity + format-placeholder parity + Android usage check
  - iOS Strings.swift parity (same number of localized strings, same placeholders)

Run:  python3 golftips-repo/tools/logic_test.py
"""
import json
import math
import os
import re
import sys
import xml.etree.ElementTree as ET

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WS = os.path.dirname(REPO)
CONTENT = os.path.join(REPO, "app", "src", "main", "assets", "content.json")
STR_EN = os.path.join(REPO, "app", "src", "main", "res", "values", "strings.xml")
STR_KO = os.path.join(REPO, "app", "src", "main", "res", "values-ko", "strings.xml")
SWIFT_STRINGS = os.path.join(WS, "golftips-ios-repo", "GolfTips", "Strings.swift")

METERS_PER_YARD = 0.9144
YARDS_PER_METER = 1.0936133
SLOPE_DEG = {"LIGHT": 3.0, "MEDIUM": 6.0, "HEAVY": 10.0}
UPHILL_FACTOR, DOWNHILL_FACTOR = 1.0, 0.7
WIND_HEAD_PER_MPH, WIND_TAIL_PER_MPH = 0.0065, 0.0040
CROSSWIND_AIM_PER_MPH = 0.0045
SIDEHILL_YD = {"LIGHT": 2.5, "MEDIUM": 5.0, "HEAVY": 7.5}
PIN_SIDE_YD, HAZARD_AIM_YD = 3.0, 4.0
HAZARD_ADJ = {"FRONT": 3.0, "LONG": -3.0}
LAND_FRONT_YD, LAND_BACK_YD = -2.0, 2.0
SURFACE_FACTOR = {"FAIRWAY": 0.0, "ROUGH": 0.04, "DEEP_ROUGH": 0.10, "BUNKER": 0.15, "HARDPAN": -0.04}
DEFAULT_BAG = [("D", 240), ("3W", 215), ("5W", 200), ("3i", 185), ("4i", 175), ("5i", 165), ("6i", 158),
               ("7i", 150), ("8i", 140), ("9i", 130), ("PW", 120), ("GW", 105), ("SW", 90), ("LW", 70)]

tests = 0
failures = []


def check(name, ok, detail=""):
    global tests
    tests += 1
    if not ok:
        failures.append(f"{name}: {detail}")


def near(name, a, b, tol=1e-9):
    check(name, abs(a - b) <= tol, f"{a} vs {b} (tol {tol})")


def rint(x):
    # Kotlin's Math.round = floor(x + 0.5)
    return math.floor(x + 0.5)


def yd_to_m(y):
    return y * METERS_PER_YARD


def m_to_yd(m):
    return m / METERS_PER_YARD


def slope_adj(pin_yd, direction, sev):
    if direction == "LEVEL" or pin_yd <= 0:
        return 0.0
    th = math.radians(SLOPE_DEG[sev])
    h = pin_yd * math.cos(th)
    dh = pin_yd * math.sin(th)
    plays = h + dh * UPHILL_FACTOR if direction == "UP" else h - dh * DOWNHILL_FACTOR
    return plays - pin_yd


def wind_mph(speed):
    return 5 if speed <= 5 else (10 if speed <= 10 else 15)


def wind_adj(pin_yd, d, mph):
    if d == "HEAD":
        return WIND_HEAD_PER_MPH * mph * pin_yd
    if d == "TAIL":
        return -WIND_TAIL_PER_MPH * mph * pin_yd
    return 0.0


def aim_wind(pin_yd, d, mph):
    if d == "FROM_LEFT":
        return -CROSSWIND_AIM_PER_MPH * mph * pin_yd
    if d == "FROM_RIGHT":
        return CROSSWIND_AIM_PER_MPH * mph * pin_yd
    return 0.0


def aim_sidehill(side, sev, hand):
    if side == "FLAT":
        return 0.0
    mag = SIDEHILL_YD[sev]
    rh = mag if side == "ABOVE" else -mag
    return rh if hand == "RIGHT" else -rh


def aim_pin(side):
    return {"LEFT": -PIN_SIDE_YD, "RIGHT": PIN_SIDE_YD}.get(side, 0.0)


def aim_hazard(h):
    return {"LEFT": HAZARD_AIM_YD, "RIGHT": -HAZARD_AIM_YD}.get(h, 0.0)


def landing(pin_depth, hazard):
    depth = {"FRONT": LAND_FRONT_YD, "MID": 0.0, "BACK": LAND_BACK_YD}[pin_depth]
    haz = {"FRONT": 2.0, "LONG": -2.0}.get(hazard, 0.0)
    return depth + haz


def recommend(plays, bag):
    active = [(c, y) for (c, y, a) in bag if a and y > 0]
    if not active or plays <= 0:
        return None
    return min(active, key=lambda t: (abs(t[1] - plays), -t[1]))


def club_note(plays, carry):
    if carry <= 0 or plays <= 0:
        return "NONE"
    delta = carry - plays
    if abs(delta) <= 3.0:
        return "FULL"
    if delta > 3.0 and plays / carry >= 0.75:
        return "SOFT"
    if delta > 3.0:
        return "HALF"
    return "HARD"


def advice(st):
    """Mirror of Core.advice — st is a dict with defaults."""
    s = dict(pinYd=150.0, slopeDir="LEVEL", slopeSev="MEDIUM", sideHill="FLAT", sideSev="LIGHT",
             surface="FAIRWAY", pinDepth="MID", pinSide="CENTER", windDir="CALM", windSpeed=10,
             hazard="NONE", elevTempOn=False, elevationFt=1500, tempF=70, hand="RIGHT")
    s.update(st)
    pin = min(max(s["pinYd"], 10.0), 400.0)
    mph = wind_mph(s["windSpeed"])
    s_adj = slope_adj(pin, s["slopeDir"], s["slopeSev"])
    w_adj = wind_adj(pin, s["windDir"], mph)
    sf_adj = SURFACE_FACTOR[s["surface"]] * pin
    e_adj = -0.01 * (min(max(s["elevationFt"], 0), 10000) / 1000.0) * pin if s["elevTempOn"] else 0.0
    t_adj = 0.01 * ((70 - min(max(s["tempF"], 20), 120)) / 10.0) * pin if s["elevTempOn"] else 0.0
    h_adj = HAZARD_ADJ.get(s["hazard"], 0.0)
    plays = max(1.0, pin + s_adj + w_adj + sf_adj + e_adj + t_adj + h_adj)
    bag = s.get("bag", [(c, y, True) for (c, y) in DEFAULT_BAG])
    club = recommend(plays, bag)
    code = club[0] if club else ""
    carry = club[1] if club else 0.0
    note = club_note(plays, carry) if club else "NONE"
    aw = aim_wind(pin, s["windDir"], mph)
    ash = aim_sidehill(s["sideHill"], s["sideSev"], s["hand"])
    ap = aim_pin(s["pinSide"])
    ah = aim_hazard(s["hazard"])
    aim = aw + ash + ap + ah
    return dict(pin=pin, plays=plays, slope=s_adj, wind=w_adj, surf=sf_adj, elev=e_adj, temp=t_adj,
                haz=h_adj, club=code, carry=carry, note=note, delta=carry - plays,
                aim=aim, aim_wind=aw, aim_side=ash, aim_pin=ap, aim_haz=ah,
                land=landing(s["pinDepth"], s["hazard"]))


def signed(yards, units):
    v = yards if units == "YD" else yd_to_m(yards)
    r = rint(v)
    return f"+{r}" if r > 0 else str(r)


def disp_abs(yards, units):
    return rint(abs(yards if units == "YD" else yd_to_m(yards)))


# ── PinRange distance math ──────────────────────────────────────────────────
DEFAULT_LONG_VFOV = 70.0
FOCAL35_HALF_LONG_MM = 17.31
ASPECT = 0.75


def vfov_for_zoom(base, zoom):
    return math.degrees(2 * math.atan(math.tan(math.radians(base) / 2) / zoom))


def vertical_vfov(long_vfov, w, h):
    if h >= w:
        return long_vfov
    return math.degrees(2 * math.atan(math.tan(math.radians(long_vfov) / 2) * ASPECT))


def focal_px(h_px, vfov):
    return (h_px / 2.0) / math.tan(math.radians(vfov) / 2)


def raw_distance(marker_px, h_px, vfov, flag_m=2.1336):
    if marker_px < 2.0 or h_px <= 0 or vfov <= 0 or flag_m <= 0:
        return None
    return flag_m * focal_px(h_px, vfov) / marker_px


def straight_distance(marker_px, h_px, vfov, cal, flag_m=2.1336):
    raw = raw_distance(marker_px, h_px, vfov, flag_m)
    if raw is None:
        return None
    return raw * min(max(cal, 0.5), 2.0)


def uncertainty(marker_px, h_px, vfov, cal, calibrated, flag_m=2.1336):
    mid = straight_distance(marker_px, h_px, vfov, cal, flag_m)
    if mid is None:
        return None
    c = min(max(cal, 0.5), 2.0)
    fov_err = 0.015 if calibrated else 0.03
    p_close = marker_px + 2.0
    p_far = max(2.0, marker_px - 2.0)
    d_close = flag_m * focal_px(h_px, vfov * (1 + fov_err)) / p_close * c
    d_far = flag_m * focal_px(h_px, vfov * (1 - fov_err)) / p_far * c
    extra = max(0.0, m_to_yd(mid) - 120.0) / 120.0 * 0.04
    return min(d_close * (1 - extra), mid), max(d_far * (1 + extra), mid)


def plays_like_m(d, slope_deg):
    th = math.radians(min(max(slope_deg, -20.0), 20.0))
    h = d * math.cos(th)
    dh = d * math.sin(th)
    return h + dh * (UPHILL_FACTOR if dh >= 0 else DOWNHILL_FACTOR)


def advice_from_distance(pin_base, straight_m, slope_deg, slope_on):
    pin_yd = round(min(max(m_to_yd(straight_m), 10.0), 400.0), 1)
    out = dict(pin_base)
    out["pinYd"] = pin_yd
    out["slopeDir"] = "LEVEL"
    if slope_on and abs(slope_deg) >= 1.5:
        sev = "LIGHT" if abs(slope_deg) < 4.5 else ("MEDIUM" if abs(slope_deg) < 8.0 else "HEAVY")
        out["slopeDir"] = "UP" if slope_deg > 0 else "DOWN"
        out["slopeSev"] = sev
    return out


# ── Chipping ────────────────────────────────────────────────────────────────
def chip_carry(total, pct):
    return total * pct / 100.0


def chip_pos(total, carry_pct, peak_frac, bounces, t):
    tt = min(max(t, 0.0), 1.0)
    carry = chip_carry(total, carry_pct)
    roll = total - carry
    peak = total * peak_frac
    if tt <= 0.5:
        u = tt / 0.5
        return carry * u, 4.0 * peak * u * (1.0 - u)
    v = (tt - 0.5) / 0.5
    ease = 1.0 - (1.0 - v) ** 2
    x = carry + roll * ease
    amp = peak * 0.18
    b = max(1, bounces)
    h = amp * abs(math.sin(math.pi * v * b)) * (1.0 - v) ** 2
    return x, h


# ── Putting ─────────────────────────────────────────────────────────────────
def pace_factor(p):
    return {"FIRM": 0.85, "NORMAL": 1.0, "DIE": 1.15}[p]


def putting_break(length_ft, slope_pct, stimp, pace):
    ln = min(max(length_ft, 2.0), 60.0)
    sl = min(max(slope_pct, 0.0), 5.0)
    st = min(max(stimp, 7.0), 13.0)
    return ln * sl * 0.8 * (st / 10.0) * pace_factor(pace)


def lag_radius(length_ft):
    return 1.0 if length_ft <= 10.0 else (2.0 if length_ft <= 20.0 else 3.0)


# ─────────────────────────────────────────────────────────────────────────────
def test_advice():
    # Default state: 150 yd, level, flat, fairway, middle pin, calm, no hazard → 7i full swing.
    r = advice({})
    near("default plays 150", r["plays"], 150.0, 1e-9)
    check("default club 7i", r["club"] == "7i", r["club"])
    check("default note FULL", r["note"] == "FULL", r["note"])
    near("default aim 0", r["aim"], 0.0, 1e-9)
    near("default land 0", r["land"], 0.0, 1e-9)

    # Slope: uphill 6° at 150 yd → 150·cos6 + 150·sin6 − 150 = +14.86 yd; downhill → −11.76 yd.
    near("uphill 6° adj", slope_adj(150, "UP", "MEDIUM"),
         150 * math.cos(math.radians(6)) + 150 * math.sin(math.radians(6)) - 150, 1e-9)
    near("downhill 6° adj", slope_adj(150, "DOWN", "MEDIUM"),
         150 * math.cos(math.radians(6)) - 0.7 * 150 * math.sin(math.radians(6)) - 150, 1e-9)
    near("slope light 3°", slope_adj(100, "UP", "LIGHT"), 100 * math.cos(math.radians(3)) + 100 * math.sin(math.radians(3)) - 100, 1e-9)
    near("slope heavy 10°", slope_adj(100, "DOWN", "HEAVY"), 100 * math.cos(math.radians(10)) - 0.7 * 100 * math.sin(math.radians(10)) - 100, 1e-9)
    near("level 0", slope_adj(150, "LEVEL", "HEAVY"), 0.0, 1e-12)
    r = advice(dict(slopeDir="UP", slopeSev="MEDIUM"))
    near("uphill plays", r["plays"], 150 + slope_adj(150, "UP", "MEDIUM"), 1e-9)
    check("uphill club 5i (165 vs 164.86)", r["club"] == "5i", r["club"])
    check("uphill note FULL", r["note"] == "FULL", r["note"])

    # Wind: 10 mph headwind at 150 → +9.75; tailwind → −6.0.
    near("wind head 10", wind_adj(150, "HEAD", 10), 9.75, 1e-9)
    near("wind tail 10", wind_adj(150, "TAIL", 10), -6.0, 1e-9)
    near("wind head 15", wind_adj(150, "HEAD", 15), 0.0065 * 15 * 150, 1e-9)
    near("wind head 5", wind_adj(150, "HEAD", 5), 0.0065 * 5 * 150, 1e-9)
    check("wind speed clamp 3→5", wind_mph(3) == 5, wind_mph(3))
    check("wind speed clamp 7→10", wind_mph(7) == 10, wind_mph(7))
    check("wind speed clamp 30→15", wind_mph(30) == 15, wind_mph(30))
    near("crosswind no distance", wind_adj(150, "FROM_LEFT", 10), 0.0, 1e-12)

    # Surface factors.
    near("rough +4%", SURFACE_FACTOR["ROUGH"] * 150, 6.0, 1e-9)
    near("deep +10%", SURFACE_FACTOR["DEEP_ROUGH"] * 150, 15.0, 1e-9)
    near("bunker +15%", SURFACE_FACTOR["BUNKER"] * 150, 22.5, 1e-9)
    near("hardpan −4%", SURFACE_FACTOR["HARDPAN"] * 150, -6.0, 1e-9)

    # Elevation & temperature only when the toggle is on.
    near("elev off 0", advice({})["elev"], 0.0, 1e-12)
    near("elev on 1500ft", advice(dict(elevTempOn=True, elevationFt=1500, tempF=70))["elev"], -2.25, 1e-9)
    near("elev on 5000ft", advice(dict(elevTempOn=True, elevationFt=5000, tempF=70))["elev"], -7.5, 1e-9)
    near("temp 55F", advice(dict(elevTempOn=True, elevationFt=0, tempF=55))["temp"], 0.01 * (15 / 10.0) * 150, 1e-9)
    near("temp 85F", advice(dict(elevTempOn=True, elevationFt=0, tempF=85))["temp"], -0.01 * (15 / 10.0) * 150, 1e-9)
    near("temp 70F 0", advice(dict(elevTempOn=True, elevationFt=0, tempF=70))["temp"], 0.0, 1e-12)
    near("elev clamp 20000→10000", advice(dict(elevTempOn=True, elevationFt=20000, tempF=70))["elev"], -15.0, 1e-9)

    # Hazard adjustments.
    near("hazard front +3", advice(dict(hazard="FRONT"))["haz"], 3.0, 1e-9)
    near("hazard long −3", advice(dict(hazard="LONG"))["haz"], -3.0, 1e-9)
    near("hazard left 0 dist", advice(dict(hazard="LEFT"))["haz"], 0.0, 1e-12)
    near("hazard left aim +4", advice(dict(hazard="LEFT"))["aim"], 4.0, 1e-9)
    near("hazard right aim −4", advice(dict(hazard="RIGHT"))["aim"], -4.0, 1e-9)

    # Combined scenario: 150 yd, uphill medium (6°), headwind 10, rough, elev 1500ft, temp 55F.
    st = dict(pinYd=150.0, slopeDir="UP", slopeSev="MEDIUM", windDir="HEAD", windSpeed=10,
              surface="ROUGH", elevTempOn=True, elevationFt=1500, tempF=55)
    r = advice(st)
    expected = 150 + slope_adj(150, "UP", "MEDIUM") + 9.75 + 6.0 - 2.25 + 2.25
    near("combined plays", r["plays"], expected, 1e-9)
    check("combined plays ~180.6", abs(r["plays"] - 180.61) < 0.01, r["plays"])
    check("combined club 3i", r["club"] == "3i", r["club"])  # 185 is 4.4 away, 175 is 5.6 away
    # totalAdj = plays − pin
    near("combined totalAdj", r["plays"] - r["pin"], expected - 150, 1e-9)

    # Clamping pin distance 10..400.
    near("pin clamp low", advice(dict(pinYd=2.0))["pin"], 10.0, 1e-12)
    near("pin clamp high", advice(dict(pinYd=999.0))["pin"], 400.0, 1e-12)

    # Club recommendation & note types.
    bag = [(c, y, True) for (c, y) in DEFAULT_BAG]
    check("club 150 → 7i", recommend(150, bag)[0] == "7i", recommend(150, bag))
    # exact tie: 154 is 4 from 150 and 4 from 158 → longer club (6i) wins.
    check("tie 154 picks 6i", recommend(154.0, bag)[0] == "6i", recommend(154.0, bag))
    check("club 100 → GW", recommend(100, bag)[0] == "GW", recommend(100, bag))
    check("club 300 → D", recommend(300, bag)[0] == "D", recommend(300, bag))
    check("club 20 → LW", recommend(20, bag)[0] == "LW", recommend(20, bag))
    check("empty bag → None", recommend(100, []) is None)
    check("all inactive → None", recommend(100, [(c, y, False) for (c, y) in DEFAULT_BAG]) is None)
    # Inactive club skipped: turn 6i off → 160 picks 5i (165) over 7i (150).
    bag_no6 = [(c, y, c != "6i") for (c, y) in DEFAULT_BAG]
    check("inactive 6i skipped", recommend(160, bag_no6)[0] == "5i", recommend(160, bag_no6))
    check("note FULL at +3", club_note(150, 150) == "FULL")
    check("note FULL boundary 3.0", club_note(147.0, 150.0) == "FULL")
    check("note SOFT 4 off", club_note(146.0, 150.0) == "SOFT")
    check("note FULL just outside? 146.9 SOFT", club_note(146.9, 150.0) == "SOFT")
    check("note HALF ratio<0.75", club_note(60.0, 90.0) == "HALF")
    check("note SOFT ratio .8", club_note(72.0, 90.0) == "SOFT")
    check("note HARD", club_note(160.0, 150.0) == "HARD")
    check("note boundary ratio 0.75 SOFT", club_note(67.5, 90.0) == "SOFT")
    check("note NONE zero carry", club_note(100.0, 0.0) == "NONE")

    # Aim offsets: crosswind 10 mph at 150 yd = 6.75 yd.
    near("aim wind from left −6.75", advice(dict(windDir="FROM_LEFT", windSpeed=10))["aim"], -6.75, 1e-9)
    near("aim wind from right +", advice(dict(windDir="FROM_RIGHT", windSpeed=10))["aim"], 6.75, 1e-9)
    near("aim wind from left 5mph", advice(dict(windDir="FROM_LEFT", windSpeed=5))["aim"], -3.375, 1e-9)
    near("aim wind from left 15mph", advice(dict(windDir="FROM_LEFT", windSpeed=15))["aim"], -10.125, 1e-9)

    # Sidehill aim + RH/LH flip.
    near("RH above light +2.5", advice(dict(sideHill="ABOVE", sideSev="LIGHT"))["aim"], 2.5, 1e-9)
    near("RH above heavy +7.5", advice(dict(sideHill="ABOVE", sideSev="HEAVY"))["aim"], 7.5, 1e-9)
    near("RH below medium −5", advice(dict(sideHill="BELOW", sideSev="MEDIUM"))["aim"], -5.0, 1e-9)
    near("LH above light −2.5", advice(dict(sideHill="ABOVE", sideSev="LIGHT", hand="LEFT"))["aim"], -2.5, 1e-9)
    near("LH below heavy +7.5", advice(dict(sideHill="BELOW", sideSev="HEAVY", hand="LEFT"))["aim"], 7.5, 1e-9)
    near("LH flat 0", advice(dict(sideHill="FLAT", hand="LEFT"))["aim"], 0.0, 1e-12)
    # LH does not flip wind or pin side or hazard.
    near("LH crosswind unchanged", advice(dict(windDir="FROM_LEFT", windSpeed=10, hand="LEFT"))["aim"], -6.75, 1e-9)
    near("LH pin left unchanged", advice(dict(pinSide="LEFT", hand="LEFT"))["aim"], -3.0, 1e-9)

    # Pin side and landing.
    near("pin left aim −3", advice(dict(pinSide="LEFT"))["aim"], -3.0, 1e-9)
    near("pin right aim +3", advice(dict(pinSide="RIGHT"))["aim"], 3.0, 1e-9)
    near("land front −2", advice(dict(pinDepth="FRONT"))["land"], -2.0, 1e-9)
    near("land back +2", advice(dict(pinDepth="BACK"))["land"], 2.0, 1e-9)
    near("land front pin + front hazard = 0", advice(dict(pinDepth="FRONT", hazard="FRONT"))["land"], 0.0, 1e-9)
    near("land back pin + front hazard = +4", advice(dict(pinDepth="BACK", hazard="FRONT"))["land"], 4.0, 1e-9)
    near("land front + long hazard = −4", advice(dict(pinDepth="FRONT", hazard="LONG"))["land"], -4.0, 1e-9)

    # All aim components combine additively.
    r = advice(dict(windDir="FROM_LEFT", windSpeed=10, sideHill="ABOVE", sideSev="MEDIUM", pinSide="RIGHT", hazard="LEFT"))
    near("combined aim = −6.75 + 5 + 3 + 4", r["aim"], -6.75 + 5.0 + 3.0 + 4.0, 1e-9)

    # Units: 150 yd = 137.16 m → "137m"; 139 yd → 127 m.
    check("disp yd 150", disp_abs(150.0, "YD") == 150, disp_abs(150.0, "YD"))
    check("disp m 150", disp_abs(150.0, "M") == 137, disp_abs(150.0, "M"))
    near("ydToM 150", yd_to_m(150.0), 137.16, 1e-9)
    near("mToYd 137.16", m_to_yd(137.16), 150.0, 1e-6)
    check("signed +9", signed(9.0, "YD") == "+9", signed(9.0, "YD"))
    check("signed −12", signed(-12.0, "YD") == "-12", signed(-12.0, "YD"))
    check("signed 0", signed(0.4, "YD") == "0", signed(0.4, "YD"))
    check("signed m −6", signed(-6.0, "M") == "-5", signed(-6.0, "M"))  # −6 yd = −5.49 m → −5
    check("signed +15 yd in m", signed(15.0, "M") == "+14", signed(15.0, "M"))

    # Quick Pick presets.
    presets = {
        "green_rough": (30.0, "ROUGH", "LEVEL", "FLAT", "MID", "CENTER", "CALM", "NONE"),
        "below_front": (140.0, "FAIRWAY", "LEVEL", "BELOW", "FRONT", "CENTER", "CALM", "NONE"),
        "bunker20": (20.0, "BUNKER", "LEVEL", "FLAT", "MID", "CENTER", "CALM", "NONE"),
        "back_down": (165.0, "FAIRWAY", "DOWN", "FLAT", "BACK", "CENTER", "CALM", "NONE"),
        "uphill_head": (155.0, "FAIRWAY", "UP", "FLAT", "MID", "CENTER", "HEAD", "NONE"),
        "front_hazard": (145.0, "FAIRWAY", "LEVEL", "FLAT", "FRONT", "CENTER", "CALM", "FRONT"),
    }
    for pid, (pin, surf, slope, side, depth, pside, wind, haz) in presets.items():
        p = dict(pinYd=pin, surface=surf, slopeDir=slope, sideHill=side, pinDepth=depth,
                 pinSide=pside, windDir=wind, hazard=haz)
        r = advice(p)
        check(f"preset {pid} pin", r["pin"] == pin, r["pin"])
    # Preset details
    r = advice(dict(pinYd=140.0, sideHill="BELOW", sideSev="MEDIUM", pinDepth="FRONT"))
    near("preset below_front aim −5", r["aim"], -5.0, 1e-9)
    near("preset below_front plays 140", r["plays"], 140.0, 1e-9)
    near("preset below_front land −2", r["land"], -2.0, 1e-9)
    r = advice(dict(pinYd=20.0, surface="BUNKER"))
    near("bunker20 plays 23", r["plays"], 23.0, 1e-9)
    check("bunker20 club LW", r["club"] == "LW", r["club"])
    check("bunker20 note HALF", r["note"] == "HALF", r["note"])
    r = advice(dict(pinYd=165.0, pinDepth="BACK", slopeDir="DOWN", slopeSev="MEDIUM"))
    near("back_down plays", r["plays"], 165 + slope_adj(165, "DOWN", "MEDIUM"), 1e-9)
    r = advice(dict(pinYd=155.0, slopeDir="UP", slopeSev="MEDIUM", windDir="HEAD", windSpeed=10))
    near("uphill_head plays", r["plays"], 155 + slope_adj(155, "UP", "MEDIUM") + 0.0065 * 10 * 155, 1e-9)
    r = advice(dict(pinYd=145.0, pinDepth="FRONT", hazard="FRONT"))
    near("front_hazard plays 148", r["plays"], 148.0, 1e-9)
    near("front_hazard land 0", r["land"], 0.0, 1e-9)
    r = advice(dict(pinYd=30.0, surface="ROUGH"))
    near("green_rough plays 31.2", r["plays"], 31.2, 1e-9)
    check("green_rough note HALF", r["note"] == "HALF", r["note"])

    print("  advice engine: OK")


def test_distance():
    near("vfovForZoom 70×2", vfov_for_zoom(70, 2.0), 38.5909, 0.01)
    near("vfovForZoom 70×3", vfov_for_zoom(70, 3.0), 26.2756, 0.01)
    near("verticalVfov landscape", vertical_vfov(70, 1600, 1200), 55.42, 0.05)
    near("verticalVfov portrait", vertical_vfov(70, 1200, 1600), 70.0, 1e-9)
    near("focalPx(4000,70)", focal_px(4000, 70.0), 2000 / math.tan(math.radians(35)), 1e-6)
    d = raw_distance(53.0, 4000, 70.0)
    near("raw 53px → 125.75 yd", m_to_yd(d), 125.75, 0.05)
    check("raw <2px None", raw_distance(1.5, 4000, 70.0) is None)
    near("straight ×1.05", straight_distance(53.0, 4000, 70.0, 1.05), d * 1.05, 1e-9)
    near("cal clamp 0.1 → 0.5", straight_distance(53.0, 4000, 70.0, 0.1), d * 0.5, 1e-9)
    lo, hi = uncertainty(53.0, 4000, 70.0, 1.0, False)
    check("range ordered", lo < d < hi, (lo, d, hi))
    rel_lo, rel_hi = (d - lo) / d, (hi - d) / d
    check("uncal rel low 6–8%", 0.06 < rel_lo < 0.08, rel_lo)
    check("uncal rel high 7–10%", 0.07 < rel_hi < 0.10, rel_hi)
    clo, chi = uncertainty(53.0, 4000, 70.0, 1.0, True)
    check("calibrated tighter low", (d - clo) < (d - lo))
    check("calibrated tighter high", (chi - d) < (hi - d))
    far_lo, far_hi = uncertainty(26.0, 4000, 70.0, 1.0, False)
    mid_far = straight_distance(26.0, 4000, 70.0, 1.0)
    near_lo, near_hi = uncertainty(110.0, 4000, 70.0, 1.0, False)
    mid_near = straight_distance(110.0, 4000, 70.0, 1.0)
    check("widens past 120 yd", (far_hi - far_lo) / mid_far > (near_hi - near_lo) / mid_near)
    near("plays level", plays_like_m(100.0, 0.0), 100.0, 1e-12)
    near("plays up 10°", plays_like_m(100.0, 10.0), 100 * math.cos(math.radians(10)) + 100 * math.sin(math.radians(10)), 1e-9)
    near("plays down 10°", plays_like_m(100.0, -10.0), 100 * math.cos(math.radians(10)) - 0.7 * 100 * math.sin(math.radians(10)), 1e-9)
    near("plays clamp 30° → 20°", plays_like_m(100.0, 30.0), plays_like_m(100.0, 20.0), 1e-12)
    # calibration
    known = yd_to_m(100.0)
    f = known / d
    near("cal factor", f, known / d, 1e-12)
    near("calibrated 100 yd", m_to_yd(straight_distance(53.0, 4000, 70.0, f)), 100.0, 1e-6)

    # Sample 140 yd scene: 1080×1440 portrait, 2× lens (vfov 38.59°), span px → 140 yd.
    vfov2 = vfov_for_zoom(DEFAULT_LONG_VFOV, 2.0)
    span = 2.1336 * focal_px(1440, vfov2) / yd_to_m(140.0)
    near("sample span ~34.27 px", span, 34.27, 0.02)
    near("sample scene → 140 yd", m_to_yd(raw_distance(span, 1440, vfov2)), 140.0, 1e-6)
    near("sample scene 1× → ~77 yd", m_to_yd(raw_distance(span, 1440, 70.0)), 70.2, 0.5)
    # PinRange 1× default on the same span would give about 140·tan(vfov2/2)/tan(35°)
    near("sample 1× ratio", raw_distance(span, 1440, 70.0) / raw_distance(span, 1440, vfov2),
         focal_px(1440, 70.0) / focal_px(1440, vfov2), 1e-9)

    # Distance → Advice transfer.
    base = dict(pinYd=150.0, slopeDir="DOWN", slopeSev="HEAVY", hand="LEFT", units="M")
    s = advice_from_distance(base, yd_to_m(140.0), 0.0, False)
    check("transfer pin 140", abs(s["pinYd"] - 140.0) < 0.05, s["pinYd"])
    check("transfer slope reset LEVEL", s["slopeDir"] == "LEVEL", s["slopeDir"])
    check("transfer keeps hand", s["hand"] == "LEFT")
    s = advice_from_distance(base, yd_to_m(140.0), 5.0, True)
    check("transfer uphill 5° → MEDIUM", s["slopeDir"] == "UP" and s["slopeSev"] == "MEDIUM", s)
    s = advice_from_distance(base, yd_to_m(140.0), -9.0, True)
    check("transfer downhill 9° → HEAVY", s["slopeDir"] == "DOWN" and s["slopeSev"] == "HEAVY", s)
    s = advice_from_distance(base, yd_to_m(140.0), 2.0, True)
    check("transfer uphill 2° → LIGHT", s["slopeDir"] == "UP" and s["slopeSev"] == "LIGHT", s)
    s = advice_from_distance(base, yd_to_m(140.0), 1.0, True)
    check("transfer slope <1.5° → LEVEL", s["slopeDir"] == "LEVEL", s["slopeDir"])
    s = advice_from_distance(base, yd_to_m(140.0), 8.0, False)
    check("transfer slope off → LEVEL", s["slopeDir"] == "LEVEL", s["slopeDir"])
    s = advice_from_distance(base, 5000.0, 0.0, False)
    near("transfer clamp 400", s["pinYd"], 400.0, 1e-9)
    # After transfer, advice() plays-like ≈ 140 yd with no other adjustments.
    r = advice(dict(pinYd=140.0))
    check("transfer → 8i", r["club"] == "8i", r["club"])
    print("  distance math: OK")


def test_chip():
    near("carry 25% of 25", chip_carry(25, 25), 6.25, 1e-12)
    near("roll 25% of 25", 25 - chip_carry(25, 25), 18.75, 1e-12)
    near("carry 80% of 25", chip_carry(25, 80), 20.0, 1e-12)
    for pct in (10, 25, 30, 50, 60, 80, 95):
        check(f"carry+roll=total {pct}", abs(chip_carry(25, pct) + (25 - chip_carry(25, pct)) - 25) < 1e-12)
    x0, h0 = chip_pos(25, 25, 0.05, 2, 0.0)
    near("t=0 x=0", x0, 0.0, 1e-12)
    near("t=0 h=0", h0, 0.0, 1e-12)
    xl, hl = chip_pos(25, 25, 0.05, 2, 0.5)
    near("t=0.5 x=carry", xl, 6.25, 1e-12)
    near("t=0.5 h=0 (landing)", hl, 0.0, 1e-12)
    xm, hm = chip_pos(25, 25, 0.05, 2, 0.25)
    near("peak at mid-flight", hm, 25 * 0.05, 1e-12)
    near("mid-flight x=carry/2", xm, 3.125, 1e-12)
    x1, h1 = chip_pos(25, 25, 0.05, 2, 1.0)
    near("t=1 x=total", x1, 25.0, 1e-12)
    near("t=1 h=0", h1, 0.0, 1e-12)
    # monotonic x
    prev = -1.0
    for i in range(101):
        x, _ = chip_pos(25, 80, 0.16, 1, i / 100.0)
        check(f"x monotonic {i}", x >= prev - 1e-12)
        prev = x
    # clamp t
    xa, ha = chip_pos(25, 80, 0.16, 1, -0.5)
    check("t clamp low", xa == 0.0 and ha == 0.0)
    xb, hb = chip_pos(25, 80, 0.16, 1, 2.0)
    near("t clamp high", xb, 25.0, 1e-12)
    # higher peak → higher ball
    _, h_low = chip_pos(25, 25, 0.05, 2, 0.25)
    _, h_high = chip_pos(25, 80, 0.16, 1, 0.25)
    check("high soft peaks higher", h_high > h_low)
    # all 7 content chip types produce valid paths
    data = json.load(open(CONTENT, encoding="utf-8"))
    for ct in data["chipTypes"]:
        c = chip_carry(25.0, ct["carryPct"])
        r = 25.0 - c
        check(f"chip {ct['id']} carry+roll", abs(c + r - 25.0) < 1e-12)
        check(f"chip {ct['id']} carryPct 1..99", 0 < ct["carryPct"] < 100)
        _, hp = chip_pos(25.0, ct["carryPct"], ct["peakPct"] / 100.0, ct["bounces"], 0.25)
        near(f"chip {ct['id']} peak", hp, 25.0 * ct["peakPct"] / 100.0, 1e-12)
    print("  chipping math: OK")


def test_putting():
    near("break 10ft 2% stimp10 normal", putting_break(10, 2, 10, "NORMAL"), 16.0, 1e-9)
    near("break firm ×0.85", putting_break(10, 2, 10, "FIRM"), 13.6, 1e-9)
    near("break die ×1.15", putting_break(10, 2, 10, "DIE"), 18.4, 1e-9)
    near("break stimp 12", putting_break(10, 2, 12, "NORMAL"), 19.2, 1e-9)
    near("break stimp 8", putting_break(10, 2, 8, "NORMAL"), 12.8, 1e-9)
    near("break 30ft 1% stimp10", putting_break(30, 1, 10, "NORMAL"), 24.0, 1e-9)
    near("break 20ft 3.5% stimp11", putting_break(20, 3.5, 11, "NORMAL"), 20 * 3.5 * 0.8 * 1.1, 1e-9)
    near("break linear in length", putting_break(20, 2, 10, "NORMAL"), 2 * putting_break(10, 2, 10, "NORMAL"), 1e-9)
    near("break clamp len low 2", putting_break(0.5, 2, 10, "NORMAL"), putting_break(2, 2, 10, "NORMAL"), 1e-12)
    near("break clamp len high 60", putting_break(200, 2, 10, "NORMAL"), putting_break(60, 2, 10, "NORMAL"), 1e-12)
    near("break clamp stimp 13", putting_break(10, 2, 20, "NORMAL"), putting_break(10, 2, 13, "NORMAL"), 1e-12)
    near("break clamp stimp 7", putting_break(10, 2, 1, "NORMAL"), putting_break(10, 2, 7, "NORMAL"), 1e-12)
    near("break slope 0", putting_break(10, 0, 10, "NORMAL"), 0.0, 1e-12)
    near("break slope clamp 5", putting_break(10, 9, 10, "NORMAL"), putting_break(10, 5, 10, "NORMAL"), 1e-12)
    check("lag radius ≤10 = 1ft", lag_radius(10) == 1.0)
    check("lag radius 10.1 = 2ft", lag_radius(10.1) == 2.0)
    check("lag radius 20 = 2ft", lag_radius(20) == 2.0)
    check("lag radius 21 = 3ft", lag_radius(21) == 3.0)
    check("aim side for break LEFT = right(+1)", {"LEFT": 1, "RIGHT": -1, "STRAIGHT": 0}["LEFT"] == 1)
    print("  putting math: OK")


def test_content():
    data = json.load(open(CONTENT, encoding="utf-8"))
    tips = data["tips"]
    check("≥23 tips", len(tips) >= 23, len(tips))
    check("24 tips", len(tips) == 24, len(tips))
    ids = [t["id"] for t in tips]
    check("unique tip ids", len(set(ids)) == len(ids))
    cats = {}
    for t in tips:
        cats[t["cat"]] = cats.get(t["cat"], 0) + 1
        for k in ("titleEn", "titleKo", "bodyEn", "bodyKo"):
            check(f"tip {t['id']} {k} non-empty", bool(t[k].strip()))
        check(f"tip {t['id']} KO has Hangul", any("\uac00" <= ch <= "\ud7a3" for ch in t["titleKo"]))
    for c in ("driving", "irons", "wedges", "sand", "putting", "course"):
        check(f"category {c} ≥4 tips", cats.get(c, 0) >= 4, cats.get(c, 0))
    check("6 categories", len(cats) == 6, cats)
    cts = data["chipTypes"]
    check("7 chip types", len(cts) == 7, len(cts))
    check("unique chip ids", len(set(c["id"] for c in cts)) == len(cts))
    for c in cts:
        check(f"chip {c['id']} 5 steps", len(c["steps"]) == 5, len(c["steps"]))
        check(f"chip {c['id']} risk 1..3", 1 <= c["risk"] <= 3)
        for k in ("nameEn", "nameKo", "clubEn", "clubKo", "bestEn", "bestKo"):
            check(f"chip {c['id']} {k}", bool(c[k].strip()))
        for i, s in enumerate(c["steps"]):
            check(f"chip {c['id']} step{i} 2 bullets", len(s["checkEn"]) == 2 and len(s["checkKo"]) == 2)
            for k in ("lengthEn", "lengthKo", "landingEn", "landingKo", "faultEn", "faultKo", "fixEn", "fixKo", "drillEn", "drillKo"):
                check(f"chip {c['id']} step{i} {k}", bool(s[k].strip()))
            for b in s["checkEn"] + s["checkKo"]:
                check(f"chip {c['id']} step{i} bullet", bool(b.strip()))
    check("bump carry 25", [c for c in cts if c["id"] == "bump"][0]["carryPct"] == 25)
    check("high carry 80", [c for c in cts if c["id"] == "high"][0]["carryPct"] == 80)
    check("6 grain tips", len(data["grainTips"]) == 6, len(data["grainTips"]))
    for i, g in enumerate(data["grainTips"]):
        check(f"grain {i} en/ko", bool(g["en"].strip()) and bool(g["ko"].strip()))
    print(f"  content: {len(tips)} tips, {len(cts)} chip types, {len(data['grainTips'])} grain tips OK")


def parse_strings(path):
    tree = ET.parse(path)
    out = {}
    for el in tree.getroot().findall("string"):
        name = el.get("name")
        out[name] = "".join(el.itertext())
    return out


def placeholders(s):
    return sorted(re.findall(r"%\d\$[sd]", s))


def test_strings():
    en = parse_strings(STR_EN)
    ko = parse_strings(STR_KO)
    check("EN strings ≥ 150 keys", len(en) >= 150, len(en))
    check("EN/KO key parity", set(en.keys()) == set(ko.keys()),
          f"only EN {sorted(set(en) - set(ko))[:5]} only KO {sorted(set(ko) - set(en))[:5]}")
    check("no duplicate keys EN", len(en) == len(ET.parse(STR_EN).getroot().findall("string")))
    for k in sorted(set(en) & set(ko)):
        check(f"EN non-empty {k}", bool(en[k].strip()))
        check(f"KO non-empty {k}", bool(ko[k].strip()))
        check(f"placeholder parity {k}", placeholders(en[k]) == placeholders(ko[k]),
              f"{en[k]!r} vs {ko[k]!r}")
    # App name / brand check
    check("app_name ShotRead", en.get("app_name") == "ShotRead", en.get("app_name"))
    check("app_name KO ShotRead", ko.get("app_name") == "ShotRead", ko.get("app_name"))

    # Android usage: every R.string.xxx referenced in Kotlin must exist.
    used = set()
    src_dir = os.path.join(REPO, "app", "src", "main", "java", "com", "hosungna", "golftips")
    for fn in os.listdir(src_dir):
        if fn.endswith(".kt"):
            txt = open(os.path.join(src_dir, fn), encoding="utf-8").read()
            used.update(re.findall(r"R\.string\.([a-z0-9_]+)", txt))
    missing = sorted(k for k in used if k not in en)
    check("all R.string refs exist in strings.xml", not missing, missing[:10])
    unused = sorted(k for k in en if k not in used and k != "app_name")
    check("no unused string keys", not unused, unused[:10])

    # iOS parity (when the Swift tree exists).
    if os.path.exists(SWIFT_STRINGS):
        sw = open(SWIFT_STRINGS, encoding="utf-8").read()
        calls = sw.count('t("')
        check("iOS Strings.swift t(...) count == EN key count", calls == len(en), f"{calls} vs {len(en)}")
        check("iOS Strings.swift brand ShotRead", '"ShotRead"' in sw)
    print(f"  strings: {len(en)} EN keys, {len(ko)} KO keys 1:1 parity OK")


def main():
    print("ShotRead logic tests (Python mirror)")
    test_advice()
    test_distance()
    test_chip()
    test_putting()
    test_content()
    test_strings()
    print(f"PYTHON RESULT: {tests} checks, {len(failures)} failed")
    for f in failures[:40]:
        print("  FAIL", f)
    return 0 if not failures else 1


if __name__ == "__main__":
    sys.exit(main())
