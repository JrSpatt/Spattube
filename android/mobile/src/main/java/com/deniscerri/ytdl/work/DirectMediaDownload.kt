package com.deniscerri.ytdl.work

import android.content.SharedPreferences
import com.deniscerri.ytdl.core.RuntimeManager
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.models.DownloadItem
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Fast path for self-contained files. Manifests and transformations stay with yt-dlp. */
internal object DirectMediaDownload {
    private val client = OkHttpClient.Builder().followSslRedirects(false).build()
    private val active = ConcurrentHashMap<String, Transfer>()

    private class Transfer {
        val calls = ConcurrentHashMap.newKeySet<Call>()
        @Volatile var cancelled = false

        fun track(call: Call): Call {
            calls.add(call)
            if (cancelled) call.cancel()
            return call
        }

        fun cancel() {
            cancelled = true
            calls.forEach { it.cancel() }
        }
    }
    private val video = setOf("mp4", "webm", "mkv", "mov")
    private val audio = setOf("mp3", "m4a", "opus", "ogg", "wav", "flac", "aac")
    private val contentRange = Regex("""bytes (\d+)-(\d+)/(\d+)""")

    fun cancel(id: String): Boolean = active[id]?.let { it.cancel(); true } ?: false

    suspend fun attempt(
        item: DownloadItem, directory: File, preferences: SharedPreferences,
        progress: (Int) -> Unit
    ): File? {
        val url = item.url.toHttpUrlOrNull() ?: return null
        val name = url.pathSegments.last()
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null
        if (item.type !in setOf(DownloadType.audio, DownloadType.video) ||
            ext !in (if (item.type == DownloadType.audio) audio else video)) return null
        // A byte copy cannot apply a requested resolution or encoding bitrate.
        if (item.format.format_id !in setOf("", "0", "ba", "best", "bv")) return null
        val options = item.videoPreferences
        if (item.customFileNameTemplate != "%(uploader).30B - %(title).170B" ||
            item.downloadSections.isNotBlank() || item.extraCommands.isNotBlank() ||
            item.allFormats.isNotEmpty() || options.recodeVideo || options.compatibilityMode ||
            options.removeAudio || options.alsoDownloadAsAudio || options.splitByChapters ||
            options.cropValues.isNotBlank() || options.burnSubs ||
            item.audioPreferences.embedLyrics || item.audioPreferences.bitrate.isNotBlank() ||
            item.container.lowercase(Locale.ROOT) !in setOf("", "default", ext) ||
            preferences.getBoolean("use_cookies", false) || !preferences.getString("proxy", "").isNullOrBlank() ||
            !preferences.getString("limit_rate", "").isNullOrBlank() ||
            (preferences.getBoolean("use_header", false) && !preferences.getString("useragent_header", "").isNullOrBlank())) return null

        val fileName = name.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_")
        val output = File(directory, fileName.substringBeforeLast('.').take(110).ifBlank { "media" } + "." + ext)
        val part = File(directory, ".spattube-http.part")
        val validator = File(directory, ".spattube-http.etag")
        val tag = validator.takeIf { it.isFile && it.length() <= 1024 }?.readText().orEmpty()
        val offset = if (tag.startsWith('"') && tag.endsWith('"')) part.length() else 0L
        val prepare = Request.Builder().url(url).header("Accept-Encoding", "identity")
        if (offset > 0) prepare.header("Range", "bytes=$offset-").header("If-Range", tag)
        val transfer = Transfer()
        val call = transfer.track(client.newCall(prepare.build()))
        active[item.id.toString()] = transfer
        val coroutine = currentCoroutineContext()
        try {
            coroutine.ensureActive()
            call.execute().use { response ->
                val body = response.body
                val mime = body.contentType()
                if (response.code !in setOf(200, 206) || mime == null ||
                    (mime.type != (if (item.type == DownloadType.audio) "audio" else "video") &&
                        !(mime.type == "application" && mime.subtype == "octet-stream"))) return null
                val length = body.contentLength()
                if (length <= 0 || response.header("Content-Encoding")?.equals("identity", true) == false) return null
                val start = if (response.code == 206) offset else 0L
                val entityTag = response.header("ETag").orEmpty()
                if (response.code == 206) {
                    val range = contentRange.matchEntire(response.header("Content-Range").orEmpty()) ?: return null
                    val (_, last, total) = range.destructured
                    if (offset == 0L || range.groupValues[1].toLongOrNull() != offset || entityTag != tag ||
                        last.toLongOrNull() != offset + length - 1 || total.toLongOrNull() != offset + length) return null
                }
                val workers = preferences.getInt("concurrent_fragments", 4).coerceIn(1, 4)
                if (start == 0L && workers > 1 && length >= 16 * 1024 * 1024 &&
                    response.header("Accept-Ranges").equals("bytes", true) &&
                    entityTag.startsWith('"') && entityTag.endsWith('"')) {
                    body.close()
                    if (downloadRanges(transfer, url, directory, entityTag, length, workers, output, progress)) return output
                    return null // The server rejected a guarded range. Let the compatibility engine retry.
                }
                RandomAccessFile(part, "rw").use { stream ->
                    stream.setLength(start)
                    stream.seek(start)
                    validator.writeText(entityTag.takeIf { it.startsWith('"') && it.endsWith('"') }.orEmpty())
                    val buffer = ByteArray(128 * 1024)
                    var received = 0L
                    var lastProgress = -1
                    body.byteStream().use { input ->
                        while (true) {
                            coroutine.ensureActive()
                            if (transfer.cancelled) throw RuntimeManager.CanceledException()
                            val count = input.read(buffer)
                            if (count < 0) break
                            received += count
                            if (received > length) throw IOException("Unexpected HTTP body length")
                            stream.write(buffer, 0, count)
                            val percent = (100.0 * (start + received) / (start + length)).toInt()
                            if (percent != lastProgress) {
                                lastProgress = percent
                                progress(percent)
                            }
                        }
                    }
                    if (received != length) throw IOException("Incomplete HTTP download")
                }
                coroutine.ensureActive()
                if (transfer.cancelled) throw RuntimeManager.CanceledException()
                if (!part.renameTo(output)) throw IOException("Could not save media file")
                validator.delete()
                return output
            }
        } catch (e: IOException) {
            if (transfer.cancelled) throw RuntimeManager.CanceledException()
            if (part.length() == 0L && !File(directory, ".spattube-http-blocks.etag").isFile) return null
            throw e
        } finally {
            active.remove(item.id.toString(), transfer)
        }
    }
    private suspend fun downloadRanges(
        transfer: Transfer, url: okhttp3.HttpUrl, directory: File, entityTag: String,
        length: Long, workers: Int, output: File, progress: (Int) -> Unit
    ): Boolean = supervisorScope {
        val identity = File(directory, ".spattube-http-blocks.etag")
        val token = "$workers:$length:$entityTag"
        val parts = List(workers) { File(directory, ".spattube-http-block-$it.part") }
        if (!identity.isFile || identity.readText() != token) {
            parts.forEach { if (it.exists() && !it.delete()) throw IOException("Could not reset HTTP blocks") }
            identity.writeText(token)
        }
        val received = java.util.concurrent.atomic.AtomicLong()
        val progresses = Any()
        try {
            val jobs = parts.mapIndexed { index, part ->
                async(Dispatchers.IO) {
                    val context = currentCoroutineContext()
                    val begin = length * index / workers
                    val end = length * (index + 1) / workers - 1
                    val expected = end - begin + 1
                    if (part.length() > expected) throw IOException("Invalid cached HTTP block")
                    val existing = part.length()
                    received.addAndGet(existing)
                    if (existing == expected) return@async
                    val start = begin + existing
                    val request = Request.Builder().url(url).header("Accept-Encoding", "identity")
                        .header("Range", "bytes=$start-$end").header("If-Range", entityTag).build()
                    val call = transfer.track(client.newCall(request))
                    try {
                        call.execute().use { response ->
                            val body = response.body
                            if (response.code != 206 || response.header("ETag") != entityTag ||
                                response.header("Content-Range") != "bytes $start-$end/$length" ||
                                body.contentLength() != expected - existing) throw RangeUnsupported()
                            java.io.FileOutputStream(part, true).buffered(128 * 1024).use { target ->
                                body.byteStream().use { input ->
                                    val buffer = ByteArray(128 * 1024)
                                    var remaining = expected - existing
                                    while (remaining > 0) {
                                        context.ensureActive()
                                        if (transfer.cancelled) throw RuntimeManager.CanceledException()
                                        val size = input.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
                                        if (size < 0) throw IOException("Incomplete HTTP block")
                                        target.write(buffer, 0, size)
                                        remaining -= size
                                        synchronized(progresses) {
                                            progress((100.0 * received.addAndGet(size.toLong()) / length).toInt())
                                        }
                                    }
                                }
                            }
                        }
                    } finally { transfer.calls.remove(call) }
                }
            }
            try { jobs.awaitAll() } finally { jobs.forEach { it.cancel() } }
        } catch (_: RangeUnsupported) {
            return@supervisorScope false
        }
        val assembled = File(directory, ".spattube-http-assembled.part")
        assembled.outputStream().buffered(128 * 1024).use { stream ->
            for (part in parts) {
                currentCoroutineContext().ensureActive()
                if (transfer.cancelled) throw RuntimeManager.CanceledException()
                part.inputStream().use { it.copyTo(stream, 128 * 1024) }
            }
        }
        if (assembled.length() != length || !assembled.renameTo(output)) throw IOException("Could not assemble HTTP blocks")
        parts.forEach { it.delete() }
        identity.delete()
        true
    }

    private class RangeUnsupported : IOException()
}
