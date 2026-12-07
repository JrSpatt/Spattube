package com.deniscerri.ytdl.work

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.widget.Toast
import androidx.preference.PreferenceManager
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.deniscerri.ytdl.App
import com.deniscerri.ytdl.ui.spattube.SpattubeActivity
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.core.RuntimeManager
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.models.HistoryItem
import com.deniscerri.ytdl.database.models.LogItem
import com.deniscerri.ytdl.database.repository.DownloadRepository
import com.deniscerri.ytdl.database.repository.LogRepository
import com.deniscerri.ytdl.util.LocaleUtil
import com.deniscerri.ytdl.util.AlarmScheduler
import com.deniscerri.ytdl.util.Extensions.fixYtdlpPath
import com.deniscerri.ytdl.util.Extensions.getMediaDuration
import com.deniscerri.ytdl.util.Extensions.toStringDuration
import com.deniscerri.ytdl.util.DownloadStageText
import com.deniscerri.ytdl.util.FileUtil
import com.deniscerri.ytdl.util.NotificationUtil
import com.deniscerri.ytdl.util.WorkerEventBus
import com.deniscerri.ytdl.util.extractors.ytdlp.YTDLPUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlin.collections.addAll
import kotlin.random.Random

class DownloadWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : YTDLPCoroutineWorker(context, workerParams) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val workNotif = NotificationUtil(App.Companion.instance).createDefaultWorkerNotification()

        return ForegroundInfo(
            1000000000,
            workNotif,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }



    @OptIn(ExperimentalStdlibApi::class)
    @SuppressLint("RestrictedApi")
    override suspend fun runWork(): Result {
        val workManager = WorkManager.Companion.getInstance(context)
        if (workManager.isRunning("download") || isStopped) return Result.Failure()

        setForegroundSafely()

        val parentContext = currentCoroutineContext()
        val workerScope = CoroutineScope(
            parentContext + Dispatchers.IO + SupervisorJob(parentContext[Job.Key])
        )

        val notificationUtil = NotificationUtil(App.Companion.instance)
        val dbManager = DBManager.Companion.getInstance(context)
        val dao = dbManager.downloadDao
        val historyDao = dbManager.historyDao
        val commandTemplateDao = dbManager.commandTemplateDao
        val logRepo = LogRepository(dbManager.logDao)
        val ytdlpUtil = YTDLPUtil(context, commandTemplateDao)
        val handler = Handler(Looper.getMainLooper())
        val alarmScheduler = AlarmScheduler(context)
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val time = System.currentTimeMillis() + 6000
        val priorityItemIDs = (inputData.getLongArray("priority_item_ids") ?: longArrayOf()).toMutableList()
        val continueAfterPriorityIds = inputData.getBoolean("continue_after_priority_ids", true)
        val queuedItems = if (priorityItemIDs.isEmpty()) {
            dao.getQueuedScheduledDownloadsUntil(time)
        }else {
            dao.getQueuedScheduledDownloadsUntilWithPriority(time, priorityItemIDs)
        }

        // this is needed for observe sources call, so it wont create result items
        // [removed]
        //val createResultItem = inputData.getBoolean("createResultItem", true)

        val confTmp = Configuration(context.resources.configuration)
        confTmp.setLocale(LocaleUtil.currentLocale())
        val metrics = DisplayMetrics()
        val resources = Resources(context.assets, metrics, confTmp)

        val openQueueIntent = Intent(context, SpattubeActivity::class.java)
        openQueueIntent.setAction(Intent.ACTION_VIEW)
        openQueueIntent.putExtra("destination", "Queue")
        val openDownloadQueue = PendingIntent.getActivity(
            context,
            1000000000,
            openQueueIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val downloadDelay = sharedPreferences.getString("download_delay", "0-0")!!
        val minDelay = downloadDelay.split("-")[0].toFloat()
        val maxDelay = downloadDelay.split("-")[1].toFloat()
        val hasDownloadDelay = minDelay > 0 || maxDelay > 0

        queuedItems.collectLatest { items ->
            if (this@DownloadWorker.isStopped) return@collectLatest

            runningYTDLInstances.clear()
            val activeDownloads = dao.getActiveDownloadsList()
            activeDownloads.forEach {
                runningYTDLInstances.add(it.id)
            }

            val running = ArrayList(runningYTDLInstances)
            val useScheduler = sharedPreferences.getBoolean("use_scheduler", false)
            if (items.isEmpty() && running.isEmpty()) {
                WorkManager.Companion.getInstance(context).cancelWorkById(this@DownloadWorker.id)
                return@collectLatest
            }

            if (useScheduler){
                if (items.none{it.downloadStartTime > 0L} && running.isEmpty() && !alarmScheduler.isDuringTheScheduledTime()) {
                    WorkManager.Companion.getInstance(context).cancelWorkById(this@DownloadWorker.id)
                    return@collectLatest
                }
            }

            if (priorityItemIDs.isEmpty() && !continueAfterPriorityIds) {
                WorkManager.Companion.getInstance(context).cancelWorkById(this@DownloadWorker.id)
                return@collectLatest
            }

            val busy = running.toSet() + activeLaunchIds
            var concurrentDownloads = (sharedPreferences.getInt("concurrent_downloads", 1) - busy.size).coerceAtLeast(0)
            if (hasDownloadDelay) {
                concurrentDownloads = (1 - busy.size).coerceAtLeast(0)
            }

            val eligibleDownloads = if (concurrentDownloads == 0) {
                emptyList()
            } else if (priorityItemIDs.isNotEmpty()) {
                val tmp = priorityItemIDs.take(concurrentDownloads)
                items.filter { it.id !in busy && tmp.contains(it.id) }
            } else {
                items.filter { it.id !in busy }.take(concurrentDownloads)
            }

            val launched = eligibleDownloads.filter { activeLaunchIds.add(it.id) }
            if (launched.isNotEmpty()) {
                launched.forEach {
                    it.status = DownloadRepository.Status.Active.toString()
                    priorityItemIDs.remove(it.id)
                }
                dao.updateMultiple(launched)
            }

            launched.forEach { downloadItem ->
                val notification = notificationUtil.createDownloadServiceNotification(openDownloadQueue, downloadItem.title.ifEmpty { downloadItem.url })
                notificationUtil.notify(downloadItem.id.toInt(), notification)

                workerScope.launch {
                    val processDownloadBlock : suspend () -> Unit = {
                        try {

                        if (hasDownloadDelay) {
                            val delaySec = if (minDelay >= maxDelay) minDelay else Random.Default.nextFloat() * (maxDelay - minDelay) + minDelay
                            if (delaySec > 0) {

                                workerScope.launch {
                                    delay(1000L)
                                    WorkerEventBus.post(
                                        WorkerProgress(
                                            0,
                                            context.getString(R.string.waiting_download_delay, "%.2f".format(delaySec)),
                                            downloadItem.id,
                                            downloadItem.logID
                                        )
                                    )
                                }

                                delay((delaySec * 1000).toLong())
                            }
                        }

                        var engineRequest: com.deniscerri.ytdl.core.models.YTDLRequest? = null

                        downloadItem.status = DownloadRepository.Status.Active.toString()
                        val cacheDir = FileUtil.getCacheDownloadsPath(context)
                        val tempFileDir = File(cacheDir, downloadItem.id.toString())
                        tempFileDir.mkdirs()

                        val downloadLocation = downloadItem.downloadPath
                        val keepCache = sharedPreferences.getBoolean("keep_cache", false)
                        val logDownloads = sharedPreferences.getBoolean(
                            "log_downloads",
                            false
                        ) && !downloadItem.incognito

                        val targetDir = File(FileUtil.formatPath(downloadItem.downloadPath))
                        val cacheDownloads = sharedPreferences.getBoolean("cache_downloads", true)
                        val writtenPath = downloadItem.type == DownloadType.command && downloadItem.format.format_note.contains("-P ")
                        val writeDirectly = writtenPath || (!cacheDownloads && targetDir.canWrite())


                        val initialLogDetails = "Type: " + downloadItem.type + "\n"
                        val logString = StringBuilder(initialLogDetails)
                        val logItem = LogItem(
                            0,
                            downloadItem.title.ifBlank { downloadItem.playlistTitle.ifEmpty { downloadItem.url } },
                            logString.toString(),
                            downloadItem.format,
                            downloadItem.type,
                            System.currentTimeMillis(),
                        )


                        runBlocking {
                            if (logDownloads) logItem.id = logRepo.insert(logItem)
                            downloadItem.logID = logItem.id.takeIf { id -> logDownloads && id > 0 }
                            dao.update(downloadItem)
                        }

                        WorkerEventBus.post(
                            WorkerProgress(0, resources.getString(R.string.stage_resolving), downloadItem.id, downloadItem.logID)
                        )

                        var failureStage = resources.getString(R.string.stage_resolving)
                        runCatching {
                            if (!writeDirectly && !logDownloads) {
                                var lastUpdate = 0L
                                val direct = DirectMediaDownload.attempt(downloadItem, tempFileDir, sharedPreferences) { percent ->
                                    failureStage = resources.getString(R.string.stage_downloading)
                                    val now = android.os.SystemClock.elapsedRealtime()
                                    if (now - lastUpdate >= 250) {
                                        lastUpdate = now
                                        WorkerEventBus.post(WorkerProgress(percent, "%$percent", downloadItem.id, null))
                                        notificationUtil.updateDownloadNotification(downloadItem.id.toInt(), "", percent, 0,
                                            downloadItem.title.ifBlank { downloadItem.url },
                                            NotificationUtil.DOWNLOAD_SERVICE_CHANNEL_ID)
                                    }
                                }
                                if (direct != null) {
                                    if (downloadItem.title.isBlank()) downloadItem.title = direct.nameWithoutExtension
                                    return@runCatching com.deniscerri.ytdl.core.models.ExecuteResponse(emptyList(), 0, 0, "", "")
                                }
                            }
                            var lastUiUpdate = 0L
                            var lastStage = resources.getString(R.string.stage_resolving)
                            fun runEngine(req: com.deniscerri.ytdl.core.models.YTDLRequest, useCache: Boolean): com.deniscerri.ytdl.core.models.ExecuteResponse {
                                engineRequest = req
                                if (downloadItem.title.isBlank() && downloadItem.type != DownloadType.command) {
                                    req.addOption("--no-simulate")
                                    req.addOption("--print", "before_dl:SPATTUBE_METADATA:%(.{title,uploader,duration,thumbnail})j")
                                }
                                RuntimeManager.getInstance().destroyProcessById(downloadItem.id.toString())
                                return RuntimeManager.getInstance().execute(
                                    request = req,
                                    processId = downloadItem.id.toString(),
                                    redirectErrorStream = true,
                                    usingCacheDir = useCache
                                ) { progress, _, line ->
                                    val now = android.os.SystemClock.elapsedRealtime()
                                    DownloadStageText.describe(resources, line, progress.toInt())?.let { stage ->
                                        failureStage = if (line.startsWith("[download]")) resources.getString(R.string.stage_downloading) else stage
                                    }
                                    if (line.startsWith("SPATTUBE_METADATA:")) {
                                        // Title, author and thumbnail arrive before the transfer starts. Show them on the card now.
                                        runCatching {
                                            val data = org.json.JSONObject(line.substringAfter(':'))
                                            val early = if (data.isNull("title")) "" else data.optString("title")
                                            if (early.isNotBlank() && downloadItem.title.isBlank()) {
                                                val by = if (data.isNull("uploader")) "" else data.optString("uploader")
                                                val picture = if (data.isNull("thumbnail")) "" else data.optString("thumbnail")
                                                downloadItem.title = early
                                                if (downloadItem.author.isBlank()) downloadItem.author = by
                                                if (downloadItem.thumb.isBlank()) downloadItem.thumb = picture
                                                runBlocking { dao.setMetadataIfMissing(downloadItem.id, early, downloadItem.author, downloadItem.thumb) }
                                            }
                                        }
                                    } else if (now - lastUiUpdate >= 250) {
                                        lastUiUpdate = now
                                        DownloadStageText.describe(resources, line, progress.toInt())?.let { lastStage = it }
                                        WorkerEventBus.post(WorkerProgress(progress.toInt(), lastStage, downloadItem.id, downloadItem.logID))
                                        val title = downloadItem.title.ifEmpty { downloadItem.url }
                                        notificationUtil.updateDownloadNotification(
                                            downloadItem.id.toInt(), lastStage, progress.toInt(), 0, title,
                                            NotificationUtil.Companion.DOWNLOAD_SERVICE_CHANNEL_ID
                                        )
                                    }
                                    if (logString.length >= 96 * 1024) logString.delete(0, 32 * 1024)
                                    if (!line.startsWith("SPATTUBE_METADATA:")) logString.append(line).append('\n')
                                }
                            }
                            try {
                                runEngine(ytdlpUtil.buildYTDLRequest(downloadItem), true)
                            } catch (firstErr: com.deniscerri.ytdl.core.models.ExecuteException) {
                                val msg = firstErr.localizedMessage.orEmpty()
                                val is403 = msg.contains("HTTP Error 403", ignoreCase = true) || msg.contains("403: Forbidden", ignoreCase = true)
                                if (!is403 || this@DownloadWorker.isStopped) throw firstErr
                                engineRequest?.let(FileUtil::deleteConfigFiles)
                                runCatching { tempFileDir.listFiles()?.forEach { f -> f.deleteRecursively() } }
                                runCatching { File(FileUtil.getCacheYTDLPPath(context)).deleteRecursively() }
                                runCatching {
                                    val infoJsonName = MessageDigest.getInstance("MD5").digest(downloadItem.url.toByteArray()).toHexString()
                                    FileUtil.deleteFile("${FileUtil.getInfoJsonPath(context)}/${infoJsonName}.info.json")
                                }
                                if (sharedPreferences.getBoolean("auto_update_ytdlp", true)) {
                                    runCatching {
                                        val res = com.deniscerri.ytdl.util.UpdateUtil(context).updateYTDL()
                                        if (res.status == com.deniscerri.ytdl.util.UpdateUtil.YTDLPUpdateStatus.DONE ||
                                            res.status == com.deniscerri.ytdl.util.UpdateUtil.YTDLPUpdateStatus.ALREADY_UP_TO_DATE) {
                                            sharedPreferences.edit().putLong("sp_last_ytdlp_auto_update", System.currentTimeMillis()).apply()
                                        }
                                    }
                                }
                                val retryReq = ytdlpUtil.buildYTDLRequest(downloadItem)
                                val lowerUrl = downloadItem.url.lowercase(Locale.ROOT)
                                if (lowerUrl.contains("youtube.com") || lowerUrl.contains("youtu.be")) {
                                    retryReq.addOption("--extractor-args", "youtube:player_client=android_vr,tv_embedded,default")
                                }
                                failureStage = resources.getString(R.string.stage_resolving)
                                runEngine(retryReq, false)
                            }
                        }.mapCatching {
                            notificationUtil.clearNotificationThrottleState(downloadItem.id.toInt())
                            it.out.lineSequence().firstOrNull { line -> line.startsWith("SPATTUBE_METADATA:") }
                                ?.let { line ->
                                    runCatching {
                                        val data = org.json.JSONObject(line.substringAfter(':'))
                                        if (!data.isNull("title")) downloadItem.title = data.optString("title")
                                        if (!data.isNull("uploader")) downloadItem.author = data.optString("uploader")
                                        if (!data.isNull("thumbnail")) downloadItem.thumb = data.optString("thumbnail")
                                    }
                                }
                            runBlocking {
                                var finalPaths = mutableListOf<String>()

                                //after move paths
                                WorkerEventBus.post(
                                    WorkerProgress(
                                        100,
                                        resources.getString(R.string.stage_scanning),
                                        downloadItem.id,
                                        downloadItem.logID
                                    )
                                )
                                val outputSequence = it.out.split("\n")

                                if (writeDirectly) {
                                    val fromAfterMove = outputSequence.asSequence()
                                        .filter { o -> o.startsWith("'/storage") }
                                    val fromSplitChapters = outputSequence.asSequence()
                                        .filter { o -> o.startsWith("[SplitChapters]") && o.contains("Destination: ") }
                                        .map { o -> o.substringAfter("Destination: ") }

                                    val moveFilesRegex = Regex("""^\[MoveFiles]\s+Moving file ".*" to "(.*)"\s*$""")
                                    val fromMoveFiles = outputSequence.asSequence()
                                        .mapNotNull { moveFilesRegex.find(it)?.groupValues?.get(1) }

                                    finalPaths = (fromAfterMove + fromSplitChapters + fromMoveFiles)
                                        .map { o -> o.trim().removeSurrounding("'").removeSurrounding("\"") }
                                        .map { o -> o.fixYtdlpPath() }
                                        .filter { o -> o.isNotBlank() }
                                        .distinct()
                                        .toMutableList()
                                }

                                failureStage = resources.getString(R.string.stage_saving)
                                // A verified direct output has already reached its destination.
                                // The default MediaStore publisher requires at least one cached media file.
                                val directOutputExists = writeDirectly && finalPaths.any { path -> File(path).let { it.isFile && it.length() > 0 } }
                                //move files manually if external provider
                                try {
                                    val otherPaths = if (directOutputExists && tempFileDir.walkTopDown().none { it.isFile && it.length() > 0 }) emptyList() else withContext(Dispatchers.IO) {
                                        FileUtil.moveFile(
                                            tempFileDir.absoluteFile,
                                            context,
                                            downloadLocation,
                                            keepCache
                                        ) { p ->
                                            WorkerEventBus.post(
                                                WorkerProgress(
                                                    p,
                                                    resources.getString(R.string.stage_saving),
                                                    downloadItem.id,
                                                    downloadItem.logID
                                                )
                                            )
                                        }
                                    }.filter { p -> !p.endsWith(".description", ignoreCase = true) && !p.endsWith(".txt", ignoreCase = true) }
                                        .toMutableList()

                                    if (otherPaths.isNotEmpty()) {
                                        WorkerEventBus.post(
                                            WorkerProgress(
                                                100,
                                                resources.getString(R.string.stage_saving),
                                                downloadItem.id,
                                                downloadItem.logID
                                            )
                                        )
                                    }

                                    finalPaths.addAll(otherPaths)

                                } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                                    throw java.io.IOException(e.localizedMessage ?: e.javaClass.simpleName, e)
                                }

                                val nonMediaExtensions = mutableListOf<String>().apply {
                                    addAll(context.resources.getStringArray(R.array.thumbnail_containers_values))
                                    addAll(
                                        context.resources.getStringArray(R.array.sub_formats_values)
                                            .filter { it.isNotBlank() })
                                    add("description")
                                    add("txt")
                                }
                                finalPaths = finalPaths.filter { path ->
                                    !nonMediaExtensions.any {
                                        path.endsWith(".$it", ignoreCase = true)
                                    }
                                }.distinct().toMutableList()
                                finalPaths.sortBy { p -> File(p).lastModified() }

                                failureStage = resources.getString(R.string.stage_scanning)
                                FileUtil.scanMedia(finalPaths, context)

                                engineRequest?.let(FileUtil::deleteConfigFiles)

                                //put download in history
                                if (!downloadItem.incognito) {
                                    if (engineRequest?.hasOption("--download-archive") == true && finalPaths.isEmpty()) {
                                        handler.postDelayed({
                                            Toast.makeText(
                                                context,
                                                resources.getString(R.string.download_already_exists),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }, 100)
                                    } else {
                                        if (finalPaths.isNotEmpty()) {
                                            val unixTime = System.currentTimeMillis() / 1000
                                            finalPaths.first().apply {
                                                val file = File(this)
                                                var duration = downloadItem.duration
                                                val d = file.getMediaDuration(context)
                                                if (d > 0) duration = d.toStringDuration(Locale.US)

                                                downloadItem.format.filesize = file.length()
                                                downloadItem.format.container = file.extension
                                                downloadItem.duration = duration
                                            }

                                            val historyItem = HistoryItem(
                                                0,
                                                downloadItem.url,
                                                downloadItem.title.ifEmpty { downloadItem.playlistTitle },
                                                downloadItem.author,
                                                downloadItem.duration,
                                                downloadItem.thumb,
                                                downloadItem.type,
                                                unixTime,
                                                finalPaths,
                                                downloadItem.website,
                                                downloadItem.format,
                                                downloadItem.format.filesize,
                                                downloadItem.id
                                            )
                                            historyDao.insert(historyItem)
                                        }
                                    }
                                }

                                withContext(Dispatchers.Main) {
                                    notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())
                                    try { notificationUtil.createDownloadFinished(
                                        downloadItem.id,
                                        downloadItem.title,
                                        if (finalPaths.isEmpty()) null else finalPaths,
                                        resources
                                    ) } catch (e: RuntimeException) {
                                        Log.w(TAG, "Could not display completion notification", e)
                                    }
                                }

                                //                            if (wasQuickDownloaded && createResultItem){
                                //                                runCatching {
                                //                                    eventBus.post(WorkerProgress(100, "Creating Result Items", downloadItem.id))
                                //                                    runBlocking {
                                //                                        infoUtil.getFromYTDL(downloadItem.url).forEach { res ->
                                //                                            if (res != null) {
                                //                                                resultDao.insert(res)
                                //                                            }
                                //                                        }
                                //                                    }
                                //                                }
                                //                            }

                                if (!keepCache && finalPaths.isNotEmpty()) tempFileDir.deleteRecursively()
                                dao.delete(downloadItem.id)

                                if (logDownloads) {
                                    logRepo.update(logString.toString(), logItem.id, true)
                                }
                            }

                        }.onFailure {
                            notificationUtil.clearNotificationThrottleState(downloadItem.id.toInt())
                            engineRequest?.let(FileUtil::deleteConfigFiles)
                            withContext(Dispatchers.Main) {
                                notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())
                            }
                            if (it is kotlinx.coroutines.CancellationException) throw it
                            if (this@DownloadWorker.isStopped) return@onFailure
                            if (it is RuntimeManager.CanceledException) return@onFailure
                            if (it.message?.contains("JSONDecodeError") == true) {
                                val cachePath = FileUtil.getInfoJsonPath(context)
                                val infoJsonName = MessageDigest.getInstance("MD5")
                                    .digest(downloadItem.url.toByteArray()).toHexString()
                                FileUtil.deleteFile("${cachePath}/${infoJsonName}.info.json")
                            }

                            val lines = it.localizedMessage?.lineSequence()?.map { line -> line.trim() }?.filter { line -> line.isNotBlank() }?.toList().orEmpty()
                            val detail = (lines.lastOrNull { line -> line.startsWith("ERROR:", ignoreCase = true) } ?: lines.lastOrNull())
                                ?.take(480) ?: it.javaClass.simpleName
                            val summary = "$failureStage · $detail"
                            if (logDownloads) {
                                logRepo.update(logString.append('\n').append(summary).toString(), logItem.id, true)
                            }
                            val resumable = listOf(".spattube-http.etag", ".spattube-http-blocks.etag")
                                .any { marker -> File(tempFileDir, marker).isFile }
                            if (!keepCache && !resumable) tempFileDir.deleteRecursively()
                            Log.e(TAG, context.getString(R.string.failed_download) + " (" + it.javaClass.simpleName + ")")
                            notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())

                            downloadItem.status = DownloadRepository.Status.Error.toString()
                            runBlocking {
                                dao.update(downloadItem)
                            }

                            notificationUtil.createDownloadErrored(
                                downloadItem.id,
                                downloadItem.title.ifEmpty { downloadItem.url },
                                summary,
                                downloadItem.logID,
                                resources
                            )

                            WorkerEventBus.post(
                                WorkerProgress(
                                    100,
                                    it.toString(),
                                    downloadItem.id,
                                    downloadItem.logID
                                )
                            )
                        }
                        } finally {
                            activeLaunchIds.remove(downloadItem.id)
                        }
                    }

                    if (hasDownloadDelay) {
                        downloadLock.withLock {
                            processDownloadBlock()
                        }
                    } else {
                        processDownloadBlock()
                    }
                }

            }
        }

        return Result.success()
    }



    companion object {
        val runningYTDLInstances: MutableList<Long> = mutableListOf()
        private val activeLaunchIds = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
        const val TAG = "DownloadWorker"
        private val downloadLock = Mutex()
    }

    class WorkerProgress(
        val progress: Int,
        val output: String,
        val downloadItemID: Long,
        val logItemID: Long?
    )

}
