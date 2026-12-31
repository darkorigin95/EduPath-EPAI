package com.edupath.app.courses

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.lang.t

data class Lesson(val id: String, val title: String, val titleAm: String, val text: String, val textAm: String)
data class Course(val id: String, val title: String, val titleAm: String, val lessons: List<Lesson>)

// Sample content. Replace with teacher-approved lessons.
val courses = listOf(
    Course("digital", "Digital Literacy", "ዲጂታል እውቀት", listOf(
        Lesson("d1", "What is a computer?", "ኮምፒውተር ምንድን ነው?",
            "A computer takes input, processes it, stores data and gives output.",
            "ኮምፒውተር መረጃ ይቀበላል፣ ያቀናብራል፣ ያከማቻል እንዲሁም ውጤት ይሰጣል።"),
        Lesson("d2", "Strong passwords", "ጠንካራ የይለፍ ቃል",
            "Use a long, different password for each account and never share it.",
            "ለእያንዳንዱ መለያ ረጅምና የተለየ የይለፍ ቃል ይጠቀሙ፤ ለማንም አያጋሩ።")
    )),
    Course("study", "Study Skills", "የጥናት ክህሎት", listOf(
        Lesson("s1", "Active recall", "በማስታወስ ማጥናት",
            "Close the book and try to remember the idea, then check.",
            "መጽሐፉን ዘግተው ሀሳቡን ለማስታወስ ይሞክሩ፣ ከዚያ ያረጋግጡ።"),
        Lesson("s2", "Spaced review", "በጊዜ የተከፋፈለ ክለሳ",
            "Review a topic several times over days, not all at once.",
            "አንድን ርዕስ በአንድ ጊዜ ሳይሆን በተለያዩ ቀናት ደጋግመው ይከልሱ።")
    ))
)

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
