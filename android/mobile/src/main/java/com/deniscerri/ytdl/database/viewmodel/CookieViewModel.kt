package com.deniscerri.ytdl.database.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deniscerri.ytdl.database.DBManager
import com.deniscerri.ytdl.database.repository.CookieRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CookieViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CookieRepository(DBManager.getInstance(application).cookieDao, application)
    fun updateCookiesFile() = viewModelScope.launch(Dispatchers.IO) { repository.updateCookieFile() }
}
