package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.AiImageResult
import com.example.engine.AiImageStudioService
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.MediaExporter
import com.example.model.AfarineshEyeLens
import com.example.model.AfarineshHairColor
import com.example.model.AfarineshHairStyle
import com.example.model.AfarineshMakeupStyle
import com.example.model.AfarineshPromptBuilder
import com.example.model.AfarineshWardrobePreset
import com.example.model.AvatarAccessory
import com.example.model.AvatarBodyType
import com.example.model.AvatarFacePrivacy
import com.example.model.AvatarGender
import com.example.model.AvatarSkinTone
import com.example.model.AvatarUiState
import com.example.model.CatalogColorSwatch
import com.example.model.ExportFormat
import com.example.model.PosterTemplate
import com.example.model.SalesCaptionBuilder
import com.example.model.StudioBackgroundPresets
import com.example.model.VideoCoverStyle
import com.example.model.VideoFaceMask
import com.example.offline.fashion.FashionAvatarRequest
import com.example.offline.fashion.OfflineFashionAvatar
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.FeatureId
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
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
        _uiState.update { state ->
            val updatedPreset = when {
                gender == AvatarGender.MALE && !state.wardrobePreset.isMenswear && state.wardrobePreset != AfarineshWardrobePreset.GALLERY_TRYON -> {
                    AfarineshWardrobePreset.GROOM_CLASSIC_TUXEDO
                }
                gender == AvatarGender.FEMALE && state.wardrobePreset.isMenswear -> {
                    AfarineshWardrobePreset.SILK_EVENING_GOWN
                }
                else -> state.wardrobePreset
            }
            val updatedBg = if (gender == AvatarGender.MALE && state.selectedBgPresetId == StudioBackgroundPresets.first().id) {
                "groom_lounge"
            } else {
                state.selectedBgPresetId
            }
            state.copy(gender = gender, wardrobePreset = updatedPreset, selectedBgPresetId = updatedBg)
        }
    }

    fun selectBodyType(bodyType: AvatarBodyType) {
        _uiState.update { it.copy(bodyType = bodyType) }
    }

    fun selectSkinTone(skinTone: AvatarSkinTone) {
        _uiState.update { it.copy(skinTone = skinTone) }
    }

    fun selectWardrobePreset(preset: AfarineshWardrobePreset) {
        _uiState.update { it.copy(wardrobePreset = preset) }
    }

    fun selectEyeLens(eyeLens: AfarineshEyeLens) {
        _uiState.update { it.copy(eyeLens = eyeLens) }
    }

    fun selectMakeupStyle(makeupStyle: AfarineshMakeupStyle) {
        _uiState.update { it.copy(makeupStyle = makeupStyle) }
    }

    fun selectHairStyle(hairStyle: AfarineshHairStyle) {
        _uiState.update { it.copy(hairStyle = hairStyle) }
    }

    fun selectHairColor(hairColor: AfarineshHairColor) {
        _uiState.update { it.copy(hairColor = hairColor) }
    }

    fun updateSkinGlowAdjust(value: Float) {
        val clamped = value.coerceIn(-1f, 1f)
        _uiState.update { it.copy(skinGlowAdjust = clamped) }
        rebuildFinalPreview()
    }

    fun updateSilhouetteElongate(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _uiState.update { it.copy(silhouetteElongate = clamped) }
        rebuildFinalPreview()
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

    fun setCatalogEnabled(enabled: Boolean) {
        _uiState.update { it.copy(catalogOverlay = it.catalogOverlay.copy(enabled = enabled)) }
        rebuildFinalPreview()
    }

    fun updateCatalogProductCode(code: String) {
        _uiState.update { it.copy(catalogOverlay = it.catalogOverlay.copy(productCode = code)) }
        rebuildFinalPreview()
    }

    fun updateCatalogSizeRange(size: String) {
        _uiState.update { it.copy(catalogOverlay = it.catalogOverlay.copy(sizeRange = size)) }
        rebuildFinalPreview()
    }

    fun updateCatalogWholesalePrice(price: String) {
        _uiState.update { it.copy(catalogOverlay = it.catalogOverlay.copy(wholesalePrice = price)) }
        rebuildFinalPreview()
    }

    fun updateCatalogAntiCopyContact(contact: String) {
        _uiState.update { it.copy(catalogOverlay = it.catalogOverlay.copy(antiCopyContact = contact)) }
        rebuildFinalPreview()
    }

    fun updateCatalogShippingNote(note: String) {
        _uiState.update { it.copy(catalogOverlay = it.catalogOverlay.copy(shippingNote = note)) }
        rebuildFinalPreview()
    }

    fun toggleCatalogColorSwatch(swatch: CatalogColorSwatch) {
        _uiState.update { state ->
            val next = state.catalogOverlay.colorSwatches.toMutableSet()
            if (!next.add(swatch)) next.remove(swatch)
            state.copy(catalogOverlay = state.catalogOverlay.copy(colorSwatches = next))
        }
        rebuildFinalPreview()
    }

    fun notifyCaptionCopied() {
        _uiState.update { it.copy(statusMessageRes = R.string.catalog_caption_copied) }
    }

    fun buildSalesCaption(): String {
        val state = _uiState.value
        val isAlYasin = state.wardrobePreset == AfarineshWardrobePreset.INTIMATE_BOUTIQUE_MANNEQUIN ||
            state.selectedBgPresetId == "alyasin_showroom"
        return SalesCaptionBuilder.buildCaption(
            brandName = state.posterBrand,
            retailPrice = state.posterPrice,
            tagline = state.posterTagline,
            discountTag = state.posterDiscountTag,
            catalog = state.catalogOverlay,
            isMenswear = state.gender == AvatarGender.MALE || state.wardrobePreset.isMenswear,
            isAlYasinCatalog = isAlYasin,
        )
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null) }
    }

    fun generateAvatar() {
        val app = getApplication<Application>()
        val decision = EngineSelector.select(
            featureId = FeatureId.FASHION_AVATAR_AI,
            privacyMode = PrivacyModeStore.getMode(app),
            isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
            consent = PrivacyModeStore.getConsent(app),
            requiresImageUpload = true,
        )
        when (decision) {
            is SelectionDecision.UseEngine -> if (decision.engine == EngineKind.LOCAL_OFFLINE) {
                generateOfflineAvatar(decision.fallbackNote)
                return
            }
            is SelectionDecision.Blocked -> {
                generateOfflineAvatar(decision.messageFa)
                return
            }
        }

        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(app, com.example.engine.QuotaFeature.AVATAR)) {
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

        val beautyStylingPrompt = AfarineshPromptBuilder.buildBeautyAndHairPrompt(
            eyeLens = state.eyeLens,
            makeup = state.makeupStyle,
            hairStyle = state.hairStyle,
            hairColor = state.hairColor,
            skinGlowAdjust = state.skinGlowAdjust,
            silhouetteElongate = state.silhouetteElongate,
        )
        val resolvedOutfitDescription = AfarineshPromptBuilder.resolveOutfitDescription(
            preset = state.wardrobePreset,
            hasGalleryGarment = state.garmentBitmap != null,
            customDescription = state.garmentDescription,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null, offlineNote = null) }
            val result = aiService.generateAvatarTryOn(
                genderPrompt = state.gender.promptEn,
                bodyTypePrompt = state.bodyType.promptEn,
                skinTonePrompt = state.skinTone.promptEn,
                garmentBitmap = state.garmentBitmap?.let { ImageProcessor.copyBitmap(it) },
                garmentDescription = resolvedOutfitDescription,
                accessoriesPrompt = accessoriesText,
                backgroundPrompt = bgPrompt,
                facePrivacyNote = faceNote,
                beautyStylingPrompt = beautyStylingPrompt,
                usesCatalogMannequin = state.wardrobePreset.usesCatalogMannequin,
            )
            when (result) {
                is AiImageResult.Success -> {
                    com.example.engine.UsageQuotaManager.recordSuccess(app, com.example.engine.QuotaFeature.AVATAR)
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            rawResultBitmap = result.bitmap,
                            errorMessage = null,
                            isOfflineResult = false,
                            offlineNote = null,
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

    fun generateOfflineAvatar(fallbackNote: String? = null) {
        val state = _uiState.value
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            val baseResId = if (state.gender == AvatarGender.FEMALE) {
                R.drawable.img_afarinesh_muse_1798391225873
            } else {
                R.drawable.img_sample_studio_2_1798062090522
            }
            val baseBitmap = withContext(Dispatchers.IO) {
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                android.graphics.BitmapFactory.decodeResource(
                    app.resources,
                    baseResId,
                    opts,
                )
            }
            if (baseBitmap == null) {
                _uiState.update {
                    it.copy(isGenerating = false, statusMessageRes = R.string.msg_load_error)
                }
                return@launch
            }
            val garment = state.garmentBitmap
            val garmentScale = if (garment != null) {
                val targetW = baseBitmap.width * 0.62f
                (targetW / garment.width.coerceAtLeast(1)).coerceIn(0.2f, 2.5f)
            } else {
                1f
            }
            val outcome = OfflineFashionAvatar.renderLayeredAvatar(
                FashionAvatarRequest(
                    outputWidth = 768,
                    outputHeight = 1024,
                    baseAvatar = baseBitmap,
                    bodyType = state.bodyType,
                    skinTone = state.skinTone,
                    garment = garment,
                    garmentOffsetY = 96f,
                    garmentScale = garmentScale,
                ),
            )
            if (!baseBitmap.isRecycled) baseBitmap.recycle()

            when (outcome) {
                is EngineOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            rawResultBitmap = outcome.value.bitmap,
                            errorMessage = null,
                            isOfflineResult = true,
                            offlineNote = fallbackNote,
                            statusMessageRes = R.string.avatar_offline_ready,
                        )
                    }
                    rebuildFinalPreview()
                }
                is EngineOutcome.FallbackSuccess -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            rawResultBitmap = outcome.value.bitmap,
                            errorMessage = null,
                            isOfflineResult = true,
                            offlineNote = fallbackNote ?: outcome.reason,
                            statusMessageRes = R.string.avatar_offline_ready,
                        )
                    }
                    rebuildFinalPreview()
                }
                is EngineOutcome.Failure -> _uiState.update {
                    it.copy(isGenerating = false, errorMessage = outcome.message)
                }
                EngineOutcome.Cancelled -> _uiState.update { it.copy(isGenerating = false) }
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

                // Apply live skin fairness/bronze glow & gentle editorial silhouette elongation
                if (kotlin.math.abs(state.skinGlowAdjust) > 0.02f || state.silhouetteElongate > 0.05f) {
                    val refined = applyGlowAndSilhouetteAdjust(
                        source = working,
                        skinGlowAdjust = state.skinGlowAdjust,
                        silhouetteElongate = state.silhouetteElongate,
                    )
                    if (refined != working) {
                        working.recycle()
                        working = refined
                    }
                }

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
                val wm = BrandPrefs.getEffectiveExportWatermark(getApplication())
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
                        catalogSpecs = state.catalogOverlay,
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
        val caption = buildSalesCaption()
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

    private fun applyGlowAndSilhouetteAdjust(
        source: Bitmap,
        skinGlowAdjust: Float,
        silhouetteElongate: Float,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (kotlin.math.abs(skinGlowAdjust) > 0.02f) {
            // Positive -> warmer sun-kissed bronze; negative -> brighter fair porcelain glow
            val rScale = 1f + if (skinGlowAdjust > 0f) -0.02f * skinGlowAdjust else -0.07f * skinGlowAdjust
            val gScale = 1f + if (skinGlowAdjust > 0f) -0.10f * skinGlowAdjust else -0.09f * skinGlowAdjust
            val bScale = 1f + if (skinGlowAdjust > 0f) -0.22f * skinGlowAdjust else -0.11f * skinGlowAdjust
            val offset = if (skinGlowAdjust > 0f) 4f * skinGlowAdjust else -14f * skinGlowAdjust
            val cm = ColorMatrix(
                floatArrayOf(
                    rScale, 0f, 0f, 0f, offset + if (skinGlowAdjust > 0f) 8f * skinGlowAdjust else 0f,
                    0f, gScale, 0f, 0f, offset,
                    0f, 0f, bScale, 0f, offset - if (skinGlowAdjust > 0f) 10f * skinGlowAdjust else 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        // Gentle horizontal-taper crop simulating a taller sculpted editorial stance
        val cropX = (w * 0.045f * silhouetteElongate.coerceIn(0f, 1f)).toInt()
        val srcRect = Rect(cropX, 0, (w - cropX).coerceAtLeast(cropX + 1), h)
        val dstRect = Rect(0, 0, w, h)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return out
    }
}
