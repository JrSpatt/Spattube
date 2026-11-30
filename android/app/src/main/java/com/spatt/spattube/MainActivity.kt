package com.spatt.spattube

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val link = findViewById<EditText>(R.id.etLink)
        val inspect = findViewById<Button>(R.id.btnInspect)
        fun openOptions() {
            val url = downloadUrl(link.text.toString())
            if (url == null) {
                link.error = getString(R.string.invalid_download_link)
                return
            }
            link.error = null
            startActivity(Intent(this, ShareActivity::class.java).putExtra(Intent.EXTRA_TEXT, url))
        }
        inspect.setOnClickListener { openOptions() }
        link.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_GO) return@setOnEditorActionListener false
            openOptions()
            true
        }

        val tv = findViewById<TextView>(R.id.tvInfo)
        val btn = findViewById<Button>(R.id.btnUpdate)
        fun refresh(update: Boolean) = lifecycleScope.launch {
            btn.isEnabled = false
            tv.text = if (update) "Motor güncelleniyor…" else "Motor hazırlanıyor…"
            try {
                val result = if (update) Engine.update(applicationContext) else null
                val version = Engine.version(applicationContext)
                tv.text = listOfNotNull("yt-dlp $version", result,
                    "Bir videoyu indirmek için Paylaş menüsünden Spattube’u seç.").joinToString("\n\n")
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { tv.text = e.message ?: "Motor hazırlanamadı." }
            finally { btn.isEnabled = true }
        }
        btn.setOnClickListener { refresh(true) }
        refresh(false)
    }
}
