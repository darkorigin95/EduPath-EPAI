package com.edupath.app.curriculum

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page

@Composable
fun CurriculumScreen(amharic: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("progress", Context.MODE_PRIVATE) }
    var lang by rememberSaveable { mutableStateOf(if (amharic) "am" else "en") }
    var id by rememberSaveable { mutableStateOf("") }
    var module by rememberSaveable { mutableStateOf(-1) }
    var quiz by rememberSaveable { mutableStateOf("") } // "", final, module, mixed, or a topic id
    var done by remember { mutableStateOf(prefs.getStringSet("done", emptySet())!!.toSet()) }
    fun t(en: String, am: String) = Tx(en, am).show(lang)
    fun back() {
        when {
            quiz != "" -> quiz = ""
            module >= 0 -> module = -1
            id != "" -> id = ""
            else -> onBack()
        }
    }
    BackHandler(enabled = id != "" || quiz != "") { back() }

    key(id, module, quiz) {
        Page(t("University", "ዩኒቨርሲቲ")) {
            TextButton(onClick = { lang = when (lang) { "en" -> "am"; "am" -> "both"; else -> "en" } }) {
                Text("Language: " + mapOf("en" to "ENG", "am" to "አማ", "both" to "ENG + አማ")[lang])
            }
            if (quiz == "mixed") {
                val all = remember { files(context).flatMap { f ->
                    loadSubject(context, f.removeSuffix(".json")).modules.flatMap { it.quiz } }.shuffled().take(10) }
                QuizRunner("mixed", all, lang)
            } else if (id == "") {
                Button(onClick = { quiz = "mixed" }) { Text(t("Mixed revision", "ድብልቅ ክለሳ")) }
                CourseList(context) { id = it }
            } else if ("$id.json" !in files(context)) {
                Text(t("[Placeholder] Waiting for the module.", "[ቦታ መያዣ] ሞጁሉ ይጠበቃል።"))
            } else {
                val s = remember { loadSubject(context, id) }
                Text(s.title.show(lang), style = MaterialTheme.typography.titleLarge)
                if (module < 0 && quiz == "") {
                    s.modules.forEachIndexed { i, m ->
                        val count = m.topics.count { it.id in done }
                        Button(onClick = { module = i }) {
                            Text("${i + 1}. ${m.title.show(lang)} ($count/${m.topics.size})")
                        }
                    }
                    Button(onClick = { quiz = "final" }) { Text(t("Subject quiz", "የትምህርቱ ፈተና")) }
                } else if (quiz == "final") {
                    QuizRunner("$id-final", s.modules.flatMap { it.quiz } + s.final, lang)
                } else {
                    val m = s.modules[module]
                    val topic = m.topics.firstOrNull { it.id == quiz }
                    if (quiz == "module") QuizRunner("$id-$module", m.quiz, lang)
                    else if (topic != null) QuizRunner("$id-${topic.id}", topic.questions, lang)
                    else {
                        Text(m.title.show(lang), style = MaterialTheme.typography.titleLarge)
                        m.intro?.let { Text(it.show(lang)) }
                        m.objectives.forEach { Text("• " + it.show(lang)) }
                        m.topics.forEach { tp ->
                            TopicView(tp, lang)
                            if (tp.questions.isNotEmpty()) Button(onClick = { quiz = tp.id }) {
                                Text(t("Topic quiz", "የርዕስ ጥያቄ"))
                            }
                            OutlinedButton(enabled = tp.id !in done, onClick = {
                                done = done + tp.id
                                prefs.edit().putStringSet("done", done).apply()
                            }) { Text(if (tp.id in done) t("Completed", "ተጠናቋል") else t("Mark complete", "ጨርሻለሁ")) }
                        }
                        Button(onClick = { quiz = "module" }) { Text(t("Module quiz", "የሞጁል ፈተና")) }
                    }
                }
            }
            TextButton(onClick = { back() }) { Text(t("Back", "ተመለስ")) }
        }
    }
}

@Composable
private fun TopicView(tp: Topic, lang: String) {
    var show by rememberSaveable(tp.id) { mutableStateOf(false) }
    @Composable
    fun Section(en: String, am: String, items: List<Tx>) {
        if (items.isEmpty()) return
        Text(Tx(en, am).show(lang), style = MaterialTheme.typography.titleSmall)
        items.forEach { Text(it.show(lang)) }
    }
    Text(tp.title.show(lang) + " (${tp.level})", style = MaterialTheme.typography.titleMedium)
    Section("Objectives", "ዓላማዎች", tp.objectives)
    Text(tp.text.show(lang))
    Section("Examples", "ምሳሌዎች", tp.examples)
    Section("Definitions", "ትርጓሜዎች", tp.definitions)
    Section("Short note", "አጭር ማስታወሻ", tp.note)
    if (tp.exercise.isNotEmpty()) {
        Text("Exercise: " + tp.exercise)
        TextButton(onClick = { show = !show }) { Text(if (show) tp.solution else "Show answer") }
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
            p.getJSONArray("semesters").arrays().forEachIndexed { n, list ->
                Text("Semester ${n + 1}")
                list.arrays().forEach { c ->
                    val mark = if ("${c.getString(0)}.json" in ready) " ✓" else ""
                    val dept = if ("department" in c.getString(3)) " (department-dependent)" else ""
                    OutlinedButton(onClick = { open(c.getString(0)) }) {
                        Text("${c.getString(1)}: ${c.getString(2)}$dept$mark")
                    }
                }
            }
        }
    }
}
