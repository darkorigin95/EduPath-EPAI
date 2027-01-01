package com.edupath.app

import com.edupath.app.curriculum.matches
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GradingTest {
    @Test fun grading() {
        assertTrue(matches(" E.G ", listOf("e.g.")))
        assertFalse(matches("", listOf("to")))
        assertFalse(matches("scan", listOf("skim")))
    }
}
