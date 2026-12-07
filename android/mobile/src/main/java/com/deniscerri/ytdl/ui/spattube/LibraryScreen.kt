package com.deniscerri.ytdl.ui.spattube

import androidx.compose.foundation.clickable
import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.database.models.HistoryItem
import com.deniscerri.ytdl.database.viewmodel.HistoryViewModel
import com.deniscerri.ytdl.util.FileUtil
import com.deniscerri.ytdl.util.MediaActions
import java.text.DateFormat
import java.util.Date

private fun dateText(time: Long): String {
    val millis = if (time < 100_000_000_000L) time * 1000 else time
    return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
}

@Composable
fun LibraryScreen(activity: Activity, history: HistoryViewModel) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val all by remember { DBManager.getInstance(context).historyDao.getAllHistory() }.collectAsState(initial = emptyList<HistoryItem>())
    var query by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<HistoryItem?>(null) }

    val shown = remember(all, query) {
        val sorted = all.sortedByDescending { it.time }
        if (query.isBlank()) sorted
        else sorted.filter { it.title.contains(query, ignoreCase = true) || it.author.contains(query, ignoreCase = true) }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Text(
            stringResource(R.string.sp2_tab_library), style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)
        )
        TextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            placeholder = { Text(stringResource(R.string.sp2_search)) },
            singleLine = true, shape = RoundedCornerShape(20.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceVariant, unfocusedContainerColor = colors.surfaceVariant,
                disabledContainerColor = colors.surfaceVariant,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            )
        )

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.sp2_library_empty), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shown, key = { it.id }) { item ->
                    val details = listOf(item.author, item.format.format_note, dateText(item.time)).filter { it.isNotBlank() }.joinToString(" · ")
                    Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (!androidx.preference.PreferenceManager.getDefaultSharedPreferences(androidx.compose.ui.platform.LocalContext.current).getStringSet("hide_thumbnails", emptySet()).orEmpty().contains("downloads")) Thumb(item.thumb, Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f).clickable {
                                if (androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).getString("history_quick_action", "share") == "open") MediaActions.openOrShareFiles(activity, item.downloadPath, true)
                                else FileUtil.shareFileIntent(context, item.downloadPath)
                            }) {
                                val displayTitle = item.title.ifBlank {
                                    item.downloadPath.firstOrNull()?.let { java.io.File(it).nameWithoutExtension }?.takeIf { it.isNotBlank() } ?: item.url
                                }
                                Text(displayTitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(details, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SpIconButton(SpattubeIcons.Open, stringResource(R.string.sp2_open),
                                        { MediaActions.openOrShareFiles(activity, item.downloadPath, true) })
                                    SpIconButton(SpattubeIcons.Share, stringResource(R.string.sp2_share),
                                        { FileUtil.shareFileIntent(context, item.downloadPath) })
                                }
                                SpIconButton(SpattubeIcons.Delete, stringResource(R.string.sp2_delete), { pendingDelete = item })
                            }
                        }
                    }
                }
            }
        }
    }

    val target = pendingDelete
    if (target != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.sp2_delete_title)) },
            text = { Text(stringResource(R.string.sp2_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    history.deleteAllWithIDs(listOf(target.id), true)
                    pendingDelete = null
                }) { Text(stringResource(R.string.sp2_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.sp2_keep)) } }
        )
    }
}
