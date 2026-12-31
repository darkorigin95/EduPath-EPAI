package com.edupath.app.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Loads lessons and questions from assets/content.json. Works offline. */
object Content {
    var courses: List<Course> = emptyList()
    var questions: List<Question> = emptyList()
}

private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
private fun JSONArray.strings() = (0 until length()).map { getString(it) }

fun loadContent(context: Context) {
    val root = JSONObject(context.assets.open("content.json").bufferedReader().use { it.readText() })
    Content.courses = root.getJSONArray("courses").objects().map { c ->
        Course(c.getString("id"), c.getString("title"), c.getString("titleAm"),
            c.getJSONArray("lessons").objects().map { l ->
                Lesson(l.getString("id"), l.getString("title"), l.getString("titleAm"),
                    l.getString("text"), l.getString("textAm"))
            })
    }
    Content.questions = root.getJSONArray("questions").objects().map { q ->
        Question(q.getString("text"), q.getString("textAm"),
            q.getJSONArray("options").strings(), q.getJSONArray("optionsAm").strings(), q.getInt("answer"))
    }
}
