package com.hosungna.golftips

/** Content models loaded from assets/content.json (pure Kotlin, also compiled by the JVM harness). */

data class Tip(
    val id: String,
    val cat: String,
    val titleEn: String,
    val titleKo: String,
    val bodyEn: String,
    val bodyKo: String
) {
    fun title(lang: Lang): String = if (lang == Lang.KO) titleKo else titleEn
    fun body(lang: Lang): String = if (lang == Lang.KO) bodyKo else bodyEn
}

data class ChipStep(
    val checkEn: List<String>,
    val checkKo: List<String>,
    val lengthEn: String,
    val lengthKo: String,
    val landingEn: String,
    val landingKo: String,
    val faultEn: String,
    val faultKo: String,
    val fixEn: String,
    val fixKo: String,
    val drillEn: String,
    val drillKo: String
) {
    fun check(lang: Lang): List<String> = if (lang == Lang.KO) checkKo else checkEn
    fun length(lang: Lang): String = if (lang == Lang.KO) lengthKo else lengthEn
    fun landing(lang: Lang): String = if (lang == Lang.KO) landingKo else landingEn
    fun fault(lang: Lang): String = if (lang == Lang.KO) faultKo else faultEn
    fun fix(lang: Lang): String = if (lang == Lang.KO) fixKo else fixEn
    fun drill(lang: Lang): String = if (lang == Lang.KO) drillKo else drillEn
}

data class ChipType(
    val id: String,
    val nameEn: String,
    val nameKo: String,
    val clubEn: String,
    val clubKo: String,
    val carryPct: Int,
    val loftDeg: Int,
    val peakPct: Int,
    val bounces: Int,
    val risk: Int,
    val bestEn: String,
    val bestKo: String,
    val steps: List<ChipStep>
) {
    fun name(lang: Lang): String = if (lang == Lang.KO) nameKo else nameEn
    fun club(lang: Lang): String = if (lang == Lang.KO) clubKo else clubEn
    fun best(lang: Lang): String = if (lang == Lang.KO) bestKo else bestEn
    fun rollPct(): Int = 100 - carryPct
    fun peakFrac(): Double = peakPct / 100.0
}

data class GrainTip(val en: String, val ko: String) {
    fun text(lang: Lang): String = if (lang == Lang.KO) ko else en
}

data class Content(
    val tips: List<Tip>,
    val chipTypes: List<ChipType>,
    val grainTips: List<GrainTip>
)

/** Tip categories in display order. */
val TIP_CATEGORIES: List<String> = listOf("driving", "irons", "wedges", "sand", "putting", "course")

/** Distance preset label (yd) for the 3-step slope slider. */
const val DIST_SLOPE_MAX_DEG = 15.0
