package com.deniscerri.ytdl

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Looper
import android.webkit.WebView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.core.RuntimeManager
import com.deniscerri.ytdl.core.models.ExecuteException
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.database.repository.ObserveSourcesRepository
import com.deniscerri.ytdl.services.BgUtilsPoTokenGeneratorService
import com.deniscerri.ytdl.util.ApkInstallUtil
import com.deniscerri.ytdl.util.BgUtilsPoTokenGeneratorUtil
import com.deniscerri.ytdl.util.Extensions.hasReachedEnd
import com.deniscerri.ytdl.util.NotificationUtil
import com.deniscerri.ytdl.util.ObserveAlarmScheduler
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


class App : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this

        val sharedPreferences =  PreferenceManager.getDefaultSharedPreferences(this@App)
        ensurePreferenceDefaults()
        sharedPreferences.applySpattubePolicy()
        com.deniscerri.ytdl.work.background.UpdateCheckWorker.schedule(this)

        val processName = getProcessNameImpl()
        if (processName.endsWith(":incognito_process") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WebView.setDataDirectorySuffix("incognito_store")
            return
        }

        val cleanup = androidx.work.PeriodicWorkRequestBuilder<com.deniscerri.ytdl.work.background.CleanUpLeftoverDownloads>(
            1, java.util.concurrent.TimeUnit.DAYS
        ).build()
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "spattube-orphaned-downloads", androidx.work.ExistingPeriodicWorkPolicy.KEEP, cleanup
        )
        applicationScope = CoroutineScope(SupervisorJob())
        applicationScope.launch((Dispatchers.IO)) {
            try {
                createNotificationChannels()

                val appVer = sharedPreferences.getString("version", "")!!
                if(appVer.isEmpty() || appVer != BuildConfig.VERSION_NAME){
                    sharedPreferences.edit(commit = true){
                        putString("version", BuildConfig.VERSION_NAME)
                    }
                }

                val db = DBManager.getInstance(this@App)
                val scheduler = ObserveAlarmScheduler(this@App)
                db.observeSourcesDao.getAllSources()
                    .filter { it.status == ObserveSourcesRepository.SourceStatus.ACTIVE && !it.hasReachedEnd() }
                    .forEach { scheduler.schedule(it) }         // idempotent: FLAG_UPDATE_CURRENT updates in place

                if (sharedPreferences.getBoolean("auto_update_ytdlp", true)) {
                    val now = System.currentTimeMillis()
                    val last = sharedPreferences.getLong("sp_last_ytdlp_auto_update", 0L)
                    if (now - last >= 24L * 60 * 60 * 1000) {
                        runCatching {
                            val res = com.deniscerri.ytdl.util.UpdateUtil(this@App).updateYTDL()
                            if (res.status == com.deniscerri.ytdl.util.UpdateUtil.YTDLPUpdateStatus.DONE ||
                                res.status == com.deniscerri.ytdl.util.UpdateUtil.YTDLPUpdateStatus.ALREADY_UP_TO_DATE) {
                                sharedPreferences.edit { putLong("sp_last_ytdlp_auto_update", now) }
                            }
                        }
                    }
                }

            }catch (e: Exception){
                Looper.prepare().runCatching {
                    Toast.makeText(this@App, e.message, Toast.LENGTH_SHORT).show()
                }
                e.printStackTrace()
            }
        }
    }
    internal fun ensurePreferenceDefaults(){
        val sp = PreferenceManager.getDefaultSharedPreferences(this)
        val version = sp.getInt("spattube_defaults", 0)
        if (version >= 2) return
        if (version == 1) {
            sp.edit {
                putBoolean("quick_download", false)
                putInt("spattube_defaults", 2)
            }
            return
        }
        sp.edit {
            if (!sp.contains("add_chapters")) putBoolean("add_chapters", true)
            if (!sp.contains("aria2")) putBoolean("aria2", false)
            if (!sp.contains("audio_bitrate")) putString("audio_bitrate", "")
            if (!sp.contains("audio_codec")) putString("audio_codec", "")
            if (!sp.contains("audio_format")) putString("audio_format", "")
            if (!sp.contains("auto_update_ytdlp")) putBoolean("auto_update_ytdlp", true)
            if (!sp.contains("compatible_video")) putBoolean("compatible_video", false)
            if (!sp.contains("concurrent_downloads")) putInt("concurrent_downloads", 1)
            if (!sp.contains("concurrent_fragments")) putInt("concurrent_fragments", 4)
            if (!sp.contains("download_card")) putBoolean("download_card", true)
            if (!sp.contains("embed_lyrics")) putBoolean("embed_lyrics", false)
            if (!sp.contains("embed_subtitles")) putBoolean("embed_subtitles", true)
            if (!sp.contains("embed_thumbnail")) putBoolean("embed_thumbnail", true)
            if (!sp.contains("file_name_template")) putString("file_name_template", "%(uploader).30B - %(title).170B")
            if (!sp.contains("file_name_template_audio")) putString("file_name_template_audio", "%(uploader).30B - %(title).170B")
            if (!sp.contains("force_keyframes")) putBoolean("force_keyframes", false)
            if (!sp.contains("format_id")) putString("format_id", "")
            if (!sp.contains("formats_source")) putString("formats_source", "yt-dlp")
            if (!sp.contains("history_quick_action")) putString("history_quick_action", "share")
            if (!sp.contains("internal_plugin_ffmpeg_preset")) putString("internal_plugin_ffmpeg_preset", "")
            if (!sp.contains("log_downloads")) putBoolean("log_downloads", false)
            if (!sp.contains("prefer_container_over_codec_audio")) putBoolean("prefer_container_over_codec_audio", false)
            if (!sp.contains("preferred_format_size")) putString("preferred_format_size", "")
            if (!sp.contains("preferred_format_size_audio")) putString("preferred_format_size_audio", "")
            if (!sp.contains("proxy")) putString("proxy", "")
            if (!sp.contains("quick_download")) putBoolean("quick_download", false)
            if (!sp.contains("recode_video")) putBoolean("recode_video", false)
            if (!sp.contains("remember_download_type")) putBoolean("remember_download_type", false)
            if (!sp.contains("show_count_downloads")) putBoolean("show_count_downloads", true)
            if (!sp.contains("show_quick_download_share")) putBoolean("show_quick_download_share", false)
            if (!sp.contains("skip_updates")) putString("skip_updates", "")
            if (!sp.contains("sponsorblock_url")) putString("sponsorblock_url", "")
            if (!sp.contains("subs_lang")) putString("subs_lang", ".*-orig")
            if (!sp.contains("update_app")) putBoolean("update_app", true)
            if (!sp.contains("update_beta")) putBoolean("update_beta", false)
            if (!sp.contains("update_ytdlp_while_downloading")) putBoolean("update_ytdlp_while_downloading", true)
            if (!sp.contains("use_cookies")) putBoolean("use_cookies", false)
            if (!sp.contains("use_header")) putBoolean("use_header", false)
            if (!sp.contains("use_sponsorblock")) putBoolean("use_sponsorblock", true)
            if (!sp.contains("video_codec")) putString("video_codec", "")
            if (!sp.contains("video_format")) putString("video_format", "")
            if (!sp.contains("video_quality")) putString("video_quality", "best")
            if (!sp.contains("youtube_data_fetching_extractor")) putString("youtube_data_fetching_extractor", "YT_DLP")
            if (!sp.contains("youtube_other_extractor_args")) putString("youtube_other_extractor_args", "")
            if (!sp.contains("ytdlnis_theme")) putString("ytdlnis_theme", "System")
            putInt("spattube_defaults", 2)
        }
    }

    private fun createNotificationChannels() {
        val notificationUtil = NotificationUtil(this)
        notificationUtil.createNotificationChannel()
    }

    private fun getProcessNameImpl() : String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName()
        } else {
            packageName
        }
    }

    companion object {
        private const val TAG = "App"
        private lateinit var applicationScope: CoroutineScope
        lateinit var instance: App
    }
}