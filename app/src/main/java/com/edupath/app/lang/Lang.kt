package com.edupath.app.lang

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
fun t(en: String, am: String): String {
    val prefs = LocalContext.current.getSharedPreferences("settings", Context.MODE_PRIVATE)
    return if (prefs.getBoolean("amharic", false)) am else en
}
