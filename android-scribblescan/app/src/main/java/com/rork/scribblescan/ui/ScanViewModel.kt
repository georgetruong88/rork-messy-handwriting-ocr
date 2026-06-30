package com.rork.scribblescan.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rork.scribblescan.data.Language
import com.rork.scribblescan.data.OcrService
import com.rork.scribblescan.data.ScanRepository
import com.rork.scribblescan.data.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the live scan flow on the home screen. */
sealed interface ScanStage {
    data object Idle : ScanStage
    data class Preparing(val bitmap: Bitmap) : ScanStage
    data class Scanning(val bitmap: Bitmap) : ScanStage
    data class Error(val bitmap: Bitmap?, val message: String) : ScanStage
}

data class ScanUiState(
    val stage: ScanStage = ScanStage.Idle,
    val selectedLanguage: Language = Language.AUTO,
    val history: List<ScanResult> = emptyList(),
    val activeResultId: String? = null,
)

class ScanViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = ScanRepository(app.applicationContext)
    private val ocrService = OcrService()

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(history = repository.loadHistory()) }
    }

    fun selectLanguage(language: Language) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun resultById(id: String?): ScanResult? =
        _uiState.value.history.firstOrNull { it.id == id }

    fun scanFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = repository.loadBitmap(uri)
            if (bitmap == null) {
                _uiState.update {
                    it.copy(stage = ScanStage.Error(null, "Couldn't open that image. Try another one."))
                }
                return@launch
            }
            runScan(bitmap)
        }
    }

    fun scanFromBitmap(bitmap: Bitmap) {
        viewModelScope.launch { runScan(bitmap) }
    }

    private suspend fun runScan(bitmap: Bitmap) {
        _uiState.update { it.copy(stage = ScanStage.Preparing(bitmap), activeResultId = null) }
        val base64 = repository.toBase64(bitmap)
        _uiState.update { it.copy(stage = ScanStage.Scanning(bitmap)) }

        val language = _uiState.value.selectedLanguage
        val outcome = ocrService.transcribe(base64, language)

        outcome.onSuccess { response ->
            if (response.text.isBlank()) {
                _uiState.update {
                    it.copy(
                        stage = ScanStage.Error(
                            bitmap,
                            "No readable handwriting found. Try better lighting or a closer shot.",
                        )
                    )
                }
                return
            }
            val id = repository.newId()
            val imagePath = repository.saveImage(bitmap, id)
            val scan = ScanResult(
                id = id,
                imagePath = imagePath,
                text = response.text.trim(),
                detectedLanguage = response.language.ifBlank { "Unknown" },
                confidence = response.confidence,
                notes = response.notes.trim(),
                createdAt = System.currentTimeMillis(),
            )
            val history = repository.addScan(scan)
            _uiState.update {
                it.copy(stage = ScanStage.Idle, history = history, activeResultId = id)
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    stage = ScanStage.Error(
                        bitmap,
                        error.message ?: "Scanning failed. Please try again.",
                    )
                )
            }
        }
    }

    fun consumeActiveResult(): String? {
        val id = _uiState.value.activeResultId
        _uiState.update { it.copy(activeResultId = null) }
        return id
    }

    fun dismissError() {
        _uiState.update { it.copy(stage = ScanStage.Idle) }
    }

    fun deleteScan(id: String) {
        val history = repository.deleteScan(id)
        _uiState.update { it.copy(history = history) }
    }
}
