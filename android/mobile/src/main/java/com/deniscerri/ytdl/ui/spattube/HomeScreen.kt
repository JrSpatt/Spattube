package com.deniscerri.ytdl.ui.spattube

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.models.Format
import com.deniscerri.ytdl.database.viewmodel.CookieViewModel
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val LinkPattern = Regex("""https?://\S+""")

internal fun readClipboardLink(context: Context): String? = try {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = manager.primaryClip
    val text = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(context).toString() else ""
    LinkPattern.find(text)?.value
} catch (e: Exception) {
    null
}

@Composable
fun HomeScreen(
    downloads: DownloadViewModel,
    cookies: CookieViewModel,
    runningCount: Int,
    incoming: String?,
    incomingAudio: Boolean?,
    onIncomingHandled: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var clipboardLink by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { clipboardLink = readClipboardLink(context) }

    val addedText = stringResource(R.string.sp2_added)
    val invalidText = stringResource(R.string.sp2_invalid_link)

    // The link waiting for a choice of quality and format, and an optional type from the caller.
    var optionsFor by remember { mutableStateOf<String?>(null) }
    var optionsAudio by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(incoming) {
        if (incoming != null) {
            optionsFor = incoming
            optionsAudio = incomingAudio
            onIncomingHandled()
        }
    }

    var results by remember { mutableStateOf(emptyList<com.deniscerri.ytdl.database.models.ResultItem>()) }
    var searchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var searching by remember { mutableStateOf(false) }
    val emptyText = stringResource(R.string.sp_search_empty)
    val errorText = stringResource(R.string.sp_action_failed)

    fun start(raw: String) {
        val url = LinkPattern.find(raw)?.value
        if (url == null) {
            val query = raw.trim()
            if (query.isEmpty() || query.contains("://") || busy) {
                Toast.makeText(context, invalidText, Toast.LENGTH_SHORT).show()
                return
            }
            searchJob?.cancel()
            searching = true
            searchJob = scope.launch {
                try {
                    results = withContext(Dispatchers.IO) { downloads.searchYouTube(query) }
                    if (results.isEmpty()) Toast.makeText(context, emptyText, Toast.LENGTH_SHORT).show()
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { Toast.makeText(context, e.localizedMessage ?: errorText, Toast.LENGTH_LONG).show() }
                finally { if (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) searching = false }
            }
            return
        }
        optionsFor = url
        optionsAudio = null
    }

    fun queue(url: String, choice: DownloadChoice) {
        if (busy) return
        busy = true
        scope.launch {
            // Refresh cookies when they are used, build the item with the chosen format, queue it.
            val message = withContext(Dispatchers.IO) {
                try {
                    if (PreferenceManager.getDefaultSharedPreferences(context).getBoolean("use_cookies", false)) {
                        cookies.updateCookiesFile().join()
                    }
                    val type = if (choice.audio) DownloadType.audio else DownloadType.video
                    val item = downloads.createDownloadItemFromResult(null, url, type)
                    item.type = type
                    item.format = Format(format_id = choice.formatId, container = choice.container, format_note = choice.label)
                    item.container = choice.container
                    if (choice.audio && choice.formatId.endsWith("kbps_ytdlnisgeneric"))
                        item.audioPreferences.bitrate = choice.formatId.substringBefore("kbps") + "K"
                    Result.success(downloads.queueDownloads(listOf(item)).message)
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    return@withContext Result.failure<String>(e)
                }
            }
            busy = false
            if (message.isFailure) {
                Toast.makeText(context, message.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() } ?: errorText, Toast.LENGTH_LONG).show()
                return@launch
            }
            link = ""
            clipboardLink = null
            Toast.makeText(context, message.getOrThrow().ifBlank { addedText }, Toast.LENGTH_SHORT).show()
        }
    }

    val target = optionsFor
    if (target != null) {
        DownloadOptionsDialog(
            url = target,
            startAsAudio = optionsAudio,
            onDismiss = { optionsFor = null },
            onConfirm = { choice ->
                optionsFor = null
                queue(target, choice)
            }
        )
    }

    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 120.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.spattube_play), contentDescription = null, modifier = Modifier.size(48.dp))
            Text(buildAnnotatedString {
                append("Spat")
                withStyle(SpanStyle(color = Color(0xFFFF202C))) { append("tube") }
            }, color = colors.onBackground, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            SpIconButton(SpattubeIcons.Settings, stringResource(R.string.sp2_settings), onOpenSettings)
        }
        Spacer(Modifier.height(16.dp))

        Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceVariant) {
            Column(Modifier.padding(16.dp)) {
                TextField(
                    value = link,
                    onValueChange = { searchJob?.cancel(); searching = false; results = emptyList(); link = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.sp2_link_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        disabledContainerColor = colors.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { start(link) })
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { readClipboardLink(context)?.let { link = it } },
                        modifier = Modifier.weight(1f), shape = CircleShape
                    ) { Text(stringResource(R.string.sp2_paste)) }
                    Button(
                        onClick = { start(link) },
                        enabled = link.isNotBlank() && !busy && !searching,
                        modifier = Modifier.weight(1f), shape = CircleShape
                    ) { Text(stringResource(if (link.isNotBlank() && !LinkPattern.containsMatchIn(link)) R.string.search else R.string.sp2_download)) }
                }
            }
        }

        if (searching) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
        results.take(25).forEach { result ->
            TextButton(onClick = { optionsFor = result.url; optionsAudio = null }) {
                Text(result.title.ifBlank { result.url }, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        val suggestion = clipboardLink
        if (suggestion != null && link.isBlank()) {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp), color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Row(Modifier.padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.sp2_clipboard_found), style = MaterialTheme.typography.labelMedium, color = colors.primary)
                        Text(suggestion, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { start(suggestion) }) { Text(stringResource(R.string.sp2_download)) }
                }
            }
        }

        if (runningCount > 0) {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onOpenQueue() },
                shape = RoundedCornerShape(24.dp), color = colors.primaryContainer
            ) {
                Text(
                    stringResource(R.string.sp2_running_count, runningCount),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer
                )
            }
        }

    }
}
