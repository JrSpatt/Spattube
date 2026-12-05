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
fun SettingsScreen(themeMode: String, onThemeChange: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var updating by remember { mutableStateOf(false) }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }

    val runningText = stringResource(R.string.sp2_update_running)
    val doneText = stringResource(R.string.sp2_update_done)
    val failedText = stringResource(R.string.sp2_update_failed)
    val defaultText = stringResource(R.string.sp2_default)

    Column(Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.statusBars)) {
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
            Section(stringResource(R.string.sp2_sec_download)) {
                SwitchSetting(preferences, "quick_download", true, stringResource(R.string.sp2_set_quick), stringResource(R.string.sp2_set_quick_hint))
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
                        "dark" to stringResource(R.string.sp2_theme_dark)
                    ),
                    themeMode, onThemeChange
                )
                if (Build.VERSION.SDK_INT >= 33) {
                    RowDivider()
                    SettingRow(stringResource(R.string.sp2_set_language), stringResource(R.string.sp2_set_language_hint), onClick = {
                        context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.parse("package:" + context.packageName)))
                    })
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
                            updateMessage = if (result == null || result.status == UpdateUtil.YTDLPUpdateStatus.ERROR) failedText else doneText
                            updating = false
                        }
                    }
                })
            }
            Section(stringResource(R.string.sp2_sec_about)) {
                SettingRow("Spattube", stringResource(R.string.sp2_about_version, version))
                RowDivider()
                SettingRow(stringResource(R.string.sp2_about_credit), "github.com/deniscerri/ytdlnis", onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/deniscerri/ytdlnis")))
                })
                RowDivider()
                SettingRow(stringResource(R.string.sp2_about_license), "GPLv3", onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.gnu.org/licenses/gpl-3.0.html")))
                })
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
    var on by remember { mutableStateOf(preferences.getBoolean(key, default)) }
    SettingRow(title, subtitle, onClick = {
        on = !on
        preferences.edit().putBoolean(key, on).apply()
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
        preferences.edit().putString(key, value).apply()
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
