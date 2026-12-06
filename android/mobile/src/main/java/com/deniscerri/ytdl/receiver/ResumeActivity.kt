package com.deniscerri.ytdl.receiver

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.deniscerri.ytdl.database.viewmodel.DownloadViewModel
import com.deniscerri.ytdl.ui.spattube.SpattubeActivity
import com.deniscerri.ytdl.util.NotificationUtil
import kotlinx.coroutines.launch

class ResumeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            val id = intent.getIntExtra("itemID", 0)
            if (id > 0) {
                ViewModelProvider(this@ResumeActivity)[DownloadViewModel::class.java]
                    .reQueueDownloadItems(listOf(id.toLong())).join()
                NotificationUtil(this@ResumeActivity).cancelDownloadNotification(NotificationUtil.DOWNLOAD_RESUME_NOTIFICATION_ID + id)
            }
            startActivity(Intent(this@ResumeActivity, SpattubeActivity::class.java).putExtra("destination", "Queue"))
            finish()
        }
    }
}
