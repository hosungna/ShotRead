package com.hosungna.golftips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SavedScreen(
    content: Content,
    settings: AppSettings,
    onToggleFav: (String) -> Unit,
    onSetNote: (String, String) -> Unit,
    onDeleteShot: (String) -> Unit
) {
    val pal = LocalPalette.current
    val lang = settings.lang
    val units = settings.units
    var expandedFav by remember { mutableStateOf<String?>(null) }
    val favTips = settings.favTipIds.mapNotNull { id -> content.tips.firstOrNull { it.id == id } }
    val scroll = rememberScrollState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.saved_title), color = pal.ink, fontSize = 19.sp, fontWeight = FontWeight.Black)

        // ── Cross-link note ─────────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(pal.primarySoft)
                .padding(14.dp)
        ) {
            Text(str(R.string.saved_cross_title).uppercase(), color = pal.primary, fontSize = 11.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(3.dp))
            Text(str(R.string.saved_cross_body), color = pal.ink, fontSize = 12.5.sp, lineHeight = 18.sp)
        }

        // ── Favorite tips ───────────────────────────────────────────────────
        Spacer(Modifier.height(14.dp))
        Text(str(R.string.saved_tips_header), color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(6.dp))
        if (favTips.isEmpty()) {
            Text(str(R.string.saved_tips_empty), color = pal.muted, fontSize = 12.5.sp, lineHeight = 18.sp)
        } else {
            for (t in favTips) {
                TipCard(
                    tip = t, lang = lang,
                    expanded = expandedFav == t.id,
                    fav = true,
                    note = settings.tipNotes[t.id] ?: "",
                    onToggleExpand = { expandedFav = if (expandedFav == t.id) null else t.id },
                    onToggleFav = { onToggleFav(t.id) },
                    onSetNote = { v -> onSetNote(t.id, v) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        // ── Saved shot notes ────────────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        Text(str(R.string.saved_shots_header), color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(6.dp))
        if (settings.savedShots.isEmpty()) {
            Text(str(R.string.saved_shots_empty), color = pal.muted, fontSize = 12.5.sp, lineHeight = 18.sp)
        } else {
            for (shot in settings.savedShots) {
                SavedShotCard(shot = shot, lang = lang, units = units, onDelete = { onDeleteShot(shot.id) })
                Spacer(Modifier.height(8.dp))
            }
        }

        // ── Disclaimer ──────────────────────────────────────────────────────
        Spacer(Modifier.height(14.dp))
        Text(
            str(R.string.saved_disclaimer),
            color = pal.muted, fontSize = 10.5.sp, lineHeight = 15.sp,
            modifier = Modifier.padding(bottom = 26.dp)
        )
    }
}

@Composable
private fun SavedShotCard(shot: SavedShot, lang: Lang, units: Units, onDelete: () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    val st = shot.state
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Core.formatStamp(shot.createdAt, lang), color = pal.muted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDelete)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) { Text("✕ " + str(R.string.saved_delete_shot), color = pal.danger, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
        val clubPart = (if (shot.club.isNotEmpty()) shot.club + " · " else "") + aimShort(shot.aimYd, units)
        Text(
            str(
                R.string.saved_shot_meta,
                Core.dispDist(shot.state.pinYd, units),
                Core.dispDist(shot.playsLikeYd, units),
                clubPart
            ),
            color = pal.primary, fontSize = 16.sp, fontWeight = FontWeight.Black
        )
        Text(conditionSummary(st), color = pal.muted, fontSize = 11.5.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
        if (shot.note.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(shot.note, color = pal.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
        }
    }
}

/** One-line condition summary for a saved shot: slope · sidehill · surface · pin · wind · hazard. */
@Composable
private fun conditionSummary(s: AdviceState): String {
    val parts = mutableListOf<String>()
    if (s.slopeDir != SlopeDir.LEVEL) parts.add(slopeDirLabel(s.slopeDir) + " " + sevLabel(s.slopeSev))
    if (s.sideHill != SideHill.FLAT) parts.add(sideHillLabel(s.sideHill) + " " + sevLabel(s.sideSev))
    parts.add(surfaceLabel(s.surface))
    parts.add(pinDepthLabel(s.pinDepth) + " · " + pinSideLabel(s.pinSide))
    if (s.windDir != WindDir.CALM) {
        parts.add(windDirLabel(s.windDir) + (if (s.windDir == WindDir.FROM_LEFT || s.windDir == WindDir.FROM_RIGHT) " " else " ") + windSpeedLabel(Core.windSpeedMph(s.windSpeed)))
    }
    if (s.hazard != Hazard.NONE) parts.add(str(R.string.bk_hazard, hazardLabel(s.hazard)))
    if (s.elevTempOn) parts.add(s.elevationFt.toString() + " ft · " + s.tempF + "°F")
    return parts.joinToString("  ·  ")
}
