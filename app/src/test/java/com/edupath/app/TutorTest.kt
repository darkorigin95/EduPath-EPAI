package com.edupath.app

import com.edupath.app.engine.*
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorTest {
    private val tutor = RuleTutor(listOf(Course("m", "Math", "ሒሳብ",
        listOf(Lesson("m1", "Fractions", "ክፍልፋይ", "Parts of a whole.", "የሙሉ ክፍል")))))

    private fun check(q: String, part: String) = assertTrue(tutor.reply(q, false).contains(part))

    @Test fun answers() {
        check("Explain fractions", "Parts of a whole")
        check("6 * 7", "42")
        check("5/0", "zero")
        check("my email is a@b.com", "do not share")
        check("I want to hurt myself", "trusted adult")
        check("volcanoes", "don't know")
    }
}
