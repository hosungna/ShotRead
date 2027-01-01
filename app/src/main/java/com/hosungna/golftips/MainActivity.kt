package com.hosungna.golftips

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.os.LocaleList
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.delay
import java.util.Locale

private const val PREFS_NAME = "shotread_prefs"

// ─────────────────────────────────────────────────────────────────────────────
// AdMob — ShotRead Android (AdMob publisher pub-2947983745736162, console app 4620244464).
// App ID: AndroidManifest.xml → com.google.android.gms.ads.APPLICATION_ID
//         = ca-app-pub-2947983745736162~4620244464
// ─────────────────────────────────────────────────────────────────────────────
const val ADMOB_BANNER_UNIT_ID: String = "ca-app-pub-2947983745736162/2089595682"

/** Host (Activity) context, kept outside the in-app localized context override. */
val LocalHostContext = staticCompositionLocalOf<Context> { error("Host context not provided") }

/** Every visible label is read through this wrapper built from the chosen in-app language. */
class LocalizedStrings(private val res: Resources) {
    fun get(id: Int, vararg args: Any): String =
        if (args.isEmpty()) res.getString(id) else res.getString(id, *args)
}

val LocalStrings = staticCompositionLocalOf<LocalizedStrings> { error("Localized strings not provided") }

@Composable
@ReadOnlyComposable
fun str(id: Int, vararg args: Any): String = LocalStrings.current.get(id, *args)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        try {
            MobileAds.initialize(this) {}
        } catch (_: Throwable) {
            // Placeholder AdMob ID: the app keeps working without ads.
        }
        setContent { ShotReadApp() }
    }
}

@Composable
fun ShotReadApp() {
    val hostContext = LocalContext.current
    val content = remember { ContentLoader.load(hostContext) }
    val prefs = remember { hostContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var settings by remember { mutableStateOf(loadSettings(prefs)) }
    var adviceState by remember { mutableStateOf(Core.defaultAdvice(settings.hand)) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var showBag by remember { mutableStateOf(false) }
    var distUi by remember { mutableStateOf(DistUi()) }

    fun persist(s: AppSettings) {
        settings = s
        prefs.edit().putString(Store.KEY_SETTINGS, Store.settingsToJson(s)).apply()
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3200)
            notice = null
        }
    }

    val adviceResult = remember(adviceState, settings.bag) { Core.advice(adviceState, settings.bag) }

    CompositionLocalProvider(LocalHostContext provides hostContext) {
        LocalizedContent(settings.lang) {
            ShotReadTheme(sunlight = settings.sunlight) {
                val pal = LocalPalette.current
                val strings = LocalStrings.current
                Scaffold(
                    containerColor = pal.bg,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        Header(
                            settings = settings,
                            result = adviceResult,
                            onLang = { persist(settings.copy(lang = it)) },
                            onUnits = { persist(settings.copy(units = it)) },
                            onSunlight = { persist(settings.copy(sunlight = !settings.sunlight)) },
                            onHand = { h ->
                                persist(settings.copy(hand = h))
                                adviceState = adviceState.copy(hand = h)
                            }
                        )
                    },
                    bottomBar = {
                        Column(Modifier.fillMaxWidth()) {
                            BannerAdView()
                            BottomNav(tab = tab, onTab = { tab = it })
                        }
                    }
                ) { inner ->
                    Column(Modifier.fillMaxSize().padding(inner)) {
                        if (notice != null) {
                            Text(
                                text = notice + "  ✕",
                                color = pal.onPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.primary)
                                    .clickable { notice = null }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Box(Modifier.fillMaxSize()) {
                            when (tab) {
                                0 -> AdviceScreen(
                                    state = adviceState,
                                    result = adviceResult,
                                    settings = settings,
                                    onState = { adviceState = it },
                                    onBagClick = { showBag = true },
                                    onSaveShot = { note ->
                                        val now = System.currentTimeMillis()
                                        val shot = SavedShot(
                                            id = "s$now", createdAt = now, state = adviceState, note = note,
                                            playsLikeYd = adviceResult.playsLikeYd, club = adviceResult.club,
                                            aimYd = adviceResult.aimYd
                                        )
                                        persist(settings.copy(savedShots = listOf(shot) + settings.savedShots))
                                        notice = strings.get(R.string.shot_saved)
                                    }
                                )
                                1 -> DistanceScreen(
                                    ui = distUi,
                                    settings = settings,
                                    onUi = { distUi = it },
                                    onCalibrate = { key, factor ->
                                        persist(settings.copy(calibration = settings.calibration + (key to factor)))
                                    },
                                    onClearCalibration = { key ->
                                        persist(settings.copy(calibration = settings.calibration - key))
                                    },
                                    onUseDistance = { straightM, slopeDeg, slopeOn ->
                                        adviceState = Core.adviceFromDistance(adviceState, straightM, slopeDeg, slopeOn)
                                        tab = 0
                                        notice = strings.get(
                                            R.string.dist_used,
                                            Core.dispDist(Core.mToYd(straightM), settings.units)
                                        )
                                    }
                                )
                                2 -> ChippingScreen(content = content, lang = settings.lang, units = settings.units)
                                3 -> PuttingScreen(grainTips = content.grainTips, lang = settings.lang, units = settings.units)
                                4 -> TipsScreen(
                                    content = content,
                                    settings = settings,
                                    onToggleFav = { id ->
                                        val favs = if (settings.favTipIds.contains(id)) settings.favTipIds - id
                                        else listOf(id) + settings.favTipIds
                                        persist(settings.copy(favTipIds = favs))
                                    },
                                    onSetNote = { id, v ->
                                        val m = settings.tipNotes.toMutableMap()
                                        if (v.isBlank()) m.remove(id) else m[id] = v
                                        persist(settings.copy(tipNotes = m))
                                    }
                                )
                                else -> SavedScreen(
                                    content = content,
                                    settings = settings,
                                    onToggleFav = { id ->
                                        persist(settings.copy(favTipIds = settings.favTipIds - id))
                                    },
                                    onSetNote = { id, v ->
                                        val m = settings.tipNotes.toMutableMap()
                                        if (v.isBlank()) m.remove(id) else m[id] = v
                                        persist(settings.copy(tipNotes = m))
                                    },
                                    onDeleteShot = { id ->
                                        persist(settings.copy(savedShots = settings.savedShots.filter { it.id != id }))
                                    }
                                )
                            }
                        }
                    }
                }

                if (showBag) {
                    BagDialog(
                        bag = settings.bag,
                        units = settings.units,
                        onDismiss = { showBag = false },
                        onSave = { b ->
                            persist(settings.copy(bag = b))
                            showBag = false
                        }
                    )
                }
            }
        }
    }
}

/** Wraps the UI in the chosen in-app language (KO or EN) so it switches live on every phone. */
@Composable
fun LocalizedContent(lang: Lang, content: @Composable () -> Unit) {
    val hostContext = LocalHostContext.current
    val config = remember(lang, hostContext) {
        val locale = if (lang == Lang.KO) Locale.KOREAN else Locale.ENGLISH
        Configuration(hostContext.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
        }
    }
    val localized = remember(lang, hostContext, config) { hostContext.createConfigurationContext(config) }
    val strings = remember(localized) { LocalizedStrings(localized.resources) }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides config,
        LocalStrings provides strings
    ) {
        key(lang) { content() }
    }
}

private fun loadSettings(prefs: android.content.SharedPreferences): AppSettings {
    Store.loadSettings(prefs)?.let { return it }
    val defaultLang = if (Locale.getDefault().language == "ko") Lang.KO else Lang.EN
    return Core.defaultSettings(defaultLang)
}

@Composable
private fun Header(
    settings: AppSettings,
    result: AdviceResult,
    onLang: (Lang) -> Unit,
    onUnits: (Units) -> Unit,
    onSunlight: () -> Unit,
    onHand: (Hand) -> Unit
) {
    val pal = LocalPalette.current
    val units = settings.units
    Column(
        Modifier
            .fillMaxWidth()
            .background(pal.bg)
            .statusBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(top = 6.dp, bottom = 6.dp)
    ) {
        // Sticky mini-summary: "166yd · 6i · Aim L 3yd"   |   "150yd → 166yd"
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Core.dispDist(result.playsLikeYd, units) + " · " +
                    (if (result.club.isNotEmpty()) result.club else "—") + " · " +
                    aimShort(result.aimYd, units),
                color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Black
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = str(R.string.summary_arrow, Core.dispDist(result.pinYd, units), Core.dispDist(result.playsLikeYd, units)),
                color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SegGroup {
                SegPill(str(R.string.lang_en), settings.lang == Lang.EN) { onLang(Lang.EN) }
                SegPill(str(R.string.lang_ko), settings.lang == Lang.KO) { onLang(Lang.KO) }
            }
            SegGroup {
                SegPill(str(R.string.unit_yd), units == Units.YD) { onUnits(Units.YD) }
                SegPill(str(R.string.unit_m), units == Units.M) { onUnits(Units.M) }
            }
            SegGroup {
                SegPill("☀ " + str(R.string.sunlight), settings.sunlight, dot = true, onClick = onSunlight)
            }
            SegGroup {
                SegPill(str(R.string.hand_right), settings.hand == Hand.RIGHT) { onHand(Hand.RIGHT) }
                SegPill(str(R.string.hand_left), settings.hand == Hand.LEFT) { onHand(Hand.LEFT) }
            }
        }
    }
}

@Composable
private fun BottomNav(tab: Int, onTab: (Int) -> Unit) {
    val pal = LocalPalette.current
    val items = listOf(
        R.string.tab_advice to 0,
        R.string.tab_distance to 1,
        R.string.tab_chipping to 2,
        R.string.tab_putting to 3,
        R.string.tab_tips to 4,
        R.string.tab_saved to 5
    )
    Column(Modifier.fillMaxWidth().background(pal.card).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp)) {
            for ((labelRes, idx) in items) {
                val selected = tab == idx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTab(idx) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Glyph(idx, if (selected) pal.primary else pal.muted, Modifier.width(24.dp).height(24.dp), filled = selected)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        str(labelRes),
                        color = if (selected) pal.primary else pal.muted,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun BagDialog(
    bag: List<BagClub>,
    units: Units,
    onDismiss: () -> Unit,
    onSave: (List<BagClub>) -> Unit
) {
    val pal = LocalPalette.current
    val values = remember {
        mutableStateMapOf<String, String>().apply {
            for (c in bag) put(c.code, Core.dispAbs(c.carryYd, units).toString())
        }
    }
    val active = remember {
        mutableStateMapOf<String, Boolean>().apply {
            for (c in bag) put(c.code, c.active)
        }
    }
    var invalid by remember { mutableStateOf(false) }
    fun fromInput(v: Double): Double {
        val yd = if (units == Units.YD) v else v / Core.METERS_PER_YARD
        return Core.roundTo(yd.coerceIn(0.0, Core.MAX_BAG_DISTANCE), 1)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.card,
        titleContentColor = pal.ink,
        textContentColor = pal.ink,
        title = { Text(str(R.string.bag_title), fontWeight = FontWeight.Black) },
        text = {
            Column {
                Text(str(R.string.bag_hint, Core.unitLabel(units)), color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(8.dp))
                Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    for (c in bag) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(c.code, color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(40.dp))
                            OutlinedTextField(
                                value = values[c.code] ?: "",
                                onValueChange = { values[c.code] = it; invalid = false },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 14.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
                                    focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border, cursorColor = pal.primary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(Core.unitLabel(units), color = pal.muted, fontSize = 11.5.sp, modifier = Modifier.width(22.dp))
                            Switch(
                                checked = active[c.code] ?: true,
                                onCheckedChange = { active[c.code] = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = pal.onPrimary, checkedTrackColor = pal.primary,
                                    uncheckedThumbColor = pal.muted, uncheckedTrackColor = pal.cardDeep
                                )
                            )
                        }
                    }
                }
                if (invalid) {
                    Spacer(Modifier.height(4.dp))
                    Text(str(R.string.bag_invalid, Core.unitLabel(units)), color = pal.danger, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    for (c in Core.DEFAULT_BAG) {
                        values[c.code] = Core.dispAbs(c.carryYd, units).toString()
                        active[c.code] = true
                    }
                    invalid = false
                }) { Text(str(R.string.bag_reset), color = pal.muted, fontSize = 12.sp) }
                TextButton(onClick = {
                    val out = mutableListOf<BagClub>()
                    var ok = true
                    for (c in bag) {
                        val v = (values[c.code] ?: "").trim().toDoubleOrNull()
                        if (v == null || v < 0.0 || v > Core.MAX_BAG_DISTANCE) {
                            ok = false
                            break
                        }
                        out.add(BagClub(c.code, fromInput(v), active[c.code] ?: true))
                    }
                    if (ok) onSave(out) else invalid = true
                }) { Text(str(R.string.save), color = pal.primary, fontWeight = FontWeight.Black) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str(R.string.cancel), color = pal.muted) }
        }
    )
}

/** Bottom AdMob banner slot ("ShotRead Banner" ca-app-pub-2947983745736162/2089595682). */
@Composable
fun BannerAdView() {
    val host = LocalHostContext.current
    val pal = LocalPalette.current
    Box(
        modifier = Modifier.fillMaxWidth().background(pal.bg),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            factory = {
                AdView(host).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = ADMOB_BANNER_UNIT_ID
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    try {
                        loadAd(AdRequest.Builder().build())
                    } catch (_: Throwable) {
                    }
                }
            }
        )
    }
}
