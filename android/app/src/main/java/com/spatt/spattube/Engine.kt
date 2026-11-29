package com.spatt.spattube

import android.content.Context
import android.content.Intent
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File

data class Req(val url: String, val title: String, val audio: Boolean, val height: Int, val ext: String) {
    fun putTo(intent: Intent): Intent = intent.putExtra("url", url).putExtra("title", title)
        .putExtra("audio", audio).putExtra("height", height).putExtra("ext", ext)

    companion object {
        fun from(i: Intent): Req? {
            val url = i.getStringExtra("url") ?: return null
            val ext = i.getStringExtra("ext") ?: return null
            return Req(url, i.getStringExtra("title") ?: url, i.getBooleanExtra("audio", false),
                i.getIntExtra("height", 0), ext)
        }
    }
}

object Prefs {
    fun get(c: Context) = c.getSharedPreferences("yt", Context.MODE_PRIVATE)
}

object Engine {
    data class Info(val title: String, val heights: List<Int>, val hasAudio: Boolean)
    private val setup = Mutex()
    private val updateLock = Mutex()
    private var ready = false
    private var ariaReady = false

    suspend fun init(ctx: Context) = setup.withLock {
        if (!ready) {
            withContext(Dispatchers.IO) {
                YoutubeDL.init(ctx)
                FFmpeg.init(ctx)
                ariaReady = try { Aria2c.init(ctx); true } catch (_: Exception) { false }
            }
            ready = true
        }
    }

    suspend fun version(ctx: Context): String {
        init(ctx)
        return withContext(Dispatchers.IO) {
            YoutubeDL.versionName(ctx) ?: YoutubeDL.execute(YoutubeDLRequest(emptyList()).addOption("--version"), null, false, null).out.trim()
        }
    }

    suspend fun update(ctx: Context): String {
        init(ctx)
        return updateLock.withLock {
            withContext(Dispatchers.IO) {
                when (YoutubeDL.updateYoutubeDL(ctx, YoutubeDL.UpdateChannel.STABLE)) {
                    YoutubeDL.UpdateStatus.DONE -> "Motor güncellendi."
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Motor zaten güncel."
                    null -> error("Motor güncellemesi doğrulanamadı.")
                }
            }
        }
    }

    private suspend fun <T> retry(ctx: Context, action: suspend (Boolean) -> T): T {
        try {
            return action(false)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { currentCoroutineContext().ensureActive() }

        val updateError = try { update(ctx); null }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { e.message ?: "Güncelleme başarısız." }
        return try { action(true) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                if (updateError == null) throw e
                throw IllegalStateException("${e.message}\nMotor güncellenemedi. $updateError", e)
            }
    }

    suspend fun info(ctx: Context, url: String): Info {
        init(ctx)
        return retry(ctx) {
            val request = YoutubeDLRequest(url).addOption("-J").addOption("--no-playlist").addOption("--playlist-end", 1).addOption("--no-warnings")
            val raw = runInterruptible(Dispatchers.IO) { YoutubeDL.execute(request, null, false, null).out }
            val data = JSONObject(raw)
            require(data.optString("_type") !in listOf("playlist", "multi_video")) { "Tek bir videonun bağlantısını seç." }
            val heights = mutableSetOf<Int>()
            var hasAudio = false
            fun read(format: JSONObject) {
                if (format.optBoolean("has_drm", false)) return
                val audio = format.optString("acodec", "")
                if (audio !in listOf("", "null", "none")) hasAudio = true
                val video = format.optString("vcodec", "")
                val height = format.optInt("height", 0)
                if (height > 0 && video !in listOf("", "null", "none")) heights.add(height)
            }
            val formats = data.optJSONArray("formats")
            if (formats == null) read(data) else for (i in 0 until formats.length()) {
                formats.optJSONObject(i)?.let(::read)
            }
            check(heights.isNotEmpty() || hasAudio) { "İndirilebilir video veya ses biçimi bulunamadı." }
            Info(data.optString("title", url), heights.sortedDescending(), hasAudio)
        }
    }

    private fun request(r: Req, dir: File, fast: Boolean): YoutubeDLRequest {
        val q = YoutubeDLRequest(r.url)
            .addOption("--no-playlist").addOption("--playlist-end", 1).addOption("--match-filter", "!playlist_index")
            .addOption("--no-mtime").addOption("--no-simulate")
            .addOption("--newline").addOption("--progress").addOption("--color", "never")
            .addOption("--progress-template", "download:SPP|%(progress._percent_str)s")
            .addOption("--print", "after_move:SPF|%(filepath)j")
            .addOption("-N", 8).addOption("-P", dir.absolutePath)
            .addOption("-o", "%(title).140B [%(id)s].%(ext)s")
        if (fast) q.addOption("--downloader", "libaria2c.so")
            .addOption("--external-downloader-args", "aria2c:-x 16 -s 16 -k 1M")
        if (r.audio) {
            require(r.ext in listOf("mp3", "m4a", "opus"))
            q.addOption("-f", "ba/b").addOption("-x").addOption("--audio-format", r.ext)
        } else {
            require(r.height > 0 && r.ext in listOf("mp4", "webm", "mkv"))
            val h = "[height=${r.height}]"
            q.addOption("-f", "bv$h+ba/b$h/bv$h")
            if (r.ext == "mp4") q.addOption("-S", "res,vcodec:h264,acodec:aac")
            if (r.ext == "webm") q.addOption("-S", "res,vcodec:vp9,acodec:opus")
            q.addOption("--merge-output-format", if (r.ext == "mkv") "mkv" else "${r.ext}/mkv")
            q.addOption(if (r.ext == "mkv") "--remux-video" else "--recode-video", r.ext)
        }
        return q
    }

    suspend fun download(ctx: Context, r: Req, work: File, pid: String, onProgress: (Int) -> Unit): File {
        init(ctx)
        return retry(ctx) { second ->
            runInterruptible(Dispatchers.IO) {
                if (second) File(work, "first").deleteRecursively()
                val dir = File(work, if (second) "retry" else "first")
                check(dir.mkdirs()) { "Geçici klasör oluşturulamadı." }
                var lastError: String? = null
                val res = try {
                    YoutubeDL.execute(request(r, dir, ariaReady && !second), pid, true) { _, _, line ->
                        if (line.startsWith("SPP|")) line.substring(4).trim().removeSuffix("%")
                            .toDoubleOrNull()?.let { onProgress(it.toInt().coerceIn(0, 100)) }
                        if (line.startsWith("ERROR:")) lastError = line.removePrefix("ERROR:").trim()
                    }
                } catch (e: Exception) {
                    if (lastError != null) throw IllegalStateException(lastError, e)
                    throw e
                }
                val marker = res.out.lineSequence().lastOrNull { it.startsWith("SPF|") }
                    ?: error("Tamamlanmış dosya bulunamadı.")
                val path = JSONTokener(marker.substring(4)).nextValue() as? String ?: error("Çıktı yolu okunamadı.")
                val file = File(path).canonicalFile
                check(file.parentFile == dir.canonicalFile && file.isFile && file.length() > 0 &&
                      file.extension.equals(r.ext, ignoreCase = true)) { "Seçilen biçimde dosya oluşturulamadı." }
                file
            }
        }
    }

    fun cancel(pid: String) { YoutubeDL.destroyProcessById(pid) }
}
