package com.edupath.app.courses

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page

data class Lesson(val id: String, val title: String, val text: String)
data class Course(val id: String, val title: String, val lessons: List<Lesson>)

// Sample content. Replace with teacher-approved lessons.
val courses = listOf(
    Course("digital", "Digital Literacy", listOf(
        Lesson("d1", "What is a computer?",
            "A computer takes input, processes it, stores data and gives output."),
        Lesson("d2", "Strong passwords",
            "Use a long, different password for each account and never share it.")
    )),
    Course("study", "Study Skills", listOf(
        Lesson("s1", "Active recall",
            "Close the book and try to remember the idea, then check."),
        Lesson("s2", "Spaced review",
            "Review a topic several times over days, not all at once.")
    ))
)

@Composable
fun CoursesScreen(onOpen: (String) -> Unit, onBack: () -> Unit) {
    Page("Courses") {
        courses.forEach { course ->
            Button(onClick = { onOpen(course.id) }) { Text(course.title) }
        }
        TextButton(onClick = onBack) { Text("Back") }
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

    Page(course.title) {
        val count = course.lessons.count { it.id in done }
        Text("Completed $count of ${course.lessons.size}")
        course.lessons.forEach { lesson ->
            Text(lesson.title, style = MaterialTheme.typography.titleLarge)
            Text(lesson.text)
            Button(
                enabled = lesson.id !in done,
                onClick = {
                    done = done + lesson.id
                    prefs.edit().putStringSet("done", done).apply()
                }
            ) { Text(if (lesson.id in done) "Completed" else "Mark complete") }
        }
        TextButton(onClick = onBack) { Text("Back") }
    }
}
