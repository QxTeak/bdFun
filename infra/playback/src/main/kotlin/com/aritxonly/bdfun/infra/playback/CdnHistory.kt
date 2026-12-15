package com.aritxonly.bdfun.infra.playback

import android.net.Uri
import android.os.SystemClock
import java.util.LinkedHashMap

/** 只保留短期主机统计，不保存路径、查询或凭据。 */
internal class CdnHistory(private val clock: () -> Long = SystemClock::elapsedRealtime) {
    private data class Entry(var rate: Double, var failures: Int, var updated: Long)
    private val entries = LinkedHashMap<String, Entry>(16, 0.75f, true)
    private fun host(uri: Uri): String? =
        uri.host?.lowercase()?.takeIf { uri.scheme in listOf("http", "https") && it.isNotBlank() }

    @Synchronized fun sample(uri: Uri, bytes: Long, elapsedMs: Long) {
        if (bytes <= 0 || elapsedMs <= 0) return
        val host = host(uri) ?: return
        val now = clock()
        prune(now)
        val rate = bytes.toDouble() / elapsedMs
        val entry = entries[host]
        if (entry == null) entries[host] = Entry(rate, 0, now)
        else { entry.rate = entry.rate * 0.7 + rate * 0.3; entry.failures = 0; entry.updated = now }
        trim()
    }

    @Synchronized fun failure(uri: Uri) {
        val host = host(uri) ?: return
        val now = clock()
        prune(now)
        val entry = entries[host]
        if (entry == null) entries[host] = Entry(0.0, 1, now)
        else { entry.failures = (entry.failures + 1).coerceAtMost(3); entry.updated = now }
        trim()
    }

    @Synchronized fun preferBackup(primary: Uri, backup: Uri): Boolean {
        val first = host(primary) ?: return false
        val second = host(backup) ?: return false
        if (first == second) return false
        prune(clock())
        val p = entries[first] ?: return false
        val b = entries[second] ?: return false
        if (b.failures > 0 || b.rate <= 0) return false
        return p.failures > 0 || (p.rate > 0 && b.rate > p.rate * 1.3)
    }

    private fun prune(now: Long) { entries.entries.removeAll { now < it.value.updated || now - it.value.updated > 300_000 } }
    private fun trim() { while (entries.size > 64) entries.remove(entries.keys.first()) }
}

internal object SharedCdnHistory { val instance = CdnHistory() }
