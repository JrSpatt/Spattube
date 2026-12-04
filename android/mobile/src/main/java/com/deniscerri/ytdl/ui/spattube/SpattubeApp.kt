package com.deniscerri.ytdl.ui.spattube

import androidx.activity.OnBackPressedCallback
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
 * so swiping and tapping always agree.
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
    val runningCount by downloads.activePausedDownloadsCount.collectAsState(initial = 0)
    val waitingCount by downloads.queuedDownloadsCount.collectAsState(initial = 0)

    // A notification or shortcut asked for another tab.
    LaunchedEffect(activity.requestedPage) {
        val page = activity.requestedPage
        if (page in 0..2) {
            pager.animateScrollToPage(page)
            activity.requestedPage = -1
        }
    }

    // Back goes to the Download tab first, then leaves the app.
    val dispatcher = activity.onBackPressedDispatcher
    DisposableEffect(pager.currentPage) {
        val callback = object : OnBackPressedCallback(pager.currentPage != 0) {
            override fun handleOnBackPressed() {
                scope.launch { pager.animateScrollToPage(0) }
            }
        }
        dispatcher.addCallback(callback)
        onDispose { callback.remove() }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
            when (page) {
                0 -> HomeScreen(
                    downloads = downloads,
                    cookies = cookies,
                    runningCount = runningCount + waitingCount,
                    onOpenSettings = { activity.openSettings() },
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
                .padding(start = 28.dp, end = 28.dp, bottom = 14.dp)
        )
    }
}
