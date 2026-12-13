package com.ltf.livebetter.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Tags(
    val money: Int,
    val time: Int,
    val will: Int,
    val level: Int,
    val lens: String,
    val who: List<List<String>>,
)

data class Ref(val sec: Int, val n: Int, val label: String = "") {
    val id: String get() = "$sec-$n"
}

data class Source(val text: String, val urls: List<String>)

data class Entry(
    val id: String,
    val sec: Int,
    val n: Int,
    val title: String,
    val cost: String,
    val human: String,
    val gain: String,
    val note: String,
    val grade: String,
    val sources: List<Source>,
    val tags: Tags,
    val ratio: String,
    val dispute: Boolean,
    val todo: Boolean,
    val refs: List<Ref>,
) {
    val moneyLabel: String get() = moneyText(tags.money)
    val timeLabel: String get() = timeText(tags.time)
    val willLabel: String get() = willText(tags.will)
    val ratioRank: Int get() = when (ratio) { "极高" -> 0; "高" -> 1; else -> 2 }
    val gradeRank: Int get() = when (grade) { "A" -> 0; "B" -> 1; else -> 2 }
    val metaLine: String get() = "$moneyLabel · $willLabel · 证据 $grade"
}

fun moneyText(v: Int) = when (v) { 0 -> "不花钱"; 1 -> "花小钱"; else -> "花大钱" }
fun timeText(v: Int) = when (v) { 0 -> "顺手"; 1 -> "几小时"; else -> "每天" }
fun willText(v: Int) = when (v) { 0 -> "一次办完"; 1 -> "要改习惯"; else -> "长期坚持" }

data class GuideItem(val n: Int, val title: String)
data class GuideGroup(val name: String, val items: List<GuideItem>)

data class Section(
    val n: Int,
    val title: String,
    val intro: List<String>,
    val guide: List<GuideGroup>,
    val count: Int,
    val entryIds: List<String> = emptyList(),
)

data class Longform(
    val id: String,
    val title: String,
    val lead: String,
    val markdown: String,
)

data class Term(val term: String, val def: String)

data class Question(
    val id: String,
    val sec: Int,
    val key: String,
    val text: String,
    val hint: String,
    val ageMin: Int?,
    val sex: String?,
    val kid: Boolean?,
    val entryId: String?,
)

data class QuestionGroup(val name: String, val module: String, val questions: List<Question>)

data class SelfCheck(val groups: List<QuestionGroup>, val modules: List<String>) {
    val allQuestions: List<Question> get() = groups.flatMap { it.questions }
}

data class ScenarioSection(val label: String, val ids: List<String>)
data class Scenario(
    val id: String,
    val group: String,
    val title: String,
    val sub: String,
    val sections: List<ScenarioSection>,
    val longform: String?,
)

data class Meta(
    val version: String,
    val commit: String,
    val sections: Int,
    val entries: Int,
    val longforms: Int,
    val glossary: Int,
    val questions: Int,
    val scenarios: Int,
    val ratios: Map<String, Int>,
)

class Content(
    val meta: Meta,
    val sections: List<Section>,
    val entries: List<Entry>,
    val longforms: List<Longform>,
    val glossary: List<Term>,
    val selfcheck: SelfCheck,
    val scenarios: List<Scenario>,
) {
    val entryById: Map<String, Entry> = entries.associateBy { it.id }
    val sectionByN: Map<Int, Section> = sections.associateBy { it.n }
    val longformById: Map<String, Longform> = longforms.associateBy { it.id }
    val scenarioById: Map<String, Scenario> = scenarios.associateBy { it.id }

    /** 高价值术语，长词优先，避免「队列」把「队列研究」切碎。 */
    private val highlightTerms: List<Term> = glossary
        .filter { it.term.length >= 3 || it.term in setOf("RR", "HR", "OR", "BMI", "LDL", "AED", "CPR", "MET", "GRADE", "NOVA", "LPR", "IRR", "RaR", "RCT", "HPV") }
        .sortedByDescending { it.term.length }

    fun termsIn(text: String): List<Term> = highlightTerms.filter { it.term.isNotBlank() && text.contains(it.term) }

    fun entryCountOf(sec: Int): Int = sections.firstOrNull { it.n == sec }?.count ?: 0

    fun entriesOf(scenario: Scenario): List<Entry> =
        scenario.sections.flatMap { it.ids }.mapNotNull { entryById[it] }

    fun refLabel(entry: Entry, ref: Ref): String =
        if (ref.sec == entry.sec) "第 ${ref.n} 条" else "第 ${ref.sec} 节第 ${ref.n} 条"
}

private fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }

object ContentLoader {
    fun load(ctx: Context): Content {
        fun text(name: String) = ctx.assets.open("content/$name").bufferedReader().use { it.readText() }

        val metaJson = JSONObject(text("meta.json"))
        val meta = Meta(
            version = metaJson.optString("version"),
            commit = metaJson.optString("commit"),
            sections = metaJson.optInt("sections"),
            entries = metaJson.optInt("entries"),
            longforms = metaJson.optInt("longforms"),
            glossary = metaJson.optInt("glossary"),
            questions = metaJson.optInt("questions"),
            scenarios = metaJson.optInt("scenarios"),
            ratios = metaJson.optJSONObject("ratios")?.let { r ->
                r.keys().asSequence().associateWith { r.optInt(it) }
            } ?: emptyMap(),
        )

        val entries = JSONArray(text("entries.json")).let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val t = o.getJSONObject("tags")
                val who = t.optJSONArray("who")?.let { w ->
                    (0 until w.length()).map { j ->
                        val grp = w.optJSONArray(j)
                        if (grp != null) grp.strings() else listOf(w.optString(j))
                    }
                } ?: emptyList()
                val tags = Tags(
                    money = when (t.optString("money")) { "0" -> 0; "少" -> 1; else -> 2 },
                    time = when (t.optString("time")) { "少" -> 0; "中" -> 1; else -> 2 },
                    will = when (t.optString("will")) { "否" -> 0; "些" -> 1; else -> 2 },
                    level = when (t.optString("level")) { "大" -> 0; "中" -> 1; else -> 2 },
                    lens = t.optString("lens"),
                    who = who,
                )
                val sources = o.optJSONArray("sources")?.let { s ->
                    (0 until s.length()).map { j ->
                        val so = s.getJSONObject(j)
                        Source(so.optString("text"), so.optJSONArray("urls")?.strings() ?: emptyList())
                    }
                } ?: emptyList()
                val refs = o.optJSONArray("refs")?.let { r ->
                    (0 until r.length()).map { j ->
                        val ro = r.getJSONObject(j)
                        Ref(ro.optInt("sec"), ro.optInt("n"))
                    }
                } ?: emptyList()
                Entry(
                    id = o.getString("id"),
                    sec = o.getInt("sec"),
                    n = o.getInt("n"),
                    title = o.optString("title"),
                    cost = o.optString("cost"),
                    human = o.optString("human"),
                    gain = o.optString("gain"),
                    note = o.optString("note"),
                    grade = o.optString("grade", "C"),
                    sources = sources,
                    tags = tags,
                    ratio = o.optString("ratio", "一般"),
                    dispute = o.optBoolean("dispute"),
                    todo = o.optBoolean("todo"),
                    refs = refs,
                )
            }
        }

        val sections = JSONArray(text("sections.json")).let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val intro = o.optJSONArray("intro")?.let { ia ->
                    (0 until ia.length()).map { ja -> ia.getJSONObject(ja).optString("text") }
                } ?: emptyList()
                val guide = o.optJSONArray("guide")?.let { ga ->
                    (0 until ga.length()).map { j ->
                        val go = ga.getJSONObject(j)
                        val items = go.optJSONArray("items")?.let { ita ->
                            (0 until ita.length()).map { k ->
                                val io = ita.getJSONObject(k)
                                GuideItem(io.optInt("n"), io.optString("title"))
                            }
                        } ?: emptyList()
                        GuideGroup(go.optString("name"), items)
                    }
                } ?: emptyList()
                Section(
                    n = o.getInt("n"),
                    title = o.optString("title"),
                    intro = intro,
                    guide = guide,
                    count = o.optInt("count"),
                )
            }
        }.map { s -> s.copy(entryIds = entries.filter { it.sec == s.n }.map { it.id }) }

        val longforms = JSONArray(text("longform.json")).let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Longform(o.getString("id"), o.optString("title"), o.optString("lead"), o.optString("markdown"))
            }
        }

        val glossary = JSONArray(text("glossary.json")).let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Term(o.optString("term"), o.optString("def"))
            }
        }

        val scJson = JSONObject(text("selfcheck.json"))
        val selfcheck = SelfCheck(
            groups = scJson.getJSONArray("groups").let { arr ->
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val qs = o.getJSONArray("questions").let { qa ->
                        (0 until qa.length()).map { j ->
                            val q = qa.getJSONObject(j)
                            val w = q.optJSONObject("when") ?: JSONObject()
                            Question(
                                id = q.getString("id"),
                                sec = q.optInt("sec"),
                                key = q.optString("key"),
                                text = q.optString("text"),
                                hint = q.optString("hint"),
                                ageMin = if (w.has("ageMin")) w.optInt("ageMin") else null,
                                sex = if (w.has("sex")) w.optString("sex") else null,
                                kid = if (w.has("kid")) w.optBoolean("kid") else null,
                                entryId = if (q.isNull("entryId")) null else q.optString("entryId"),
                            )
                        }
                    }
                    QuestionGroup(o.optString("name"), o.optString("module"), qs)
                }
            },
            modules = scJson.getJSONArray("modules").strings(),
        )

        val scenarios = JSONArray(text("scenarios.json")).let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val secs = o.getJSONArray("sections").let { sa ->
                    (0 until sa.length()).map { j ->
                        val pair = sa.getJSONArray(j)
                        ScenarioSection(pair.getString(0), pair.getJSONArray(1).strings())
                    }
                }
                Scenario(
                    id = o.getString("id"),
                    group = o.optString("group"),
                    title = o.optString("title"),
                    sub = o.optString("sub"),
                    sections = secs,
                    longform = if (o.isNull("longform")) null else o.optString("longform"),
                )
            }
        }

        return Content(meta, sections, entries, longforms, glossary, selfcheck, scenarios)
    }
}