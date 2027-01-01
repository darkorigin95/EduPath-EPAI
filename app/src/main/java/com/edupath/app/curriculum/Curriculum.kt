package com.edupath.app.curriculum

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.engine.Course
import com.edupath.app.engine.Lesson
import org.json.JSONArray
import org.json.JSONObject

private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
private fun JSONArray.arrays() = (0 until length()).map { getJSONArray(it) }
private fun json(c: Context, path: String) =
    JSONObject(c.assets.open(path).bufferedReader().use { it.readText() })
private fun files(c: Context) = c.assets.list("curriculum/courses").orEmpty().toList()

/** Lets the offline tutor search every course that has content. */
fun curriculumLessons(c: Context): List<Course> = files(c).map { file ->
    val j = json(c, "curriculum/courses/$file")
    val lessons = j.getJSONArray("units").objects().flatMap { u ->
        u.getJSONArray("topics").objects().map {
            Lesson(it.getString("id"), it.getString("title"), it.getString("titleAm"),
                it.getString("text"), it.getString("textAm"))
        }
    }
    Course(file, j.getString("title"), j.getString("titleAm"), lessons)
}

@Composable
fun CurriculumScreen(amharic: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var id by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf(-1) } // -1 course, -2 final
    fun t(en: String, am: String) = if (amharic) am else en
    fun back() { if (unit != -1) unit = -1 else if (id != "") id = "" else onBack() }
    BackHandler(enabled = id != "") { back() }

    key(id, unit) {
        Page(t("University", "ዩኒቨርሲቲ")) {
            if (id == "") {
                CourseList(context) { id = it }
            } else if ("$id.json" !in files(context)) {
                Text(t("[Placeholder] Waiting for the official outline.", "[ቦታ መያዣ] ኦፊሴላዊ ዝርዝር ይጠበቃል።"))
            } else {
                val course = remember { json(context, "curriculum/courses/$id.json") }
                val units = course.getJSONArray("units").objects()
                Text(t(course.getString("title"), course.getString("titleAm")), style = MaterialTheme.typography.titleLarge)
                Text(t("Draft study material. Not checked against the official curriculum.",
                    "ረቂቅ ማጥኛ። ከኦፊሴላዊ ሥርዓተ ትምህርት ጋር አልተመሳከረም።"))
                if (unit == -1) {
                    units.forEachIndexed { i, u ->
                        Button(onClick = { unit = i }) { Text("${i + 1}. " + t(u.getString("title"), u.getString("titleAm"))) }
                    }
                    Button(onClick = { unit = -2 }) { Text(t("Final assessment", "ማጠቃለያ ፈተና")) }
                } else if (unit == -2) {
                    Questions(context, "$id-final", course.getJSONArray("final"), amharic)
                } else {
                    val u = units[unit]
                    u.getJSONArray("topics").objects().forEach { Topic(it, amharic) }
                    Text(t("Unit quiz", "የምዕራፍ ጥያቄ"), style = MaterialTheme.typography.titleLarge)
                    Questions(context, "$id-$unit", u.getJSONArray("quiz"), amharic)
                }
            }
            TextButton(onClick = { back() }) { Text(t("Back", "ተመለስ")) }
        }
    }
}

@Composable
private fun CourseList(context: Context, open: (String) -> Unit) {
    val index = remember { json(context, "curriculum/index.json") }
    val ready = remember { files(context) }
    Text(index.getString("institution"))
    index.getJSONArray("years").objects().forEach { y ->
        y.getJSONArray("programs").objects().forEach { p ->
            Text("Year ${y.getInt("year")}: ${p.getString("name")}", style = MaterialTheme.typography.titleLarge)
            p.getJSONArray("semesters").arrays().forEachIndexed { s, list ->
                Text("Semester ${s + 1}")
                list.arrays().forEach { c ->
                    val mark = if ("${c.getString(0)}.json" in ready) " ✓" else ""
                    OutlinedButton(onClick = { open(c.getString(0)) }) {
                        val dept = if ("department" in c.getString(3)) " (department-dependent)" else ""
                        Text("${c.getString(1)}: ${c.getString(2)}$dept$mark")
                    }
                }
            }
        }
    }
}

@Composable
private fun Topic(j: JSONObject, amharic: Boolean) {
    var show by rememberSaveable(j.getString("id")) { mutableStateOf(false) }
    val am = if (amharic) "Am" else ""
    Text(j.getString("title$am") + " (${j.getString("level")})", style = MaterialTheme.typography.titleMedium)
    Text(j.getString("text$am"))
    Text("Example: " + j.getString("example"))
    Text("Exercise: " + j.getString("exercise"))
    TextButton(onClick = { show = !show }) { Text(if (show) j.getString("answer") else "Show answer") }
}

@Composable
private fun Questions(context: Context, key: String, list: JSONArray, amharic: Boolean) {
    val questions = list.arrays()
    var index by rememberSaveable(key) { mutableStateOf(0) }
    var score by rememberSaveable(key) { mutableStateOf(0) }
    var picked by rememberSaveable(key) { mutableStateOf(-1) }
    val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    fun t(en: String, am: String) = if (amharic) am else en

    if (index >= questions.size) {
        LaunchedEffect(key) {
            if (score > prefs.getInt(key, 0)) prefs.edit().putInt(key, score).apply()
        }
        Text(t("Score", "ውጤት") + ": $score/${questions.size}")
        Button(onClick = { index = 0; score = 0 }) { Text(t("Try again", "እንደገና ሞክር")) }
        return
    }
    val q = questions[index]
    val options = q.getJSONArray(1)
    Text("${index + 1}. " + q.getString(0))
    for (i in 0 until options.length()) {
        OutlinedButton(enabled = picked == -1, onClick = {
            picked = i
            if (i == q.getInt(2)) score++
        }) { Text(options.getString(i)) }
    }
    if (picked != -1) {
        Text(if (picked == q.getInt(2)) t("Correct!", "ትክክል!")
             else t("Answer", "መልሱ") + ": " + options.getString(q.getInt(2)))
        Button(onClick = { index++; picked = -1 }) { Text(t("Next", "ቀጣይ")) }
    }
}
