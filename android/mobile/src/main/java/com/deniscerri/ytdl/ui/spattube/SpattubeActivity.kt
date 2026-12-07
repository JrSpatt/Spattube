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
import com.deniscerri.ytdl.database.viewmodel.CookieViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.database.viewmodel.HistoryViewModel
import androidx.appcompat.app.AppCompatActivity

/** Hosts the download, queue and library screens. */
class SpattubeActivity : AppCompatActivity() {
    private val downloads by lazy { ViewModelProvider(this)[DownloadViewModel::class.java] }
    private val history by lazy { ViewModelProvider(this)[HistoryViewModel::class.java] }
    private val cookies by lazy { ViewModelProvider(this)[CookieViewModel::class.java] }

    /** A tab another part of the app wants to show (-1 for none). */
    private var failure by mutableStateOf<Intent?>(null)
    var requestedPage by mutableIntStateOf(-1)

    /** A link that came from another app and waits for a choice of quality and format. */
    var incomingLink by mutableStateOf<String?>(null)
    var incomingAudio by mutableStateOf<Boolean?>(null)

    /** Display mode shared by the three pages and settings. */
    var themeMode by mutableStateOf("system")

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        askForNotificationsOnce()
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        themeMode = prefs.getString("sp2_theme", null) ?: when (prefs.getString("ytdlnis_theme", "System")) {
            "HighContrast" -> "contrast"
            "Dark" -> "dark"
            "Light" -> "light"
            else -> "system"
        }
        readIncoming(intent)
        val startPage = pageFor(intent)
        setContentView(ComposeView(this).apply {
            setContent {
                SpattubeTheme(themeMode) {
                    SpattubeApp(this@SpattubeActivity, downloads, history, cookies, startPage)
                    failure?.let { event -> androidx.compose.runtime.key(event) {
                        FailureAction(event, downloads) {
                            if (failure === event) { failure = null; intent.removeExtra("failureKind") }
                        }
                    } }
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIncoming(intent)
        if (intent.getStringExtra("destination") != null || intent.hasExtra("reconfigure")) {
            requestedPage = pageFor(intent)
        }
    }

    fun changeTheme(mode: String) {
        themeMode = mode
        PreferenceManager.getDefaultSharedPreferences(this).edit().putString("sp2_theme", mode).apply()
    }

    private fun readIncoming(intent: Intent) {
        failure = intent.takeIf { it.getLongExtra("failureId", 0L) > 0 && it.getStringExtra("failureKind") in listOf("details","configure") }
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
        const val EXTRA_LINK = "spattube_link"

        /** The tab a notification or shortcut points to. Download is the default. */
        fun pageFor(intent: Intent?): Int = when {
            intent?.getStringExtra("destination") == "Queue" -> 1
            intent?.getStringExtra("destination") == "Downloads" -> 2
            intent != null && intent.hasExtra("reconfigure") -> 1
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

    }
}
