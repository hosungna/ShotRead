# ShotRead — Golf Caddie Tips (Android)

**ShotRead** (store title: **ShotRead — Golf Caddie Tips** / KO: **ShotRead — 골프 캐디 팁**) is a free, 100 % offline all-in-one golf caddie guide: lie & shot advice, photo flagstick distance, chipping animation, putting break calculator, 24 tips and a personal My Bag — in English and 한국어 with a high-contrast Sunlight mode.

**Package:** `com.hosungna.golftips` · **Version:** 1.0.0 (versionCode 1) · **minSdk 26 / targetSdk 36 / compileSdk 36**
(Repo folder & iOS Xcode project keep the working name `golftips` / `GolfTips.xcodeproj`; every visible name is **ShotRead** via `@string/app_name`.)

Build stack: Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01 (material3, material-icons-core 1.7.6), activity-compose 1.10.0, lifecycle-runtime-ktx 2.8.7, core-ktx 1.15.0, play-services-ads 23.6.0, Gradle 8.10.2. `enableSplit = false`, `ndk.abiFilters = arm64-v8a, armeabi-v7a`.

## The 6 tabs

1. **Advice (상황 조언)** — stacked condition chips: slope (Level / Uphill / Downhill + Light·Medium·Heavy), sidehill (Flat / Ball above feet / Ball below feet + severity), ground (Fairway / Rough / Deep rough / Bunker / Hardpan), pin (Front / Middle / Back + Center / Left / Right), wind (Calm / Head / Tail / From left→ / ←From right + ~5 / ~10 / 15+ mph), hazard (None / Front / Left / Right / Long), Elevation-ft & Temperature-°F toggle, **RH | LH** toggle, **yd | m** toggle, pin-distance slider with ±5 / ±10 buttons, **6 Quick Picks** + Reset, **one combined advice card** (plays-like net yardage, club from My Bag, aim offset `L 3yd`, landing target, ball position, one swing thought, biggest miss to avoid, expandable **"Why this calculation?"** breakdown), optional note + **Save this shot**, and an editable **My Bag** (14 clubs D→LW, carry distance + active switch, persisted). The **sticky mini-summary bar** at the top shows `166yd · 6i · L 3yd` and `150yd → 166yd`.
2. **Distance (거리)** — PinRange flagstick math reused: built-in **sample 140 yd scene** (1080×1440, 2× lens) or **pick a photo** (system photo picker, no permissions); tap TOP then BASE (or drag), zoom 1×/2×/4× with a magnifier loupe around the active pin, 1-px nudge pad, lens chips 1×/2×/3×, per-lens calibration, slope slider ±15° → straight distance, honest uncertainty range and plays-like — **"Use this distance"** pushes the yardage (and the measured slope as the nearest Advice slope chip) straight into Advice and the sticky summary.
3. **Chipping (칩샷)** — animated side-by-side **Bump-and-Run (25:75) vs High Soft (80:20)** Canvas animation (ball flight, landing ring, bounce/check/roll, golfer pose with club loft), **7 chip shot types** (Bump-and-Run, High Soft, Standard Chip, Low Check, Toe-Down Bump, Flop, Putter-Style Chip), Play/Pause, 0.5× slow-mo, frame-step slider, **5 checkpoints** (Setup → Backswing → Impact → Follow-through → Finish) that jump the pose and show checklist, swing length, landing spot, common fault/fix and a practice drill, plus the "Which is safer?" verdict.
4. **Putting (퍼팅)** — uphill-firm / downhill-die speed rule, **high-side aim calculator** (putt length 2–60 ft, break direction, slope 1 / 2 / 3.5 %, stimp 7–13, pace Firm/Normal/Die) with a top-down diagram, **lag-zone target guide** (1/2/3 ft circle), and 6 grain & break tips.
5. **Tips (팁)** — **24 illustrated tips** across Driving, Irons, Wedges, Sand, Putting and Course management; category filter, search, favorite star and personal notes (persisted).
6. **Saved (즐겨찾기)** — favorite tips (with notes), saved shot notes (timestamp, pin → plays-like, club, aim, condition line, note, delete), cross-link note, and the short estimate disclaimer.

Design: Masters Emerald & Cream (cream `#F8F4E9`, emerald `#1E5B41`, brass gold `#C29B45`) + one-tap **Sunlight** high-contrast mode (white/black, `#0A3D2A`). Every label goes through `LocalStrings` + `key(lang)` for a live EN | KO switch; `values/` and `values-ko/` hold **263 keys each, 1:1 parity** (generated from `tools/make_strings.py`).

## Advice engine math (`Core.kt`, mirrored in `tools/logic_test.py` and iOS `Core.swift`)

- **Slope** (same as PinRange): θ = 3° / 6° / 10°; plays = d·cosθ + 1.0·d·sinθ uphill, d·cosθ − 0.7·d·sinθ downhill.
- **Wind**: headwind +0.65 % per mph, tailwind −0.40 % per mph of the pin distance; crosswind: no distance change, aim shift 0.45 % of distance per mph (from left → aim left, clockwise push right).
- **Surface**: rough +4 %, deep rough +10 %, bunker +15 %, hardpan −4 %.
- **Elevation & temp** (toggle): −1 % per 1,000 ft; +1 % per 10 °F below 70 °F (clamped 0–10,000 ft, 20–120 °F).
- **Hazard**: front +3 yd (carry it) & land +2; long −3 yd & land −2; left/right shift aim ±4 yd away.
- **Aim** = crosswind + sidehill (RH: ball above feet aim right 2.5/5/7.5 yd; below feet aim left; **LH mirrors**) + pin side ±3 yd + hazard ±4 yd.
- **Landing target** = pin depth (front −2 / mid 0 / back +2) + hazard.
- **Club**: nearest active club in My Bag (tie → longer); note FULL (±3 yd), SOFT (club longer, ≥ 75 % ratio), HALF (< 75 %), HARD (plays-like longer than the club).
- **Quick Picks** (6): green-side rough 30 yd · ball below feet + front pin 140 yd · bunker 20 yd · back pin + downhill 165 yd · uphill + headwind 155 yd · front pin + front hazard 145 yd.

## AdMob IDs (live)

| File | What | Value |
|---|---|---|
| `app/src/main/AndroidManifest.xml` | `com.google.android.gms.ads.APPLICATION_ID` | `ca-app-pub-2947983745736162~4620244464` |
| `app/src/main/java/com/hosungna/golftips/MainActivity.kt` | `ADMOB_BANNER_UNIT_ID` | `ca-app-pub-2947983745736162/2089595682` |

AdMob app **ShotRead** (Android, console `4620244464`) under publisher `pub-2947983745736162`; banner ad unit **ShotRead Banner**.

The banner sits above the bottom tab bar with `navigationBarsPadding()`; failures are caught so the app works offline.

## Build & test

```bash
export JAVA_HOME=/workspace/.toolchain/jdk-17.0.21.1+2 ANDROID_HOME=/workspace/.android-sdk \
       ANDROID_SDK_ROOT=/workspace/.android-sdk GRADLE_USER_HOME=/workspace/.gradle
cd golftips-repo && ./gradlew assembleDebug --no-daemon --max-workers=1
# → app/build/outputs/apk/debug/app-debug.apk  (copy: downloads/GolfTips-v1.0.0-debug-local.apk, 14,352,342 bytes)

python3 golftips-repo/tools/logic_test.py          # Python mirror: 1,824 checks, 0 failed
sh golftips-repo/tools/run_kotlin_harness.sh       # compiled Kotlin JVM harness: 347 passed, 0 failed
python3 golftips-repo/tools/make_content.py        # rewrites assets/content.json (+ iOS copy)
python3 golftips-repo/tools/make_strings.py        # rewrites values/ + values-ko/strings.xml (+ iOS Strings.swift)
python3 golftips-repo/tools/make_icons.py          # icons, feature graphic, Android mipmaps (+ iOS AppIcon)
```

## Project layout

```
golftips-repo/
  app/src/main/java/com/hosungna/golftips/
    Core.kt (pure logic) · Models.kt (content models) · Store.kt (JSON prefs + content loader)
    Theme.kt · Icons.kt · Components.kt · Labels.kt
    MainActivity.kt (root, header, tabs, AdMob, My Bag sheet)
    AdviceScreen.kt · DistanceScreen.kt · ChippingScreen.kt · PuttingScreen.kt · TipsScreen.kt · SavedScreen.kt
  app/src/main/assets/content.json   (24 tips · 7 chip types × 5 steps · 6 grain tips)
  app/src/main/res/values/strings.xml + values-ko/strings.xml   (263 keys each)
  tools/  logic_test.py · Harness.kt · run_kotlin_harness.sh · make_content.py · make_strings.py · make_icons.py · make_keystore.py
  .github/workflows/build.yml   privacy_policy.html   play_store_listing.md   keystore.properties.example
```

## Signing

Upload keystore: `downloads/golftips-upload.p12` — PKCS#12, RSA 2048, alias **golftips**, valid to 2054-05-19.
SHA-256 `DB:FF:4D:42:A4:D5:2C:65:A2:5D:40:C3:F8:D3:4B:ED:5B:4E:3D:F9:2A:E5:FF:DC:21:0B:CB:EE:DD:93:E9:3C`.
Password & base64 backup live in the vault as `GOLFTIPS_KEYSTORE_PASSWORD` and `GOLFTIPS_KEYSTORE_BASE64`.
For a local release build, copy `keystore.properties.example` → `keystore.properties` and fill it.
