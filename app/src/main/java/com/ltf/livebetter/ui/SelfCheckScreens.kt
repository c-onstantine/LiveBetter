package com.ltf.livebetter.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.data.CheckResult
import com.ltf.livebetter.data.Question
import com.ltf.livebetter.data.Route

@Composable
fun SelfCheckScreen() {
    val app = app()
    var step by rememberSaveable { mutableStateOf(if (app.checkStarted) 1 else 0) }
    if (step == 0) ProfileStep(onStart = { step = 1 }) else QuestionStep()
}

@Composable
private fun ProfileStep(onStart: () -> Unit) {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    var ageText by remember { mutableStateOf(app.age?.toString() ?: "") }
    var sex by remember { mutableStateOf(app.sex) }
    var kid by remember { mutableStateOf(app.hasKid) }

    Column(Modifier.fillMaxSize()) {
        TopBar("自查 · 第 1 步", onBack = { app.pop() })
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        "先说三件基本情况",
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.ink,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "只存在这台手机里，用来跳掉不适合你的题。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.ink2,
                    )
                    Spacer(Modifier.height(22.dp))

                    SectionLabel("周岁年龄")
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(p.surface, RoundedCornerShape(14.dp))
                            .border(1.dp, p.line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 15.dp, vertical = 14.dp)
                    ) {
                        if (ageText.isEmpty()) {
                            Text("例如 32", style = MaterialTheme.typography.bodyMedium, color = p.muted)
                        }
                        BasicTextField(
                            value = ageText,
                            onValueChange = { s -> ageText = s.filter { it.isDigit() }.take(3) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.ink),
                            cursorBrush = SolidColor(p.seal),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("性别（影响孕产、筛查几道题）")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pick("男", sex == "m") { sex = "m" }
                        Pick("女", sex == "f") { sex = "f" }
                        Pick("不想说", sex == null) { sex = null }
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("家里有 4 岁以下孩子吗")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pick("有", kid == true) { kid = true }
                        Pick("没有", kid == false) { kid = false }
                    }

                    Spacer(Modifier.height(24.dp))
                    SectionLabel("查哪几块")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        c.selfcheck.modules.forEach { m ->
                            Pick(m, m in app.modules) { app.toggleModule(m) }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    SectionLabel("答多少")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pick("推荐 20 题", app.checkScope == "rec") { app.changeCheckScope("rec") }
                        Pick("全部 ${c.meta.questions} 题", app.checkScope == "all") { app.changeCheckScope("all") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "推荐题是每个板块挑几道性价比最高的，答一半也能出结果；全部答完更准。",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.surface)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "共 ${app.questionSet().size} 题",
                style = MaterialTheme.typography.labelMedium,
                color = p.ink2,
            )
            Spacer(Modifier.weight(1f))
            PrimaryButton(if (app.checkStarted && app.answeredCount() > 0) "继续答" else "开始答题") {
                app.setProfile(ageText.toIntOrNull(), sex, kid)
                onStart()
            }
        }
    }
}

@Composable
private fun Pick(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.sealSoft else p.surface)
            .border(1.dp, if (selected) p.seal.copy(alpha = 0.5f) else p.line, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.92f)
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
private fun QuestionStep() {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val questions = app.questionSet()
    val answered = questions.count { app.answers[it.id] == "y" || app.answers[it.id] == "n" }

    Column(Modifier.fillMaxSize()) {
        TopBar("自查 · 第 2 步", onBack = { app.pop() })
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (app.checkScope == "rec") "推荐 20 题" else "全部题目",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.ink,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "$answered / ${questions.size}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum",
                            ),
                            color = p.ink2,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (app.checkScope == "rec") "换全部" else "换推荐",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.seal,
                            modifier = Modifier.clickable {
                                app.changeCheckScope(if (app.checkScope == "rec") "all" else "rec")
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val frac = if (questions.isEmpty()) 0f else answered.toFloat() / questions.size
                    Box(Modifier.fillMaxWidth().height(4.dp).background(p.line, RoundedCornerShape(50))) {
                        Box(Modifier.fillMaxWidth(frac).height(4.dp).background(p.seal, RoundedCornerShape(50)))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "答「没做到」的题才会进结果；拿不准就跳过，不算在内。",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                }
            }

            c.selfcheck.groups.forEach { g ->
                val qs = g.questions.filter { q -> questions.any { it.id == q.id } }
                if (qs.isEmpty()) return@forEach
                item {
                    Row(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(3.dp).height(14.dp).background(p.seal))
                        Spacer(Modifier.width(8.dp))
                        Text(g.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        if (g.module != g.name) {
                            Spacer(Modifier.width(6.dp))
                            Text(g.module, style = MaterialTheme.typography.labelSmall, color = p.muted)
                        }
                    }
                }
                items(qs.size) { i ->
                    val q = qs[i]
                    QuestionCard(q)
                    if (i != qs.lastIndex) HairLine(Modifier.padding(horizontal = 20.dp))
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(p.surface)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "已答 $answered · 可以随时退出，回来接着答",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = p.ink2,
            )
            PrimaryButton(if (answered > 0) "看结果" else "先答一题") {
                if (answered > 0) {
                    app.push(Route.SelfCheckResult)
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(q: Question) {
    val app = app()
    val p = pw()
    val value = app.answers[q.id]
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(q.text, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = p.ink)
        if (q.hint.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(q.hint, style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnswerChip("做到了", value == "y") { app.setAnswer(q.id, "y") }
            AnswerChip("没做到", value == "n") { app.setAnswer(q.id, "n") }
            AnswerChip("跳过", value == "s") { app.setAnswer(q.id, "s") }
        }
    }
}

@Composable
private fun AnswerChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = pw()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val bg = when {
        !selected -> p.surface
        text == "跳过" -> p.line.copy(alpha = if (p.isDark) 0.5f else 0.7f)
        else -> p.sealSoft
    }
    val fg = when {
        !selected -> p.ink2
        text == "跳过" -> p.ink2
        else -> p.seal
    }
    val border = if (selected && text != "跳过") p.seal.copy(alpha = 0.45f) else p.line
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressScale(interaction, 0.9f)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
fun SelfCheckResultScreen() {
    val app = app()
    val p = pw()
    val r = app.result()
    val body = bodyStyle()
    var doneOpen by remember { mutableStateOf(false) }

    if (r == null) return

    Column(Modifier.fillMaxSize()) {
        TopBar("自查结果", onBack = { app.pop() })
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            SectionLabel("你答了 ${r.answered} 题")
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${r.percent}% 做到",
                                style = MaterialTheme.typography.displayLarge.copy(fontFamily = FontFamily.Serif),
                                color = p.ink,
                            )
                            Text(
                                if (r.no > 0) "做到 ${r.yes} 项，没做到 ${r.no} 项" else "全都做到了，去帮身边的人也查一遍",
                                style = body,
                                color = p.ink2,
                            )
                        }
                        EmptyArt("done", 96.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (r.worst != null) {
                        Text(
                            "漏得最多的是「${r.worst!!.module}」，${r.worst!!.total} 项里做到 ${r.worst!!.yes} 项。",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = p.seal,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBox("${r.yes}", "做到", Modifier.weight(1f))
                        StatBox("${r.no}", "没做到", Modifier.weight(1f))
                        StatBox("${r.missedHigh}", "极高/高", Modifier.weight(1f))
                        StatBox("${r.missedQuick}", "一次办完", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(22.dp))
                    SectionLabel("哪一块漏得最多")
                    Spacer(Modifier.height(8.dp))
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    r.moduleStats.forEach { s ->
                        val frac by animateFloatAsState(targetValue = s.ratio, animationSpec = tween(600), label = "bar")
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.module, Modifier.width(64.dp), style = MaterialTheme.typography.labelMedium, color = p.ink2)
                            Box(Modifier.weight(1f).height(8.dp).background(p.line, RoundedCornerShape(50))) {
                                Box(Modifier.fillMaxWidth(frac).height(8.dp).background(p.seal, RoundedCornerShape(50)))
                            }
                            Text(
                                "${s.yes}/${s.total}",
                                Modifier.width(48.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum",
                                ),
                                color = p.ink2,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    SectionLabel(if (r.topThree.isEmpty()) "这次没漏项" else "先做这三件")
                    Spacer(Modifier.height(10.dp))
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    if (r.topThree.isEmpty()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.sealSoft)
                                .padding(16.dp)
                        ) {
                            Text(
                                "按你答的题，暂时没有要补的。想再稳一点，可以翻下面的「已经做到的」逐条核对。",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.ink2,
                            )
                        }
                    } else {
                        ThreeItemList(
                            entries = r.topThree,
                            onOpen = { app.push(Route.EntryDetail(it.id, "自查结果")) },
                            onAddAll = { app.addToFavorites(it) },
                        )
                    }
                    if (r.doneEntries.isNotEmpty()) {
                        Spacer(Modifier.height(22.dp))
                        Row(
                            Modifier.fillMaxWidth().clickable { doneOpen = !doneOpen },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionLabel("已经做到的（${r.doneEntries.size}）")
                            Spacer(Modifier.weight(1f))
                            Text(if (doneOpen) "收起" else "展开", style = MaterialTheme.typography.labelSmall, color = p.seal)
                        }
                        if (doneOpen) {
                            Spacer(Modifier.height(4.dp))
                            r.doneEntries.forEach { e ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { app.push(Route.EntryDetail(e.id, "自查结果")) }
                                        .padding(vertical = 9.dp)
                                ) {
                                    Text("✓", Modifier.width(22.dp), style = MaterialTheme.typography.labelMedium, color = p.good)
                                    Text(e.title, style = body.copy(fontSize = 15.sp), color = p.ink)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "每条只给它自己那份证据，不合并成一个分数。",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("重答") { app.resetCheck(); app.push(Route.SelfCheck) }
                        GhostButton("回首页") { app.switchTab(Route.Home) }
                    }
                    Spacer(Modifier.height(30.dp))
                }
            }
        }
    }
}