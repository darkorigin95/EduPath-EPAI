package com.edupath.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.edupath.app.courses.CoursesScreen
import com.edupath.app.courses.LessonsScreen
import com.edupath.app.navigation.Routes
import com.edupath.app.progress.ProgressScreen
import com.edupath.app.quiz.QuizScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EduPathApp() }
    }
}

@Composable
fun EduPathApp() {
    var dark by rememberSaveable { mutableStateOf(false) }
    val nav = rememberNavController()

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            NavHost(nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    Page("EduPath-EPAI") {
                        Button(onClick = { nav.navigate(Routes.COURSES) }) { Text("Courses") }
                        Button(onClick = { nav.navigate(Routes.QUIZ) }) { Text("Quiz") }
                        Button(onClick = { nav.navigate(Routes.PROGRESS) }) { Text("Progress") }
                        Button(onClick = { nav.navigate(Routes.SETTINGS) }) { Text("Settings") }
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
                composable(Routes.PROGRESS) {
                    ProgressScreen(onBack = { nav.popBackStack() })
                }
                composable(Routes.SETTINGS) {
                    Page("Settings") {
                        Text("Dark mode")
                        Switch(checked = dark, onCheckedChange = { dark = it })
                        Button(onClick = { nav.popBackStack() }) { Text("Back") }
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
