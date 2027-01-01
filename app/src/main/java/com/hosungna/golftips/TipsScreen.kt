package com.hosungna.golftips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
fun TipsScreen(
    content: Content,
    settings: AppSettings,
    onToggleFav: (String) -> Unit,
    onSetNote: (String, String) -> Unit
) {
    val pal = LocalPalette.current
    val lang = settings.lang
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("all") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()

    val filtered = content.tips.filter { t ->
        (category == "all" || t.cat == category) &&
            (query.isBlank() || t.titleEn.contains(query, true) || t.titleKo.contains(query, true) ||
                t.bodyEn.contains(query, true) || t.bodyKo.contains(query, true))
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.tips_title), color = pal.ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(str(R.string.tips_search), color = pal.muted, fontSize = 13.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
                focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border, cursorColor = pal.primary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Chip(str(R.string.tip_cat_all), category == "all", { category = "all" }, small = true)
            for (c in TIP_CATEGORIES) {
                Chip(catLabel(c), category == c, { category = c }, small = true)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(str(R.string.tip_count, filtered.size), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)

        if (filtered.isEmpty()) {
            Text(str(R.string.tips_empty), color = pal.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 18.dp))
        }

        for (t in filtered) {
            TipCard(
                tip = t,
                lang = lang,
                expanded = expandedId == t.id,
                fav = settings.favTipIds.contains(t.id),
                note = settings.tipNotes[t.id] ?: "",
                onToggleExpand = { expandedId = if (expandedId == t.id) null else t.id },
                onToggleFav = { onToggleFav(t.id) },
                onSetNote = { v -> onSetNote(t.id, v) }
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
fun TipCard(
    tip: Tip,
    lang: Lang,
    expanded: Boolean,
    fav: Boolean,
    note: String,
    onToggleExpand: () -> Unit,
    onToggleFav: () -> Unit,
    onSetNote: (String) -> Unit,
    startExpanded: Boolean = false
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    var noteDraft by remember(tip.id, note) { mutableStateOf(note) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(34.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.primarySoft)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) { Glyph(categoryGlyph(tip.cat), pal.primary, Modifier.fillMaxSize()) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(catLabel(tip.cat), color = pal.gold, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                Text(tip.title(lang), color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp)
            }
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleFav)
                    .padding(6.dp)
            ) { Glyph(5, if (fav) pal.gold else pal.muted, Modifier.width(22.dp).height(22.dp), filled = fav) }
        }
        if (expanded) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                Text(tip.body(lang), color = pal.ink, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp),
                    placeholder = { Text(str(R.string.tip_note_hint), color = pal.muted, fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
                        focusedBorderColor = pal.primary, unfocusedBorderColor = pal.border, cursorColor = pal.primary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onSetNote(noteDraft.trim()) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.primary, contentColor = pal.onPrimary),
                        modifier = Modifier.height(36.dp)
                    ) { Text(str(R.string.tip_note_save), fontSize = 12.5.sp, fontWeight = FontWeight.Bold) }
                    if (note.isNotBlank()) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { noteDraft = ""; onSetNote("") }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) { Text(str(R.string.tip_note_remove), color = pal.danger, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
