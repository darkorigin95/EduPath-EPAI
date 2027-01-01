package com.edupath.app

import com.edupath.app.hybrid.*
import org.junit.Assert.assertEquals
import org.junit.Test

class HybridTest {
    @Test fun switchingAndFallback() {
        assertEquals(Mode.OFFLINE, modeFor(false, true))
        assertEquals("local", answer(Mode.HYBRID, { error("down") }, { "local" }))
    }

    @Test fun failedSyncKeepsItems() {
        var saved = listOf<String>()
        val q = SyncQueue(object : QueueStore {
            override fun load() = saved
            override fun save(items: List<String>) { saved = items }
        })
        q.add("a"); q.add("b")
        assertEquals(1, q.sync { it == "a" })
        assertEquals(listOf("b"), q.items())
    }
}
