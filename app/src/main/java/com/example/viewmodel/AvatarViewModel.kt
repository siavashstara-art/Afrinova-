package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.AiImageResult
import com.example.engine.AiImageStudioService
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.MediaExporter
import com.example.model.AvatarAccessory
import com.example.model.AvatarBodyType
import com.example.model.AvatarFacePrivacy
import com.example.model.AvatarGender
import com.example.model.AvatarSkinTone
import com.example.model.AvatarUiState
import com.example.model.ExportFormat
import com.example.model.PosterTemplate
import com.example.model.StudioBackgroundPresets
import com.example.model.VideoCoverStyle
import com.example.model.VideoFaceMask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AvatarViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = AiImageStudioService()

    private val _uiState = MutableStateFlow(AvatarUiState())
    val uiState: StateFlow<AvatarUiState> = _uiState.asStateFlow()
    private var previewJob: Job? = null

    fun selectGender(gender: AvatarGender) {
        _uiState.update { it.copy(gender = gender) }
    }

    fun selectBodyType(bodyType: AvatarBodyType) {
        _uiState.update { it.copy(bodyType = bodyType) }
    }

    fun selectSkinTone(skinTone: AvatarSkinTone) {
        _uiState.update { it.copy(skinTone = skinTone) }
    }

    fun loadGarmentPhoto(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                ImageProcessor.decodeUriBitmap(getApplication(), uri)
            }
            if (bmp == null) {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_load_error) }
                return@launch
            }
            _uiState.update { it.copy(garmentBitmap = bmp, errorMessage = null) }
        }
    }

    fun clearGarmentPhoto() {
        _uiState.update { it.copy(garmentBitmap = null) }
    }

    fun updateGarmentDescription(text: String) {
        _uiState.update { it.copy(garmentDescription = text) }
    }

    fun toggleAccessory(accessory: AvatarAccessory) {
        _uiState.update { state ->
            val updated = state.selectedAccessories.toMutableSet()
            if (!updated.add(accessory)) {
                updated.remove(accessory)
            }
            state.copy(selectedAccessories = updated)
        }
    }

    fun selectBgPreset(presetId: String) {
        _uiState.update { it.copy(selectedBgPresetId = presetId, errorMessage = null) }
    }

    fun updateCustomBgPrompt(prompt: String) {
        _uiState.update { it.copy(customBgPrompt = prompt) }
    }

    fun selectFacePrivacy(privacy: AvatarFacePrivacy) {
        _uiState.update { it.copy(facePrivacy = privacy) }
        rebuildFinalPreview()
    }

    fun setPosterMode(enabled: Boolean) {
        _uiState.update { it.copy(enablePosterMode = enabled) }
        rebuildFinalPreview()
    }

    fun updatePosterBrand(brand: String) {
        _uiState.update { it.copy(posterBrand = brand) }
        rebuildFinalPreview()
    }

    fun updatePosterPrice(price: String) {
        _uiState.update { it.copy(posterPrice = price) }
        rebuildFinalPreview()
    }

    fun updatePosterTagline(tagline: String) {
        _uiState.update { it.copy(posterTagline = tagline) }
        rebuildFinalPreview()
    }

    fun selectPosterTemplate(template: PosterTemplate) {
        _uiState.update { it.copy(posterTemplate = template) }
        rebuildFinalPreview()
    }

    fun updatePosterDiscountTag(tag: String) {
        _uiState.update { it.copy(posterDiscountTag = tag) }
        rebuildFinalPreview()
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null) }
    }

    fun generateAvatar() {
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.AVATAR)) {
            return
        }
        val state = _uiState.value
        val bgPreset = StudioBackgroundPresets.firstOrNull { it.id == state.selectedBgPresetId }
        val bgPrompt = if (state.customBgPrompt.isNotBlank()) {
            state.customBgPrompt.trim()
        } else {
            bgPreset?.promptEn ?: StudioBackgroundPresets.first().promptEn
        }
        val accessoriesText = state.selectedAccessories.joinToString(", ") { it.promptEn }
        val faceNote = when (state.facePrivacy) {
            AvatarFacePrivacy.NONE -> ""
            AvatarFacePrivacy.PIXELATE -> "Ensure the model's face is clearly visible in frontal framing so a privacy pixelation mask can be applied cleanly afterward."
            AvatarFacePrivacy.BLUR -> "Ensure the model's face is clearly framed so a soft privacy blur mask can be applied cleanly afterward."
            AvatarFacePrivacy.ROSE -> "Ensure the model's face is centered cleanly so a decorative botanical rose privacy emblem can cover it naturally."
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            val result = aiService.generateAvatarTryOn(
                genderPrompt = state.gender.promptEn,
                bodyTypePrompt = state.bodyType.promptEn,
                skinTonePrompt = state.skinTone.promptEn,
                garmentBitmap = state.garmentBitmap?.let { ImageProcessor.copyBitmap(it) },
                garmentDescription = state.garmentDescription.trim(),
                accessoriesPrompt = accessoriesText,
                backgroundPrompt = bgPrompt,
                facePrivacyNote = faceNote,
            )
            when (result) {
                is AiImageResult.Success -> {
                    com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.AVATAR)
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            rawResultBitmap = result.bitmap,
                            errorMessage = null,
                        )
                    }
                    rebuildFinalPreview()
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

    private fun rebuildFinalPreview() {
        val state = _uiState.value
        val raw = state.rawResultBitmap ?: return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                var working: Bitmap = ImageProcessor.copyBitmap(raw)

                // Apply face privacy anonymization (real on-device face detection + fallback upper-head oval)
                if (state.facePrivacy != AvatarFacePrivacy.NONE) {
                    val detected = ImageProcessor.detectFacesInBitmap(working, maxFaces = 2)
                    val targetMasks = if (detected.isNotEmpty()) {
                        detected
                    } else {
                        // Gentle fallback targeting the standard upper-center head region for editorial portraits
                        listOf(
                            VideoFaceMask(
                                id = 1L,
                                leftNorm = 0.36f,
                                topNorm = 0.05f,
                                rightNorm = 0.64f,
                                bottomNorm = 0.25f,
                                isOval = true,
                            ),
                        )
                    }
                    val style = when (state.facePrivacy) {
                        AvatarFacePrivacy.PIXELATE -> VideoCoverStyle.PIXELATE
                        AvatarFacePrivacy.BLUR -> VideoCoverStyle.BLUR
                        AvatarFacePrivacy.ROSE -> VideoCoverStyle.ROSE
                        AvatarFacePrivacy.NONE -> VideoCoverStyle.PIXELATE
                    }
                    val masked = ImageProcessor.applyVideoFrameMasks(
                        source = working,
                        masks = targetMasks,
                        style = style,
                        pixelBlockSize = 22,
                        blurStrength = 24,
                        boldGrid = true,
                        solidColorArgb = android.graphics.Color.BLACK,
                    )
                    working.recycle()
                    working = masked
                }

                // Compose crisp Persian RTL promotional poster overlay if enabled
                val wm = BrandPrefs.getActiveWatermark(getApplication())
                if (state.enablePosterMode) {
                    val poster = MediaExporter.composePromoPosterBitmap(
                        context = getApplication(),
                        source = working,
                        brandName = state.posterBrand,
                        priceText = state.posterPrice,
                        tagline = state.posterTagline,
                        template = state.posterTemplate,
                        discountTag = state.posterDiscountTag,
                        watermarkText = wm,
                    )
                    if (poster != working) working.recycle()
                    working = poster
                } else if (wm.isNotBlank()) {
                    val stamped = MediaExporter.applyWatermarkCopy(getApplication(), working, wm)
                    if (stamped != working) working.recycle()
                    working = stamped
                }
                working
            }
            _uiState.update { it.copy(finalPreviewBitmap = rendered) }
        }
    }

    fun savePosterToGallery() {
        val bmp = _uiState.value.finalPreviewBitmap ?: _uiState.value.rawResultBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val uri = withContext(Dispatchers.IO) {
                MediaExporter.saveToGallery(getApplication(), bmp, ExportFormat.JPEG_HIGH)
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    statusMessageRes = if (uri != null) R.string.msg_poster_saved else R.string.msg_save_error,
                )
            }
        }
    }

    fun sharePosterToTelegram() {
        val state = _uiState.value
        val bmp = state.finalPreviewBitmap ?: state.rawResultBitmap ?: return
        val caption = buildList {
            if (state.posterBrand.isNotBlank()) add(state.posterBrand.trim())
            if (state.posterPrice.isNotBlank()) add(state.posterPrice.trim())
            if (state.posterTagline.isNotBlank()) add(state.posterTagline.trim())
        }.joinToString(" | ")
        viewModelScope.launch {
            val openedDirect = withContext(Dispatchers.IO) {
                MediaExporter.shareToTelegram(getApplication(), bmp, caption)
            }
            if (!openedDirect) {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_share_fallback) }
            }
        }
    }

    fun sharePosterToInstagramStory() {
        val bmp = _uiState.value.finalPreviewBitmap ?: _uiState.value.rawResultBitmap ?: return
        viewModelScope.launch {
            val openedDirect = withContext(Dispatchers.IO) {
                MediaExporter.shareToInstagramStory(getApplication(), bmp)
            }
            if (!openedDirect) {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_share_fallback) }
            }
        }
    }
}
