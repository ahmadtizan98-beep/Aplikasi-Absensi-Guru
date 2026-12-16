package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.SchoolConfig
import com.example.data.repository.ConfigRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class SettingsUiState(
    val isTestingWebhook: Boolean = false,
    val testWebhookMessage: String? = null,
    val isSavedSuccess: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val configRepo = ConfigRepository(db.configDao())

    val config: StateFlow<SchoolConfig?> = configRepo.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun updateConfig(updated: SchoolConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            configRepo.updateConfig(updated)
            _uiState.value = _uiState.value.copy(isSavedSuccess = true)
        }
    }

    fun dismissSavedSuccess() {
        _uiState.value = _uiState.value.copy(isSavedSuccess = false)
    }

    fun dismissTestMessage() {
        _uiState.value = _uiState.value.copy(testWebhookMessage = null)
    }

    fun testWebhookUrl(url: String) {
        if (url.isBlank()) {
            _uiState.value = _uiState.value.copy(testWebhookMessage = "Harap masukkan URL Webhook terlebih dahulu.")
            return
        }

        _uiState.value = _uiState.value.copy(isTestingWebhook = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder().url(url).build()
                val response = client.newCall(req).execute()
                _uiState.value = _uiState.value.copy(
                    isTestingWebhook = false,
                    testWebhookMessage = if (response.isSuccessful || response.code == 405 || response.code == 200) {
                        "Koneksi Berhasil! URL Webhook Google Apps Script dapat diakses."
                    } else {
                        "Server merespons kode: ${response.code}. Pastikan deployment diset 'Anyone'."
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isTestingWebhook = false,
                    testWebhookMessage = "Gagal terhubung: ${e.localizedMessage ?: "Periksa URL dan koneksi internet"}"
                )
            }
        }
    }
}
