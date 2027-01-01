package com.edupath.app.curriculum

private fun clean(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "")

fun matches(input: String, accepted: List<String>) =
    clean(input).isNotEmpty() && accepted.any { clean(it) == clean(input) }
