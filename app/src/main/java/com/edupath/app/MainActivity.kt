package com.edupath.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.edupath.app.courses.CoursesScreen
import com.edupath.app.engine.loadContent
import com.edupath.app.curriculum.CurriculumScreen
import com.edupath.app.tutor.TutorScreen
import com.edupath.app.courses.LessonsScreen
import com.edupath.app.navigation.Routes
import com.edupath.app.progress.ProgressScreen
import com.edupath.app.quiz.QuizScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadContent(this)
        setContent { EduPathApp() }
    }
}

@Composable
fun EduPathApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var amharic by remember { mutableStateOf(prefs.getBoolean("amharic", false)) }
    val nav = rememberNavController()
    fun t(en: String, am: String) = if (amharic) am else en

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            NavHost(nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    Page("EduPath-EPAI") {
                        Button(onClick = { nav.navigate("curriculum") }) { Text(t("University", "ዩኒቨርሲቲ")) }
                        Button(onClick = { nav.navigate(Routes.COURSES) }) { Text(t("Courses", "ኮርሶች")) }
                        Button(onClick = { nav.navigate(Routes.QUIZ) }) { Text(t("Quiz", "ጥያቄዎች")) }
                        Button(onClick = { nav.navigate(Routes.AI) }) { Text(t("Tutor", "አስጠኚ")) }
                        Button(onClick = { nav.navigate(Routes.PROGRESS) }) { Text(t("Progress", "እድገት")) }
                        Button(onClick = { nav.navigate(Routes.SETTINGS) }) { Text(t("Settings", "ቅንብሮች")) }
                    }
                }
                composable(Routes.COURSES) {
                    CoursesScreen(
                        onOpen = { id -> nav.navigate("${Routes.LESSONS}/$id") },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("${Routes.LESSONS}/{courseId}") { entry ->
                    LessonsScreen(
                        courseId = entry.arguments?.getString("courseId").orEmpty(),
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.QUIZ) {
                    QuizScreen(onBack = { nav.popBackStack() })
                }
                composable("curriculum") {
                    CurriculumScreen(amharic, onBack = { nav.popBackStack() })
                }
                composable(Routes.AI) {
                    TutorScreen(amharic, onBack = { nav.popBackStack() })
                }
                composable(Routes.PROGRESS) {
                    ProgressScreen(onBack = { nav.popBackStack() })
                }
                composable(Routes.SETTINGS) {
                    Page(t("Settings", "ቅንብሮች")) {
                        Text(t("Dark mode", "ጨለማ ገጽታ"))
                        Switch(checked = dark, onCheckedChange = {
                            dark = it
                            prefs.edit().putBoolean("dark", it).apply()
                        })
                        Text("አማርኛ")
                        Switch(checked = amharic, onCheckedChange = {
                            amharic = it
                            prefs.edit().putBoolean("amharic", it).apply()
                        })
                        Button(onClick = { nav.popBackStack() }) { Text(t("Back", "ተመለስ")) }
                    }
                }
            }
        }
    }
}

@Composable
fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
    }
}
