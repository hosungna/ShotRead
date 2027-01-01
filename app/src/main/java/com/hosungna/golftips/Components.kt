package com.hosungna.golftips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Round selectable chip (emerald fill when selected, cream outline otherwise). */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) pal.primary else pal.card)
            .border(1.dp, if (selected) pal.primary else pal.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (small) 9.dp else 13.dp, vertical = if (small) 5.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) pal.onPrimary else pal.ink,
            fontSize = if (small) 12.sp else 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

/** Small section heading above a group of chips. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Text(
        text = text,
        color = pal.muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(top = 14.dp, bottom = 6.dp)
    )
}

/** Thin divider line. */
@Composable
fun HairLine(modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Box(modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(pal.border.copy(alpha = 0.7f)))
}

/** Rounded card surface. */
@Composable
fun CardBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
    ) { content() }
}

/** Row of chips that wraps to the next line. */
@Composable
fun <T> ChipFlow(
    options: List<T>,
    label: @Composable (T) -> String,
    selected: (T) -> Boolean,
    onPick: (T) -> Unit,
    small: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var row = mutableListOf<T>()
        val rows = mutableListOf<List<T>>()
        for (o in options) {
            row.add(o)
            if (row.size == 4) { rows.add(row); row = mutableListOf() }
        }
        if (row.isNotEmpty()) rows.add(row)
        for (r in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for (o in r) {
                    Chip(text = label(o), selected = selected(o), onClick = { onPick(o) }, small = small)
                }
            }
        }
    }
}

/** Small pill used in segmented toggles (yd|m, EN|KO, RH|LH…). */
@Composable
fun SegPill(text: String, active: Boolean, dot: Boolean = false, onClick: () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (active) pal.primary else pal.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot) {
            Box(
                Modifier
                    .padding(end = 4.dp)
                    .clip(CircleShape)
                    .background(if (active) pal.onPrimary else pal.muted)
                    .padding(3.dp)
            )
        }
        Text(text, color = if (active) pal.onPrimary else pal.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Outlined segment group with a border (EN | 한국어, yd | m, RH | LH). */
@Composable
fun SegGroup(content: @Composable () -> Unit) {
    val pal = LocalPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(pal.card)
            .border(BorderStroke(1.dp, pal.border), RoundedCornerShape(50))
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

/** Tiny risk dots (1..3) for chip shot types. */
@Composable
fun RiskDots(risk: Int) {
    val pal = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..3) {
            Box(
                Modifier
                    .padding(end = 3.dp)
                    .clip(CircleShape)
                    .background(if (i <= risk) pal.gold else pal.border)
                    .padding(3.dp)
            )
        }
    }
}
