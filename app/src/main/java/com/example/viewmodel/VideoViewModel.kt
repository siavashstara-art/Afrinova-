package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.AiImageResult
import com.example.engine.AiImageStudioService
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.MediaExporter
import com.example.engine.QuotaFeature
import com.example.engine.UsageQuotaManager
import com.example.engine.VideoProcessor
import com.example.offline.models.EngineKind
import com.example.offline.models.FeatureId
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
import com.example.model.ExportFormat
import com.example.model.ShapePreviewState
import com.example.model.StudioBackgroundPresets
import com.example.model.VideoCoverStyle
import com.example.model.VideoFaceMask
import com.example.model.VideoUiState
import com.example.model.VideoVoiceEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

class VideoViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = AiImageStudioService()

    private val _uiState = MutableStateFlow(VideoUiState())
    val uiState: StateFlow<VideoUiState> = _uiState.asStateFlow()

    private var seekJob: Job? = null
    private var renderJob: Job? = null
    private var dragStart: Offset? = null

    fun loadVideo(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFrame = true, bgErrorMessage = null) }
            val meta = withContext(Dispatchers.IO) {
                VideoProcessor.loadMetadataAndFirstFrame(getApplication(), uri)
            }
            if (meta == null || meta.firstFrame == null) {
                _uiState.update {
                    it.copy(
                        isLoadingFrame = false,
                        statusMessageRes = R.string.msg_video_load_error,
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    videoUri = uri,
                    durationMs = meta.durationMs,
                    positionMs = 0L,
                    videoWidth = meta.width,
                    videoHeight = meta.height,
                    rawFrameBitmap = meta.firstFrame,
                    aiReplacedFrameBitmap = null,
                    faceMasks = emptyList(),
                    isLoadingFrame = false,
                )
            }
            reRenderPreview()
        }
    }

    fun seekTo(positionMs: Long) {
        val uri = _uiState.value.videoUri ?: return
        val clamped = positionMs.coerceIn(0L, max(0L, _uiState.value.durationMs))
        _uiState.update { it.copy(positionMs = clamped) }
        seekJob?.cancel()
        seekJob = viewModelScope.launch {
            val frame = withContext(Dispatchers.IO) {
                VideoProcessor.extractFrameAt(getApplication(), uri, clamped)
            } ?: return@launch
            _uiState.update {
                it.copy(
                    rawFrameBitmap = frame,
                    aiReplacedFrameBitmap = null,
                )
            }
            reRenderPreview()
        }
    }

    fun setCoverStyle(style: VideoCoverStyle) {
        _uiState.update { it.copy(coverStyle = style) }
        reRenderPreview()
    }

    fun setPixelBlockSize(size: Int) {
        _uiState.update { it.copy(pixelBlockSize = size) }
        reRenderPreview()
    }

    fun setBlurStrength(strength: Int) {
        _uiState.update { it.copy(blurStrength = strength) }
        reRenderPreview()
    }

    fun setBoldGrid(enabled: Boolean) {
        _uiState.update { it.copy(boldGrid = enabled) }
        reRenderPreview()
    }

    fun setSolidColor(colorArgb: Int) {
        _uiState.update { it.copy(solidColorArgb = colorArgb) }
        reRenderPreview()
    }

    fun setAutoTrackFaces(enabled: Boolean) {
        _uiState.update { it.copy(autoTrackFaces = enabled) }
    }

    fun setLiteMode(enabled: Boolean) {
        _uiState.update { it.copy(liteMode = enabled) }
    }

    fun setVoiceEffect(effect: VideoVoiceEffect) {
        _uiState.update { it.copy(voiceEffect = effect) }
    }

    fun selectBgPreset(presetId: String) {
        _uiState.update { it.copy(selectedBgPresetId = presetId, bgErrorMessage = null) }
    }

    fun updateCustomBgPrompt(prompt: String) {
        _uiState.update { it.copy(customBgPrompt = prompt, bgErrorMessage = null) }
    }

    fun clearAiBackground() {
        _uiState.update { it.copy(aiReplacedFrameBitmap = null, bgErrorMessage = null) }
        reRenderPreview()
    }

    fun clearAllMasks() {
        _uiState.update { it.copy(faceMasks = emptyList()) }
        reRenderPreview()
    }

    fun removeLastMask() {
        _uiState.update {
            if (it.faceMasks.isEmpty()) it else it.copy(faceMasks = it.faceMasks.dropLast(1))
        }
        reRenderPreview()
    }

    fun autoDetectFaces() {
        val frame = _uiState.value.aiReplacedFrameBitmap ?: _uiState.value.rawFrameBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFrame = true) }
            val detected = withContext(Dispatchers.Default) {
                ImageProcessor.detectFacesInBitmap(frame)
            }
            if (detected.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isLoadingFrame = false,
                        statusMessageRes = R.string.msg_no_faces_detected,
                    )
                }
            } else {
                val msg = getApplication<Application>().getString(R.string.msg_faces_detected, detected.size)
                _uiState.update {
                    it.copy(
                        isLoadingFrame = false,
                        faceMasks = detected,
                        statusMessageDynamic = msg,
                    )
                }
                reRenderPreview()
            }
        }
    }

    fun onMaskDragStart(normalized: Offset) {
        if (_uiState.value.rawFrameBitmap == null) return
        dragStart = normalized
        _uiState.update { it.copy(activeDragPreview = ShapePreviewState(normalized, normalized)) }
    }

    fun onMaskDragMove(normalized: Offset) {
        val start = dragStart ?: return
        _uiState.update { it.copy(activeDragPreview = ShapePreviewState(start, normalized)) }
    }

    fun onMaskDragEnd() {
        val preview = _uiState.value.activeDragPreview
        dragStart = null
        if (preview != null) {
            val l = min(preview.startNormalized.x, preview.currentNormalized.x).coerceIn(0f, 1f)
            val r = max(preview.startNormalized.x, preview.currentNormalized.x).coerceIn(0f, 1f)
            val t = min(preview.startNormalized.y, preview.currentNormalized.y).coerceIn(0f, 1f)
            val b = max(preview.startNormalized.y, preview.currentNormalized.y).coerceIn(0f, 1f)
            if (r - l > 0.03f && b - t > 0.03f) {
                val mask = VideoFaceMask(
                    id = System.nanoTime(),
                    leftNorm = l,
                    topNorm = t,
                    rightNorm = r,
                    bottomNorm = b,
                    isOval = true,
                )
                _uiState.update {
                    it.copy(
                        faceMasks = it.faceMasks + mask,
                        activeDragPreview = null,
                    )
                }
                reRenderPreview()
                return
            }
        }
        _uiState.update { it.copy(activeDragPreview = null) }
    }

    fun replaceFrameBackground() {
        val raw = _uiState.value.rawFrameBitmap ?: return
        val app = getApplication<Application>()
        val decision = EngineSelector.select(
            featureId = FeatureId.AI_BACKGROUND_REPLACE,
            privacyMode = PrivacyModeStore.getMode(app),
            isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
            consent = PrivacyModeStore.getConsent(app),
            requiresImageUpload = true,
        )
        when (decision) {
            is SelectionDecision.Blocked -> {
                _uiState.update { it.copy(isGeneratingBg = false, bgErrorMessage = decision.messageFa) }
                return
            }
            is SelectionDecision.UseEngine -> if (decision.engine != EngineKind.CLOUD_ONLINE) {
                _uiState.update {
                    it.copy(
                        isGeneratingBg = false,
                        bgErrorMessage = decision.fallbackNote ?: "تعویض پس‌زمینه ابری در حالت فعلی مجاز نیست.",
                    )
                }
                return
            }
        }
        if (!UsageQuotaManager.requireOrPrompt(app, QuotaFeature.AI_BACKGROUND)) {
            return
        }

        val state = _uiState.value
        val preset = StudioBackgroundPresets.firstOrNull { it.id == state.selectedBgPresetId }
        val prompt = if (state.customBgPrompt.isNotBlank()) {
            state.customBgPrompt.trim()
        } else {
            preset?.promptEn ?: StudioBackgroundPresets.first().promptEn
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingBg = true, bgErrorMessage = null) }
            val result = aiService.replaceBackground(
                subjectBitmap = ImageProcessor.copyBitmap(raw),
                backgroundPrompt = prompt,
                privacyGuard = {
                    when (val recheck = EngineSelector.select(
                        featureId = FeatureId.AI_BACKGROUND_REPLACE,
                        privacyMode = PrivacyModeStore.getMode(app),
                        isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
                        consent = PrivacyModeStore.getConsent(app),
                        requiresImageUpload = true,
                    )) {
                        is SelectionDecision.Blocked -> recheck.messageFa
                        is SelectionDecision.UseEngine -> if (recheck.engine != EngineKind.CLOUD_ONLINE) {
                            recheck.fallbackNote ?: "تعویض پس‌زمینه ابری در حالت فعلی مجاز نیست."
                        } else null
                    }
                },
            )
            when (result) {
                is AiImageResult.Success -> {
                    UsageQuotaManager.recordSuccess(app, QuotaFeature.AI_BACKGROUND)
                    val fitted = if (result.bitmap.width == raw.width && result.bitmap.height == raw.height) {
                        result.bitmap
                    } else {
                        Bitmap.createScaledBitmap(result.bitmap, raw.width, raw.height, true)
                    }
                    _uiState.update {
                        it.copy(
                            isGeneratingBg = false,
                            aiReplacedFrameBitmap = fitted,
                            statusMessageRes = R.string.msg_bg_success,
                        )
                    }
                    reRenderPreview()
                }
                is AiImageResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingBg = false,
                            bgErrorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun saveCurrentFrame() {
        val bmp = _uiState.value.previewBitmap ?: return
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.VIDEO)) {
            return
        }
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                MediaExporter.saveToGallery(getApplication(), bmp, ExportFormat.JPEG_HIGH)
            }
            if (uri != null) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.VIDEO)
            }
            _uiState.update {
                it.copy(
                    statusMessageRes = if (uri != null) R.string.msg_saved_gallery else R.string.msg_save_error,
                )
            }
        }
    }

    fun exportMaskedVideo() {
        val state = _uiState.value
        val uri = state.videoUri ?: return
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.VIDEO)) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingVideo = true, exportProgressPercent = 0, exportedVideoUri = null) }
            val outUri = withContext(Dispatchers.IO) {
                VideoProcessor.exportMaskedVideoMp4(
                    context = getApplication(),
                    sourceUri = uri,
                    durationMs = state.durationMs,
                    masks = state.faceMasks,
                    style = state.coverStyle,
                    pixelBlockSize = state.pixelBlockSize,
                    blurStrength = state.blurStrength,
                    boldGrid = state.boldGrid,
                    solidColorArgb = state.solidColorArgb,
                    autoTrackFaces = state.autoTrackFaces,
                    liteMode = state.liteMode,
                    voiceEffect = state.voiceEffect,
                    watermarkText = BrandPrefs.getEffectiveExportWatermark(getApplication()),
                    onProgress = { pct ->
                        _uiState.update { it.copy(exportProgressPercent = pct) }
                    },
                )
            }
            if (outUri != null) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.VIDEO)
            }
            _uiState.update {
                it.copy(
                    isExportingVideo = false,
                    exportProgressPercent = 0,
                    exportedVideoUri = outUri,
                    statusMessageRes = if (outUri != null) R.string.msg_video_saved else R.string.msg_video_export_error,
                )
            }
        }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null, statusMessageDynamic = null) }
    }

    fun dismissBgError() {
        _uiState.update { it.copy(bgErrorMessage = null) }
    }

    private fun reRenderPreview() {
        val state = _uiState.value
        val base = state.aiReplacedFrameBitmap ?: state.rawFrameBitmap ?: return
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                ImageProcessor.applyVideoFrameMasks(
                    source = base,
                    masks = state.faceMasks,
                    style = state.coverStyle,
                    pixelBlockSize = state.pixelBlockSize,
                    blurStrength = state.blurStrength,
                    boldGrid = state.boldGrid,
                    solidColorArgb = state.solidColorArgb,
                )
            }
            _uiState.update {
                it.copy(
                    previewBitmap = rendered,
                    renderVersion = it.renderVersion + 1,
                )
            }
        }
    }
}
