package com.ltf.livebetter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import com.ltf.livebetter.ui.pressScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.data.Route
import com.ltf.livebetter.data.Scenario

@Composable
fun ScenariosScreen() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val urgent = c.scenarios.filter { it.group == "urgent" }
    val stage = c.scenarios.filter { it.group == "stage" }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
                Text("遇事", style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif), color = p.ink)
                Text(
                    "出事了才打开，打开就有顺序",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.ink2,
                )
                Spacer(Modifier.height(20.dp))
                SectionLabel("出事了")
                Spacer(Modifier.height(10.dp))
                ScenarioGrid(urgent)
                Spacer(Modifier.height(22.dp))
                SectionLabel("到阶段了")
                Spacer(Modifier.height(10.dp))
                ScenarioGrid(stage)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ScenarioGrid(list: List<Scenario>) {
    val app = app()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.chunked(2).forEach { pair ->
            Row(
                Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { s ->
                    ScenarioCard(s, Modifier.weight(1f)) {
                        app.push(Route.ScenarioDetail(s.id))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScenarioCard(s: Scenario, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = pw()
    val index = app().content?.scenarios?.indexOfFirst { it.id == s.id }?.plus(1) ?: 0
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .shadow(if (p.isDark) 0.dp else 6.dp, RoundedCornerShape(20.dp), ambientColor = p.seal.copy(alpha = 0.10f), spotColor = p.seal.copy(alpha = 0.18f))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(p.surface, if (p.isDark) p.surface else p.sealSoft.copy(alpha = 0.35f)),
                )
            )
            .border(1.dp, p.line.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.965f)
            .padding(14.dp)
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (p.isDark) p.seal.copy(alpha = 0.18f) else p.sealSoft)
                .padding(0.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "%02d".format(index),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum", fontSize = 10.sp,
                ),
                color = p.seal,
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            s.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
            color = p.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Spacer(Modifier.weight(1f))
        Text(s.sub, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 2)
    }
}

@Composable
fun ScenarioDetailScreen(id: String) {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val s = c.scenarioById[id] ?: return
    val lf = s.longform?.let { c.longformById[it] }

    Column(Modifier.fillMaxSize()) {
        TopBar("遇事", onBack = { app.pop() })
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        s.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(s.sub, style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                    Spacer(Modifier.height(14.dp))
                }
            }
            if (lf != null) {
                item {
                    Row(
                        Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                            .background(p.sealSoft, RoundedCornerShape(10.dp))
                            .clickable { app.push(Route.LongformDetail(lf.id)) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("按时间排的清单", style = MaterialTheme.typography.labelSmall, color = p.seal)
                            Spacer(Modifier.height(3.dp))
                            Text(lf.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), color = p.ink)
                        }
                        Text("→", style = MaterialTheme.typography.titleMedium, color = p.seal)
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
            s.sections.forEach { sec ->
                item {
                    Row(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(3.dp).height(15.dp).background(p.seal))
                        Spacer(Modifier.width(8.dp))
                        Text(sec.label, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Spacer(Modifier.width(8.dp))
                        Text("${sec.ids.size} 条", style = MaterialTheme.typography.labelSmall, color = p.muted)
                    }
                }
                items(sec.ids.size) { idx ->
                    val e = c.entryById[sec.ids[idx]] ?: return@items
                    EntryRow(e, index = idx + 1, onClick = { app.push(Route.EntryDetail(e.id, s.title)) })
                    if (idx != sec.ids.lastIndex) HairLine(Modifier.padding(start = 16.dp))
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
            item {
                Text(
                    "这些是这本书里最相关的条目，不是全部。想看全，用检索里的滑轨挑。",
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}