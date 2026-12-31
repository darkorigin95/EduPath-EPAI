package com.edupath.app.courses

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.engine.Content
import com.edupath.app.engine.Course
import com.edupath.app.lang.t

val courses: List<Course> get() = Content.courses

@Composable
fun CoursesScreen(onOpen: (String) -> Unit, onBack: () -> Unit) {
    Page(t("Courses", "ኮርሶች")) {
        courses.forEach { course ->
            Button(onClick = { onOpen(course.id) }) { Text(t(course.title, course.titleAm)) }
        }
        TextButton(onClick = onBack) { Text(t("Back", "ተመለስ")) }
    }
}

@Composable
fun LessonsScreen(courseId: String, onBack: () -> Unit) {
    val course = courses.firstOrNull { it.id == courseId } ?: return
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("progress", Context.MODE_PRIVATE) }
    var done by remember {
        mutableStateOf(prefs.getStringSet("done", emptySet())!!.toSet())
    }

    Page(t(course.title, course.titleAm)) {
        val count = course.lessons.count { it.id in done }
        Text(t("Completed", "ተጠናቋል") + ": $count/${course.lessons.size}")
        course.lessons.forEach { lesson ->
            Text(t(lesson.title, lesson.titleAm), style = MaterialTheme.typography.titleLarge)
            Text(t(lesson.text, lesson.textAm))
            Button(
                enabled = lesson.id !in done,
                onClick = {
                    done = done + lesson.id
                    prefs.edit().putStringSet("done", done).apply()
                }
            ) { Text(if (lesson.id in done) t("Completed", "ተጠናቋል") else t("Mark complete", "ጨርሻለሁ")) }
        }
        TextButton(onClick = onBack) { Text(t("Back", "ተመለስ")) }
    }
}
