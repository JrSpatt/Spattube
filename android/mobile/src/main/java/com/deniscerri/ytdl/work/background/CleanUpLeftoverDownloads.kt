package com.deniscerri.ytdl.work.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.util.FileUtil
import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit

class CleanUpLeftoverDownloads(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        val staging = File(FileUtil.getCacheDownloadsPath(context)).canonicalFile
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        val downloads = DBManager.getInstance(context).downloadDao
        for (dir in staging.listFiles().orEmpty()) {
            val id = dir.name.toLongOrNull() ?: continue
            if (!dir.isDirectory || Files.isSymbolicLink(dir.toPath()) || dir.lastModified() >= cutoff) continue
            if (downloads.getNullableDownloadById(id) != null) continue
            // Files.walk does not follow symlinks. Only completed or orphaned staging belongs here.
            Files.walk(dir.toPath()).use { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
            }
        }
        return Result.success()
    }
}
