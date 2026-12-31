package com.edupath.app.progress

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.courses.courses
import com.edupath.app.lang.t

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

    Page(t("Progress", "እድገት")) {
        courses.forEach { course ->
            val count = course.lessons.count { it.id in done }
            Text(t(course.title, course.titleAm) + ": $count/${course.lessons.size}")
            LinearProgressIndicator(progress = { count.toFloat() / course.lessons.size })
        }
        Text(t("Best quiz score", "ከፍተኛ የጥያቄ ውጤት") + ": ${p.getInt("best", 0)}")
        TextButton(onClick = onBack) { Text(t("Back", "ተመለስ")) }
    }
}
