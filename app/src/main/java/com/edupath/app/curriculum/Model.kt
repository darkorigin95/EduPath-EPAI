package com.edupath.app.curriculum

import android.content.Context
import com.edupath.app.engine.Course
import com.edupath.app.engine.Lesson
import org.json.JSONArray
import org.json.JSONObject

data class Tx(val en: String, val am: String = "") {
    fun show(lang: String) = when {
        am.isEmpty() || am == en || lang == "en" -> en
        lang == "am" -> am
        else -> "$en\n$am"
    }
}
data class Q(val q: Tx, val options: List<Tx>, val answer: Int, val accept: List<String>,
             val model: Tx, val why: Tx, val shuffle: Boolean)
data class Topic(val id: String, val title: Tx, val level: String, val objectives: List<Tx>, val text: Tx,
                 val examples: List<Tx>, val definitions: List<Tx>, val note: List<Tx>,
                 val exercise: String, val solution: String, val questions: List<Q>)
data class Module(val title: Tx, val intro: Tx?, val objectives: List<Tx>, val topics: List<Topic>, val quiz: List<Q>)
data class Subject(val id: String, val title: Tx, val modules: List<Module>, val final: List<Q>)

fun JSONArray.arrays() = (0 until length()).map { getJSONArray(it) }
fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
fun json(c: Context, path: String) = JSONObject(c.assets.open(path).bufferedReader().use { it.readText() })
fun files(c: Context) = c.assets.list("curriculum/courses").orEmpty().toList()

private fun tx(a: JSONArray) = Tx(a.getString(0), a.optString(1, ""))
private fun txs(j: JSONObject, key: String) = j.optJSONArray(key)?.arrays()?.map { tx(it) }.orEmpty()
private fun pair(j: JSONObject, key: String) = Tx(j.getString(key), j.optString(key + "Am", ""))

/** Older format: [question, [options], answer] */
private fun oldQuestion(a: JSONArray): Q {
    val o = a.getJSONArray(1)
    return Q(Tx(a.getString(0)), (0 until o.length()).map { Tx(o.getString(it)) }, a.getInt(2),
        emptyList(), Tx(""), Tx(""), true)
}

private fun question(j: JSONObject): Q {
    val type = j.getString("type")
    val options = if (type == "tf") listOf(Tx("True", "እውነት"), Tx("False", "ሐሰት")) else txs(j, "options")
    val answer = when (type) {
        "tf" -> if (j.getBoolean("answer")) 0 else 1
        "mc" -> j.getInt("answer")
        else -> -1
    }
    val accept = j.optJSONArray("accept")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
    return Q(tx(j.getJSONArray("q")), options, answer, accept,
        j.optJSONArray("model")?.let { tx(it) } ?: Tx(""), tx(j.getJSONArray("why")), type == "mc")
}

private fun newModule(m: JSONObject): Module {
    val topics = m.getJSONArray("topics").objects().map { t ->
        Topic(t.getString("id"), tx(t.getJSONArray("title")), t.optString("level"), txs(t, "objectives"),
            tx(t.getJSONArray("text")), txs(t, "examples"), txs(t, "definitions"), txs(t, "note"), "", "",
            t.getJSONArray("questions").objects().map { question(it) })
    }
    return Module(tx(m.getJSONArray("title")), tx(m.getJSONArray("intro")), txs(m, "objectives"),
        topics, topics.flatMap { it.questions })
}

private fun oldModule(u: JSONObject): Module {
    val topics = u.getJSONArray("topics").objects().map { t ->
        Topic(t.getString("id"), pair(t, "title"), t.optString("level"), emptyList(), pair(t, "text"),
            listOf(Tx(t.getString("example"))), emptyList(), emptyList(),
            t.getString("exercise"), t.getString("answer"), emptyList())
    }
    return Module(pair(u, "title"), null, emptyList(), topics, u.getJSONArray("quiz").arrays().map { oldQuestion(it) })
}

/** "modules" replaces the first older "units"; the remaining units are kept. */
fun loadSubject(c: Context, id: String): Subject {
    val j = json(c, "curriculum/courses/$id.json")
    val modern = j.optJSONArray("modules")?.objects()?.map { newModule(it) }.orEmpty()
    val old = j.optJSONArray("units")?.objects()?.drop(modern.size)?.map { oldModule(it) }.orEmpty()
    return Subject(id, pair(j, "title"), modern + old,
        j.optJSONArray("final")?.arrays()?.map { oldQuestion(it) }.orEmpty())
}

/** Lets the offline tutor search every subject. */
fun curriculumLessons(c: Context): List<Course> = files(c).map { file ->
    val s = loadSubject(c, file.removeSuffix(".json"))
    Course(s.id, s.title.en, s.title.am, s.modules.flatMap { it.topics }.map {
        Lesson(it.id, it.title.en, it.title.am, it.text.en, it.text.am)
    })
}
