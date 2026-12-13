package com.ltf.livebetter.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.data.CheckResult
import com.ltf.livebetter.data.Entry
import com.ltf.livebetter.data.Route
import com.ltf.livebetter.ui.theme.Serif
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val result = app.result()
    var offset by remember { mutableIntStateOf(0) }
    val date = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("M 月 d 日 · EEEE", Locale.CHINA))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoMark(38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("活得好", style = MaterialTheme.typography.displaySmall, color = p.ink)
                Spacer(Modifier.height(1.dp))
                Text(
                    "高性价比人生指南 · $date",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.ink2,
                )
            }
            val mine = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.surface)
                    .border(1.dp, p.seal.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable(interactionSource = mine, indication = null) { app.push(Route.MyList) }
                    .pressScale(mine, 0.92f)
                    .padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavGlyph("leaf", p.seal, 15.dp)
                Spacer(Modifier.width(6.dp))
                Text("我的", style = MaterialTheme.typography.labelMedium, color = p.seal, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(18.dp))

        if (result == null || result.answered == 0) {
            HeroCard(
                entryCount = c.meta.entries,
                questionCount = c.meta.questions,
                onStart = {
                    app.changeCheckScope("rec")
                    app.push(Route.SelfCheck)
                },
            )
        } else {
            ResultSummary(
                result = result,
                onRestart = {
                    app.changeCheckScope("rec")
                    app.push(Route.SelfCheck)
                },
                onResult = { app.push(Route.SelfCheckResult) },
            )
        }

        Spacer(Modifier.height(22.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 3.dp, height = 15.dp).clip(RoundedCornerShape(50)).background(p.seal))
            Spacer(Modifier.width(8.dp))
            Text("今天先做这三件", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = p.ink)
            val act = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.surface)
                    .border(1.dp, p.line, RoundedCornerShape(50))
                    .clickable(interactionSource = act, indication = null) {
                        if (result == null || result.answered == 0) offset++ else app.push(Route.SelfCheckResult)
                    }
                    .pressScale(act, 0.92f)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            ) {
                Text(
                    if (result == null || result.answered == 0) "换一批" else "看全部",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.seal,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        ThreeItemList(
            entries = app.topThree(offset),
            onOpen = { app.push(Route.EntryDetail(it.id, "今天的建议")) },
            onAddAll = { ids -> app.addToFavorites(ids) },
        )

        Spacer(Modifier.height(16.dp))

        LinkCard(
            glyph = "leaf",
            title = "我的清单",
            sub = "待办 ${app.favorites.count { it !in app.done }} · 已做到 ${app.done.size}",
        ) { app.push(Route.MyList) }

        Spacer(Modifier.height(10.dp))
        LinkCard(
            glyph = "search",
            title = "按性价比挑",
            sub = "钱、时间、毅力三条滑轨，785 条随你缩到 100 条",
        ) { app.push(Route.Browse) }

        Spacer(Modifier.height(24.dp))
        Text(
            "全书 ${c.meta.entries} 条 · ${c.meta.sections} 节 · 极高 ${c.meta.ratios["极高"] ?: 123} 条\n" +
                "内容版本 ${c.meta.version} · 由 HowToLiveBetter 整理",
            style = MaterialTheme.typography.labelSmall,
            color = p.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
    }
}

@Composable
private fun HeroCard(entryCount: Int, questionCount: Int, onStart: () -> Unit) {
    val p = pw()
    val shape = RoundedCornerShape(28.dp)
    val deepA = if (p.isDark) Color(0xFF1E9C74) else Color(0xFF2FC79A)
    val deepB = if (p.isDark) Color(0xFF0A6B4A) else Color(0xFF0A8C60)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (p.isDark) 0.dp else 18.dp,
                shape = shape,
                ambientColor = deepB.copy(alpha = 0.26f),
                spotColor = deepB.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(deepA, deepB)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val cx = size.width * 0.90f
            val cy = size.height * 0.10f
            for (i in 0..2) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.13f - i * 0.032f),
                    radius = size.width * (0.13f + i * 0.10f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
            drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * 0.30f, center = Offset(size.width * 0.94f, size.height * 0.92f))
            drawCircle(Color.White.copy(alpha = 0.85f), radius = 3.5.dp.toPx(), center = Offset(cx, cy))
        }
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f))
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "先花 2 分钟",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "看看 $entryCount 条里\n你漏了哪块",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 29.sp, lineHeight = 39.sp),
                color = Color.White,
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "答 $questionCount 道是否题，出一份你的短板清单",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
            )
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val btnShape = RoundedCornerShape(14.dp)
                Row(
                    Modifier
                        .shadow(
                            elevation = if (p.isDark) 0.dp else 8.dp,
                            shape = btnShape,
                            ambientColor = Color.Black.copy(alpha = 0.20f),
                            spotColor = Color.Black.copy(alpha = 0.22f),
                        )
                        .clip(btnShape)
                        .background(Color.White)
                        .clickable(interactionSource = interaction, indication = null) { onStart() }
                        .pressScale(interaction, 0.93f)
                        .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "开始自查",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                        color = deepB,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(7.dp))
                    NavGlyph("arrow", deepB, 16.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "推荐 20 题\n答一半也能看",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun ResultSummary(result: CheckResult, onRestart: () -> Unit, onResult: () -> Unit) {
    val p = pw()
    val shape = RoundedCornerShape(28.dp)
    val deepA = if (p.isDark) Color(0xFF1E9C74) else Color(0xFF2FC79A)
    val deepB = if (p.isDark) Color(0xFF0A6B4A) else Color(0xFF0A8C60)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (p.isDark) 0.dp else 18.dp,
                shape = shape,
                ambientColor = deepB.copy(alpha = 0.26f),
                spotColor = deepB.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(deepA, deepB)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.width * 0.34f,
                center = Offset(size.width * 0.96f, size.height * 0.02f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.22f,
                center = Offset(size.width * 0.06f, size.height * 0.94f),
            )
        }
        Column(Modifier.padding(22.dp)) {
            Text(
                "上次自查 · 答了 ${result.answered} 题",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = Color.White.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "你做到 ${result.percent}%",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                color = Color.White,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "漏得最多的是「${result.worst?.module ?: "身体"}」，${result.worst?.let { "${it.total} 项里做到 ${it.yes} 项" } ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f),
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "${result.yes}" to "做到",
                    "${result.no}" to "没做到",
                    "${result.missedHigh}" to "极高/高",
                    "${result.missedQuick}" to "一次办完",
                ).forEach { (n, l) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            n,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum", fontSize = 19.sp,
                            ),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(l, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White.copy(alpha = 0.75f))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            result.moduleStats.take(3).forEach { s ->
                val frac by animateFloatAsState(
                    targetValue = s.ratio,
                    animationSpec = tween(600),
                    label = "bar",
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        s.module, Modifier.width(56.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Box(Modifier.weight(1f).height(6.dp).background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))) {
                        Box(
                            Modifier
                                .fillMaxWidth(frac)
                                .height(6.dp)
                                .background(Color.White, RoundedCornerShape(50))
                        )
                    }
                    Text(
                        "${s.yes}/${s.total}",
                        Modifier.width(46.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum",
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.End,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .clickable(interactionSource = interaction, indication = null) { onResult() }
                        .pressScale(interaction, 0.93f)
                        .padding(start = 16.dp, end = 13.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "看完整结果",
                        style = MaterialTheme.typography.labelMedium,
                        color = deepB,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(5.dp))
                    NavGlyph("chevron", deepB, 12.dp)
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    "重新答",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.clickable { onRestart() },
                )
            }
        }
    }
}

@Composable
fun StatBox(number: String, label: String, modifier: Modifier = Modifier) {
    val p = pw()
    Column(
        modifier
            .background(p.surface, RoundedCornerShape(10.dp))
            .border(1.dp, p.line, RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            number,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum", fontSize = 20.sp,
            ),
            color = p.ink,
        )
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.ink2)
    }
}

@Composable
private fun LinkCard(glyph: String, title: String, sub: String, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (p.isDark) 0.dp else 4.dp,
                shape = shape,
                ambientColor = p.seal.copy(alpha = 0.07f),
                spotColor = p.seal.copy(alpha = 0.10f),
            )
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.line.copy(alpha = 0.55f), shape)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.975f)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.sealSoft),
            contentAlignment = Alignment.Center,
        ) { NavGlyph(glyph, p.seal, 20.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            Spacer(Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
        NavGlyph("chevron", p.muted, 16.dp)
    }
}

@Composable
fun ThreeItemList(entries: List<Entry>, onOpen: (Entry) -> Unit, onAddAll: (List<String>) -> Unit) {
    val p = pw()
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (p.isDark) 0.dp else 5.dp,
                shape = shape,
                ambientColor = p.seal.copy(alpha = 0.08f),
                spotColor = p.seal.copy(alpha = 0.11f),
            )
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.line.copy(alpha = 0.55f), shape)
    ) {
        entries.forEachIndexed { i, e ->
            val interaction = remember(e.id) { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = interaction, indication = null) { onOpen(e) }
                    .pressScale(interaction, 0.985f)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(p.sealSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${i + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold,
                        ),
                        color = p.seal,
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        e.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = p.ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(e.metaLine, style = MaterialTheme.typography.labelSmall, color = p.ink2)
                }
            }
            if (i != entries.lastIndex) {
                HairLine(Modifier.padding(start = 49.dp, end = 16.dp), p.line.copy(alpha = 0.7f))
            }
        }
        if (entries.isNotEmpty()) {
            HairLine(Modifier.padding(horizontal = 16.dp), p.line.copy(alpha = 0.7f))
            val add = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = add, indication = null) { onAddAll(entries.map { it.id }) }
                    .pressScale(add, 0.98f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NavGlyph("plus", p.seal, 13.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("全部加入我的清单", style = MaterialTheme.typography.labelMedium, color = p.seal, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}