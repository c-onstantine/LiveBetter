package com.ltf.livebetter.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface Route {
    data object Home : Route
    data object Scenarios : Route
    data object Browse : Route
    data object MyList : Route
    data object Settings : Route
    data object About : Route
    data object Glossary : Route
    data object SelfCheck : Route
    data object SelfCheckResult : Route
    data class EntryDetail(val id: String, val from: String? = null) : Route
    data class SectionDetail(val n: Int) : Route
    data class ScenarioDetail(val id: String) : Route
    data class LongformDetail(val id: String) : Route
}

data class ModuleStat(val module: String, val yes: Int, val total: Int) {
    val ratio: Float get() = if (total == 0) 0f else yes.toFloat() / total
}

data class CheckResult(
    val answered: Int,
    val yes: Int,
    val no: Int,
    val missedHigh: Int,
    val missedQuick: Int,
    val moduleStats: List<ModuleStat>,
    val topThree: List<Entry>,
    val doneEntries: List<Entry>,
) {
    val percent: Int get() = if (answered == 0) 0 else Math.round(yes * 100f / answered)
    val worst: ModuleStat? get() = moduleStats.minByOrNull { it.ratio }
}

class AppState(private val ctx: Context) {

    private val prefs = ctx.getSharedPreferences("livebetter", Context.MODE_PRIVATE)

    var content by mutableStateOf<Content?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set

    val stack = mutableStateListOf<Route>(Route.Home)
    val current: Route get() = stack.lastOrNull() ?: Route.Home

    var favorites by mutableStateOf<Set<String>>(emptySet())
        private set
    var done by mutableStateOf<Set<String>>(emptySet())
        private set
    var answers by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var onboarded by mutableStateOf(prefs.getBoolean("onboarded", false))
        private set

    var age by mutableStateOf<Int?>(null)
        private set
    var sex by mutableStateOf<String?>(null)
        private set
    var hasKid by mutableStateOf<Boolean?>(null)
        private set
    var modules by mutableStateOf<Set<String>>(emptySet())
        private set
    var checkScope by mutableStateOf("rec")
        private set
    var checkStarted by mutableStateOf(prefs.getBoolean("checkStarted", false))
        private set

    var themeMode by mutableStateOf(prefs.getString("theme", "system") ?: "system")
        private set
    var fontScale by mutableStateOf(prefs.getFloat("font", 1f))
        private set

    // ---- 检索条件（跨页面保留，0/1/2 = 档位，2 表示不筛） ----
    var fMoney by mutableStateOf(2)
    var fTime by mutableStateOf(2)
    var fWill by mutableStateOf(2)
    var fGrades by mutableStateOf<Set<String>>(emptySet())
    var fLenses by mutableStateOf<Set<String>>(emptySet())
    var fWhos by mutableStateOf<Set<String>>(emptySet())
    var fSort by mutableStateOf("ratio")
    var query by mutableStateOf("")

    init {
        favorites = prefs.getStringSet("fav", emptySet())?.toSet() ?: emptySet()
        done = prefs.getStringSet("done", emptySet())?.toSet() ?: emptySet()
        answers = runCatching {
            val o = JSONObject(prefs.getString("answers", "{}") ?: "{}")
            o.keys().asSequence().associateWith { o.getString(it) }
        }.getOrDefault(emptyMap())
        age = prefs.getInt("age", 0).takeIf { it > 0 }
        sex = prefs.getString("sex", null)
        hasKid = if (prefs.contains("kid")) prefs.getBoolean("kid", false) else null
        val savedModules = prefs.getStringSet("modules", null)
        modules = savedModules?.toSet() ?: emptySet()
        if (fontScale !in listOf(0.94f, 1f, 1.1f)) fontScale = 1f
    }

    suspend fun load() {
        loading = true
        loadError = null
        try {
            val c = withContext(Dispatchers.IO) { ContentLoader.load(ctx) }
            if (modules.isEmpty()) modules = c.selfcheck.modules.toSet()
            content = c
        } catch (e: Exception) {
            loadError = e.message ?: e.toString()
        }
        loading = false
    }

    // ---------------------------------- 导航 ----------------------------------

    fun push(route: Route) {
        stack.add(route)
    }

    fun pop(): Boolean {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            return true
        }
        return false
    }

    fun switchTab(route: Route) {
        stack.clear()
        stack.add(route)
    }

    // ---------------------------------- 用户数据 ----------------------------------

    fun toggleFavorite(id: String) {
        favorites = if (id in favorites) favorites - id else favorites + id
        prefs.edit().putStringSet("fav", favorites).apply()
    }

    fun toggleDone(id: String) {
        done = if (id in done) done - id else done + id
        prefs.edit().putStringSet("done", done).apply()
    }

    fun addToFavorites(ids: Collection<String>) {
        favorites = favorites + ids
        prefs.edit().putStringSet("fav", favorites).apply()
    }

    fun removeFavorite(id: String) {
        favorites = favorites - id
        prefs.edit().putStringSet("fav", favorites).apply()
    }

    fun setAnswer(qid: String, value: String) {
        answers = answers + (qid to value)
        checkStarted = true
        val o = JSONObject()
        answers.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("answers", o.toString()).putBoolean("checkStarted", true).apply()
    }

    fun resetCheck() {
        answers = emptyMap()
        checkStarted = false
        prefs.edit().remove("answers").putBoolean("checkStarted", false).apply()
    }

    fun finishOnboarding() {
        onboarded = true
        prefs.edit().putBoolean("onboarded", true).apply()
    }

    fun setProfile(age: Int?, sex: String?, kid: Boolean?) {
        this.age = age
        this.sex = sex
        this.hasKid = kid
        prefs.edit()
            .putInt("age", age ?: 0)
            .putString("sex", sex)
            .putBoolean("kid", kid ?: false)
            .apply()
    }

    fun toggleModule(name: String) {
        modules = if (name in modules) modules - name else modules + name
        prefs.edit().putStringSet("modules", modules).apply()
    }

    fun changeCheckScope(scope: String) {
        checkScope = scope
    }

    fun setTheme(mode: String) {
        themeMode = mode
        prefs.edit().putString("theme", mode).apply()
    }

    fun changeFontScale(scale: Float) {
        fontScale = scale
        prefs.edit().putFloat("font", scale).apply()
    }

    fun exportJson(): String {
        val o = JSONObject()
        o.put("favorites", JSONArray(favorites.sorted()))
        o.put("done", JSONArray(done.sorted()))
        o.put("answers", JSONObject(answers as Map<*, *>))
        o.put("age", age ?: JSONObject.NULL)
        o.put("sex", sex ?: JSONObject.NULL)
        o.put("kid", hasKid ?: JSONObject.NULL)
        o.put("exportedAt", System.currentTimeMillis())
        return o.toString(2)
    }

    fun clearUserData() {
        favorites = emptySet()
        done = emptySet()
        answers = emptyMap()
        checkStarted = false
        age = null
        sex = null
        hasKid = null
        prefs.edit().clear().putBoolean("onboarded", true).apply()
        content?.let { modules = it.selfcheck.modules.toSet() }
    }

    // ---------------------------------- 自查 ----------------------------------

    fun matches(q: Question): Boolean {
        val a = age
        if (q.ageMin != null && (a == null || a < q.ageMin)) return false
        if (q.sex != null && q.sex != sex) return false
        if (q.kid != null && q.kid != hasKid) return false
        return true
    }

    fun activeQuestions(): List<Question> {
        val c = content ?: return emptyList()
        return c.selfcheck.groups
            .filter { it.module in modules }
            .flatMap { g -> g.questions.filter { matches(it) } }
    }

    /** 推荐 20 题：每个模块取性价比最高的 4 道，保证五个模块都露脸。 */
    fun recommendedQuestions(): List<Question> {
        val c = content ?: return emptyList()
        val picked = mutableListOf<Question>()
        for (m in c.selfcheck.modules) {
            if (m !in modules) continue
            val qs = c.selfcheck.groups.filter { it.module == m }
                .flatMap { it.questions }
                .filter { matches(it) }
                .sortedWith(
                    compareBy(
                        { q -> c.entryById[q.entryId]?.ratioRank ?: 3 },
                        { q -> c.entryById[q.entryId]?.gradeRank ?: 3 },
                        { q -> q.sec },
                    )
                )
            picked += qs.take(4)
        }
        return picked
    }

    fun questionSet(): List<Question> = if (checkScope == "rec") recommendedQuestions() else activeQuestions()

    fun answeredCount(): Int = questionSet().count { answers[it.id] == "y" || answers[it.id] == "n" }

    fun result(): CheckResult? {
        val c = content ?: return null
        val qs = questionSet()
        val yesQ = qs.filter { answers[it.id] == "y" }
        val noQ = qs.filter { answers[it.id] == "n" }
        val stats = c.selfcheck.modules.mapNotNull { m ->
            val inModule = qs.filter { q ->
                c.selfcheck.groups.firstOrNull { g -> g.questions.any { it.id == q.id } }?.module == m
            }
            if (inModule.isEmpty()) null else ModuleStat(
                module = m,
                yes = inModule.count { answers[it.id] == "y" },
                total = inModule.count { answers[it.id] == "y" || answers[it.id] == "n" },
            )
        }.filter { it.total > 0 }.sortedBy { it.ratio }

        fun rank(e: Entry) = e.ratioRank * 100 + e.tags.level * 10 + e.tags.will

        val missed = noQ.mapNotNull { c.entryById[it.entryId] }.distinctBy { it.id }.sortedBy { rank(it) }
        val doneEntries = yesQ.mapNotNull { c.entryById[it.entryId] }.distinctBy { it.id }
        return CheckResult(
            answered = yesQ.size + noQ.size,
            yes = yesQ.size,
            no = noQ.size,
            missedHigh = missed.count { it.ratio == "极高" || it.ratio == "高" },
            missedQuick = missed.count { it.tags.will == 0 },
            moduleStats = stats,
            topThree = missed.take(3),
            doneEntries = doneEntries,
        )
    }

    // ---------------------------------- 检索 ----------------------------------

    fun visibleEntries(): List<Entry> {
        val c = content ?: return emptyList()
        val q = query.trim().lowercase()
        val list = c.entries.filter { e ->
            e.tags.money <= fMoney && e.tags.time <= fTime && e.tags.will <= fWill &&
                (fGrades.isEmpty() || e.grade in fGrades) &&
                (fLenses.isEmpty() || e.tags.lens in fLenses) &&
                (fWhos.isEmpty() || e.tags.who.any { group -> group.any { it in fWhos } }) &&
                (q.isEmpty() || matchQuery(e, q))
        }
        val sorted = when (fSort) {
            "grade" -> list.sortedWith(compareBy({ it.gradeRank }, { it.ratioRank }, { it.sec }, { it.n }))
            "book" -> list.sortedWith(compareBy({ it.sec }, { it.n }))
            else -> list.sortedWith(compareBy({ it.ratioRank }, { it.tags.level }, { it.tags.will }, { it.gradeRank }, { it.sec }, { it.n }))
        }
        return sorted
    }

    private fun matchQuery(e: Entry, q: String): Boolean {
        if (e.title.lowercase().contains(q)) return true
        if (e.human.lowercase().contains(q)) return true
        if (e.cost.lowercase().contains(q)) return true
        if (e.gain.lowercase().contains(q)) return true
        if (e.note.lowercase().contains(q)) return true
        return e.sources.any { it.text.lowercase().contains(q) }
    }

    val hasFilters: Boolean
        get() = fMoney < 2 || fTime < 2 || fWill < 2 ||
            fGrades.isNotEmpty() || fLenses.isNotEmpty() || fWhos.isNotEmpty() ||
            query.isNotBlank()

    fun resetFilters() {
        fMoney = 2; fTime = 2; fWill = 2
        fGrades = emptySet(); fLenses = emptySet(); fWhos = emptySet()
        query = ""
    }

    /** 0 结果时算「放宽哪一档最划算」，返回那句话和放宽后的计数。 */
    fun relaxSuggestion(): Triple<String, Int, () -> Unit>? {
        fun count(money: Int = fMoney, time: Int = fTime, will: Int = fWill, clearTags: Boolean = false): Int {
            val q = query.trim().lowercase()
            return content?.entries?.count { e ->
                e.tags.money <= money && e.tags.time <= time && e.tags.will <= will &&
                    (clearTags || fGrades.isEmpty() || e.grade in fGrades) &&
                    (clearTags || fLenses.isEmpty() || e.tags.lens in fLenses) &&
                    (clearTags || fWhos.isEmpty() || e.tags.who.any { g -> g.any { it in fWhos } }) &&
                    (q.isEmpty() || matchQuery(e, q))
            } ?: 0
        }
        if (fMoney < 2 && count(money = 2) > 0) {
            return Triple("把「花钱」放宽到不限", count(money = 2)) { fMoney = 2 }
        }
        if (fTime < 2 && count(time = 2) > 0) {
            return Triple("把「时间」放宽到不限", count(time = 2)) { fTime = 2 }
        }
        if (fWill < 2 && count(will = 2) > 0) {
            return Triple("把「毅力」放宽到不限", count(will = 2)) { fWill = 2 }
        }
        if ((fGrades.isNotEmpty() || fLenses.isNotEmpty() || fWhos.isNotEmpty()) && count(clearTags = true) > 0) {
            return Triple("清掉下面的标签筛选", count(clearTags = true)) {
                fGrades = emptySet(); fLenses = emptySet(); fWhos = emptySet()
            }
        }
        return null
    }

    fun lenses(): List<String> = content?.entries?.map { it.tags.lens }?.filter { it.isNotBlank() }?.distinct()?.sorted() ?: emptyList()

    fun whos(): List<String> = content?.entries
        ?.flatMap { it.tags.who.flatten() }
        ?.distinct()
        ?.filter { it.isNotBlank() }
        ?.sortedBy { it }
        ?: emptyList()

    // ---------------------------------- 首页「今天三件」 ----------------------------------

    fun topThree(offset: Int = 0): List<Entry> {
        val c = content ?: return emptyList()
        val r = result()
        val pool = if (r != null) r.topThree else emptyList()
        val base = if (pool.isNotEmpty()) pool else c.entries
            .filter { it.ratio == "极高" && it.tags.will == 0 }
            .sortedWith(compareBy({ it.tags.level }, { it.gradeRank }, { it.sec }, { it.n }))
        if (base.isEmpty()) return emptyList()
        val start = (offset * 3) % base.size
        return (0 until minOf(3, base.size)).map { base[(start + it) % base.size] }
    }
}