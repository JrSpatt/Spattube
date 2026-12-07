package com.deniscerri.ytdl.ui.spattube

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.database.enums.DownloadType
import com.deniscerri.ytdl.database.models.DownloadItem
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import kotlinx.coroutines.*

@Composable
internal fun FailureAction(event: Intent, downloads: DownloadViewModel, close: () -> Unit) {
    val context = LocalContext.current
    val id = event.getLongExtra("failureId", 0L)
    val configure = event.getStringExtra("failureKind") == "configure"
    val missing = stringResource(R.string.sp_failed_item_missing)
    val noLog = stringResource(R.string.sp_no_failure_log)
    val fallback = stringResource(R.string.sp_action_failed)
    var item by remember { mutableStateOf<DownloadItem?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(event) {
        try {
            if (configure) {
                item = withContext(Dispatchers.IO) { downloads.failedItem(id) }
                if (item == null) message = missing
            } else {
                val log = withContext(Dispatchers.IO) { downloads.failureLog(event.getLongExtra("failureLog", 0L)) }
                message = listOfNotNull(event.getStringExtra("failureSummary")?.takeIf { it.isNotBlank() },
                    log?.takeIf { it.isNotBlank() } ?: noLog).joinToString("\n\n")
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { message = e.localizedMessage ?: fallback }
    }
    val current = item
    if (message != null) AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(if (configure) R.string.configure_download else R.string.logs)) },
        text = {
            SelectionContainer {
                Text(message.orEmpty(), Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()))
            }
        },
        dismissButton = if (!configure) ({
            TextButton(onClick = {
                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                manager?.setPrimaryClip(ClipData.newPlainText("Spattube log", message.orEmpty()))
            }) { Text(stringResource(android.R.string.copy)) }
        }) else null,
        confirmButton = { TextButton(onClick = close) { Text(stringResource(android.R.string.ok)) } }
    )
    else if (current != null && !submitting) DownloadOptionsDialog(current.url, current.type == DownloadType.audio, close) { c ->
        submitting = true
        scope.launch {
            try {
                if (withContext(Dispatchers.IO) { downloads.retryConfigured(id, c.audio, c.formatId, c.container, c.label) }) close()
                else message = missing
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.localizedMessage ?: fallback }
        }
    }
}
