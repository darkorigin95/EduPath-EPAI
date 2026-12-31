package com.edupath.app.tutor

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.edupath.app.Page
import com.edupath.app.engine.Content
import com.edupath.app.engine.RuleTutor
import com.edupath.app.curriculum.curriculumLessons
import androidx.compose.ui.platform.LocalContext

@Composable
fun TutorScreen(amharic: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val tutor = remember { RuleTutor(Content.courses + curriculumLessons(context)) }
    var input by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    fun t(en: String, am: String) = if (amharic) am else en

    Page(t("Offline Tutor", "ከመስመር ውጭ አስጠኚ")) {
        Text(t("Rule-based helper, not AI. Nothing you type is saved or sent.",
            "ይህ AI አይደለም። የሚጽፉት አይቀመጥም፤ አይላክም።"))
        OutlinedTextField(input, { input = it.take(300) }, label = { Text(t("Your question", "ጥያቄዎ")) })
        Button(enabled = input.isNotBlank(), onClick = { answer = tutor.reply(input, amharic) }) {
            Text(t("Ask", "ጠይቅ"))
        }
        Text(answer)
        TextButton(onClick = onBack) { Text(t("Back", "ተመለስ")) }
    }
}
