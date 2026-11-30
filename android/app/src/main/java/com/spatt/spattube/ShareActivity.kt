package com.spatt.spattube

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun downloadUrl(text: String): String? {
    val candidate = Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(text)?.value ?: return null
    val parsed = Uri.parse(candidate)
    return candidate.takeIf { !parsed.host.isNullOrBlank() }
}

class ShareActivity : AppCompatActivity() {
    override fun onStart() {
        super.onStart()
        window.setGravity(Gravity.BOTTOM)
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private lateinit var url: String
    private lateinit var info: Engine.Info
    private lateinit var tvTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var progress: ProgressBar
    private lateinit var content: View
    private lateinit var rbAudio: RadioButton
    private lateinit var rgMode: RadioGroup
    private lateinit var spQuality: Spinner
    private lateinit var spExt: Spinner

    private val perm = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_share)

        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        url = downloadUrl(text) ?: run {
            Toast.makeText(this, R.string.invalid_download_link, Toast.LENGTH_SHORT).show()
            finish(); return
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) perm.launch(Manifest.permission.POST_NOTIFICATIONS)

        tvTitle = findViewById(R.id.tvTitle); tvStatus = findViewById(R.id.tvStatus)
        progress = findViewById(R.id.progress); content = findViewById(R.id.content)
        rbAudio = findViewById(R.id.rbAudio); rgMode = findViewById(R.id.rgMode)
        spQuality = findViewById(R.id.spQuality); spExt = findViewById(R.id.spExt)
        val btnUpdate = findViewById<Button>(R.id.btnUpdate)

        fun load(update: Boolean) = lifecycleScope.launch {
            btnUpdate.visibility = View.GONE
            progress.visibility = View.VISIBLE
            tvStatus.text = if (update) "Motor güncelleniyor…" else ""
            try {
                if (update) Engine.update(applicationContext)
                info = Engine.info(applicationContext, url)
                tvStatus.text = ""
                showOptions()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tvTitle.text = "Bilgi alınamadı"
                tvStatus.text = e.message?.take(200)
                progress.visibility = View.GONE
                btnUpdate.visibility = View.VISIBLE
            }
        }
        load(false)
        btnUpdate.setOnClickListener { load(true) }
        findViewById<Button>(R.id.btnDownload).setOnClickListener { startDownload() }
    }

    private fun adapter(l: List<String>) = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, l)

    private fun showOptions() {
        val p = Prefs.get(this)
        tvTitle.text = info.title
        progress.visibility = View.GONE
        content.visibility = View.VISIBLE

        spQuality.adapter = adapter(info.heights.map { "${it}p" })
        val lastH = p.getInt("height", 1080)
        val index = info.heights.indexOfFirst { it <= lastH }
        if (info.heights.isNotEmpty()) spQuality.setSelection(if (index >= 0) index else info.heights.lastIndex)

        fun fillExt() {
            val audio = rbAudio.isChecked
            val exts = if (audio) listOf("mp3", "m4a", "opus") else listOf("mp4", "mkv", "webm")
            spExt.adapter = adapter(exts)
            val last = p.getString(if (audio) "aext" else "vext", exts[0])
            spExt.setSelection(exts.indexOf(last).coerceAtLeast(0))
            spQuality.visibility = if (audio) View.GONE else View.VISIBLE
        }
        rgMode.setOnCheckedChangeListener { _, _ -> fillExt() }
        rbAudio.isEnabled = info.hasAudio
        findViewById<RadioButton>(R.id.rbVideo).isEnabled = info.heights.isNotEmpty()
        val useAudio = info.hasAudio && (info.heights.isEmpty() || p.getBoolean("audio", false))
        rgMode.check(if (useAudio) R.id.rbAudio else R.id.rbVideo)
        fillExt()
    }

    private fun startDownload() {
        val audio = rbAudio.isChecked
        val ext = spExt.selectedItem as String
        val h = if (audio) 0 else info.heights.getOrNull(spQuality.selectedItemPosition) ?: return
        Prefs.get(this).edit()
            .putBoolean("audio", audio).also { if (!audio) it.putInt("height", h) }
            .putString(if (audio) "aext" else "vext", ext).apply()

        val req = Req(url, info.title, audio, h, ext)
        ContextCompat.startForegroundService(this, req.putTo(Intent(this, DownloadService::class.java)))
        Toast.makeText(this, "İndirme başladı", Toast.LENGTH_SHORT).show()
        finish()
    }
}
