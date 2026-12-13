package com.ltf.livebetter.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.data.Entry
import com.ltf.livebetter.data.Route
import com.ltf.livebetter.ui.theme.Serif

@Composable
fun MyListScreen() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    var tab by rememberSaveable { mutableStateOf(0) }
    val todo = app.favorites.filter { it !in app.done }.mapNotNull { c.entryById[it] }
    val doneList = app.done.mapNotNull { c.entryById[it] }.sortedBy { it.ratioRank }

    Column(Modifier.fillMaxSize()) {
        TopBar("我的清单", onBack = { app.pop() }, trailing = {
            Text(
                "设置",
                style = MaterialTheme.typography.labelMedium,
                color = p.ink2,
                modifier = Modifier
                    .clickable { app.push(Route.Settings) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        })
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            listOf("待办 ${todo.size}" to 0, "已做到 ${doneList.size}" to 1).forEach { (label, i) ->
                Column(
                    Modifier
                        .clickable { tab = i }
                        .padding(end = 22.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (tab == i) p.ink else p.muted,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(if (tab == i) 22.dp else 0.dp)
                            .height(2.dp)
                            .background(p.seal)
                    )
                }
            }
        }
        HairLine()

        if (tab == 0) {
            if (todo.isEmpty()) {
                EmptyState(
                    mascot = "empty",
                    title = if (doneList.isEmpty()) "清单还是空的" else "待办清空了",
                    body = if (doneList.isEmpty()) "从首页那三件里挑一件就行，或者去检索里按性价比挑。"
                    else "收藏的都已经做到。想再找点事，去检索里按性价比挑。",
                    modifier = Modifier.weight(1f),
                ) {
                    PrimaryButton("去首页看看") { app.switchTab(Route.Home) }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    listOf(0, 1, 2).forEach { w ->
                        val group = todo.filter { it.tags.will == w }
                        if (group.isEmpty()) return@forEach
                        item {
                            Row(
                                Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    when (w) { 0 -> "一次办完就行"; 1 -> "要改一个习惯"; else -> "要长期坚持" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.ink,
                                )
                                Spacer(Modifier.weight(1f))
                                Text("${group.size}", style = MaterialTheme.typography.labelSmall, color = p.muted)
                            }
                        }
                        items(group.size) { i ->
                            val e = group[i]
                            TodoRow(e)
                            HairLine(Modifier.padding(start = 20.dp))
                        }
                    }
                    item { Spacer(Modifier.height(28.dp)) }
                }
            }
        } else {
            if (doneList.isEmpty()) {
                EmptyState(
                    mascot = "done",
                    title = "还没标记做过",
                    body = "做完了就在条目页点「标记已做到」，这里会攒着，不催你打卡。",
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Text(
                            "攒下来的 ${doneList.size} 条，其中不花钱 ${doneList.count { it.tags.money == 0 }} 条。",
                            Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = p.ink2,
                        )
                    }
                    items(doneList.size) { i ->
                        val e = doneList[i]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { app.push(Route.EntryDetail(e.id, "我的清单")) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(20.dp)
                                    .background(p.good, CircleShape)
                                    .clickable { app.toggleDone(e.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("✓", style = MaterialTheme.typography.labelSmall, color = p.paper)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                                Spacer(Modifier.height(2.dp))
                                Text(e.metaLine, style = MaterialTheme.typography.labelSmall, color = p.ink2)
                            }
                        }
                        HairLine(Modifier.padding(start = 20.dp))
                    }
                    item { Spacer(Modifier.height(28.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TodoRow(e: Entry) {
    val app = app()
    val p = pw()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { app.push(Route.EntryDetail(e.id, "我的清单")) }
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .border(1.5.dp, p.ink2, CircleShape)
                .clickable { app.toggleDone(e.id) }
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyMedium, color = p.ink)
            Spacer(Modifier.height(2.dp))
            Text(e.metaLine, style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
        Text(
            "×",
            style = MaterialTheme.typography.titleMedium,
            color = p.muted,
            modifier = Modifier
                .clickable { app.removeFavorite(e.id) }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun SettingsScreen() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val ctx = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(app.exportJson().toByteArray())
                }
            }.onSuccess {
                Toast.makeText(ctx, "已导出", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(ctx, "导出失败：${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("我的", onBack = { app.pop() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(4.dp))
            PaperCard(padding = 16.dp) {
                SectionLabel("字号")
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.94f to "小", 1f to "中", 1.1f to "大").forEach { (v, label) ->
                        PickSetting(label, app.fontScale == v) { app.changeFontScale(v) }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionLabel("主题")
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "跟随系统", "light" to "日间", "dark" to "夜间").forEach { (v, label) ->
                        PickSetting(label, app.themeMode == v) { app.setTheme(v) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            PaperCard(padding = 4.dp) {
                SettingRow("术语表", "leaf", "41 条词，点开看解释") { app.push(Route.Glossary) }
                HairLine(Modifier.padding(start = 60.dp, end = 14.dp), p.line.copy(alpha = 0.7f))
                SettingRow("关于与来源", "info", "这本书从哪来、怎么用") { app.push(Route.About) }
            }

            Spacer(Modifier.height(12.dp))
            PaperCard(padding = 4.dp) {
                SettingRow("导出我的数据", "arrow", "JSON，存到自己选的地方") {
                    exportLauncher.launch("livebetter-data.json")
                }
                HairLine(Modifier.padding(start = 60.dp, end = 14.dp), p.line.copy(alpha = 0.7f))
                SettingRow("清空我的数据", "close", "收藏、已做到、答案都会删掉", danger = true) { confirmClear = true }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "收藏 ${app.favorites.size} 条 · 已做到 ${app.done.size} 条 · 自查答案 ${app.answers.size} 个\n" +
                    "只存在这台手机里 · 内容 ${c.meta.version} · ${c.meta.entries} 条 · ${c.meta.sections} 节",
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 18.sp),
                color = p.muted,
            )

            Spacer(Modifier.height(40.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = p.surface,
            title = { Text("清空我的数据？", color = p.ink) },
            text = { Text("收藏、已做到、自查答案都会删掉，不能恢复。书里的内容不受影响。", color = p.ink2) },
            confirmButton = {
                TextButton(onClick = {
                    app.clearUserData()
                    confirmClear = false
                }) { Text("清空", color = p.seal) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("算了", color = p.ink2) }
            },
        )
    }
}

@Composable
private fun PickSetting(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.sealSoft else p.surface)
            .border(1.dp, if (selected) p.seal.copy(alpha = 0.5f) else p.line, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.93f)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) p.seal else p.ink2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun SettingRow(
    text: String,
    glyph: String,
    sub: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val p = pw()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.985f)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                .background(if (danger) p.line.copy(alpha = if (p.isDark) 0.5f else 0.6f) else p.sealSoft),
            contentAlignment = Alignment.Center,
        ) {
            NavGlyph(glyph, if (danger) p.ink2 else p.seal, 17.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                color = if (danger) p.ink else p.ink,
            )
            if (sub != null) {
                Spacer(Modifier.height(1.dp))
                Text(sub, style = MaterialTheme.typography.labelSmall, color = p.ink2)
            }
        }
        NavGlyph("chevron", p.muted, 14.dp)
    }
}

@Composable
fun AboutScreen() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    Column(Modifier.fillMaxSize()) {
        TopBar("关于与来源", onBack = { app.pop() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoMark(64.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("活得好", style = MaterialTheme.typography.headlineMedium, color = p.ink)
                    Text("高性价比人生指南", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                    Spacer(Modifier.height(4.dp))
                    Text("v1.0 · 离线版", style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "把 ${c.meta.entries} 条「算账式建议」做成能拿主意的随身手册：自查告诉你漏在哪，遇事告诉你怎么做，检索让你按成本和收益挑。",
                style = bodyStyle(),
                color = p.ink,
            )
            Spacer(Modifier.height(18.dp))
            SectionLabel("免责")
            Spacer(Modifier.height(6.dp))
            Text(
                "这本书整理的是公开研究和公开规定，不是医嘱，也不是法律意见。政策、法条、价格各地不同、随时在变，" +
                    "涉及医疗、用药、急救、法律和办事流程，请以当地医生、律师和主管部门的最新说法为准。" +
                    "紧急情况先打 120 / 110，不要先翻手机。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink2,
            )
            Spacer(Modifier.height(18.dp))
            SectionLabel("来源与许可")
            Spacer(Modifier.height(6.dp))
            Text(
                "内容来自开源项目 HowToLiveBetter（github.com/eternity4719/HowToLiveBetter），按 CC BY 4.0 使用。" +
                    "内容版本 ${c.meta.version}，源提交 ${c.meta.commit}。每条正文下方的来源保留原始链接。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "App 本身完全离线：不联网、不收集数据、没有账号。收藏、已做到、自查答案只存在本机，可在设置里导出。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink2,
            )
            Spacer(Modifier.height(18.dp))
            SectionLabel("数字口径")
            Spacer(Modifier.height(6.dp))
            Text(
                "证据 A ${c.meta.entries} 条里的 498 条、B 232 条、C 55 条；性价比极高 ${c.meta.ratios["极高"] ?: 123} 条、" +
                    "高 ${c.meta.ratios["高"] ?: 348} 条、一般 ${c.meta.ratios["一般"] ?: 314} 条。术语 41 条可在下面查。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink2,
            )
            Spacer(Modifier.height(16.dp))
            GhostButton("看术语表") { app.push(Route.Glossary) }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
fun GlossaryScreen() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    Column(Modifier.fillMaxSize()) {
        TopBar("术语表 · ${c.glossary.size} 条", onBack = { app.pop() })
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Text(
                    "正文里带薄荷底的词，点一下就能看解释。",
                    Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
            items(c.glossary.size) { i ->
                val t = c.glossary[i]
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(t.term, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(t.def, style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                }
                HairLine()
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val p = pw()
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (p.isDark) p.paper else androidx.compose.ui.graphics.Color(0xFFDFF6EA),
                        p.paper,
                    ),
                    endY = 1100f,
                )
            )
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.5f))
            LogoMark(96.dp)
            Spacer(Modifier.height(20.dp))
            Text("活得好", style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp), color = p.ink)
            Spacer(Modifier.height(7.dp))
            Text(
                "高性价比人生指南",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
                color = p.seal,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "785 条建议，不是让你全做完。\n先查你漏了哪块，再挑今天能做的三件。",
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 27.sp),
                color = p.ink2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            PaperCard(padding = 6.dp) {
                OnboardRow("pulse", "体检", "20 题看短板，答一半也能出结果", first = true)
                OnboardRow("compass", "遇事", "15 张情境卡，出事时按顺序做")
                OnboardRow("search", "检索", "钱、时间、毅力三条滑轨挑一件")
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "这本书不是医嘱，也不是法律意见。政策各地不同，医疗、用药、急救、法律和办事流程，以当地医生、律师和主管部门的最新说法为准；紧急情况先打 120 / 110。",
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 19.sp),
                color = p.muted,
            )
            Spacer(Modifier.weight(1f))
            PrimaryButton("我知道了，开始用", Modifier.fillMaxWidth()) { onDone() }
            Spacer(Modifier.height(12.dp))
            Text("完全离线 · 不联网 · 不上传", style = MaterialTheme.typography.labelSmall, color = p.muted)
            Spacer(Modifier.height(26.dp))
        }
    }
}

@Composable
private fun OnboardRow(glyph: String, title: String, desc: String, first: Boolean = false) {
    val p = pw()
    if (!first) HairLine(Modifier.padding(start = 64.dp, end = 16.dp), p.line.copy(alpha = 0.7f))
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(p.sealSoft),
            contentAlignment = Alignment.Center,
        ) {
            NavGlyph(glyph, p.seal, 19.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            Spacer(Modifier.height(2.dp))
            Text(desc, style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
    }
}

@Composable
fun LoadingScreen() {
    val p = pw()
    val inf = rememberInfiniteTransition(label = "breathe")
    val breath by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "alpha",
    )
    Box(Modifier.fillMaxSize().background(p.paper), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.graphicsLayer { alpha = breath }) {
                LogoMark(76.dp)
            }
            Spacer(Modifier.height(18.dp))
            Text("活得好", style = MaterialTheme.typography.headlineSmall, color = p.ink)
            Spacer(Modifier.height(4.dp))
            Text("正在翻开这本 785 条的手册…", style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
    }
}