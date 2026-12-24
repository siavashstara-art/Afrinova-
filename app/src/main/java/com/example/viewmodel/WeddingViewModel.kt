package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.AiImageResult
import com.example.engine.AiImageStudioService
import com.example.engine.ImageProcessor
import com.example.engine.MediaExporter
import com.example.model.ExportFormat
import com.example.model.WeddingMood
import com.example.model.WeddingScene
import com.example.model.WeddingUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WeddingViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = AiImageStudioService()

    private val _uiState = MutableStateFlow(WeddingUiState())
    val uiState: StateFlow<WeddingUiState> = _uiState.asStateFlow()

    fun setBridePhoto(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageProcessor.decodeUriBitmap(getApplication(), uri)
            }
            if (bitmap == null) {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_load_error) }
                return@launch
            }
            _uiState.update {
                it.copy(
                    brideBitmap = bitmap,
                    errorMessage = null,
                )
            }
        }
    }

    fun setGroomPhoto(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageProcessor.decodeUriBitmap(getApplication(), uri)
            }
            if (bitmap == null) {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_load_error) }
                return@launch
            }
            _uiState.update {
                it.copy(
                    groomBitmap = bitmap,
                    errorMessage = null,
                )
            }
        }
    }

    fun swapPhotos() {
        _uiState.update {
            it.copy(
                brideBitmap = it.groomBitmap,
                groomBitmap = it.brideBitmap,
            )
        }
    }

    fun selectScene(scene: WeddingScene) {
        _uiState.update { it.copy(selectedScene = scene, errorMessage = null) }
    }

    fun selectMood(mood: WeddingMood) {
        _uiState.update { it.copy(selectedMood = mood) }
    }

    fun updateCustomDetails(details: String) {
        _uiState.update { it.copy(customDetails = details) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null) }
    }

    fun generateMontage() {
        val state = _uiState.value
        val bride = state.brideBitmap
        val groom = state.groomBitmap
        if (bride == null || groom == null) {
            _uiState.update { it.copy(statusMessageRes = R.string.msg_wedding_missing_photos) }
            return
        }
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.WEDDING)) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            val result = aiService.createWeddingMontage(
                brideBitmap = ImageProcessor.copyBitmap(bride),
                groomBitmap = ImageProcessor.copyBitmap(groom),
                scenePrompt = state.selectedScene.promptEn,
                moodPrompt = state.selectedMood.promptEn,
                customDetails = state.customDetails.trim(),
            )
            when (result) {
                is AiImageResult.Success -> {
                    com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.WEDDING)
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            resultBitmap = result.bitmap,
                            errorMessage = null,
                        )
                    }
                }
                is AiImageResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun saveResultToGallery() {
        val bmp = _uiState.value.resultBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val uri = withContext(Dispatchers.IO) {
                MediaExporter.saveToGallery(getApplication(), bmp, ExportFormat.JPEG_HIGH)
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    statusMessageRes = if (uri != null) R.string.msg_saved_gallery else R.string.msg_save_error,
                )
            }
        }
    }

    fun shareResult() {
        val bmp = _uiState.value.resultBitmap ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                MediaExporter.shareImage(getApplication(), bmp, ExportFormat.JPEG_HIGH)
            }
            if (!ok) {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_save_error) }
            }
        }
    }
}
