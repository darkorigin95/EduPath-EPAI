package com.edupath.app.hybrid

enum class Mode { OFFLINE, ONLINE_LOCAL, HYBRID }

/** HYBRID only when there is internet AND an approved online AI is configured. */
fun modeFor(connected: Boolean, onlineReady: Boolean) = when {
    !connected -> Mode.OFFLINE
    onlineReady -> Mode.HYBRID
    else -> Mode.ONLINE_LOCAL
}

/** Online answer when possible; the offline answer whenever it fails. */
fun answer(mode: Mode, online: () -> String?, offline: () -> String): String =
    (if (mode == Mode.HYBRID) runCatching { online() }.getOrNull() else null) ?: offline()

interface QueueStore {
    fun load(): List<String>
    fun save(items: List<String>)
}

/** Work waiting for the internet. An item is removed only after it is sent. */
class SyncQueue(private val store: QueueStore, private val limit: Int = 20) {
    fun items() = store.load()
    fun add(item: String): Boolean {
        val all = store.load()
        if (item.isBlank() || item in all || all.size >= limit) return false
        store.save(all + item)
        return true
    }
    fun clear() = store.save(emptyList())
    fun sync(send: (String) -> Boolean): Int {
        var sent = 0
        for (item in store.load()) {
            if (!runCatching { send(item) }.getOrDefault(false)) break
            store.save(store.load() - item)
            sent++
        }
        return sent
    }
}
