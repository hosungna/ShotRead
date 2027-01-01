#!/usr/bin/env python3
"""ShotRead UI strings — single source for:
  - app/src/main/res/values/strings.xml        (English, default)
  - app/src/main/res/values-ko/strings.xml      (Korean)
  - ../golftips-ios-repo/GolfTips/Strings.swift (SwiftUI mirror; one `t(...)` per key)

Placeholders use Android syntax (%1$s, %2$s, %1$d, %2$d; literal % as %%). The Swift
generator converts them to Swift string interpolation.

Run:  python3 golftips-repo/tools/make_strings.py
"""
import os
import re

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WS = os.path.dirname(REPO)
EN_XML = os.path.join(REPO, "app", "src", "main", "res", "values", "strings.xml")
KO_XML = os.path.join(REPO, "app", "src", "main", "res", "values-ko", "strings.xml")
SWIFT = os.path.join(WS, "golftips-ios-repo", "GolfTips", "Strings.swift")

# key: (English, 한국어)
S = {
    # ── Chrome ──────────────────────────────────────────────────────────────
    "app_name": ("ShotRead", "ShotRead"),
    "lang_ko": ("KO", "KO"),
    "lang_en": ("EN", "EN"),
    "unit_yd": ("yd", "yd"),
    "unit_m": ("m", "m"),
    "sunlight": ("Sunlight", "햇빛"),
    "hand_right": ("RH", "오른손"),
    "hand_left": ("LH", "왼손"),
    "tab_advice": ("Advice", "상황 조언"),
    "tab_distance": ("Distance", "거리"),
    "tab_chipping": ("Chipping", "칩샷"),
    "tab_putting": ("Putting", "퍼팅"),
    "tab_tips": ("Tips", "팁"),
    "tab_saved": ("Saved", "즐겨찾기"),
    "save": ("Save", "저장"),
    "cancel": ("Cancel", "취소"),
    "reset": ("Reset", "초기화"),

    # ── Advice tab ──────────────────────────────────────────────────────────
    "advice_presets": ("Quick picks", "빠른 선택"),
    "preset_green_rough": ("Green-side rough", "그린 옆 러프"),
    "preset_below_front": ("Ball below feet + front pin", "공 발 아래 + 앞 핀"),
    "preset_bunker20": ("Bunker 20 yd", "벙커 20yd"),
    "preset_back_down": ("Back pin + downhill", "뒤 핀 + 내리막"),
    "preset_uphill_head": ("Uphill + headwind", "오르막 + 맞바람"),
    "preset_front_hazard": ("Front pin + front hazard", "앞 핀 + 앞 해저드"),
    "pin_distance": ("Distance to pin", "핀까지 거리"),
    "approx_m": ("≈ %1$s m", "≈ %1$s m"),
    "slope_label": ("Slope", "경사 라이"),
    "slope_level": ("Level", "평지"),
    "slope_up": ("Uphill", "오르막 라이"),
    "slope_down": ("Downhill", "내리막 라이"),
    "sev_light": ("Light", "약하게"),
    "sev_medium": ("Medium", "보통"),
    "sev_heavy": ("Heavy", "강하게"),
    "sidehill_label": ("Lie slope (sidehill)", "공과 발의 높이"),
    "side_flat": ("Level lie", "발과 같은 높이"),
    "side_above": ("Ball above feet", "공이 발 위"),
    "side_below": ("Ball below feet", "공이 발 아래"),
    "surface_label": ("Ground", "공이 놓인 곳"),
    "surf_fairway": ("Fairway", "페어웨이"),
    "surf_rough": ("Rough", "러프"),
    "surf_deep": ("Deep rough", "깊은 러프"),
    "surf_bunker": ("Bunker", "벙커"),
    "surf_hardpan": ("Hardpan", "맨땅·하드팬"),
    "pin_label": ("Pin position", "핀 위치 (깃발)"),
    "pin_front": ("Front pin", "앞 핀"),
    "pin_mid": ("Middle pin", "가운데 핀"),
    "pin_back": ("Back pin", "뒤 핀"),
    "pin_center": ("Center", "중앙"),
    "pin_left": ("Left side", "왼쪽 구석"),
    "pin_right": ("Right side", "오른쪽 구석"),
    "wind_label": ("Wind", "바람"),
    "wind_calm": ("Calm", "바람 없음"),
    "wind_head": ("Headwind", "맞바람"),
    "wind_tail": ("Tailwind", "뒷바람"),
    "wind_from_left": ("From left →", "왼쪽에서 바람 →"),
    "wind_from_right": ("← From right", "← 오른쪽에서 바람"),
    "wind_5": ("~5 mph", "~5 mph"),
    "wind_10": ("~10 mph", "~10 mph"),
    "wind_15": ("15+ mph", "15+ mph"),
    "hazard_label": ("Hazard", "해저드"),
    "hazard_none": ("None", "없음"),
    "hazard_front": ("Front", "앞"),
    "hazard_left": ("Left", "왼쪽"),
    "hazard_right": ("Right", "오른쪽"),
    "hazard_long": ("Long", "뒤"),
    "elev_temp": ("Elevation & temp", "고도·기온"),
    "elevation_label": ("Elevation (ft)", "고도 (ft)"),
    "temp_label": ("Temperature (°F)", "기온 (°F)"),
    "bag_button": ("My Bag", "내 골프 백"),
    "bag_title": ("My Bag", "내 골프 백"),
    "bag_hint": ("Carry distance per club (%1$s). Turn a club off to leave it out of picks.", "클럽별 평균 비거리(%1$s)를 입력하세요. 끈 클럽은 추천에서 빠집니다."),
    "bag_reset": ("Reset to defaults", "기본값으로"),
    "bag_invalid": ("Enter distances between 0 and 400 %1$s", "0~400 %1$s 사이 거리를 입력하세요"),
    "aim_left": ("Aim L %1$s", "L %1$s 조준"),
    "aim_right": ("Aim R %1$s", "R %1$s 조준"),
    "aim_pin": ("At the pin", "핀 조준"),
    "aim_left_val": ("L %1$s", "L %1$s"),
    "aim_right_val": ("R %1$s", "R %1$s"),
    "aim_at_val": ("at the pin", "핀 조준"),
    "summary_arrow": ("%1$s → %2$s", "%1$s → %2$s"),
    "card_plays_like": ("Plays like %1$s", "플레이 %1$s"),
    "club_full": ("Full swing as usual", "평소 클럽 그대로"),
    "club_soft": ("Take about %1$s off", "%1$s 정도 줄여 부드럽게"),
    "club_half": ("Half swing", "하프 스윙"),
    "club_hard": ("Full swing — all of it", "풀 스윙 — 힘껏"),
    "club_desc": ("Your %1$s carry is %2$s · plays-like is %3$s.", "내 %1$s 거리는 %2$s · 플레이 거리는 %3$s."),
    "club_none": ("Turn on clubs in My Bag", "내 골프 백에서 클럽을 켜세요"),
    "sec_target": ("Landing target", "착지 지점"),
    "land_short": ("Land %1$s short of the pin", "핀보다 %1$s 앞에 착지"),
    "land_at": ("Land at the pin", "핀에 바로 착지"),
    "land_long": ("Land %1$s past the pin", "핀보다 %1$s 뒤에 착지"),
    "sec_ball": ("Ball position", "볼 위치"),
    "sec_thought": ("One swing thought", "스윙 생각 하나"),
    "sec_miss": ("Biggest miss to avoid", "가장 큰 실수"),
    "why_title": ("Why this calculation?", "왜 이렇게 계산했나요?"),
    "why_hide": ("Hide breakdown", "계산 과정 접기"),
    "bk_pin": ("Pin distance", "핀 거리"),
    "bk_slope": ("Slope · %1$s", "경사 · %1$s"),
    "bk_wind": ("Wind · %1$s", "바람 · %1$s"),
    "bk_surface": ("Ground · %1$s", "지면 · %1$s"),
    "bk_elev": ("Elevation · %1$s ft", "고도 · %1$s ft"),
    "bk_temp": ("Temp · %1$s°F", "기온 · %1$s°F"),
    "bk_hazard": ("Hazard · %1$s", "해저드 · %1$s"),
    "bk_plays": ("Plays-like net", "플레이 거리 합계"),
    "bk_aim_wind": ("Crosswind aim", "옆바람 보정"),
    "bk_aim_sidehill": ("Sidehill aim", "경사면 보정"),
    "bk_aim_pin": ("Pin side aim", "핀 좌우 보정"),
    "bk_aim_hazard": ("Hazard keep-away", "해저드 회피"),
    "bk_aim_total": ("Net aim", "최종 조준"),
    "note_hint": ("Note (optional) — e.g. hole 7, usually short from here", "내 메모 (선택) — 예: 7번 홀, 이 라이에서 자주 짧음"),
    "save_shot": ("Save this shot", "이 샷 저장"),
    "shot_saved": ("Shot saved to the Saved tab", "샷을 즐겨찾기에 저장했습니다"),
    "ball_center": ("Ball center — normal stance", "볼 가운데 — 평소 어드레스"),
    "ball_forward": ("Ball slightly forward — normal stance", "볼 살짝 앞쪽 — 평소 어드레스"),
    "ball_back": ("Ball slightly back — slightly wider stance", "볼 살짝 뒤쪽 — 스탠스 조금 넓게"),
    "ball_choke_tall": ("Choke up 1 inch, stand taller", "그립 1인치 짧게, 허리 펴고 서기"),
    "ball_bend_knee": ("Bend knees, ball slightly back", "무릎 굽히고 볼 살짝 뒤쪽"),
    "ball_bunker": ("Open the face, ball forward, hit the sand behind", "페이스 열고 볼 앞쪽 — 모래를 먼저 치기"),
    "ball_rough_back": ("Ball slightly back — clean contact first", "볼 살짝 뒤쪽 — 공부터 깨끗하게"),
    "ball_deep_back": ("Ball slightly back, steep swing", "볼 살짝 뒤쪽 — 가파르게 내려치기"),
    "ball_hardpan_back": ("Ball slightly back — sweep it clean", "볼 살짝 뒤쪽 — 쓸어 치기"),
    "thought_default": ("Tempo is set — pick the target and swing", "템포는 일정하게, 조준점만 보고 치세요"),
    "thought_uphill": ("Let the hill lift the ball — don't add loft", "오르막이 공을 띄워 줍니다 — 로프트를 더하지 마세요"),
    "thought_downhill": ("Swing easy — the slope adds run", "힘 빼고 부드럽게 — 내리막이 굴러갑니다"),
    "thought_above": ("Swing within yourself against the hill", "경사 반대로 스윙 — 힘을 줄이세요"),
    "thought_below": ("Stay tall and turn through", "허리 펴고 끝까지 회전"),
    "thought_head": ("Quiet hands — take enough club", "손목 쓰지 말고 클럽을 크게"),
    "thought_tail": ("Smooth tempo — let it release", "부드럽게 — 공이 더 날아갑니다"),
    "thought_cross_right": ("Start the ball right of the pin and hold the line", "핀 오른쪽에서 시작해 라인을 유지"),
    "thought_cross_left": ("Start the ball left of the pin and hold the line", "핀 왼쪽에서 시작해 라인을 유지"),
    "thought_bunker": ("Accelerate through the sand", "모래를 지나며 끝까지 가속"),
    "thought_deep": ("Steep down and through — get it out", "가파르게 내려쳐 탈출"),
    "thought_rough": ("Ball first, then grass", "공 먼저, 잔디는 나중"),
    "thought_hardpan": ("Pick it clean with a smooth tempo", "깨끗하게 쓸어 치되 템포는 부드럽게"),
    "thought_hazard_front": ("Carry the hazard — one more club, commit", "해저드를 넘겨야 합니다 — 한 클럽 크게, 과감하게"),
    "miss_default": ("No target — swinging without a spot", "조준점 없이 대충 치는 것 — 목표를 정하고 치세요"),
    "miss_short": ("Coming up short — take enough club", "짧게 떨어지는 것 — 클럽을 충분히"),
    "miss_long": ("Flying the green — the slope adds run", "길게 넘어가는 것 — 내리막은 더 굴러갑니다"),
    "miss_left": ("Pushed left", "왼쪽으로 밀리는 것"),
    "miss_right": ("Pushed right", "오른쪽으로 밀리는 것"),
    "miss_front_hazard": ("Short into the front hazard", "앞 해저드에 빠지는 것"),
    "miss_long_hazard": ("Long over the back", "뒤쪽으로 길게 넘어가는 것"),
    "miss_left_hazard": ("Left into the hazard", "왼쪽 해저드로 빠지는 것"),
    "miss_right_hazard": ("Right into the hazard", "오른쪽 해저드로 빠지는 것"),
    "miss_thin": ("Blading it — get the ball first", "뒷면 맞아 날아가는 것 — 공부터"),
    "miss_fat": ("Hitting it fat — ball first", "뒤땅 치는 것 — 공 먼저"),
    "miss_wind_short": ("Short in the wind", "바람에 밀려 짧아지는 것"),
    "miss_wind_long": ("Flying over the green", "뒷바람에 밀려 넘어가는 것"),

    # ── Distance tab ────────────────────────────────────────────────────────
    "dist_title": ("Distance", "거리"),
    "dist_sub": ("Measure the flagstick in a photo — or try the built-in sample scene.", "사진 속 깃대로 거리 재기 — 기본 샘플 장면으로 바로 써볼 수 있습니다."),
    "dist_sample": ("Sample 140 yd scene", "140yd 샘플 장면"),
    "dist_pick": ("Pick a photo", "사진 불러오기"),
    "dist_photo_error": ("Couldn't read that photo. Try another.", "사진을 읽지 못했습니다. 다른 사진을 시도해 보세요."),
    "dist_hint": ("Tap the TOP of the flagstick, then its BASE at the hole. Drag a pin or nudge 1 px.", "깃대 꼭대기를 탭한 뒤 바닥(홀)을 탭하세요. 핀을 끌거나 1픽셀씩 조정할 수 있습니다."),
    "dist_pin_top": ("TOP", "위"),
    "dist_pin_base": ("BASE", "아래"),
    "dist_zoom": ("Zoom", "확대"),
    "dist_zoom_fit": ("Fit", "전체"),
    "dist_nudge": ("Nudge 1 px", "1픽셀 조정"),
    "dist_need_both": ("Place both pins to measure", "두 핀을 모두 놓으면 거리가 계산됩니다"),
    "dist_straight": ("Straight", "직선 거리"),
    "dist_plays": ("Plays like", "경사 적용"),
    "dist_range": ("Likely range", "오차 범위"),
    "dist_lens": ("Lens", "렌즈"),
    "dist_slope_title": ("Slope · Plays Like", "경사 · 플레이 보정"),
    "dist_slope_off": ("off", "끔"),
    "dist_slope_level": ("Level", "평지"),
    "dist_use": ("Use this distance", "이 거리로 조언 보기"),
    "dist_used": ("Sent %1$s to Advice", "%1$s 거리를 상황 조언으로 보냈습니다"),
    "dist_note": ("Photo estimate — not tournament-legal. A laser rangefinder measures straight-line distance directly.", "사진 추정치이며 대회 규정상 거리측정기가 아닙니다. 레이저 거리측정기는 직선 거리를 직접 잽니다."),
    "cal_title": ("Calibrate this lens", "이 렌즈 보정"),
    "cal_body": ("Stand at a known distance from the flagstick, mark it, and the app saves a scale factor for the selected lens.", "깃대까지 거리를 아는 지점에서 깃대를 표시하면 선택한 렌즈의 배율이 저장됩니다."),
    "cal_known": ("Known distance (%1$s)", "아는 거리 (%1$s)"),
    "cal_save": ("Save calibration", "보정 저장"),
    "cal_invalid": ("Enter a distance between 10 and 400 %1$s", "10~400 %1$s 사이 거리를 입력하세요"),
    "cal_clear": ("Clear calibration", "보정 지우기"),
    "cal_active": ("Calibrated ×%1$s", "보정됨 ×%1$s"),
    "cal_none": ("Not calibrated", "보정 안 됨"),
    "cal_button": ("Calibrate", "보정"),

    # ── Chipping tab ────────────────────────────────────────────────────────
    "chip_title": ("Chipping: Roll vs. Fly", "칩샷: 굴리기 vs 띄우기"),
    "chip_sub": ("Same spot — totally different roll-out. Compare both, then tap a checkpoint to jump the pose.", "같은 자리에서도 굴리기와 띄우기는 클럽, 착지 지점, 굴러가는 거리가 완전히 다릅니다. 애니메이션으로 비교하고, 단계를 눌러 자세를 확인하세요."),
    "chip_view_both": ("Both", "둘 다 보기"),
    "chip_view_run": ("Bump-and-Run", "굴리기 (범프앤런)"),
    "chip_view_high": ("High Soft", "띄우기 (하이 소프트)"),
    "chip_types_label": ("7 chip shots", "7가지 칩샷"),
    "chip_play": ("Play", "재생"),
    "chip_pause": ("Pause", "일시정지"),
    "chip_slowmo": ("0.5×", "0.5×"),
    "chip_frame": ("Frame", "프레임"),
    "chip_carry_roll": ("Carry %1$s · Roll %2$s", "캐리 %1$s · 굴림 %2$s"),
    "chip_ratio": ("Carry %1$d%% : Roll %2$d%%", "캐리 %1$d%% : 굴림 %2$d%%"),
    "chip_club": ("Club: %1$s", "클럽: %1$s"),
    "chip_landing_ring": ("Landing ring = %1$s", "착지 링 = %1$s"),
    "chip_verdict_title": ("Which is safer here?", "여기서는 어느 쪽이 더 안전할까요?"),
    "chip_verdict_body": ("On a clean lie with room in front, Bump-and-Run is the safer play — a forgiving 25:75 ratio that rolls out like a putt and survives a slightly heavy or thin strike. High Soft (80:20) is the tool when you must carry a bunker, rough or ridge and stop the ball quickly — but it demands a clean strike. When in doubt: roll it.", "앞이 깨끗하면 굴리기(범프앤런)가 더 안전합니다. 25:75 비율이라 퍼트처럼 굴러가고 살짝 두껍게 맞아도 버텨 줍니다. 띄우기(80:20)는 벙커·러프·언덕을 넘겨 공을 빨리 세워야 할 때 쓰는 도구지만 깨끗한 임팩트가 필요합니다. 고민되면 굴리세요."),
    "chip_how_title": ("How to do it", "하는 방법"),
    "chip_step_setup": ("Setup", "어드레스"),
    "chip_step_backswing": ("Backswing", "백스윙"),
    "chip_step_impact": ("Impact", "임팩트"),
    "chip_step_follow": ("Follow-through", "팔로스루"),
    "chip_step_finish": ("Finish", "피니시"),
    "chip_checklist": ("Checkpoints", "체크리스트"),
    "chip_swing_length": ("Swing length", "스윙 크기"),
    "chip_landing_spot": ("Landing spot", "착지 지점"),
    "chip_fault": ("Common fault", "흔한 실수"),
    "chip_fix": ("Fix", "해결법"),
    "chip_drill": ("Practice drill", "연습 드릴"),
    "chip_best_for": ("Best when", "이럴 때 좋아요"),
    "chip_total": ("Total %1$s", "총 %1$s"),
    "chip_risk": ("Difficulty %1$d / 3", "난이도 %1$d / 3"),

    # ── Putting tab ─────────────────────────────────────────────────────────
    "put_title": ("Putting", "퍼팅"),
    "put_speed_title": ("Speed rule: uphill firm, downhill die", "스피드 원칙: 오르막은 단단하게, 내리막은 죽이듯"),
    "put_speed_body": ("Uphill: roll it 12–18 inches past the hole — never leave it short. Downhill: die it at the hole, 6–12 inches past at most, because the slope keeps it creeping. Level: 15–18 inches past. Keep the same pace on every stroke — only the length of the backswing changes.", "오르막: 홀을 12~18인치 지나칠 만큼 단단하게 — 절대 짧게 남기지 마세요. 내리막: 홀에서 겨우 멈출 만큼 죽이듯, 최대 6~12인치만 지나가게 — 경사가 계속 공을 굴립니다. 평지: 15~18인치 지나치게. 모든 스트로크의 세기는 같게, 백스윙 길이만 바꾸세요."),
    "put_calc_title": ("High-side aim calculator", "높은 쪽(하이 사이드) 조준 계산기"),
    "put_length": ("Putt length", "퍼트 거리"),
    "put_slope": ("Break", "브레이크 방향"),
    "put_breaks_left": ("Breaks left", "왼쪽으로 꺾임"),
    "put_breaks_straight": ("Straight", "곧게"),
    "put_breaks_right": ("Breaks right", "오른쪽으로 꺾임"),
    "put_slope_label": ("Slope", "경사"),
    "put_slope_slight": ("Slight 1%", "약함 1%"),
    "put_slope_medium": ("Medium 2%", "보통 2%"),
    "put_slope_strong": ("Strong 3.5%", "강함 3.5%"),
    "put_stimp": ("Green speed (stimp)", "그린 스피드 (스팀프)"),
    "put_pace": ("Pace", "속도감"),
    "put_pace_firm": ("Firm", "단단히"),
    "put_pace_normal": ("Normal", "보통"),
    "put_pace_die": ("Die", "죽이듯"),
    "put_result_aim_left": ("Aim %1$s left of the hole", "홀 왼쪽으로 %1$s 조준"),
    "put_result_aim_right": ("Aim %1$s right of the hole", "홀 오른쪽으로 %1$s 조준"),
    "put_result_straight": ("Straight — aim at the hole", "곧게 — 홀을 보고 치세요"),
    "put_result_break": ("Break ≈ %1$s", "브레이크 ≈ %1$s"),
    "put_high_side": ("High side = %1$s", "하이 사이드(높은 쪽) = %1$s"),
    "put_inches": ("%1$s in", "%1$s in"),
    "put_lag_title": ("Lag-zone target", "라그존 목표"),
    "put_lag_body": ("From %1$s, leave it inside the %2$s circle — the goal is a tap-in, not a three-putt.", "%1$s 거리에서는 %2$s 원 안에 떨어뜨리세요 — 목표는 탭인 퍼트, 쓰리퍼트가 아닙니다."),
    "put_lag_past": ("Roll it about %1$s past the hole and let it die in the circle.", "홀을 약 %1$s 지날 정도로 굴려 원 안에서 멈추게 하세요."),
    "put_lag_rule": ("Lag putts: target the high side of the circle — the slope carries the ball back toward the hole.", "긴 퍼트: 원의 높은 쪽을 목표로 — 경사가 공을 홀 쪽으로 데려갑니다."),
    "put_grain_title": ("Grain & break tips", "잔디 결·브레이크 팁"),

    # ── Tips tab ────────────────────────────────────────────────────────────
    "tips_title": ("Tips", "팁"),
    "tips_search": ("Search tips", "팁 검색"),
    "tip_cat_all": ("All", "전체"),
    "tip_cat_driving": ("Driving", "드라이버"),
    "tip_cat_irons": ("Irons", "아이언"),
    "tip_cat_wedges": ("Wedges", "웨지"),
    "tip_cat_sand": ("Sand", "벙커"),
    "tip_cat_putting": ("Putting", "퍼팅"),
    "tip_cat_course": ("Course management", "코스 공략"),
    "tips_empty": ("No tips match that search.", "검색 결과가 없습니다."),
    "tip_note_hint": ("Your note…", "내 메모…"),
    "tip_note_save": ("Save note", "메모 저장"),
    "tip_note_remove": ("Remove note", "메모 삭제"),
    "tip_count": ("%1$d tips", "팁 %1$d개"),

    # ── Saved tab ───────────────────────────────────────────────────────────
    "saved_title": ("Saved", "즐겨찾기"),
    "saved_tips_header": ("Favorite tips", "즐겨찾기한 팁"),
    "saved_tips_empty": ("No favorite tips yet — tap ☆ on a tip to keep it here.", "아직 즐겨찾기한 팁이 없습니다 — 팁의 ☆를 누르면 여기에 모입니다."),
    "saved_shots_header": ("My shot notes", "내 샷 메모"),
    "saved_shots_empty": ("No saved shots yet — set up a shot in Advice and tap Save this shot.", "저장한 샷이 없습니다 — 상황 조언에서 세팅한 뒤 이 샷 저장을 누르세요."),
    "saved_cross_title": ("Tip", "알아두기"),
    "saved_cross_body": ("Measure the flagstick in Distance, then tap Use this distance to send it straight to Advice. Everything works offline — no account, no sign-in.", "거리 탭에서 깃대를 재고 '이 거리로 조언 보기'를 누르면 상황 조언으로 바로 넘어갑니다. 모든 기능은 오프라인으로 동작하며 계정이나 로그인이 필요 없습니다."),
    "saved_disclaimer": ("ShotRead is a guide, not a laser rangefinder. Distances and adjustments are estimates — trust your swing.", "ShotRead는 안내 도구이며 레이저 거리측정기가 아닙니다. 거리와 보정값은 추정치입니다 — 내 스윙을 믿으세요."),
    "saved_delete_shot": ("Delete shot", "샷 삭제"),
    "saved_shot_meta": ("Pin %1$s → %2$s · %3$s", "핀 %1$s → %2$s · %3$s"),
}


def and_escape(s):
    s = s.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def write_xml(path, idx, header):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    if header:
        lines.append(f"    <!-- {header} -->")
    for k, pair in S.items():
        v = pair[idx]
        lines.append(f'    <string name="{k}">{and_escape(v)}</string>')
    lines.append("</resources>")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


PH = re.compile(r"%(\d)\$([sd])")


def swift_escape(s):
    return s.replace("\\", "\\\\").replace('"', '\\"')


def swift_interp(s):
    """Android placeholders → Swift interpolation with named args a, b; %% → %."""
    out = s.replace("%%", "\u0000")
    out = out.replace("%1$s", "\\(a)").replace("%1$d", "\\(a)")
    out = out.replace("%2$s", "\\(b)").replace("%2$d", "\\(b)")
    return out.replace("\u0000", "%")


def write_swift(path):
    lines = [
        "import Foundation",
        "",
        "/// Every visible label in ShotRead, in the chosen in-app language (KO / EN).",
        "/// GENERATED by golftips-repo/tools/make_strings.py — mirrors res/values/strings.xml",
        "/// and res/values-ko/strings.xml one key for one `t(...)` call.",
        "struct Strings {",
        "    let lang: Lang",
        "    var isKO: Bool { lang == .KO }",
        "    private func t(_ en: String, _ ko: String) -> String { isKO ? ko : en }",
        "",
    ]
    for k, (en, ko) in S.items():
        nums = sorted(set(int(m.group(1)) for m in PH.finditer(en)))
        sen = swift_interp(swift_escape(en))
        sko = swift_interp(swift_escape(ko))
        if not nums:
            lines.append(f'    var {k}: String {{ t("{sen}", "{sko}") }}')
        elif nums == [1]:
            lines.append(f'    func {k}(_ a: String) -> String {{ t("{sen}", "{sko}") }}')
        else:
            lines.append(f'    func {k}(_ a: String, _ b: String) -> String {{ t("{sen}", "{sko}") }}')
    lines.append("}")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def main():
    write_xml(EN_XML, 0, "ShotRead — English (default). Generated by golftips-repo/tools/make_strings.py")
    write_xml(KO_XML, 1, "ShotRead — 한국어. Generated by golftips-repo/tools/make_strings.py")
    print(f"wrote {EN_XML} + {KO_XML}: {len(S)} keys each")
    if os.path.isdir(os.path.dirname(SWIFT)):
        write_swift(SWIFT)
        print(f"wrote {SWIFT}: {len(S)} entries")


if __name__ == "__main__":
    main()
