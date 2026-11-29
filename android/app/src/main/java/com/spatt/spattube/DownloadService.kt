package com.spatt.spattube

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.UUID

class DownloadService : Service() {
    companion object {
        private const val CHANNEL = "dl"
        private const val SUMMARY = 1
        private const val CANCEL = "cancel"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val slots = Semaphore(2)
    private val jobs = mutableMapOf<Int, Job>()
    private lateinit var nm: NotificationManager
    private var lastStart = 0

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "İndirmeler", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStart = startId
        val summary = NotificationCompat.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Spattube indirmeleri").setOngoing(true).build()
        ServiceCompat.startForeground(this, SUMMARY, summary, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (intent?.action == CANCEL) {
            val id = intent.getIntExtra("nid", 0)
            jobs[id]?.let { job ->
                job.cancel()
                scope.launch(Dispatchers.IO) { runCatching { Engine.cancel("dl$id") } }
            }
        } else intent?.let { Req.from(it) }?.let(::enqueue)
        stopIfIdle()
        return START_NOT_STICKY
    }

    private fun enqueue(r: Req) {
        var id: Int
        do { id = UUID.randomUUID().hashCode() and Int.MAX_VALUE } while (id <= SUMMARY || jobs.containsKey(id))
        val dir = File(cacheDir, "downloads/${UUID.randomUUID()}")
        progress(id, r.title, "Sırada", -1)
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                slots.withPermit {
                    var last = -1
                    val activeJob = currentCoroutineContext().job
                    val file = Engine.download(applicationContext, r, dir, "dl$id") { pct ->
                        if (activeJob.isActive && pct != last) {
                            last = pct
                            progress(id, r.title, "%$pct", pct)
                        }
                    }
                    withContext(Dispatchers.IO) { Storage.save(applicationContext, file, r.audio) }
                    done(id, r.title, "Tamamlandı")
                }
            } catch (e: CancellationException) {
                nm.cancel(id)
                throw e
            } catch (e: Exception) {
                done(id, r.title, e.message?.take(180) ?: "İndirme başarısız.")
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { dir.deleteRecursively() }
                jobs.remove(id)
                stopIfIdle()
            }
        }
        jobs[id] = job
        job.start()
    }

    private fun stopIfIdle() {
        if (jobs.isEmpty() && stopSelfResult(lastStart)) stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun progress(id: Int, title: String, text: String, pct: Int) {
        val intent = Intent(this, DownloadService::class.java).setAction(CANCEL).putExtra("nid", id)
        val cancel = PendingIntent.getService(this, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(id, NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(title).setContentText(text)
            .setOngoing(true).setOnlyAlertOnce(true).setProgress(100, pct.coerceAtLeast(0), pct < 0)
            .addAction(0, "İptal", cancel).build())
    }

    private fun done(id: Int, title: String, text: String) {
        nm.notify(id, NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(title)
            .setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text)).setAutoCancel(true).build())
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
