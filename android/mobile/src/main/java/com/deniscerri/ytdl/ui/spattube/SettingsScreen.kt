package com.deniscerri.ytdl.ui.spattube

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.util.UpdateUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The settings that matter, in the new design. They read and write the same preference keys the engine already uses. */
@Composable
fun SettingsScreen(themeMode: String, onThemeChange: (String) -> Unit, onBack: () -> Unit, onAppUpdateFound: (com.deniscerri.ytdl.database.models.GithubRelease) -> Unit = {}) {
    val context = LocalContext.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var updating by remember { mutableStateOf(false) }
    var appUpdateMessage by remember { mutableStateOf<String?>(null) }
    var checkingAppUpdate by remember { mutableStateOf(false) }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }

    val runningText = stringResource(R.string.sp2_update_running)
    val doneText = stringResource(R.string.sp2_update_done)
    val currentText = stringResource(R.string.sp_current)
    val failedText = stringResource(R.string.sp2_update_failed)
    var more by remember { mutableStateOf(false) }
    var developer by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val defaultText = stringResource(R.string.sp2_default)

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background, contentColor = colors.onBackground) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SpIconButton(SpattubeIcons.Back, stringResource(R.string.sp2_back), onBack)
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.sp2_settings), style = MaterialTheme.typography.headlineMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            androidx.compose.runtime.key(revision) {
            Section(stringResource(R.string.sp2_sec_download)) {
                SwitchSetting(preferences, "quick_download", false, stringResource(R.string.sp2_set_quick), stringResource(R.string.sp2_set_quick_hint))
                RowDivider()
                StepperSetting(preferences, "concurrent_downloads", 1, 1, 6, stringResource(R.string.sp2_set_parallel), null)
                RowDivider()
                StepperSetting(preferences, "concurrent_fragments", 4, 1, 16, stringResource(R.string.sp2_set_fragments), stringResource(R.string.sp2_set_fragments_hint))
                RowDivider()
                SwitchSetting(preferences, "aria2", false, stringResource(R.string.sp2_set_aria), stringResource(R.string.sp2_set_aria_hint))
            }
            Section(stringResource(R.string.sp2_sec_output)) {
                ChoiceSetting(preferences, "video_format", "", stringResource(R.string.sp2_set_video_format),
                    listOf("" to defaultText, "mp4" to "MP4", "mkv" to "MKV", "webm" to "WEBM"))
                RowDivider()
                ChoiceSetting(preferences, "audio_format", "", stringResource(R.string.sp2_set_audio_format),
                    listOf("" to defaultText, "mp3" to "MP3", "m4a" to "M4A", "opus" to "OPUS"))
                RowDivider()
                SwitchSetting(preferences, "embed_thumbnail", false, stringResource(R.string.sp2_set_thumb), null)
                RowDivider()
                SwitchSetting(preferences, "add_chapters", false, stringResource(R.string.sp2_set_chapters), null)
                RowDivider()
                SwitchSetting(preferences, "embed_subtitles", false, stringResource(R.string.sp2_set_subs), null)
                RowDivider()
                SwitchSetting(preferences, "use_sponsorblock", false, stringResource(R.string.sp2_set_sponsor), null)
            }
            Section(stringResource(R.string.sp2_sec_look)) {
                ChoiceRow(
                    stringResource(R.string.sp2_set_theme),
                    listOf(
                        "system" to stringResource(R.string.sp2_theme_system),
                        "light" to stringResource(R.string.sp2_theme_light),
                        "dark" to stringResource(R.string.sp2_theme_dark),
                        "contrast" to stringResource(R.string.sp_contrast)
                    ),
                    themeMode, onThemeChange
                )
                if (Build.VERSION.SDK_INT >= 33) {
                    RowDivider()
                    SettingRow(stringResource(R.string.sp2_set_language), stringResource(R.string.sp2_set_language_hint), onClick = {
                        context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.parse("package:" + context.packageName)))
                    })
                } else {
                    val currentLocale = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().get(0)?.language.orEmpty()
                    ChoiceRow(stringResource(R.string.sp2_set_language),
                        listOf("" to stringResource(R.string.sp2_theme_system), "tr" to "Türkçe", "en" to "English"), currentLocale) { tag ->
                        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.forLanguageTags(tag))
                    }
                }
            }
            Section(stringResource(R.string.sp2_sec_engine)) {
                SwitchSetting(preferences, "auto_update_ytdlp", true, stringResource(R.string.sp2_set_auto_update), null)
                RowDivider()
                SettingRow(stringResource(R.string.sp2_set_update_now), updateMessage, onClick = {
                    if (!updating) {
                        updating = true
                        updateMessage = runningText
                        scope.launch {
                            val result = try {
                                withContext(Dispatchers.IO) { UpdateUtil(context).updateYTDL() }
                            } catch (e: Exception) {
                                null
                            }
                            updateMessage = when (result?.status) {
                                UpdateUtil.YTDLPUpdateStatus.DONE -> doneText
                                UpdateUtil.YTDLPUpdateStatus.PROCESSING -> runningText
                                UpdateUtil.YTDLPUpdateStatus.ALREADY_UP_TO_DATE -> currentText
                                else -> failedText
                            }
                            updating = false
                        }
                    }
                })
            }
            Section(stringResource(R.string.sp_more)) {
                SettingRow(stringResource(R.string.sp_more), onClick = { more = !more })
                if (more) {
                    ArraySetting(preferences, "youtube_data_fetching_extractor", R.string.data_fetching_extractor_youtube, R.array.data_fetching_extractor_youtube, R.array.data_fetching_extractor_youtube_values, "YT_DLP", false)
                    ArraySetting(preferences, "formats_source", R.string.format_source, R.array.formats_source, R.array.formats_source_values, "yt-dlp", false)
                    ArraySetting(preferences, "history_quick_action", R.string.history_quick_action, R.array.history_quick_action_entries, R.array.history_quick_action_values, "share", false)
                    SwitchSetting(preferences, "show_quick_download_share", false, stringResource(R.string.show_quick_download_share_menu), null)
                    SwitchSetting(preferences, "show_count_downloads", true, stringResource(R.string.show_download_count), null)
                    SwitchSetting(preferences, "remember_download_type", false, stringResource(R.string.remember_download_type), null)
                    ArraySetting(preferences, "sponsorblock_filters", R.string.use_sponsorblock, R.array.sponsorblock_settings_entries, R.array.sponsorblock_settings_values, "", true)
                    TextSetting(preferences, "sponsorblock_url", stringResource(R.string.sponsorblock_api_url), "")
                    ArraySetting(preferences, "audio_language", R.string.preferred_audio_language, R.array.language_names, R.array.language_codes, "", false)
                    TextSetting(preferences, "subs_lang", stringResource(R.string.subtitle_languages), ".*-orig")
                    ArraySetting(preferences, "video_codec", R.string.preferred_video_codec, R.array.video_codec, R.array.video_codec_values, "", false)
                    ArraySetting(preferences, "video_quality", R.string.video_quality, R.array.video_formats, R.array.video_formats_values, "best", false)
                    SwitchSetting(preferences, "update_app", true, stringResource(R.string.update_app), null)
                    ChoiceSetting(preferences, "audio_bitrate", "", stringResource(R.string.bitrate), listOf("" to defaultText, "64K" to "64 kbps", "128K" to "128 kbps", "192K" to "192 kbps"))
                }
            }
            Section(stringResource(R.string.spattube_developer)) {
                SettingRow(stringResource(R.string.spattube_developer), onClick = { developer = !developer })
                if (developer) {
                    ArraySetting(preferences, "hide_thumbnails", R.string.hide_thumbnails, R.array.hide_thumbnail, R.array.hide_thumbnail_values, "", true)
                    TextSetting(preferences, "file_name_template", stringResource(R.string.file_name_template), "%(uploader).30B - %(title).170B")
                    TextSetting(preferences, "file_name_template_audio", stringResource(R.string.file_name_template), "%(uploader).30B - %(title).170B")
                    SwitchSetting(preferences, "use_cookies", false, stringResource(R.string.use_cookies), null)
                    TextSetting(preferences, "proxy", stringResource(R.string.socks5_proxy), "")
                    TextSetting(preferences, "limit_rate", stringResource(R.string.limit_rate), "")
                    TextSetting(preferences, "buffer_size", stringResource(R.string.buffer_size), "")
                    SwitchSetting(preferences, "log_downloads", false, stringResource(R.string.log_downloads), null)
                    SwitchSetting(preferences, "force_keyframes", false, stringResource(R.string.force_keyframes), null)
                    SwitchSetting(preferences, "embed_lyrics", false, stringResource(R.string.embed_lyrics), null)
                    ArraySetting(preferences, "audio_codec", R.string.preferred_audio_codec, R.array.audio_codec, R.array.audio_codec_values, "", false)
                    SwitchSetting(preferences, "prefer_container_over_codec_audio", false, stringResource(R.string.prefer_container_over_codec_audio), null)
                    SwitchSetting(preferences, "recode_video", false, stringResource(R.string.recode_video), null)
                    SwitchSetting(preferences, "compatible_video", false, stringResource(R.string.video_compatible), null)
                    TextSetting(preferences, "format_id", stringResource(R.string.preferred_format_id), "")
                    ArraySetting(preferences, "internal_plugin_ffmpeg_preset", R.string.internal_plugin_ffmpeg_preset, R.array.internal_plugin_ffmpeg_preset, R.array.internal_plugin_ffmpeg_preset_values, "", false)
                    ArraySetting(preferences, "preferred_format_size", R.string.preferred_format_size, R.array.preferred_format_size, R.array.preferred_format_size_values, "", false)
                    ArraySetting(preferences, "preferred_format_size_audio", R.string.preferred_format_size_audio, R.array.preferred_format_size, R.array.preferred_format_size_values, "", false)
                    TextSetting(preferences, "youtube_other_extractor_args", stringResource(R.string.other_youtube_extractor_args), "")
                    SwitchSetting(preferences, "use_header", false, stringResource(R.string.user_agent_header), null)
                    TextSetting(preferences, "useragent_header", "User-Agent", "")
                }
            }
            Section(stringResource(R.string.sp2_sec_about)) {
                SettingRow("Spattube", stringResource(R.string.sp2_about_version, version))
                RowDivider()
                SettingRow(
                    stringResource(R.string.sp_check_app_update),
                    appUpdateMessage ?: if (checkingAppUpdate) runningText else null,
                    onClick = if (checkingAppUpdate) null else ({
                        checkingAppUpdate = true
                        appUpdateMessage = runningText
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                runCatching { UpdateUtil(context).tryGetNewVersion() }.getOrElse { Result.failure(it) }
                            }
                            checkingAppUpdate = false
                            val release = res.getOrNull()
                            if (release != null) {
                                appUpdateMessage = release.tag_name
                                onAppUpdateFound(release)
                            } else {
                                val msg = res.exceptionOrNull()?.message.orEmpty()
                                appUpdateMessage = if (msg == context.getString(R.string.you_are_in_latest_version)) currentText
                                else msg.ifBlank { failedText }
                            }
                        }
                    })
                )
                RowDivider()
                SettingRow(stringResource(R.string.sp2_about_credit), "github.com/deniscerri/ytdlnis", onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/deniscerri/ytdlnis")))
                })
                RowDivider()
                SettingRow("GitHub", "JrSpatt/Spattube", onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JrSpatt/Spattube")))
                })
                RowDivider()
                SettingRow(stringResource(R.string.sp2_about_license), "GPLv3", onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.gnu.org/licenses/gpl-3.0.html")))
                })
            }
            SettingRow(stringResource(R.string.reset_preferences_sp), onClick = { reset = true })
            }
            if (reset) {
                androidx.compose.material3.AlertDialog(onDismissRequest = { reset = false },
                    title = { Text(stringResource(R.string.reset_preferences_sp)) },
                    text = { Text(stringResource(R.string.sp_reset_hint)) },
                    confirmButton = { androidx.compose.material3.TextButton(onClick = {
                        val edit = preferences.edit()
                        for (key in resetKeys) edit.remove(key)
                        edit.apply()
                        (context.applicationContext as com.deniscerri.ytdl.App).ensurePreferenceDefaults()
                        onThemeChange("system")
                        context.packageManager.setComponentEnabledSetting(android.content.ComponentName(context, "com.deniscerri.ytdl.quickDownloadShareAlias"), android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, android.content.pm.PackageManager.DONT_KILL_APP)
                        revision++
                        reset = false
                    }) { Text(stringResource(android.R.string.ok)) } },
                    dismissButton = { androidx.compose.material3.TextButton(onClick = { reset = false }) { Text(stringResource(android.R.string.cancel)) } })
            }
        }
    }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.primary, modifier = Modifier.padding(start = 6.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface) { Column { content() } }
    }
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

@Composable
private fun SettingRow(title: String, subtitle: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    val base = Modifier.fillMaxWidth()
    val modifier = if (onClick != null) {
        base.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
    } else base
    Row(modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

@Composable
private fun SwitchSetting(preferences: SharedPreferences, key: String, default: Boolean, title: String, subtitle: String?) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(preferences.getBoolean(key, default)) }
    SettingRow(title, subtitle, onClick = {
        on = !on
        preferences.edit().putBoolean(key, on).apply()
        if (key == "show_quick_download_share") {
            val mode = if (on) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            context.packageManager.setComponentEnabledSetting(android.content.ComponentName(context, "com.deniscerri.ytdl.quickDownloadShareAlias"), mode, android.content.pm.PackageManager.DONT_KILL_APP)
        }
    }) { Switch(checked = on, onCheckedChange = null) }
}

@Composable
private fun StepperSetting(preferences: SharedPreferences, key: String, default: Int, min: Int, max: Int, title: String, subtitle: String?) {
    var value by remember {
        mutableIntStateOf(runCatching { preferences.getInt(key, default) }.getOrDefault(default).coerceIn(min, max))
    }
    fun change(next: Int) {
        value = next.coerceIn(min, max)
        preferences.edit().putInt(key, value).apply()
    }
    SettingRow(title, subtitle) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−") { change(value - 1) }
            Text(value.toString(), modifier = Modifier.width(34.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            StepButton("+") { change(value + 1) }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun ChoiceSetting(preferences: SharedPreferences, key: String, default: String, title: String, options: List<Pair<String, String>>) {
    var selected by remember { mutableStateOf(preferences.getString(key, default) ?: default) }
    ChoiceRow(title, options, selected) { value ->
        selected = value
        preferences.edit().putString(key, value).apply {
            if (key == "video_quality") remove("sp2_last_video_quality")
            if (key == "audio_bitrate") remove("sp2_last_audio_quality")
            if (key == "audio_format") remove("sp2_last_audio_container")
            if (key == "video_format") remove("sp2_last_video_container")
        }.apply()
    }
}

@Composable
private fun ChoiceRow(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, label) -> SpChip(label, selected == value) { onSelect(value) } }
        }
    }
}

@Composable
private fun TextSetting(prefs: SharedPreferences, key: String, title: String, default: String) {
    var open by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf(prefs.getString(key, default) ?: default) }
    SettingRow(title, onClick = { open = true })
    if (open) {
        var draft by remember { mutableStateOf(value) }
        androidx.compose.material3.AlertDialog(onDismissRequest = { open = false },
            title = { Text(title) },
            text = { androidx.compose.material3.OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                value = draft.trim()
                prefs.edit().putString(key, value).apply()
                open = false
            }) { Text(stringResource(android.R.string.ok)) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) } })
    }
}

@Composable
private fun ArraySetting(prefs: SharedPreferences, key: String, title: Int, labels: Int, values: Int, default: String, multiple: Boolean) {
    val entries = androidx.compose.ui.res.stringArrayResource(labels).toList().zip(androidx.compose.ui.res.stringArrayResource(values).toList())
    var open by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf(if (multiple) prefs.getStringSet(key, emptySet()).orEmpty().toSet() else setOf(prefs.getString(key, default) ?: default)) }
    SettingRow(stringResource(title), entries.filter { it.second in value }.joinToString { it.first }, onClick = { open = true })
    if (open) androidx.compose.material3.AlertDialog(onDismissRequest = { open = false }, title = { Text(stringResource(title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            entries.forEach { (label, token) ->
                SpChip(label, token in value) {
                    value = if (!multiple) setOf(token) else if (token in value) value - token else value + token
                    val edit = prefs.edit()
                    if (multiple) edit.putStringSet(key, value) else edit.putString(key, token)
                    if (key == "video_quality") edit.remove("sp2_last_video_quality")
                    edit.apply()
                    if (!multiple) open = false
                }
            }
        } }, confirmButton = { androidx.compose.material3.TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.ok)) } })
}

private val resetKeys = setOf(
    "add_chapters",
    "aria2",
    "audio_bitrate",
    "audio_codec",
    "audio_format",
    "audio_language",
    "auto_update_ytdlp",
    "buffer_size",
    "compatible_video",
    "concurrent_downloads",
    "concurrent_fragments",
    "embed_lyrics",
    "embed_subtitles",
    "embed_thumbnail",
    "file_name_template",
    "file_name_template_audio",
    "force_keyframes",
    "format_id",
    "formats_source",
    "hide_thumbnails",
    "history_quick_action",
    "internal_plugin_ffmpeg_preset",
    "last_used_download_type",
    "limit_rate",
    "log_downloads",
    "prefer_container_over_codec_audio",
    "preferred_format_size",
    "preferred_format_size_audio",
    "proxy",
    "quick_download",
    "recode_video",
    "remember_download_type",
    "show_count_downloads",
    "show_quick_download_share",
    "sp2_last_audio",
    "sp2_last_audio_container",
    "sp2_last_audio_quality",
    "sp2_last_video_container",
    "sp2_last_video_quality",
    "spattube_defaults",
    "sponsorblock_filters",
    "sponsorblock_url",
    "subs_lang",
    "update_app",
    "use_cookies",
    "use_header",
    "use_sponsorblock",
    "useragent_header",
    "video_codec",
    "video_format",
    "video_quality",
    "youtube_data_fetching_extractor",
    "youtube_other_extractor_args",
    "ytdlnis_theme"
)
