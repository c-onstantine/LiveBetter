package com.ltf.livebetter.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ltf.livebetter.data.Content
import com.ltf.livebetter.data.Route
import com.ltf.livebetter.ui.theme.Serif

private sealed interface MdBlock {
    data class H(val level: Int, val text: String) : MdBlock
    data class P(val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Ordered(val number: String, val text: String) : MdBlock
    data class Table(val rows: List<List<String>>) : MdBlock
}

private fun cleanInline(s: String): String {
    var t = s
    t = t.replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)"), "$1")
    t = t.replace(Regex("\\[([^\\]]+)\\]\\[[^\\]]*\\]"), "$1")
    t = t.replace(Regex("\\[(第\\s*\\d+\\s*节)\\]"), "$1")
    t = t.replace("**", "")
    t = t.replace("__", "")
    t = t.replace("`", "")
    return t.trim()
}

private fun parseMarkdown(md: String): List<MdBlock> {
    val lines = md.split("\n")
    val out = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val raw = lines[i].trimEnd()
        val line = raw.trim()
        when {
            line.isEmpty() -> i++
            line.startsWith("|") -> {
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    val cells = lines[i].trim().trim('|').split("|").map { it.trim() }
                    val isSep = cells.all { it.matches(Regex(":?-{2,}:?")) }
                    if (!isSep) rows += cells
                    i++
                }
                if (rows.isNotEmpty()) out += MdBlock.Table(rows)
            }
            line.startsWith("### ") -> { out += MdBlock.H(3, cleanInline(line.removePrefix("### "))); i++ }
            line.startsWith("## ") -> { out += MdBlock.H(2, cleanInline(line.removePrefix("## "))); i++ }
            line.startsWith("# ") -> { out += MdBlock.H(1, cleanInline(line.removePrefix("# "))); i++ }
            line.startsWith("> ") -> { out += MdBlock.P(cleanInline(line.removePrefix("> "))); i++ }
            Regex("^\\d+[.、]\\s*").containsMatchIn(line) -> {
                val m = Regex("^(\\d+)[.、]\\s*").find(line)!!
                out += MdBlock.Ordered(m.groupValues[1], cleanInline(line.removePrefix(m.value)))
                i++
            }
            line.startsWith("- ") || line.startsWith("* ") -> {
                out += MdBlock.Bullet(cleanInline(line.drop(2)))
                i++
            }
            else -> {
                val sb = StringBuilder(line)
                i++
                while (i < lines.size) {
                    val nxt = lines[i].trim()
                    if (nxt.isEmpty() || nxt.startsWith("#") || nxt.startsWith("|") ||
                        nxt.startsWith("- ") || nxt.startsWith("* ") ||
                        Regex("^\\d+[.、]\\s*").containsMatchIn(nxt)
                    ) break
                    sb.append(nxt)
                    i++
                }
                out += MdBlock.P(cleanInline(sb.toString()))
            }
        }
    }
    return out
}

@Composable
fun LongformScreen(id: String) {
    val app = app()
    val c = app.content ?: return
    val p = pw()
    val lf = c.longformById[id] ?: return
    val blocks = remember(lf.id) { parseMarkdown(lf.markdown) }
    val body = bodyStyle()

    Column(Modifier.fillMaxSize()) {
        TopBar("长文", onBack = { app.pop() })
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        lf.title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = Serif, fontSize = 26.sp, lineHeight = 37.sp),
                        color = p.ink,
                    )
                    Spacer(Modifier.height(10.dp))
                    HairLine()
                    Spacer(Modifier.height(16.dp))
                }
            }
            items(blocks.size) { idx ->
                when (val b = blocks[idx]) {
                    is MdBlock.H -> Column(Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(if (b.level == 2) 22.dp else 14.dp))
                        Text(
                            b.text,
                            style = when (b.level) {
                                1 -> MaterialTheme.typography.headlineMedium
                                2 -> MaterialTheme.typography.headlineSmall
                                else -> MaterialTheme.typography.titleLarge
                            },
                            color = p.ink,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    is MdBlock.P -> Column(Modifier.padding(horizontal = 20.dp)) {
                        RichText(
                            b.text, c, body, p.ink,
                            onRef = { r -> if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, lf.title)) },
                            onTerm = {},
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    is MdBlock.Bullet -> Row(Modifier.padding(horizontal = 20.dp, vertical = 3.dp)) {
                        Text("·", Modifier.width(14.dp), style = body, color = p.seal)
                        RichText(b.text, c, body, p.ink, modifier = Modifier.weight(1f), onRef = { r ->
                            if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, lf.title))
                        })
                    }
                    is MdBlock.Ordered -> Row(Modifier.padding(horizontal = 20.dp, vertical = 3.dp)) {
                        Text(
                            b.number + ".",
                            Modifier.width(22.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.SansSerif),
                            color = p.seal,
                        )
                        RichText(b.text, c, body, p.ink, modifier = Modifier.weight(1f), onRef = { r ->
                            if (c.entryById[r.id] != null) app.push(Route.EntryDetail(r.id, lf.title))
                        })
                    }
                    is MdBlock.Table -> Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            .background(p.surface, RoundedCornerShape(10.dp))
                            .border(1.dp, p.line, RoundedCornerShape(10.dp))
                    ) {
                        b.rows.forEachIndexed { ri, row ->
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    row.firstOrNull() ?: "",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (ri == 0) FontWeight.SemiBold else FontWeight.Medium),
                                    color = if (ri == 0) p.ink2 else p.ink,
                                )
                                if (row.size > 1) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        row.drop(1).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 18.sp),
                                        color = p.ink2,
                                    )
                                }
                            }
                            if (ri != b.rows.lastIndex) HairLine()
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(36.dp)) }
        }
    }
}

@Composable
fun SectionDetailScreen(n: Int) {
    val app = app()
    val c: Content = app.content ?: return
    val p = pw()
    val s = c.sectionByN[n] ?: return

    Column(Modifier.fillMaxSize()) {
        TopBar("第 $n 节", onBack = { app.pop() })
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        s.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.ink,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("${s.count} 条", style = MaterialTheme.typography.labelSmall, color = p.muted)
                    Spacer(Modifier.height(14.dp))
                    s.intro.forEach { para ->
                        Text(para, style = bodyStyle(), color = p.ink2)
                        Spacer(Modifier.height(12.dp))
                    }
                    HairLine()
                    Spacer(Modifier.height(14.dp))
                }
            }
            s.guide.forEach { g ->
                item {
                    Column {
                    Row(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(width = 3.dp, height = 15.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.seal)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(g.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = p.ink)
                    }
                    g.items.forEach { it ->
                        val rowInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(interactionSource = rowInteraction, indication = null) {
                                    c.entryById["$n-${it.n}"]?.let { e ->
                                        app.push(Route.EntryDetail(e.id, s.title))
                                    }
                                }
                                .pressScale(rowInteraction, 0.99f)
                                .padding(horizontal = 20.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(p.sealSoft.copy(alpha = 0.75f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${it.n}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontFamily = FontFamily.SansSerif),
                                    color = p.seal,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(it.title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = p.ink)
                        }
                        HairLine(Modifier.padding(start = 56.dp, end = 20.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    }
                }
            }
            item {
                Spacer(Modifier.height(10.dp))
                HairLine(Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(10.dp))
                Text("全部条目", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.labelMedium, color = p.ink2)
            }
            items(s.entryIds.size) { i ->
                val e = c.entryById[s.entryIds[i]] ?: return@items
                EntryRow(e, onClick = { app.push(Route.EntryDetail(e.id, s.title)) })
                if (i != s.entryIds.lastIndex) HairLine(Modifier.padding(start = 16.dp))
            }
            item { Spacer(Modifier.height(30.dp)) }
        }
    }
}