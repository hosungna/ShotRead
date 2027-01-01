package com.hosungna.golftips

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Loads assets/content.json into [Content] (tips, chip types, putting grain tips). */
object ContentLoader {
    fun load(context: Context): Content {
        val raw = try {
            context.assets.open("content.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            ""
        }
        return parse(raw)
    }

    fun parse(raw: String): Content {
        if (raw.isBlank()) return Content(emptyList(), emptyList(), emptyList())
        return try {
            val root = JSONObject(raw)
            val tips = mutableListOf<Tip>()
            val tipsArr = root.optJSONArray("tips") ?: JSONArray()
            for (i in 0 until tipsArr.length()) {
                val o = tipsArr.getJSONObject(i)
                tips.add(
                    Tip(
                        id = o.optString("id"),
                        cat = o.optString("cat"),
                        titleEn = o.optString("titleEn"),
                        titleKo = o.optString("titleKo"),
                        bodyEn = o.optString("bodyEn"),
                        bodyKo = o.optString("bodyKo")
                    )
                )
            }
            val chips = mutableListOf<ChipType>()
            val chipArr = root.optJSONArray("chipTypes") ?: JSONArray()
            for (i in 0 until chipArr.length()) {
                val o = chipArr.getJSONObject(i)
                val steps = mutableListOf<ChipStep>()
                val sArr = o.optJSONArray("steps") ?: JSONArray()
                for (j in 0 until sArr.length()) {
                    val s = sArr.getJSONObject(j)
                    steps.add(
                        ChipStep(
                            checkEn = strList(s.optJSONArray("checkEn")),
                            checkKo = strList(s.optJSONArray("checkKo")),
                            lengthEn = s.optString("lengthEn"),
                            lengthKo = s.optString("lengthKo"),
                            landingEn = s.optString("landingEn"),
                            landingKo = s.optString("landingKo"),
                            faultEn = s.optString("faultEn"),
                            faultKo = s.optString("faultKo"),
                            fixEn = s.optString("fixEn"),
                            fixKo = s.optString("fixKo"),
                            drillEn = s.optString("drillEn"),
                            drillKo = s.optString("drillKo")
                        )
                    )
                }
                chips.add(
                    ChipType(
                        id = o.optString("id"),
                        nameEn = o.optString("nameEn"),
                        nameKo = o.optString("nameKo"),
                        clubEn = o.optString("clubEn"),
                        clubKo = o.optString("clubKo"),
                        carryPct = o.optInt("carryPct", 50),
                        loftDeg = o.optInt("loftDeg", 45),
                        peakPct = o.optInt("peakPct", 10),
                        bounces = o.optInt("bounces", 2),
                        risk = o.optInt("risk", 1),
                        bestEn = o.optString("bestEn"),
                        bestKo = o.optString("bestKo"),
                        steps = steps
                    )
                )
            }
            val grain = mutableListOf<GrainTip>()
            val gArr = root.optJSONArray("grainTips") ?: JSONArray()
            for (i in 0 until gArr.length()) {
                val g = gArr.getJSONObject(i)
                grain.add(GrainTip(g.optString("en"), g.optString("ko")))
            }
            Content(tips, chips, grain)
        } catch (_: Throwable) {
            Content(emptyList(), emptyList(), emptyList())
        }
    }

    private fun strList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) out.add(arr.optString(i))
        return out
    }
}

/** JSON persistence in SharedPreferences (settings_v1). */
object Store {

    fun loadSettings(prefs: android.content.SharedPreferences): AppSettings? {
        val json = prefs.getString(KEY_SETTINGS, null) ?: return null
        return settingsFromJson(json)
    }

    fun settingsToJson(s: AppSettings): String {
        val o = JSONObject()
        o.put("lang", s.lang.name)
        o.put("units", s.units.name)
        o.put("sunlight", s.sunlight)
        o.put("hand", s.hand.name)
        val bag = JSONArray()
        for (c in s.bag) bag.put(JSONObject().put("code", c.code).put("carryYd", c.carryYd).put("active", c.active))
        o.put("bag", bag)
        o.put("favTipIds", JSONArray(s.favTipIds))
        val notes = JSONObject()
        for ((k, v) in s.tipNotes) notes.put(k, v)
        o.put("tipNotes", notes)
        val shots = JSONArray()
        for (sh in s.savedShots) {
            shots.put(
                JSONObject()
                    .put("id", sh.id).put("createdAt", sh.createdAt).put("note", sh.note)
                    .put("playsLikeYd", sh.playsLikeYd).put("club", sh.club).put("aimYd", sh.aimYd)
                    .put("state", stateToJson(sh.state))
            )
        }
        o.put("savedShots", shots)
        val cal = JSONObject()
        for ((k, v) in s.calibration) cal.put(k, v)
        o.put("calibration", cal)
        return o.toString()
    }

    fun settingsFromJson(json: String?): AppSettings? {
        if (json.isNullOrBlank()) return null
        return try {
            val o = JSONObject(json)
            val lang = if (o.optString("lang", "EN") == "KO") Lang.KO else Lang.EN
            val units = if (o.optString("units", "YD") == "M") Units.M else Units.YD
            val hand = if (o.optString("hand", "RIGHT") == "LEFT") Hand.LEFT else Hand.RIGHT
            val bag = mutableListOf<BagClub>()
            val bagArr = o.optJSONArray("bag")
            if (bagArr != null) {
                for (i in 0 until bagArr.length()) {
                    val c = bagArr.optJSONObject(i) ?: continue
                    val code = c.optString("code")
                    val carry = c.optDouble("carryYd", 0.0)
                    if (code.isNotEmpty()) {
                        bag.add(BagClub(code, if (carry.isNaN()) 0.0 else carry, c.optBoolean("active", true)))
                    }
                }
            }
            // Merge with the default bag so a new default club appears, and keep known order.
            val merged = Core.DEFAULT_BAG.map { def ->
                bag.firstOrNull { it.code == def.code } ?: def
            }
            val favs = mutableListOf<String>()
            o.optJSONArray("favTipIds")?.let { arr -> for (i in 0 until arr.length()) favs.add(arr.optString(i)) }
            val notes = mutableMapOf<String, String>()
            o.optJSONObject("tipNotes")?.let { nobj ->
                val keys = nobj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = nobj.optString(k)
                    if (v.isNotBlank()) notes[k] = v
                }
            }
            val shots = mutableListOf<SavedShot>()
            o.optJSONArray("savedShots")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val so = arr.optJSONObject(i) ?: continue
                    val st = stateFromJson(so.optJSONObject("state")) ?: continue
                    shots.add(
                        SavedShot(
                            id = so.optString("id"),
                            createdAt = so.optLong("createdAt"),
                            state = st,
                            note = so.optString("note"),
                            playsLikeYd = so.optDouble("playsLikeYd", 0.0),
                            club = so.optString("club"),
                            aimYd = so.optDouble("aimYd", 0.0)
                        )
                    )
                }
            }
            val cal = mutableMapOf<String, Double>()
            o.optJSONObject("calibration")?.let { cobj ->
                val keys = cobj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = cobj.optDouble(k, Double.NaN)
                    if (!v.isNaN()) cal[k] = Core.clampCal(v)
                }
            }
            AppSettings(
                lang = lang, units = units, sunlight = o.optBoolean("sunlight", false), hand = hand,
                bag = if (bag.isEmpty()) Core.DEFAULT_BAG else merged,
                favTipIds = favs, tipNotes = notes, savedShots = shots, calibration = cal
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun stateToJson(s: AdviceState): JSONObject = JSONObject()
        .put("pinYd", s.pinYd).put("slopeDir", s.slopeDir.name).put("slopeSev", s.slopeSev.name)
        .put("sideHill", s.sideHill.name).put("sideSev", s.sideSev.name)
        .put("surface", s.surface.name).put("pinDepth", s.pinDepth.name).put("pinSide", s.pinSide.name)
        .put("windDir", s.windDir.name).put("windSpeed", s.windSpeed).put("hazard", s.hazard.name)
        .put("elevTempOn", s.elevTempOn).put("elevationFt", s.elevationFt).put("tempF", s.tempF)
        .put("hand", s.hand.name)

    fun stateFromJson(o: JSONObject?): AdviceState? {
        if (o == null) return null
        return AdviceState(
            pinYd = o.optDouble("pinYd", 150.0),
            slopeDir = enumOr(SlopeDir.values(), o.optString("slopeDir"), SlopeDir.LEVEL),
            slopeSev = enumOr(Severity.values(), o.optString("slopeSev"), Severity.MEDIUM),
            sideHill = enumOr(SideHill.values(), o.optString("sideHill"), SideHill.FLAT),
            sideSev = enumOr(Severity.values(), o.optString("sideSev"), Severity.LIGHT),
            surface = enumOr(Surface.values(), o.optString("surface"), Surface.FAIRWAY),
            pinDepth = enumOr(PinDepth.values(), o.optString("pinDepth"), PinDepth.MID),
            pinSide = enumOr(PinSide.values(), o.optString("pinSide"), PinSide.CENTER),
            windDir = enumOr(WindDir.values(), o.optString("windDir"), WindDir.CALM),
            windSpeed = o.optInt("windSpeed", 10),
            hazard = enumOr(Hazard.values(), o.optString("hazard"), Hazard.NONE),
            elevTempOn = o.optBoolean("elevTempOn", false),
            elevationFt = o.optInt("elevationFt", 1500),
            tempF = o.optInt("tempF", 70),
            hand = enumOr(Hand.values(), o.optString("hand"), Hand.RIGHT)
        )
    }

    const val KEY_SETTINGS = "settings_v1"
}

private fun <T : Enum<T>> enumOr(values: Array<T>, name: String, def: T): T =
    values.firstOrNull { it.name == name } ?: def
