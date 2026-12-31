package com.edupath.app.quiz

import androidx.compose.ui.platform.LocalContext
import com.edupath.app.progress.saveBestScore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.edupath.app.Page

data class Question(val text: String, val options: List<String>, val answer: Int)

val questions = listOf(
    Question("Which is an input device?", listOf("Monitor", "Keyboard", "Speaker"), 1),
    Question("Which password is strongest?", listOf("123456", "yourname", "River!Lamp7Goat"), 2),
    Question("What is active recall?", listOf("Remembering without looking", "Rereading", "Highlighting"), 0)
)

@Composable
fun QuizScreen(onBack: () -> Unit) {
    var index by rememberSaveable { mutableStateOf(0) }
    var score by rememberSaveable { mutableStateOf(0) }
    var picked by rememberSaveable { mutableStateOf(-1) }

    Page("Quiz") {
        if (index < questions.size) {
            val q = questions[index]
            Text("Question ${index + 1} of ${questions.size}")
            Text(q.text, style = MaterialTheme.typography.titleLarge)
            q.options.forEachIndexed { i, option ->
                OutlinedButton(
                    enabled = picked == -1,
                    onClick = {
                        picked = i
                        if (i == q.answer) score++
                    }
                ) { Text(option) }
            }
            if (picked != -1) {
                Text(if (picked == q.answer) "Correct!" else "Answer: ${q.options[q.answer]}")
                Button(onClick = { index++; picked = -1 }) { Text("Next") }
            }
        } else {
            val context = LocalContext.current
            LaunchedEffect(Unit) { saveBestScore(context, score) }
            Text("Your score: $score of ${questions.size}")
            Button(onClick = { index = 0; score = 0 }) { Text("Try again") }
        }
        TextButton(onClick = onBack) { Text("Back") }
    }
}
