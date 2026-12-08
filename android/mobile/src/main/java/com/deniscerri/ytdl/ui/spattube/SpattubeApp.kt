package com.deniscerri.ytdl.ui.spattube

import androidx.activity.OnBackPressedCallback
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.viewmodel.CookieViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.database.viewmodel.HistoryViewModel
import kotlinx.coroutines.launch

/**
 * Three screens in one pager: Download, Queue, Downloads. The floating bar and the pager share one state,
 * so swiping and tapping always agree. Settings slide in over everything.
 */
@Composable
fun SpattubeApp(
    activity: SpattubeActivity,
    downloads: DownloadViewModel,
    history: HistoryViewModel,
    cookies: CookieViewModel,
    startPage: Int
) {
    val pager = rememberPagerState(initialPage = startPage) { 3 }
    val scope = rememberCoroutineScope()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<com.deniscerri.ytdl.database.models.GithubRelease?>(null) }

    LaunchedEffect(Unit) {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
        if (!prefs.getBoolean("update_app", true)) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val last = prefs.getLong("sp_last_app_update_check", 0L)
        if (now - last < 24L * 60 * 60 * 1000) return@LaunchedEffect
        val found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.deniscerri.ytdl.util.UpdateUtil(activity).tryGetNewVersion().getOrNull() }.getOrNull()
        }
        prefs.edit().putLong("sp_last_app_update_check", now).apply()
        if (found != null && found.assets.any { it.name.endsWith(".apk", ignoreCase = true) }) {
            availableUpdate = found
        }
    }
    val runningCount by downloads.activePausedDownloadsCount.collectAsState(initial = 0)
    val waitingCount by downloads.queuedDownloadsCount.collectAsState(initial = 0)

    // A notification or shortcut asked for another tab.
    LaunchedEffect(activity.requestedPage) {
        val page = activity.requestedPage
        if (page in 0..2) {
            showSettings = false
            pager.animateScrollToPage(page)
            activity.requestedPage = -1
        }
    }
    // A link arrived from another app: show the Download tab, where the options open.
    LaunchedEffect(activity.incomingLink) {
        if (activity.incomingLink != null) {
            showSettings = false
            pager.animateScrollToPage(0)
        }
    }

    // Back closes settings first, then goes to the Download tab, then leaves the app.
    val dispatcher = activity.onBackPressedDispatcher
    DisposableEffect(showSettings, pager.currentPage) {
        val callback = object : OnBackPressedCallback(showSettings || pager.currentPage != 0) {
            override fun handleOnBackPressed() {
                if (showSettings) showSettings = false else scope.launch { pager.animateScrollToPage(0) }
            }
        }
        dispatcher.addCallback(callback)
        onDispose { callback.remove() }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
            when (page) {
                0 -> HomeScreen(
                    downloads = downloads,
                    cookies = cookies,
                    runningCount = runningCount + waitingCount,
                    incoming = activity.incomingLink.takeIf { pager.settledPage == 0 },
                    incomingAudio = activity.incomingAudio,
                    onIncomingHandled = { activity.incomingLink = null },
                    onOpenSettings = { showSettings = true },
                    onOpenQueue = { scope.launch { pager.animateScrollToPage(1) } }
                )
                1 -> QueueScreen(downloads)
                else -> LibraryScreen(activity, history)
            }
        }
        FloatingTabBar(
            pagerState = pager,
            icons = listOf(SpattubeIcons.Download, SpattubeIcons.Queue, SpattubeIcons.Library),
            descriptions = listOf(
                stringResource(R.string.sp2_tab_download),
                stringResource(R.string.sp2_tab_queue),
                stringResource(R.string.sp2_tab_library)
            ),
            badges = listOf(0, runningCount + waitingCount, 0),
            onSelect = { index -> scope.launch { pager.animateScrollToPage(index) } },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 28.dp, end = 28.dp, bottom = 6.dp)
        )
        AnimatedVisibility(
            visible = showSettings,
            modifier = Modifier.fillMaxSize(),
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ) {
            SettingsScreen(
                themeMode = activity.themeMode,
                onThemeChange = { activity.changeTheme(it) },
                onBack = { showSettings = false },
                onAppUpdateFound = { availableUpdate = it }
            )
        }
        availableUpdate?.let { rel ->
            AppUpdateDialog(release = rel, onDismiss = { availableUpdate = null })
        }
    }
    }
}
