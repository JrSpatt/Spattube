package com.deniscerri.ytdl.receiver

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.models.Format
import com.deniscerri.ytdl.database.viewmodel.CookieViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.ui.spattube.DownloadChoice
import com.deniscerri.ytdl.ui.spattube.DownloadOptionsDialog
import com.deniscerri.ytdl.ui.spattube.SpattubeTheme
import com.deniscerri.ytdl.util.Extensions.extractURL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class ShareActivity : ComponentActivity() {
    private val preferences by lazy { PreferenceManager.getDefaultSharedPreferences(this) }
    private val downloads by lazy { ViewModelProvider(this)[DownloadViewModel::class.java] }
    private val requests = Mutex()

    private var pendingShare by mutableStateOf<Pair<String, Boolean?>?>(null)
    private var submitting by mutableStateOf(false)
    private var composeAttached = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun currentThemeMode(): String =
        preferences.getString("sp2_theme", null) ?: when (preferences.getString("ytdlnis_theme", "System")) {
            "HighContrast" -> "contrast"
            "Dark" -> "dark"
            "Light" -> "light"
            else -> "system"
        }

    private fun attachOverlayIfNeeded() {
        if (composeAttached) return
        composeAttached = true
        setContentView(ComposeView(this).apply {
            setContent {
                SpattubeTheme(currentThemeMode()) {
                    val share = pendingShare
                    if (share != null && !submitting) {
                        DownloadOptionsDialog(
                            url = share.first,
                            startAsAudio = share.second,
                            onDismiss = {
                                pendingShare = null
                                finish()
                            },
                            onConfirm = { choice ->
                                queueChoice(share.first, choice)
                            }
                        )
                    }
                }
            }
        })
    }

    private fun queueChoice(url: String, choice: DownloadChoice) {
        if (submitting) return
        submitting = true
        val addedText = getString(R.string.sp2_added)
        val errorText = getString(R.string.sp_action_failed)
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val type = if (choice.audio) DownloadType.audio else DownloadType.video
                    val item = downloads.createDownloadItemFromResult(null, url, type)
                    item.type = type
                    item.format = Format(format_id = choice.formatId, container = choice.container, format_note = choice.label)
                    item.container = choice.container
                    if (choice.audio && choice.formatId.endsWith("kbps_ytdlnisgeneric")) {
                        item.audioPreferences.bitrate = choice.formatId.substringBefore("kbps") + "K"
                    }
                    Result.success(downloads.queueDownloads(listOf(item)).message)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            if (result.isFailure) {
                Toast.makeText(
                    this@ShareActivity,
                    result.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() } ?: errorText,
                    Toast.LENGTH_LONG
                ).show()
            } else {
                val msg = result.getOrThrow().ifBlank { addedText }
                Toast.makeText(this@ShareActivity, msg, Toast.LENGTH_SHORT).show()
            }
            pendingShare = null
            submitting = false
            finish()
        }
    }

    private fun handle(intent: Intent) {
        val raw = when (intent.action) {
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        }
        val candidate = raw?.trim()?.let { if (it.any(Char::isWhitespace)) it.extractURL() else it }
        val link = candidate?.toHttpUrlOrNull()
        if (link == null || link.username.isNotEmpty() || link.password.isNotEmpty() ||
            candidate?.any(Char::isISOControl) == true) {
            Toast.makeText(this, R.string.spattube_invalid_link, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val url = link.toString()
        val requestedType = when (intent.getStringExtra("TYPE")) {
            "audio" -> DownloadType.audio
            "video" -> DownloadType.video
            else -> null
        }
        val aliasQuick = packageManager.getActivityInfo(componentName, PackageManager.GET_META_DATA)
            .metaData?.getBoolean("quick_run_background") == true
        val quick = aliasQuick || intent.getBooleanExtra("BACKGROUND", false) ||
            intent.getBooleanExtra("quick_download", preferences.getBoolean("quick_download", false))
        lifecycleScope.launch {
            requests.withLock {
                if (preferences.getBoolean("use_cookies", false)) {
                    ViewModelProvider(this@ShareActivity)[CookieViewModel::class.java].updateCookiesFile().join()
                }
                val type = (requestedType ?: downloads.getDownloadType(url = url)).let { if (it == DownloadType.audio) it else DownloadType.video }
                if (quick) {
                    try {
                        val message = withContext(Dispatchers.IO) {
                            val item = downloads.createDownloadItemFromResult(null, url, type)
                            downloads.queueDownloads(listOf(item)).message
                        }
                        if (message.isNotBlank()) Toast.makeText(this@ShareActivity, message, Toast.LENGTH_SHORT).show()
                        finish()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        showCard(url, requestedType?.let { it == DownloadType.audio })
                    }
                } else showCard(url, requestedType?.let { it == DownloadType.audio })
            }
        }
    }

    private fun showCard(url: String, startAsAudio: Boolean?) {
        attachOverlayIfNeeded()
        submitting = false
        pendingShare = url to startAsAudio
    }
}
