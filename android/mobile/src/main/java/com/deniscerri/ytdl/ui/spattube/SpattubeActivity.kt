package com.deniscerri.ytdl.ui.spattube

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.MainActivity
import com.deniscerri.ytdl.database.viewmodel.CookieViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.database.viewmodel.HistoryViewModel
import com.deniscerri.ytdl.ui.BaseActivity

/**
 * The new Spattube interface. The old screens stay in [MainActivity] and are only reached from here
 * for settings until those are rewritten.
 */
class SpattubeActivity : BaseActivity() {
    private val downloads by lazy { ViewModelProvider(this)[DownloadViewModel::class.java] }
    private val history by lazy { ViewModelProvider(this)[HistoryViewModel::class.java] }
    private val cookies by lazy { ViewModelProvider(this)[CookieViewModel::class.java] }

    /** A tab another part of the app wants to show (-1 for none). */
    var requestedPage by mutableIntStateOf(-1)

    /** A link that came from another app and waits for a choice of quality and format. */
    var incomingLink by mutableStateOf<String?>(null)
    var incomingAudio by mutableStateOf<Boolean?>(null)

    /** "system", "light" or "dark". */
    var themeMode by mutableStateOf("system")

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        askForNotificationsOnce()
        themeMode = PreferenceManager.getDefaultSharedPreferences(this).getString("sp2_theme", "system") ?: "system"
        readIncoming(intent)
        val startPage = pageFor(intent)
        setContentView(ComposeView(this).apply {
            setContent {
                SpattubeTheme(themeMode) {
                    SpattubeApp(this@SpattubeActivity, downloads, history, cookies, startPage)
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIncoming(intent)
        if (intent.getStringExtra("destination") != null || intent.getLongExtra("reconfigure", 0L) != 0L) {
            requestedPage = pageFor(intent)
        }
    }

    fun changeTheme(mode: String) {
        themeMode = mode
        PreferenceManager.getDefaultSharedPreferences(this).edit().putString("sp2_theme", mode).apply()
    }

    private fun readIncoming(intent: Intent) {
        val link = linkFrom(intent) ?: return
        incomingLink = link
        incomingAudio = when (intent.getStringExtra("TYPE")) {
            "audio" -> true
            "video" -> false
            else -> null
        }
    }

    private fun askForNotificationsOnce() {
        val preferences = PreferenceManager.getDefaultSharedPreferences(this)
        if (Build.VERSION.SDK_INT >= 33 && !preferences.getBoolean("notification_permission_requested", false)) {
            preferences.edit().putBoolean("notification_permission_requested", true).apply()
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EXTRA_LEGACY = "spattube_legacy_ui"
        const val EXTRA_OPEN_MORE = "spattube_open_more"
        const val EXTRA_LINK = "spattube_link"

        /** The tab a notification or shortcut points to. Download is the default. */
        fun pageFor(intent: Intent?): Int = when {
            intent?.getStringExtra("destination") == "Queue" -> 1
            intent?.getStringExtra("destination") == "Downloads" -> 2
            intent != null && intent.getLongExtra("reconfigure", 0L) != 0L -> 1
            else -> 0
        }

        /** The first web link in a shared text, a link that was opened, or one forwarded by the old launcher. */
        fun linkFrom(intent: Intent?): String? {
            val raw = intent?.getStringExtra(EXTRA_LINK) ?: when (intent?.action) {
                Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                Intent.ACTION_VIEW -> intent.dataString
                else -> null
            }
            return raw?.let { Regex("""https?://\S+""").find(it)?.value }
        }

        /**
         * Plain launches and notification taps open the new interface. Shared files and links, reconfigure
         * requests and the settings hand-off stay with the old activity.
         */
        @Suppress("UNUSED_PARAMETER")
        fun shouldTakeOver(intent: Intent): Boolean = true

        fun forward(context: Context, source: Intent): Intent =
            Intent(context, SpattubeActivity::class.java)
                .putExtra("destination", source.getStringExtra("destination"))
                .putExtra("reconfigure", source.getLongExtra("reconfigure", 0L))
                .putExtra("TYPE", source.getStringExtra("TYPE"))
                .putExtra(EXTRA_LINK, linkFrom(source))
    }
}
