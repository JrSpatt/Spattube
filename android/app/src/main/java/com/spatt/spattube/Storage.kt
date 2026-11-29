package com.spatt.spattube

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException

object Storage {
    suspend fun save(ctx: Context, file: File, audio: Boolean) {
        val job = currentCoroutineContext()
        job.ensureActive()
        val mime = when (file.extension.lowercase()) {
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "opus" -> "audio/ogg"
            else -> error("Bilinmeyen dosya biçimi.")
        }
        val root = if (audio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_DOWNLOADS
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$root/Spattube")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = if (audio) MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val resolver = ctx.contentResolver
        val uri = resolver.insert(collection, values) ?: throw IOException("Dosya kaydı oluşturulamadı.")
        var published = false
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("Dosya yazmak için açılamadı.")
            output.use { out ->
                file.inputStream().use { input ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        job.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        out.write(buffer, 0, count)
                    }
                }
            }
            job.ensureActive()
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1) { "Dosya kaydı tamamlanamadı." }
            published = true
        } finally {
            if (!published) resolver.delete(uri, null, null)
        }
    }
}
