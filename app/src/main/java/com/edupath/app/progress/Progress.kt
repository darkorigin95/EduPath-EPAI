package com.edupath.app.progress

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.courses.courses

private fun prefs(context: Context) =
    context.getSharedPreferences("progress", Context.MODE_PRIVATE)

fun saveBestScore(context: Context, score: Int) {
    val p = prefs(context)
    if (score > p.getInt("best", 0)) p.edit().putInt("best", score).apply()
}

@Composable
fun ProgressScreen(onBack: () -> Unit) {
    val p = prefs(LocalContext.current)
    val done = p.getStringSet("done", emptySet()).orEmpty()

    Page("Progress") {
        courses.forEach { course ->
            val count = course.lessons.count { it.id in done }
            Text("${course.title}: $count of ${course.lessons.size} lessons")
            LinearProgressIndicator(progress = { count.toFloat() / course.lessons.size })
        }
        Text("Best quiz score: ${p.getInt("best", 0)}")
        TextButton(onClick = onBack) { Text("Back") }
    }
}
