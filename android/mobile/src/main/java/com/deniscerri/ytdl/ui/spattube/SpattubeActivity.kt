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

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        askForNotificationsOnce()
        val startPage = pageFor(intent)
        setContentView(ComposeView(this).apply {
            setContent {
                SpattubeTheme {
                    SpattubeApp(this@SpattubeActivity, downloads, history, cookies, startPage)
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val page = pageFor(intent)
        if (page >= 0) requestedPage = page
    }

    /** Settings still use the old screens. */
    fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java)
            .putExtra(EXTRA_LEGACY, true)
            .putExtra(EXTRA_OPEN_MORE, true))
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

        /** The tab a notification or shortcut points to. Download is the default. */
        fun pageFor(intent: Intent?): Int = when (intent?.getStringExtra("destination")) {
            "Queue" -> 1
            "Downloads" -> 2
            else -> 0
        }

        /**
         * Plain launches and notification taps open the new interface. Shared files and links, reconfigure
         * requests and the settings hand-off stay with the old activity.
         */
        fun shouldTakeOver(intent: Intent): Boolean {
            if (intent.getBooleanExtra(EXTRA_LEGACY, false)) return false
            if (intent.type != null || intent.getLongExtra("reconfigure", 0L) != 0L) return false
            return when (intent.action) {
                null, Intent.ACTION_MAIN -> true
                Intent.ACTION_VIEW -> intent.getStringExtra("destination") != null
                else -> false
            }
        }

        fun forward(context: Context, source: Intent): Intent =
            Intent(context, SpattubeActivity::class.java).putExtra("destination", source.getStringExtra("destination"))
    }
}
