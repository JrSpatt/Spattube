package com.deniscerri.ytdl.ui.spattube

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.R

/** What the person picked: video or audio, the quality id the download engine understands, and the container. */
data class DownloadChoice(val audio: Boolean, val formatId: String, val label: String, val container: String)

private val VideoContainers = listOf("mp4", "mkv", "webm")
private val AudioContainers = listOf("mp3", "m4a", "opus")

/** Asks for type, quality and format before a link is queued. The last choice is remembered. */
@Composable
fun DownloadOptionsDialog(
    url: String,
    startAsAudio: Boolean?,
    onDismiss: () -> Unit,
    onConfirm: (DownloadChoice) -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val best = stringResource(R.string.sp2_quality_best)
    val videoQualities = listOf(
        "best" to best, "2160p_ytdlnisgeneric" to "2160p", "1440p_ytdlnisgeneric" to "1440p",
        "1080p_ytdlnisgeneric" to "1080p", "720p_ytdlnisgeneric" to "720p",
        "480p_ytdlnisgeneric" to "480p", "360p_ytdlnisgeneric" to "360p",
        "240p_ytdlnisgeneric" to "240p", "worst" to stringResource(R.string.worst_quality)
    )
    val audioQualities = listOf(
        "ba" to best, "192kbps_ytdlnisgeneric" to "192 kbps",
        "128kbps_ytdlnisgeneric" to "128 kbps", "64kbps_ytdlnisgeneric" to "64 kbps"
    )

    fun remembered(key: String, fallback: String, allowed: List<String>): String {
        val saved = preferences.getString(key, null)
        return if (saved != null && saved in allowed) saved else fallback
    }
    fun defaultContainer(key: String, allowed: List<String>): String {
        val configured = preferences.getString(key, "") ?: ""
        return if (configured in allowed) configured else allowed.first()
    }

    var audio by remember { mutableStateOf(startAsAudio ?: (preferences.getBoolean("remember_download_type", false) && preferences.getBoolean("sp2_last_audio", false))) }
    var videoQuality by remember { mutableStateOf(remembered("sp2_last_video_quality", preferences.getString("video_quality", "best").takeIf { q -> videoQualities.any { it.first == q } } ?: "best", videoQualities.map { it.first })) }
    var audioQuality by remember { mutableStateOf(remembered("sp2_last_audio_quality", (preferences.getString("audio_bitrate", "") ?: "").uppercase().removeSuffix("K").let { "${it}kbps_ytdlnisgeneric" }.takeIf { q -> audioQualities.any { it.first == q } } ?: "ba", audioQualities.map { it.first })) }
    var videoContainer by remember { mutableStateOf(remembered("sp2_last_video_container", defaultContainer("video_format", VideoContainers), VideoContainers)) }
    var audioContainer by remember { mutableStateOf(remembered("sp2_last_audio_container", defaultContainer("audio_format", AudioContainers), AudioContainers)) }

    val qualities = if (audio) audioQualities else videoQualities
    val selectedQuality = if (audio) audioQuality else videoQuality
    val containers = if (audio) AudioContainers else VideoContainers
    val selectedContainer = if (audio) audioContainer else videoContainer
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sp2_options_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(url, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpChip(stringResource(R.string.sp2_type_video), !audio) { audio = false }
                    SpChip(stringResource(R.string.sp2_type_audio), audio) { audio = true }
                }
                Text(stringResource(R.string.sp2_quality), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    qualities.forEach { (id, label) ->
                        SpChip(label, selectedQuality == id) { if (audio) audioQuality = id else videoQuality = id }
                    }
                }
                Text(stringResource(R.string.sp2_format), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    containers.forEach { name ->
                        SpChip(name.uppercase(), selectedContainer == name) { if (audio) audioContainer = name else videoContainer = name }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                preferences.edit()
                    .putBoolean("sp2_last_audio", audio)
                    .putString("last_used_download_type", if (audio) "audio" else "video")
                    .putString(if (audio) "sp2_last_audio_quality" else "sp2_last_video_quality", selectedQuality)
                    .putString(if (audio) "sp2_last_audio_container" else "sp2_last_video_container", selectedContainer)
                    .apply()
                val label = qualities.firstOrNull { it.first == selectedQuality }?.second ?: selectedQuality
                onConfirm(DownloadChoice(audio, selectedQuality, label, selectedContainer))
            }) { Text(stringResource(R.string.sp2_download)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.sp2_dismiss)) } }
    )
}
