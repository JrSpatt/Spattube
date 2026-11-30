package com.deniscerri.ytdl.database.repository

import android.os.SystemClock
import com.deniscerri.ytdl.database.models.Format
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout

/** Short-lived in-memory display metadata. Expiring stream URLs are never cached. */
internal object FormatLookupCache {
    data class Key(val url: String, val source: String?, val explicit: Boolean, val settingsVersion: Int)
    private data class Entry(val writtenAt: Long, val formats: List<Format>)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val entries = LinkedHashMap<Key, Entry>(32, 0.75f, true)
    private val inFlight = mutableMapOf<Key, Deferred<List<Format>>>()
    private val slots = Semaphore(3)

    suspend fun get(key: Key, load: suspend () -> List<Format>): List<Format> {
        val task = synchronized(lock) {
            val now = SystemClock.elapsedRealtime()
            entries.entries.removeAll { now - it.value.writtenAt >= 60_000 }
            entries[key]?.let { return it.formats.map { format -> format.copy() } }
            inFlight.getOrPut(key) {
                scope.async(start = CoroutineStart.LAZY) {
                    try {
                        val formats = withTimeout(45_000) { slots.withPermit { load() } }
                        if (formats.isNotEmpty()) synchronized(lock) {
                            entries[key] = Entry(SystemClock.elapsedRealtime(), formats.map { it.copy(url = null) })
                            if (entries.size > 32) entries.remove(entries.keys.first())
                        }
                        formats
                    } finally {
                        synchronized(lock) { inFlight.remove(key) }
                    }
                }
            }
        }
        return task.await().map { it.copy() }
    }
}
