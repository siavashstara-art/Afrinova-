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
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.FeatureId
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
import com.example.offline.wedding.OfflineWeddingCompositor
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
        val app = getApplication<Application>()
        val decision = EngineSelector.select(
            featureId = FeatureId.WEDDING_MONTAGE,
            privacyMode = PrivacyModeStore.getMode(app),
            isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
            consent = PrivacyModeStore.getConsent(app),
            requiresImageUpload = true,
        )
        when (decision) {
            is SelectionDecision.UseEngine -> if (decision.engine == EngineKind.LOCAL_OFFLINE) {
                generateOfflineMontage(decision.fallbackNote)
                return
            }
            is SelectionDecision.Blocked -> {
                generateOfflineMontage(decision.messageFa)
                return
            }
        }

        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(app, com.example.engine.QuotaFeature.WEDDING)) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null, offlineNote = null) }
            val result = aiService.createWeddingMontage(
                brideBitmap = ImageProcessor.copyBitmap(bride),
                groomBitmap = ImageProcessor.copyBitmap(groom),
                scenePrompt = state.selectedScene.promptEn,
                moodPrompt = state.selectedMood.promptEn,
                customDetails = state.customDetails.trim(),
            )
            when (result) {
                is AiImageResult.Success -> {
                    com.example.engine.UsageQuotaManager.recordSuccess(app, com.example.engine.QuotaFeature.WEDDING)
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            resultBitmap = result.bitmap,
                            errorMessage = null,
                            isOfflineResult = false,
                            offlineNote = null,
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

    fun generateOfflineMontage(fallbackNote: String? = null) {
        val state = _uiState.value
        val bride = state.brideBitmap
        val groom = state.groomBitmap
        if (bride == null || groom == null) {
            _uiState.update { it.copy(statusMessageRes = R.string.msg_wedding_missing_photos) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            val outcome = OfflineWeddingCompositor.composeLayeredMontage(
                context = getApplication(),
                brideBitmap = bride,
                groomBitmap = groom,
                scene = state.selectedScene,
                mood = state.selectedMood,
            )
            when (outcome) {
                is EngineOutcome.Success -> _uiState.update {
                    it.copy(
                        isGenerating = false,
                        resultBitmap = outcome.value,
                        errorMessage = null,
                        isOfflineResult = true,
                        offlineNote = fallbackNote,
                        statusMessageRes = R.string.wedding_offline_ready,
                    )
                }
                is EngineOutcome.FallbackSuccess -> _uiState.update {
                    it.copy(
                        isGenerating = false,
                        resultBitmap = outcome.value,
                        errorMessage = null,
                        isOfflineResult = true,
                        offlineNote = fallbackNote ?: outcome.reason,
                        statusMessageRes = R.string.wedding_offline_ready,
                    )
                }
                is EngineOutcome.Failure -> _uiState.update {
                    it.copy(isGenerating = false, errorMessage = outcome.message)
                }
                EngineOutcome.Cancelled -> _uiState.update { it.copy(isGenerating = false) }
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
