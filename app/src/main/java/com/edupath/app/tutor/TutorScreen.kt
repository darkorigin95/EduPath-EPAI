package com.edupath.app.tutor

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.edupath.app.Page
import com.edupath.app.curriculum.curriculumLessons
import com.edupath.app.engine.Content
import com.edupath.app.engine.RuleTutor
import com.edupath.app.hybrid.*

@Composable
fun TutorScreen(amharic: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val tutor = remember { RuleTutor(Content.courses + curriculumLessons(context)) }
    val queue = remember { SyncQueue(PrefsQueue(context)) }
    var waiting by remember { mutableStateOf(queue.items().size) }
    var input by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("") }
    // No online AI is approved yet, so onlineReady is false.
    val mode = modeFor(rememberConnected(), onlineReady = false)
    fun t(en: String, am: String) = if (amharic) am else en

    Page(t("Tutor", "አስጠኚ")) {
        Text(when (mode) {
            Mode.OFFLINE -> t("Offline: using saved lessons.", "ከመስመር ውጭ፦ የተቀመጡ ትምህርቶች።")
            Mode.ONLINE_LOCAL -> t("Internet found. Online AI is not set up yet.", "ኢንተርኔት አለ። የመስመር ላይ AI ገና አልተዘጋጀም።")
            Mode.HYBRID -> t("Online AI ready.", "የመስመር ላይ AI ተዘጋጅቷል።")
        })
        OutlinedTextField(input, { input = it.take(300) }, label = { Text(t("Your question", "ጥያቄዎ")) })
        Button(enabled = input.isNotBlank(), onClick = {
            reply = answer(mode, online = { null }, offline = { tutor.reply(input, amharic) })
        }) { Text(t("Ask", "ጠይቅ")) }
        Text(reply)
        OutlinedButton(enabled = input.isNotBlank(), onClick = {
            queue.add(input.trim())
            waiting = queue.items().size
        }) { Text(t("Save question for later", "ጥያቄውን ለኋላ አስቀምጥ")) }
        if (waiting > 0) {
            Text(t("Saved on this phone", "በዚህ ስልክ የተቀመጡ") + ": $waiting")
            queue.items().forEach { Text("• $it") }
            TextButton(onClick = { queue.clear(); waiting = 0 }) { Text(t("Delete saved", "የተቀመጡትን ሰርዝ")) }
        }
        TextButton(onClick = onBack) { Text(t("Back", "ተመለስ")) }
    }
}
