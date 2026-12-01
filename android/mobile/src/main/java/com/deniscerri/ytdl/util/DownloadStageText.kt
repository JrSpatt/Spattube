package com.deniscerri.ytdl.util

import android.content.res.Resources
import com.deniscerri.ytdl.R

/**
 * Turns raw engine output into the short stage text shown on the queue card.
 * Speed and remaining time appear only when the engine reports real values.
 * Returns null for lines that say nothing about the stage, so the caller keeps the previous text.
 */
internal object DownloadStageText {
    private val percent = Regex("""\[download]\s+(\d+(?:\.\d+)?)%""")
    private val speed = Regex("""\sat\s+(\S+/s)""")
    private val eta = Regex("""ETA\s+(\S+)""")

    private val resolvingPrefixes = listOf(
        "[youtube]", "[youtube:", "[info]", "[generic]", "[redirect]", "[debug]", "Extracting", "Downloading webpage",
        "Downloading player", "Downloading m3u8", "Downloading tv", "Downloading android", "Downloading ios",
        "Downloading web", "Downloading mpd", "Downloading JSON"
    )
    private val processingPrefixes = listOf(
        "[ExtractAudio]", "[VideoConvertor]", "[VideoRemuxer]", "[ffmpeg]", "[EmbedThumbnail]", "[Metadata]",
        "[Fixup", "[ThumbnailsConvertor]", "[EmbedSubtitle]", "[SponsorBlock]", "[ModifyChapters]", "[SplitChapters]"
    )

    fun describe(resources: Resources, line: String, progress: Int): String? {
        val text = line.trim()
        if (text.isEmpty()) return null
        if (text.startsWith("[download]")) {
            val match = percent.find(text) ?: return resources.getString(R.string.stage_downloading)
            val parts = mutableListOf("%" + match.groupValues[1].toDouble().toInt().coerceIn(0, 100))
            speed.find(text)?.groupValues?.get(1)?.let { parts.add(it) }
            eta.find(text)?.groupValues?.get(1)?.takeIf { !it.startsWith("Unknown", ignoreCase = true) }
                ?.let { parts.add(resources.getString(R.string.stage_eta_left, it)) }
            return parts.joinToString(" · ")
        }
        return when {
            text.startsWith("[Merger]") || text.contains("Merging formats") -> resources.getString(R.string.stage_merging)
            processingPrefixes.any { text.startsWith(it) } -> resources.getString(R.string.stage_processing)
            text.startsWith("[MoveFiles]") || text.startsWith("Moving file") -> resources.getString(R.string.stage_saving)
            text.startsWith("Scanning Files") -> resources.getString(R.string.stage_scanning)
            resolvingPrefixes.any { text.startsWith(it) } -> resources.getString(R.string.stage_resolving)
            else -> null
        }
    }
}
