package com.deniscerri.ytdl.ui.spattube

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.core.packages.PackageBase
import com.deniscerri.ytdl.database.models.GithubRelease
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException

@Composable
internal fun AppUpdateDialog(release: GithubRelease, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(-1f) }
    var error by remember { mutableStateOf<String?>(null) }

    val noApkText = stringResource(R.string.sp_update_no_apk)
    val permissionText = stringResource(R.string.sp_update_permission)
    val failedText = stringResource(R.string.sp_action_failed)

    fun startInstall(apk: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            error = permissionText
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(install)
        return true
    }

    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text(stringResource(R.string.sp_update_available, release.tag_name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (release.body.isNotBlank()) {
                    Text(
                        release.body.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())
                    )
                }
                if (downloading) {
                    Text(stringResource(R.string.sp_update_downloading), style = MaterialTheme.typography.labelMedium)
                    if (progress >= 0f) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                error?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.sp_update_later)) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !downloading,
                onClick = {
                    val asset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    if (asset == null) {
                        error = noApkText
                        return@TextButton
                    }
                    error = null
                    downloading = true
                    progress = -1f
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            try {
                                val target = downloadApk(context, asset.browser_download_url) { pct ->
                                    progress = pct
                                }
                                Result.success(target)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Result.failure(e)
                            }
                        }
                        downloading = false
                        if (result.isFailure) {
                            error = result.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() } ?: failedText
                        } else if (startInstall(result.getOrThrow())) {
                            onDismiss()
                        }
                    }
                }
            ) { Text(stringResource(R.string.sp_update_install)) }
        }
    )
}

private fun downloadApk(context: Context, url: String, onProgress: (Float) -> Unit): File {
    val target = File(context.cacheDir, "spattube-update.apk")
    val temp = File(context.cacheDir, "spattube-update.apk.tmp")
    val req = Request.Builder().url(url).build()
    PackageBase.sharedClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
        val body = resp.body ?: throw IOException("Empty response")
        val total = body.contentLength()
        body.byteStream().use { input ->
            temp.outputStream().use { output ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                var copied = 0L
                while (input.read(buf).also { read = it } != -1) {
                    output.write(buf, 0, read)
                    copied += read
                    if (total > 0) onProgress((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                }
            }
        }
    }
    if (target.exists()) target.delete()
    if (!temp.renameTo(target)) {
        temp.copyTo(target, overwrite = true)
        temp.delete()
    }
    return target
}
