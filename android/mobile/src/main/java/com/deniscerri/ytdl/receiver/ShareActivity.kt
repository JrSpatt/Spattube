package com.deniscerri.ytdl.receiver

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.MainActivity
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.viewmodel.CookieViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadCardViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.ui.BaseActivity
import com.deniscerri.ytdl.util.Extensions.extractURL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class ShareActivity : BaseActivity() {
    private val preferences by lazy { PreferenceManager.getDefaultSharedPreferences(this) }
    private val downloads by lazy { ViewModelProvider(this)[DownloadViewModel::class.java] }
    private val requests = Mutex()
    private var showingCard = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        showingCard = savedInstanceState?.getBoolean("showing_card") == true
        if (showingCard) setContentView(R.layout.activity_share)
        else handle(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("showing_card", showingCard)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        val raw = when (intent.action) {
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        }
        if (raw == null && intent.action == Intent.ACTION_SEND) {
            startActivity(Intent(intent).setClass(this, MainActivity::class.java))
            finish()
            return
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
            intent.getBooleanExtra("quick_download", preferences.getBoolean("quick_download", true)) ||
            !preferences.getBoolean("download_card", true)
        lifecycleScope.launch {
            requests.withLock {
                if (preferences.getBoolean("use_cookies", false)) {
                    ViewModelProvider(this@ShareActivity)[CookieViewModel::class.java].updateCookiesFile().join()
                }
                val type = requestedType ?: downloads.getDownloadType(url = url)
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
                        showCard(url, type)
                    }
                } else showCard(url, type)
            }
        }
    }

    private fun showCard(url: String, type: DownloadType) {
        if (!showingCard) setContentView(R.layout.activity_share)
        showingCard = true
        val model = ViewModelProvider(this)[DownloadCardViewModel::class.java]
        model.setResultItem(downloads.createEmptyResultItem(url))
        model.setDownloadItem(null)
        val nav = (supportFragmentManager.findFragmentById(R.id.frame_layout) as NavHostFragment).navController
        nav.setGraph(R.navigation.share_nav_graph, Bundle().apply {
            putSerializable("type", type)
            putBoolean("explicit_configuration", true)
        })
    }
}
