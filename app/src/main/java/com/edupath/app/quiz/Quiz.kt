package com.edupath.app.quiz

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.lang.t
import com.edupath.app.progress.saveBestScore

data class Question(
    val text: String, val textAm: String,
    val options: List<String>, val optionsAm: List<String>,
    val answer: Int
)

val questions = listOf(
    Question("Which is an input device?", "የግቤት መሣሪያ የትኛው ነው?",
        listOf("Monitor", "Keyboard", "Speaker"), listOf("ሞኒተር", "ኪቦርድ", "ድምጽ ማጉያ"), 1),
    Question("Which password is strongest?", "በጣም ጠንካራው የይለፍ ቃል የትኛው ነው?",
        listOf("123456", "yourname", "River!Lamp7Goat"), listOf("123456", "yourname", "River!Lamp7Goat"), 2),
    Question("What is active recall?", "በማስታወስ ማጥናት ምንድን ነው?",
        listOf("Remembering without looking", "Rereading", "Highlighting"),
        listOf("ሳያዩ ማስታወስ", "ደግሞ ማንበብ", "በቀለም ማስመር"), 0)
)

@Composable
fun QuizScreen(onBack: () -> Unit) {
    var index by rememberSaveable { mutableStateOf(0) }
    var score by rememberSaveable { mutableStateOf(0) }
    var picked by rememberSaveable { mutableStateOf(-1) }

    Page(t("Quiz", "ጥያቄዎች")) {
        if (index < questions.size) {
            val q = questions[index]
            Text(t("Question", "ጥያቄ") + " ${index + 1}/${questions.size}")
            Text(t(q.text, q.textAm), style = MaterialTheme.typography.titleLarge)
            q.options.forEachIndexed { i, option ->
                OutlinedButton(
                    enabled = picked == -1,
                    onClick = {
                        picked = i
                        if (i == q.answer) score++
                    }
                ) { Text(t(option, q.optionsAm[i])) }
            }
            if (picked != -1) {
                Text(
                    if (picked == q.answer) t("Correct!", "ትክክል!")
                    else t("Answer", "መልሱ") + ": " + t(q.options[q.answer], q.optionsAm[q.answer])
                )
                Button(onClick = { index++; picked = -1 }) { Text(t("Next", "ቀጣይ")) }
            }
        } else {
            val context = LocalContext.current
            LaunchedEffect(Unit) { saveBestScore(context, score) }
            Text(t("Your score", "ውጤትዎ") + ": $score/${questions.size}")
            Button(onClick = { index = 0; score = 0 }) { Text(t("Try again", "እንደገና ሞክር")) }
        }
        TextButton(onClick = onBack) { Text(t("Back", "ተመለስ")) }
    }
}
