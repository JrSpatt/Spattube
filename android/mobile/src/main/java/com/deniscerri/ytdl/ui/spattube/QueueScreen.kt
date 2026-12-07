package com.deniscerri.ytdl.ui.spattube

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.models.DownloadItem
import com.deniscerri.ytdl.database.repository.DownloadRepository
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.util.WorkerEventBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QueueScreen(downloads: DownloadViewModel) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val running by downloads.activePausedDownloads.collectAsState(initial = emptyList())
    val queuedCount by downloads.queuedDownloadsCount.collectAsState(initial = 0)
    val erroredCount by downloads.erroredDownloadsCount.collectAsState(initial = 0)
    val cancelledCount by downloads.cancelledDownloadsCount.collectAsState(initial = 0)

    var queued by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    var errored by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    var cancelled by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    LaunchedEffect(queuedCount, running.size) { queued = withContext(Dispatchers.IO) { downloads.getQueued() } }
    LaunchedEffect(erroredCount) { errored = withContext(Dispatchers.IO) { downloads.getErrored() } }
    LaunchedEffect(cancelledCount) { cancelled = withContext(Dispatchers.IO) { downloads.getCancelled() } }

    // The real stage of every running download: progress and a short text such as "Merging streams".
    val stages = remember { mutableStateMapOf<Long, Pair<Int, String>>() }
    LaunchedEffect(Unit) {
        WorkerEventBus.events.collect { event -> stages[event.downloadItemID] = event.progress to event.output }
    }
    LaunchedEffect(running) {
        val activeIds = running.mapTo(HashSet()) { it.id }
        stages.keys.retainAll(activeIds)
    }

    var filter by rememberSaveable { mutableIntStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { androidx.preference.PreferenceManager.getDefaultSharedPreferences(context) }
    val showCounts = remember(prefs) { prefs.getBoolean("show_count_downloads", true) }
    val hideQueueThumbs = remember(prefs) { prefs.getStringSet("hide_thumbnails", emptySet()).orEmpty().contains("queue") }
    val shownItems = when (filter) {
        0 -> running
        1 -> queued
        2 -> errored
        else -> cancelled
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Text(
            stringResource(R.string.sp2_tab_queue), style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SpChip(stringResource(R.string.sp2_filter_running) + (if (showCounts) " " + running.size else ""), filter == 0) { filter = 0 }
            SpChip(stringResource(R.string.sp2_filter_waiting) + (if (showCounts) " " + queuedCount else ""), filter == 1) { filter = 1 }
            SpChip(stringResource(R.string.sp2_filter_failed) + (if (showCounts) " " + erroredCount else ""), filter == 2) { filter = 2 }
            SpChip(stringResource(R.string.sp2_filter_cancelled) + (if (showCounts) " " + cancelledCount else ""), filter == 3) { filter = 3 }
        }

        if (shownItems.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.sp2_queue_empty), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shownItems, key = { it.id }) { item ->
                    QueueCard(item, filter, stages[item.id], hideQueueThumbs, downloads, scope)
                }
            }
        }
    }
}

@Composable
private fun QueueCard(
    item: DownloadItem,
    filter: Int,
    stage: Pair<Int, String>?,
    hideThumbs: Boolean,
    downloads: DownloadViewModel,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val colors = MaterialTheme.colorScheme
    val paused = item.status == DownloadRepository.Status.Paused.toString()
    val title = item.title.ifEmpty { item.playlistTitle.ifEmpty { android.net.Uri.parse(item.url).host?.removePrefix("www.") ?: item.url.take(40) } }
    val details = listOf(item.author, item.format.format_note).filter { it.isNotBlank() }.joinToString(" · ")
    val stageText = when {
        paused -> stringResource(R.string.sp2_paused)
        filter == 0 -> stage?.second?.takeIf { it.isNotBlank() } ?: stringResource(R.string.sp2_stage_resolving)
        filter == 1 -> stringResource(R.string.sp2_waiting_state)
        else -> details
    }

    Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!hideThumbs) Thumb(item.thumb, Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stageText, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (filter == 0) {
                    Spacer(Modifier.height(8.dp))
                    val percent = stage?.first ?: 0
                    val bar = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                    if (percent > 0) LinearProgressIndicator(progress = { percent / 100f }, modifier = bar)
                    else if (paused) LinearProgressIndicator(progress = { 0f }, modifier = bar)
                    else LinearProgressIndicator(modifier = bar)
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                when (filter) {
                    0 -> {
                        SpIconButton(
                            if (paused) SpattubeIcons.Play else SpattubeIcons.Pause,
                            stringResource(if (paused) R.string.sp2_resume else R.string.sp2_pause),
                            { scope.launch(Dispatchers.IO) { if (paused) downloads.resumeDownload(item.id) else downloads.pauseDownload(item.id) } }
                        )
                        SpIconButton(SpattubeIcons.Close, stringResource(R.string.sp2_cancel),
                            { scope.launch(Dispatchers.IO) { downloads.cancelDownload(item.id) } })
                    }
                    1 -> SpIconButton(SpattubeIcons.Close, stringResource(R.string.sp2_cancel),
                        { scope.launch(Dispatchers.IO) { downloads.cancelDownload(item.id) } })
                    else -> {
                        SpIconButton(SpattubeIcons.Retry, stringResource(R.string.sp2_retry), { downloads.reQueueDownloadItems(listOf(item.id)) })
                        SpIconButton(SpattubeIcons.Delete, stringResource(R.string.sp2_remove), { downloads.deleteDownload(item.id) })
                    }
                }
            }
        }
    }
}
