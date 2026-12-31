package com.edupath.app.engine

data class Lesson(val id: String, val title: String, val titleAm: String, val text: String, val textAm: String)
data class Course(val id: String, val title: String, val titleAm: String, val lessons: List<Lesson>)
data class Question(
    val text: String, val textAm: String,
    val options: List<String>, val optionsAm: List<String>, val answer: Int
)

/** An online AI provider can implement this later without changing the screen. */
interface TutorEngine {
    fun reply(message: String, amharic: Boolean): String
}

class RuleTutor(private val courses: List<Course>) : TutorEngine {
    private val danger = Regex("suicid|kill myself|hurt myself|self.?harm|abus|ራሴን (ማጥፋት|መጉዳት)|ጥቃት", RegexOption.IGNORE_CASE)
    private val private = Regex("\\S+@\\S+\\.\\S+|\\d{7,}")
    private val sum = Regex("(\\d{1,9})\\s*([+\\-*/])\\s*(\\d{1,9})")
    private val skip = setOf("what", "is", "the", "a", "an", "of", "how", "do", "to", "me", "about", "explain", "i", "ምንድን", "ነው")

    private fun words(s: String) =
        Regex("[\\p{L}\\p{N}]+").findAll(s.lowercase()).map { it.value }.filter { it !in skip }.toSet()

    override fun reply(message: String, amharic: Boolean): String {
        fun t(en: String, am: String) = if (amharic) am else en
        if (danger.containsMatchIn(message)) return t(
            "You deserve help from a real person. Please tell a trusted adult now. If you are in danger, call your local emergency number.",
            "ከእውነተኛ ሰው እርዳታ ማግኘት ይገባዎታል። እባክዎ ለሚያምኑት አዋቂ አሁኑኑ ይንገሩ። አደጋ ላይ ከሆኑ የአካባቢዎን የአደጋ ጊዜ ስልክ ይደውሉ።")
        if (private.containsMatchIn(message)) return t(
            "Please do not share phone numbers, emails or ID numbers.", "እባክዎ ስልክ ቁጥር፣ ኢሜይል ወይም መታወቂያ ቁጥር አያጋሩ።")
        sum.find(message)?.let { m ->
            val (a, op, b) = m.destructured
            val x = a.toLong(); val y = b.toLong()
            return when (op) {
                "+" -> "${x + y}"
                "-" -> "${x - y}"
                "*" -> "${x * y}"
                else -> if (y == 0L) t("Cannot divide by zero.", "በዜሮ ማካፈል አይቻልም።") else "${x.toDouble() / y}"
            }
        }
        val asked = words(message)
        val best = courses.flatMap { it.lessons }.map { l ->
            l to (3 * (asked intersect words(l.title + " " + l.titleAm)).size +
                    (asked intersect words(l.text + " " + l.textAm)).size)
        }.maxByOrNull { it.second }
        if (best != null && best.second >= 2) {
            val l = best.first
            return t("${l.title}\n${l.text}", "${l.titleAm}\n${l.textAm}")
        }
        val topics = courses.flatMap { it.lessons }.joinToString { t(it.title, it.titleAm) }
        return t("I don't know that yet. Ask me about: $topics. Or ask your teacher.",
            "ይህን ገና አላውቅም። ስለ እነዚህ ይጠይቁኝ፦ $topics። ወይም መምህርዎን ይጠይቁ።")
    }
}
