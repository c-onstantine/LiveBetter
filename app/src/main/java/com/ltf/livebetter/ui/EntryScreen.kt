package com.ltf.livebetter.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.ltf.livebetter.data.Entry
import com.ltf.livebetter.data.Route
import com.ltf.livebetter.data.Term
import com.ltf.livebetter.ui.theme.Serif

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryDetailScreen(id: String, from: String?) {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val e = c.entryById[id] ?: return
    val ctx = LocalContext.current
    var term by remember { mutableStateOf<Term?>(null) }
    var noteOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val body = bodyStyle()

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "第 ${e.sec} 节 · 第 ${e.n} 条",
            onBack = { app.pop() },
            trailing = {
                Text(
                    if (e.id in app.favorites) "已收藏" else "收藏",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (e.id in app.favorites) p.seal else p.ink2,
                    modifier = Modifier
                        .clickable { app.toggleFavorite(e.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            },
        )

        if (from != null) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(p.sealSoft)
                    .clickable(interactionSource = interaction, indication = null) { app.pop() }
                    .pressScale(interaction, 0.97f)
                    .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavGlyph("arrow", p.seal, 13.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "来自「$from」",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.seal,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.weight(1f))
                Text("回去", style = MaterialTheme.typography.labelSmall, color = p.seal.copy(alpha = 0.7f))
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                c.sectionByN[e.sec]?.title?.substringAfter(". ") ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                e.title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Serif, fontSize = 24.sp, lineHeight = 34.sp),
                color = p.ink,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RatioTag(e.ratio)
                GradeTag(e.grade)
                Tag(e.moneyLabel, p.ink2, null, p.line)
                Tag(e.timeLabel, p.ink2, null, p.line)
                Tag(e.willLabel, p.ink2, null, p.line)
                if (e.dispute) Tag("争议", p.seal, p.sealSoft)
                if (e.todo) Tag("待核实", p.warn, p.warn.copy(alpha = 0.10f))
            }
            Spacer(Modifier.height(18.dp))
            HairLine()
            Spacer(Modifier.height(16.dp))

            SectionLabel("说人话")
            Spacer(Modifier.height(7.dp))
            RichText(
                text = e.human,
                content = c,
                baseStyle = body.copy(fontSize = (17f * app.fontScale).sp, lineHeight = (29f * app.fontScale).sp),
                color = p.ink,
                onRef = { r -> if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, "第 ${e.sec} 节第 ${e.n} 条")) },
                onTerm = { term = it },
            )

            if (e.cost.isNotBlank()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel("成本")
                Spacer(Modifier.height(6.dp))
                RichText(e.cost, c, body, p.ink, onRef = { r -> if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, "第 ${e.sec} 节第 ${e.n} 条")) }, onTerm = { term = it })
            }
            if (e.gain.isNotBlank()) {
                Spacer(Modifier.height(18.dp))
                SectionLabel("收益")
                Spacer(Modifier.height(6.dp))
                RichText(e.gain, c, body, p.ink, onRef = { r -> if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, "第 ${e.sec} 节第 ${e.n} 条")) }, onTerm = { term = it })
            }

            if (e.note.isNotBlank()) {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(if (e.dispute) "备注 · 有争议" else "备注")
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (noteOpen) "收起" else "展开",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.seal,
                        modifier = Modifier.clickable { noteOpen = !noteOpen },
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (noteOpen) {
                    RichText(e.note, c, body, p.ink2, onRef = { r -> if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, "第 ${e.sec} 节第 ${e.n} 条")) }, onTerm = { term = it })
                } else {
                    Text(
                        e.note,
                        style = body.copy(color = p.ink2),
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { noteOpen = true },
                    )
                }
            }

            if (e.sources.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                SectionLabel("来源 · ${e.sources.size} 条")
                Spacer(Modifier.height(6.dp))
                e.sources.forEach { s ->
                    Text(
                        "· " + s.text,
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 18.sp),
                        color = p.ink2,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    s.urls.forEach { u ->
                        Text(
                            u,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.seal,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .clickable {
                                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }
                                },
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "这条只是它自己那份证据，不与其他条目合并。涉及医疗、法律、政策，以当地医生、律师和主管部门的最新说法为准。",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
            )
            Spacer(Modifier.height(28.dp))
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(p.surface)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FooterAction(
                text = if (e.id in app.favorites) "已收藏" else "收藏",
                active = e.id in app.favorites,
                modifier = Modifier.weight(1f),
            ) { app.toggleFavorite(e.id) }
            FooterAction(
                text = if (e.id in app.done) "已做到" else "标记已做到",
                active = e.id in app.done,
                primary = true,
                modifier = Modifier.weight(1f),
            ) { app.toggleDone(e.id) }
        }
    }

    term?.let { t ->
        ModalBottomSheet(
            onDismissRequest = { term = null },
            sheetState = sheetState,
            containerColor = p.surface,
        ) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
                SectionLabel("术语")
                Spacer(Modifier.height(6.dp))
                Text(t.term, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                Spacer(Modifier.height(10.dp))
                Text(
                    t.def,
                    style = body,
                    color = p.ink2,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "全部 ${c.meta.glossary} 条术语见「我的 · 设置 · 术语表」",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
        }
    }
}

@Composable
private fun FooterAction(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val p = pw()
    val interaction = remember { MutableInteractionSource() }
    val solid = primary && !active
    val bg = when {
        solid -> p.seal
        active -> p.sealSoft
        else -> p.surface
    }
    val fg = when {
        solid -> Color.White
        active -> p.seal
        else -> p.ink
    }
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (solid) p.seal else if (active) p.seal.copy(alpha = 0.4f) else p.line, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.96f)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (active) {
                NavGlyph("check", fg, 13.dp)
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}