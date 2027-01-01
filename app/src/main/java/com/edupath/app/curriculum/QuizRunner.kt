package com.edupath.app.curriculum

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun QuizRunner(key: String, source: List<Q>, lang: String) {
    val prefs = LocalContext.current.getSharedPreferences("progress", Context.MODE_PRIVATE)
    var round by remember { mutableStateOf(0) }
    var pool by remember { mutableStateOf(source) }
    val questions = remember(round) { pool.shuffled() }
    var index by remember(round) { mutableStateOf(0) }
    var picked by remember(round, index) { mutableStateOf(-1) }
    var typed by remember(round, index) { mutableStateOf("") }
    var result by remember(round, index) { mutableStateOf<Boolean?>(null) }
    val wrong = remember(round) { mutableStateListOf<Q>() }
    fun t(en: String, am: String) = Tx(en, am).show(lang)
    fun restart(list: List<Q>) { pool = list; round++ }
    fun solution(q: Q) = if (q.answer >= 0) q.options[q.answer] else q.model

    if (index >= questions.size) {
        val score = questions.size - wrong.size
        LaunchedEffect(round) {
            if (pool.size == source.size && score > prefs.getInt(key, 0)) prefs.edit().putInt(key, score).apply()
        }
        Text(t("Score", "ውጤት") + ": $score/${questions.size}", style = MaterialTheme.typography.titleLarge)
        wrong.forEach { q ->
            Text(q.q.show(lang), style = MaterialTheme.typography.titleMedium)
            Text(t("Answer", "መልስ") + ": " + solution(q).show(lang))
            Text(q.why.show(lang))
        }
        if (wrong.isNotEmpty()) Button(onClick = { restart(wrong.toList()) }) {
            Text(t("Retry wrong answers", "የተሳሳቱትን ድገም"))
        }
        OutlinedButton(onClick = { restart(source) }) { Text(t("Retry all", "ሁሉንም ድገም")) }
        return
    }

    val q = questions[index]
    val order = remember(round, index) { q.options.indices.toList().let { if (q.shuffle) it.shuffled() else it } }
    Text(t("Choose or type your answer.", "መልስ ይምረጡ ወይም ይጻፉ።"))
    Text("${index + 1}/${questions.size}. " + q.q.show(lang), style = MaterialTheme.typography.titleMedium)
    order.forEachIndexed { n, i ->
        OutlinedButton(enabled = result == null, onClick = { picked = i; result = i == q.answer }) {
            Text("${'A' + n}. " + q.options[i].show(lang))
        }
    }
    if (q.answer < 0) {
        OutlinedTextField(typed, { typed = it.take(200) }, enabled = result == null,
            label = { Text(t("Your answer", "መልስዎ")) })
        Button(enabled = result == null && typed.isNotBlank(), onClick = { result = matches(typed, q.accept) }) {
            Text(t("Check", "አረጋግጥ"))
        }
    }
    result?.let { ok ->
        Text(if (ok) t("Correct!", "ትክክል!") else t("Answer", "መልስ") + ": " + solution(q).show(lang))
        Text(q.why.show(lang))
        if (!ok && q.answer < 0) TextButton(onClick = { result = true }) {
            Text(t("My answer means the same", "መልሴ ተመሳሳይ ትርጉም አለው"))
        }
        Button(onClick = { if (!ok) wrong.add(q); index++ }) { Text(t("Next", "ቀጣይ")) }
    }
}
