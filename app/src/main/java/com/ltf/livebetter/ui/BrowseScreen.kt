package com.ltf.livebetter.ui

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.data.Entry
import com.ltf.livebetter.data.Route

@Composable
fun BrowseScreen() {
    val app = app()
    val p = pw()
    var tab by rememberSaveable { mutableStateOf("filter") }
    val results = app.visibleEntries()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text("检索", style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif), color = p.ink)
            Spacer(Modifier.weight(1f))
            Segmented(
                options = listOf("筛选", "目录"),
                selected = if (tab == "filter") 0 else 1,
                onSelect = { tab = if (it == 0) "filter" else "dir" },
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.padding(horizontal = 20.dp)) {
            SearchBar(app.query) { app.query = it }
        }
        Spacer(Modifier.height(10.dp))

        if (tab == "filter") {
            FilterView(results)
        } else {
            DirectoryView()
        }
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val p = pw()
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(p.sealSoft.copy(alpha = if (p.isDark) 0.55f else 0.75f))
            .padding(3.dp)
    ) {
        options.forEachIndexed { i, s ->
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val on = i == selected
            Box(
                Modifier
                    .shadow(if (on && !p.isDark) 3.dp else 0.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(if (on) p.surface else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(interactionSource = interaction, indication = null) { onSelect(i) }
                    .pressScale(interaction, 0.93f)
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    s,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on) p.seal else p.ink2,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterView(results: List<Entry>) {
    val app = app()
    val p = pw()
    val c = app.content ?: return
    val total = c.meta.entries
    val high = results.count { it.ratio == "极高" }
    val mid = results.count { it.ratio == "高" }
    val shown by animateIntAsState(targetValue = results.size, label = "n")

    val lenses = remember(c) {
        c.entries.map { it.tags.lens }.filter { it.isNotBlank() && it != "时间" }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(4).map { it.key }
    }
    val whos = remember(c) {
        c.entries.flatMap { e -> e.tags.who.flatten() }.filter { it.length <= 4 }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(8).map { it.key }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (app.hasFilters) {
                    Text(
                        "$total 条",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.ink2,
                    )
                    Text(" → ", style = MaterialTheme.typography.labelMedium, color = p.muted)
                    Text(
                        "$shown 条",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum",
                        ),
                        color = p.seal,
                    )
                } else {
                    Text(
                        "全部 ",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.ink2,
                    )
                    Text(
                        "$shown 条",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum",
                        ),
                        color = p.seal,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (app.hasFilters) {
                    Text(
                        "清空",
                        Modifier.clickable { app.resetFilters() },
                        style = MaterialTheme.typography.labelMedium,
                        color = p.seal,
                    )
                } else {
                    Text(
                        "极高 $high · 高 $mid",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.ink2,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            PaperCard(padding = 15.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NavGlyph("leaf", p.seal, 14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "能接受多少成本",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "往右放宽",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                }
                Spacer(Modifier.height(6.dp))
                RailSlider(
                    "花钱", listOf("0 元", "几十", "几百+"), app.fMoney,
                ) { app.fMoney = it }
                HairLine(Modifier.padding(vertical = 2.dp), p.line.copy(alpha = 0.7f))
                RailSlider(
                    "时间", listOf("顺手", "几小时", "每天"), app.fTime,
                ) { app.fTime = it }
                HairLine(Modifier.padding(vertical = 2.dp), p.line.copy(alpha = 0.7f))
                RailSlider(
                    "毅力", listOf("不用", "一点", "很多"), app.fWill,
                ) { app.fWill = it }
                Spacer(Modifier.height(10.dp))
                Text(
                    "证据等级",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("A", "B", "C").forEach { g ->
                        Chip("证据 $g", g in app.fGrades) {
                            app.fGrades = if (g in app.fGrades) app.fGrades - g else app.fGrades + g
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "题材与人群",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    lenses.forEach { l ->
                        Chip(l, l in app.fLenses) {
                            app.fLenses = if (l in app.fLenses) app.fLenses - l else app.fLenses + l
                        }
                    }
                    whos.forEach { w ->
                        Chip(w, w in app.fWhos) {
                            app.fWhos = if (w in app.fWhos) app.fWhos - w else app.fWhos + w
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("排序", style = MaterialTheme.typography.labelSmall, color = p.muted)
                Spacer(Modifier.width(8.dp))
                listOf("ratio" to "性价比", "grade" to "证据", "book" to "书内顺序").forEach { (k, label) ->
                    val on = app.fSort == k
                    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (on) p.sealSoft else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable(interactionSource = interaction, indication = null) { app.fSort = k }
                            .pressScale(interaction, 0.92f)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (on) p.seal else p.ink2,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
        }

        if (results.isEmpty()) {
            val sug = app.relaxSuggestion()
            EmptyState(
                mascot = "empty",
                title = "这几档里没有",
                body = sug?.let { "把条件放宽一点：" + it.first + "，就多出 ${it.second} 条。" }
                    ?: "换个说法搜，或者把滑轨往右拖一点。",
            ) {
                if (sug != null) PrimaryButton("就这么放宽") { sug.third() }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(results, key = { _, e -> e.id }) { i, e ->
                    if (i == 0) Spacer(Modifier.height(2.dp))
                    EntryRow(e, onClick = { app.push(Route.EntryDetail(e.id, "检索结果")) })
                    if (i != results.lastIndex) HairLine(Modifier.padding(start = 16.dp))
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.seal else p.surface)
            .border(1.dp, if (selected) p.seal else p.line, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.9f)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) androidx.compose.ui.graphics.Color.White else p.ink2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun DirectoryView() {
    val app = app()
    val p = pw()
    val c = app.content ?: return
    val expanded = remember { mutableStateMapOf<Int, Boolean>() }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("长文 · ${c.longforms.size} 篇")
                Spacer(Modifier.height(9.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(c.longforms, key = { it.id }) { lf ->
                        val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        val shape = RoundedCornerShape(20.dp)
                        Column(
                            Modifier
                                .width(210.dp)
                                .height(136.dp)
                                .shadow(
                                    elevation = if (p.isDark) 0.dp else 4.dp, shape = shape,
                                    ambientColor = p.seal.copy(alpha = 0.07f),
                                    spotColor = p.seal.copy(alpha = 0.10f),
                                )
                                .clip(shape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(p.surface, if (p.isDark) p.surface else p.sealSoft.copy(alpha = 0.45f))
                                    )
                                )
                                .border(1.dp, p.line.copy(alpha = 0.55f), shape)
                                .clickable(interactionSource = interaction, indication = null) { app.push(Route.LongformDetail(lf.id)) }
                                .pressScale(interaction, 0.97f)
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(50)).background(p.sealSoft)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text("长文", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = p.seal)
                                }
                                Spacer(Modifier.weight(1f))
                                NavGlyph("arrow", p.seal, 14.dp)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                lf.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
                                color = p.ink,
                                maxLines = 3,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionLabel("35 节")
                Spacer(Modifier.height(4.dp))
            }
        }

        items(c.sections, key = { it.n }) { s ->
            val open = expanded[s.n] == true
            val rowInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = rowInteraction, indication = null) { expanded[s.n] = !open }
                    .pressScale(rowInteraction, 0.99f)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (open) p.seal else p.sealSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${s.n}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (open) androidx.compose.ui.graphics.Color.White else p.seal,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        s.title.removePrefix("${s.n}. "),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = p.ink,
                    )
                    Text("${s.count}", style = MaterialTheme.typography.labelSmall, color = p.muted)
                    Spacer(Modifier.width(6.dp))
                    NavGlyph(
                        "chevron", p.muted, 12.dp,
                        Modifier.graphicsLayer { rotationZ = if (open) 90f else 0f },
                    )
                }
                if (open) {
                    Row(
                        Modifier.padding(start = 50.dp, end = 20.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "本节导语与分组",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.seal,
                            modifier = Modifier.clickable { app.push(Route.SectionDetail(s.n)) },
                        )
                    }
                    s.entryIds.mapNotNull { c.entryById[it] }.forEach { e ->
                        EntryRow(
                            e,
                            onClick = { app.push(Route.EntryDetail(e.id, "目录 · 第 ${s.n} 节")) },
                        )
                        HairLine(Modifier.padding(start = 16.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                }
                HairLine()
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}