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
import com.example.engine.ReelExporter
import com.example.engine.UsageQuotaManager
import com.example.offline.models.EngineKind
import com.example.offline.models.FeatureId
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
import com.example.model.CoverMode
import com.example.model.CoverSettings
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.ExportFormat
import com.example.model.MaskShape
import com.example.model.ReshapeAxis
import com.example.model.ReshapeMode
import com.example.model.ShapePreviewState
import com.example.model.SkinPreset
import com.example.model.SkinScope
import com.example.model.SkinToneSettings
import com.example.model.StudioBackgroundPresets
import com.example.model.StudioSamplePhotos
import com.example.model.WarpDragState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_HISTORY_STEPS = 8

private data class EditorSnapshot(
    val warpedBase: Bitmap,
    val pixelateMask: Bitmap,
    val blurMask: Bitmap,
    val solidMask: Bitmap,
    val roseMask: Bitmap,
    val skinMask: Bitmap,
    val skinSettings: SkinToneSettings,
    val coverSettings: CoverSettings,
    val hasWarpEdits: Boolean,
) {
    fun deepCopy(): EditorSnapshot = EditorSnapshot(
        warpedBase = ImageProcessor.copyBitmap(warpedBase),
        pixelateMask = ImageProcessor.copyBitmap(pixelateMask),
        blurMask = ImageProcessor.copyBitmap(blurMask),
        solidMask = ImageProcessor.copyBitmap(solidMask),
        roseMask = ImageProcessor.copyBitmap(roseMask),
        skinMask = ImageProcessor.copyBitmap(skinMask),
        skinSettings = skinSettings,
        coverSettings = coverSettings,
        hasWarpEdits = hasWarpEdits,
    )

    fun recycle() {
        // Leave pixel reclamation to ART GC so active Compose/export readers never hit recycled bitmaps.
    }
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = AiImageStudioService()

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var originalBitmap: Bitmap? = null
    private var warpedBase: Bitmap? = null
    private var pixelateMask: Bitmap? = null
    private var blurMask: Bitmap? = null
    private var solidMask: Bitmap? = null
    private var roseMask: Bitmap? = null
    private var skinMask: Bitmap? = null
    private var hasWarpEdits = false

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    private var renderJob: Job? = null
    private val activeStrokePoints = mutableListOf<Pair<Float, Float>>()
    private var shapeStartPoint: Offset? = null
    private var warpStartPoint: Offset? = null
    private var warpLastPoint: Offset? = null

    init {
        val app = getApplication<Application>()
        _uiState.update {
            it.copy(
                watermarkEnabled = BrandPrefs.isWatermarkEnabled(app),
                watermarkText = BrandPrefs.getWatermarkText(app),
            )
        }
        loadSamplePhoto(StudioSamplePhotos.first().id)
    }

    fun loadSamplePhoto(sampleId: String) {
        val sample = StudioSamplePhotos.firstOrNull { it.id == sampleId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, showSamplesSheet = false) }
            val loaded = withContext(Dispatchers.IO) {
                ImageProcessor.decodeSampleBitmap(getApplication(), sample.drawableRes)
            }
            installNewBitmap(loaded, sampleId = sample.id)
        }
    }

    fun loadPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val loaded = withContext(Dispatchers.IO) {
                ImageProcessor.decodeUriBitmap(getApplication(), uri)
            }
            if (loaded == null) {
                _uiState.update {
                    it.copy(isProcessing = false, snackbarMessageRes = R.string.msg_load_error)
                }
                return@launch
            }
            installNewBitmap(loaded, sampleId = null)
        }
    }

    fun loadExternalBitmap(bitmap: Bitmap) {
        val copy = ImageProcessor.copyBitmap(bitmap)
        installNewBitmap(copy, sampleId = null)
    }

    private fun installNewBitmap(bitmap: Bitmap, sampleId: String?) {
        renderJob?.cancel()
        clearHistory()

        originalBitmap = bitmap
        warpedBase = ImageProcessor.copyBitmap(bitmap)
        pixelateMask = ImageProcessor.createEmptyMask(bitmap.width, bitmap.height)
        blurMask = ImageProcessor.createEmptyMask(bitmap.width, bitmap.height)
        solidMask = ImageProcessor.createEmptyMask(bitmap.width, bitmap.height)
        roseMask = ImageProcessor.createEmptyMask(bitmap.width, bitmap.height)
        skinMask = ImageProcessor.createEmptyMask(bitmap.width, bitmap.height)
        hasWarpEdits = false

        _uiState.update {
            it.copy(
                originalBitmap = originalBitmap,
                displayBitmap = ImageProcessor.copyBitmap(bitmap),
                activeSampleId = sampleId,
                skinToneSettings = SkinToneSettings(),
                coverSettings = it.coverSettings,
                bgErrorMessage = null,
                canUndo = false,
                canRedo = false,
                hasCoverEdits = false,
                hasWarpEdits = false,
                hasSkinMaskEdits = false,
                isProcessing = false,
                isSplitViewEnabled = false,
                isComparingOriginal = false,
                renderVersion = it.renderVersion + 1,
            )
        }
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update {
            it.copy(
                activeTool = tool,
                activeBrushPosition = null,
                shapePreview = null,
                warpDrag = null,
            )
        }
    }

    // ---- Cover settings ----
    fun setCoverMode(mode: CoverMode) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(mode = mode)) }
    }

    fun setMaskShape(shape: MaskShape) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(shape = shape)) }
    }

    fun setCoverBrushSize(fraction: Float) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(brushSizeFraction = fraction)) }
    }

    fun setPixelBlockSize(size: Int) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(pixelBlockSize = size)) }
        scheduleRender()
    }

    fun setBlurStrength(strength: Int) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(blurStrength = strength)) }
        scheduleRender()
    }

    fun setBoldGrid(enabled: Boolean) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(boldGrid = enabled)) }
        scheduleRender()
    }

    fun setSolidCoverColor(colorArgb: Int) {
        _uiState.update { it.copy(coverSettings = it.coverSettings.copy(solidColorArgb = colorArgb)) }
        scheduleRender()
    }

    fun clearCoverLayer() {
        val base = warpedBase ?: return
        renderJob?.cancel()
        pushUndoSnapshot()
        pixelateMask = ImageProcessor.createEmptyMask(base.width, base.height)
        blurMask = ImageProcessor.createEmptyMask(base.width, base.height)
        solidMask = ImageProcessor.createEmptyMask(base.width, base.height)
        roseMask = ImageProcessor.createEmptyMask(base.width, base.height)
        scheduleRender()
    }

    /**
     * One-tap smart face anonymization: detects faces on-device and paints oval privacy masks
     * using the currently selected cover style (defaults to PIXELATE if currently on ERASE).
     */
    fun applyOneTapFaceCover() {
        val base = warpedBase ?: return
        val activeMode = _uiState.value.coverSettings.mode
        val effectiveMode = if (activeMode == CoverMode.ERASE) CoverMode.PIXELATE else activeMode
        val targetMask = when (effectiveMode) {
            CoverMode.PIXELATE -> pixelateMask
            CoverMode.BLUR -> blurMask
            CoverMode.SOLID -> solidMask
            CoverMode.ROSE -> roseMask
            CoverMode.ERASE -> pixelateMask
        } ?: return

        viewModelScope.launch {
            renderJob?.cancel()
            _uiState.update { it.copy(isProcessing = true) }
            pushUndoSnapshot()
            val baseSnapshot = ImageProcessor.copyBitmap(base)
            val detectedCount = withContext(Dispatchers.Default) {
                val detected = ImageProcessor.detectFacesInBitmap(baseSnapshot, maxFaces = 5)
                baseSnapshot.recycle()
                val masksToApply = if (detected.isNotEmpty()) {
                    detected
                } else {
                    listOf(
                        com.example.model.VideoFaceMask(
                            id = 1L,
                            leftNorm = 0.34f,
                            topNorm = 0.06f,
                            rightNorm = 0.66f,
                            bottomNorm = 0.30f,
                            isOval = true,
                        ),
                    )
                }
                masksToApply.forEach { m ->
                    ImageProcessor.drawShapeMask(
                        mask = targetMask,
                        startNormalized = m.leftNorm to m.topNorm,
                        endNormalized = m.rightNorm to m.bottomNorm,
                        shape = MaskShape.OVAL,
                        erase = false,
                    )
                }
                detected.size
            }
            val msgDynamic = if (detectedCount > 0) {
                getApplication<Application>().getString(R.string.msg_one_tap_applied, detectedCount)
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    coverSettings = it.coverSettings.copy(mode = effectiveMode),
                    snackbarMessageDynamic = msgDynamic,
                    snackbarMessageRes = if (detectedCount == 0) R.string.msg_one_tap_fallback else null,
                )
            }
            scheduleRender()
        }
    }

    fun setWatermarkEnabled(enabled: Boolean) {
        val text = _uiState.value.watermarkText
        BrandPrefs.setWatermark(getApplication(), enabled, text)
        _uiState.update { it.copy(watermarkEnabled = enabled) }
    }

    fun updateWatermarkText(text: String) {
        val enabled = _uiState.value.watermarkEnabled
        BrandPrefs.setWatermark(getApplication(), enabled, text)
        _uiState.update { it.copy(watermarkText = text) }
    }

    // ---- Reshape settings ----
    fun setReshapeMode(mode: ReshapeMode) {
        _uiState.update { it.copy(reshapeSettings = it.reshapeSettings.copy(mode = mode)) }
    }

    fun setReshapeAxis(axis: ReshapeAxis) {
        _uiState.update { it.copy(reshapeSettings = it.reshapeSettings.copy(axis = axis)) }
    }

    fun setReshapeRadius(fraction: Float) {
        _uiState.update { it.copy(reshapeSettings = it.reshapeSettings.copy(radiusFraction = fraction)) }
    }

    fun setReshapeStrength(strength: Float) {
        _uiState.update { it.copy(reshapeSettings = it.reshapeSettings.copy(strength = strength)) }
    }

    fun resetWarpLayer() {
        val orig = originalBitmap ?: return
        renderJob?.cancel()
        pushUndoSnapshot()
        warpedBase = ImageProcessor.copyBitmap(orig)
        hasWarpEdits = false
        scheduleRender()
    }

    // ---- Skin tone settings ----
    fun setSkinScope(scope: SkinScope) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(scope = scope)) }
        scheduleRender()
    }

    fun setSkinTanLighten(value: Float) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(tanLighten = value)) }
        scheduleRender()
    }

    fun setSkinWarmth(value: Float) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(warmth = value)) }
        scheduleRender()
    }

    fun setSkinSaturation(value: Float) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(saturation = value)) }
        scheduleRender()
    }

    fun setSkinSensitivity(value: Float) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(sensitivity = value)) }
        scheduleRender()
    }

    fun setSkinBrushSize(fraction: Float) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(brushSizeFraction = fraction)) }
    }

    fun setSkinBrushErase(erase: Boolean) {
        _uiState.update { it.copy(skinToneSettings = it.skinToneSettings.copy(isErasingMask = erase)) }
    }

    fun applySkinPreset(preset: SkinPreset) {
        pushUndoSnapshot()
        _uiState.update {
            it.copy(
                skinToneSettings = it.skinToneSettings.copy(
                    tanLighten = preset.tanLighten,
                    warmth = preset.warmth,
                    saturation = preset.saturation,
                ),
            )
        }
        scheduleRender()
    }

    fun resetSkinTone() {
        pushUndoSnapshot()
        _uiState.update {
            it.copy(
                skinToneSettings = it.skinToneSettings.copy(
                    tanLighten = 0f,
                    warmth = 0f,
                    saturation = 0f,
                ),
            )
        }
        scheduleRender()
    }

    fun clearSkinMask() {
        val base = warpedBase ?: return
        renderJob?.cancel()
        pushUndoSnapshot()
        skinMask = ImageProcessor.createEmptyMask(base.width, base.height)
        scheduleRender()
    }

    // ---- AI Background replacement ----
    fun selectBgPreset(presetId: String) {
        _uiState.update { it.copy(selectedBgPresetId = presetId, bgErrorMessage = null) }
    }

    fun updateCustomBgPrompt(prompt: String) {
        _uiState.update { it.copy(customBgPrompt = prompt, bgErrorMessage = null) }
    }

    fun dismissBgError() {
        _uiState.update { it.copy(bgErrorMessage = null) }
    }

    fun applyAiBackgroundReplacement() {
        val base = warpedBase ?: return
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
        val finalPrompt = if (state.customBgPrompt.isNotBlank()) {
            state.customBgPrompt.trim()
        } else {
            preset?.promptEn ?: StudioBackgroundPresets.first().promptEn
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingBg = true, bgErrorMessage = null) }
            val result = aiService.replaceBackground(
                subjectBitmap = ImageProcessor.copyBitmap(base),
                backgroundPrompt = finalPrompt,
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
                    pushUndoSnapshot()
                    renderJob?.cancel()
                    val resized = fitToBase(result.bitmap, base.width, base.height)
                    warpedBase = resized
                    // Keep originalBitmap preserved so Before/After compare and Reset return to the true original photo!
                    _uiState.update {
                        it.copy(
                            isGeneratingBg = false,
                            snackbarMessageRes = R.string.msg_bg_success,
                        )
                    }
                    scheduleRender()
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

    private fun fitToBase(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        return if (src.width == targetW && src.height == targetH) {
            src.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
            scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                if (it != scaled) scaled.recycle()
            }
        }
    }

    // ---- Gesture handling ----
    fun onCanvasDragStart(normalized: Offset) {
        val state = _uiState.value
        if (state.originalBitmap == null || state.isSplitViewEnabled || state.isGeneratingBg) return

        when (state.activeTool) {
            EditorTool.COVER -> {
                pushUndoSnapshot()
                if (state.coverSettings.shape == MaskShape.BRUSH) {
                    activeStrokePoints.clear()
                    activeStrokePoints.add(normalized.x to normalized.y)
                    applyCoverBrushStep(listOf(normalized.x to normalized.y))
                    _uiState.update { it.copy(activeBrushPosition = normalized) }
                } else {
                    shapeStartPoint = normalized
                    _uiState.update {
                        it.copy(shapePreview = ShapePreviewState(normalized, normalized))
                    }
                }
            }
            EditorTool.SKIN_TONE -> {
                if (state.skinToneSettings.scope == SkinScope.BRUSH) {
                    pushUndoSnapshot()
                    activeStrokePoints.clear()
                    activeStrokePoints.add(normalized.x to normalized.y)
                    applySkinBrushStep(listOf(normalized.x to normalized.y))
                    _uiState.update { it.copy(activeBrushPosition = normalized) }
                }
            }
            EditorTool.RESHAPE -> {
                pushUndoSnapshot()
                warpStartPoint = normalized
                warpLastPoint = normalized
                _uiState.update {
                    it.copy(
                        activeBrushPosition = normalized,
                        warpDrag = WarpDragState(normalized, normalized),
                    )
                }
            }
            EditorTool.BACKGROUND, EditorTool.VIEW -> Unit
        }
    }

    fun onCanvasDragMove(normalized: Offset) {
        val state = _uiState.value
        if (state.originalBitmap == null || state.isSplitViewEnabled || state.isGeneratingBg) return

        when (state.activeTool) {
            EditorTool.COVER -> {
                if (state.coverSettings.shape == MaskShape.BRUSH) {
                    val prev = activeStrokePoints.lastOrNull()
                    val cur = normalized.x to normalized.y
                    activeStrokePoints.add(cur)
                    val segment = if (prev != null) listOf(prev, cur) else listOf(cur)
                    applyCoverBrushStep(segment)
                    _uiState.update { it.copy(activeBrushPosition = normalized) }
                } else {
                    val start = shapeStartPoint ?: return
                    _uiState.update {
                        it.copy(shapePreview = ShapePreviewState(start, normalized))
                    }
                }
            }
            EditorTool.SKIN_TONE -> {
                if (state.skinToneSettings.scope == SkinScope.BRUSH) {
                    val prev = activeStrokePoints.lastOrNull()
                    val cur = normalized.x to normalized.y
                    activeStrokePoints.add(cur)
                    val segment = if (prev != null) listOf(prev, cur) else listOf(cur)
                    applySkinBrushStep(segment)
                    _uiState.update { it.copy(activeBrushPosition = normalized) }
                }
            }
            EditorTool.RESHAPE -> {
                val start = warpStartPoint ?: return
                _uiState.update {
                    it.copy(
                        activeBrushPosition = normalized,
                        warpDrag = WarpDragState(start, normalized),
                    )
                }
                warpLastPoint = normalized
            }
            EditorTool.BACKGROUND, EditorTool.VIEW -> Unit
        }
    }

    fun onCanvasDragEnd() {
        val state = _uiState.value
        when (state.activeTool) {
            EditorTool.COVER -> {
                if (state.coverSettings.shape != MaskShape.BRUSH) {
                    val preview = state.shapePreview
                    if (preview != null) {
                        applyCoverShape(
                            start = preview.startNormalized,
                            end = preview.currentNormalized,
                            shape = state.coverSettings.shape,
                        )
                    }
                    shapeStartPoint = null
                } else {
                    activeStrokePoints.clear()
                }
            }
            EditorTool.SKIN_TONE -> activeStrokePoints.clear()
            EditorTool.RESHAPE -> {
                val start = warpStartPoint
                val end = warpLastPoint
                if (start != null && end != null) {
                    val dx = end.x - start.x
                    val dy = end.y - start.y
                    applyWarpNow(start.x, start.y, dx, dy)
                }
                warpStartPoint = null
                warpLastPoint = null
            }
            EditorTool.BACKGROUND, EditorTool.VIEW -> Unit
        }
        _uiState.update {
            it.copy(activeBrushPosition = null, shapePreview = null, warpDrag = null)
        }
    }

    fun onCanvasTap(normalized: Offset) {
        val state = _uiState.value
        if (state.originalBitmap == null || state.isSplitViewEnabled || state.isGeneratingBg) return

        when (state.activeTool) {
            EditorTool.COVER -> {
                if (state.coverSettings.shape == MaskShape.BRUSH) {
                    pushUndoSnapshot()
                    applyCoverBrushStep(listOf(normalized.x to normalized.y))
                }
            }
            EditorTool.SKIN_TONE -> {
                if (state.skinToneSettings.scope == SkinScope.BRUSH) {
                    pushUndoSnapshot()
                    applySkinBrushStep(listOf(normalized.x to normalized.y))
                }
            }
            EditorTool.RESHAPE -> {
                pushUndoSnapshot()
                applyWarpNow(normalized.x, normalized.y, 0f, 0f)
            }
            EditorTool.BACKGROUND, EditorTool.VIEW -> Unit
        }
    }

    private fun applyCoverBrushStep(points: List<Pair<Float, Float>>) {
        val settings = _uiState.value.coverSettings
        val radius = settings.brushSizeFraction
        when (settings.mode) {
            CoverMode.PIXELATE -> pixelateMask?.let {
                ImageProcessor.drawBrushStroke(it, points, radius, erase = false)
            }
            CoverMode.BLUR -> blurMask?.let {
                ImageProcessor.drawBrushStroke(it, points, radius, erase = false, softEdge = true)
            }
            CoverMode.SOLID -> solidMask?.let {
                ImageProcessor.drawBrushStroke(it, points, radius, erase = false)
            }
            CoverMode.ROSE -> roseMask?.let {
                ImageProcessor.drawBrushStroke(it, points, radius, erase = false)
            }
            CoverMode.ERASE -> {
                pixelateMask?.let { ImageProcessor.drawBrushStroke(it, points, radius, erase = true) }
                blurMask?.let { ImageProcessor.drawBrushStroke(it, points, radius, erase = true) }
                solidMask?.let { ImageProcessor.drawBrushStroke(it, points, radius, erase = true) }
                roseMask?.let { ImageProcessor.drawBrushStroke(it, points, radius, erase = true) }
            }
        }
        scheduleRender()
    }

    private fun applyCoverShape(start: Offset, end: Offset, shape: MaskShape) {
        val settings = _uiState.value.coverSettings
        val s = start.x to start.y
        val e = end.x to end.y
        when (settings.mode) {
            CoverMode.PIXELATE -> pixelateMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, false) }
            CoverMode.BLUR -> blurMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, false) }
            CoverMode.SOLID -> solidMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, false) }
            CoverMode.ROSE -> roseMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, false) }
            CoverMode.ERASE -> {
                pixelateMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, true) }
                blurMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, true) }
                solidMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, true) }
                roseMask?.let { ImageProcessor.drawShapeMask(it, s, e, shape, true) }
            }
        }
        scheduleRender()
    }

    private fun applySkinBrushStep(points: List<Pair<Float, Float>>) {
        val settings = _uiState.value.skinToneSettings
        skinMask?.let {
            ImageProcessor.drawBrushStroke(
                mask = it,
                pointsNormalized = points,
                radiusFraction = settings.brushSizeFraction,
                erase = settings.isErasingMask,
                softEdge = true,
            )
        }
        scheduleRender()
    }

    private fun applyWarpNow(cx: Float, cy: Float, dx: Float, dy: Float) {
        val base = warpedBase ?: return
        val settings = _uiState.value.reshapeSettings
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            withContext(Dispatchers.Default) {
                ImageProcessor.applyWarpOperation(base, cx, cy, dx, dy, settings)
            }
            hasWarpEdits = true
            _uiState.update { it.copy(isProcessing = false) }
            scheduleRender()
        }
    }

    private fun scheduleRender() {
        val base = warpedBase ?: return
        val pxMask = pixelateMask ?: return
        val blMask = blurMask ?: return
        val slMask = solidMask ?: return
        val rsMask = roseMask ?: return
        val skMask = skinMask ?: return

        val stateSnapshot = _uiState.value
        val coverCfg = stateSnapshot.coverSettings
        val skinCfg = stateSnapshot.skinToneSettings
        val showOverlay = stateSnapshot.showMaskOverlay
        val isSkinBrush = stateSnapshot.activeTool == EditorTool.SKIN_TONE &&
            skinCfg.scope == SkinScope.BRUSH

        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val composed = withContext(Dispatchers.Default) {
                val baseCopy = ImageProcessor.copyBitmap(base)
                val pxCopy = ImageProcessor.copyBitmap(pxMask)
                val blCopy = ImageProcessor.copyBitmap(blMask)
                val slCopy = ImageProcessor.copyBitmap(slMask)
                val rsCopy = ImageProcessor.copyBitmap(rsMask)
                val skCopy = ImageProcessor.copyBitmap(skMask)
                val rendered = ImageProcessor.renderComposite(
                    warpedBase = baseCopy,
                    pixelateMask = pxCopy,
                    blurMask = blCopy,
                    solidMask = slCopy,
                    roseMask = rsCopy,
                    skinMask = skCopy,
                    coverSettings = coverCfg,
                    skinSettings = skinCfg,
                    showMaskOverlay = showOverlay,
                    activeToolIsSkinBrush = isSkinBrush,
                )
                val hasCover = ImageProcessor.hasAnyMaskPixels(pxCopy) ||
                    ImageProcessor.hasAnyMaskPixels(blCopy) ||
                    ImageProcessor.hasAnyMaskPixels(slCopy) ||
                    ImageProcessor.hasAnyMaskPixels(rsCopy)
                val hasSkin = ImageProcessor.hasAnyMaskPixels(skCopy)
                baseCopy.recycle()
                pxCopy.recycle()
                blCopy.recycle()
                slCopy.recycle()
                rsCopy.recycle()
                skCopy.recycle()
                Triple(rendered, hasCover, hasSkin)
            }
            _uiState.update {
                it.copy(
                    displayBitmap = composed.first,
                    hasCoverEdits = composed.second,
                    hasWarpEdits = hasWarpEdits,
                    hasSkinMaskEdits = composed.third,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    renderVersion = it.renderVersion + 1,
                )
            }
        }
    }

    // ---- Undo / Redo ----
    private fun captureSnapshot(): EditorSnapshot? {
        val base = warpedBase ?: return null
        val px = pixelateMask ?: return null
        val bl = blurMask ?: return null
        val sl = solidMask ?: return null
        val rs = roseMask ?: return null
        val sk = skinMask ?: return null
        return EditorSnapshot(
            warpedBase = ImageProcessor.copyBitmap(base),
            pixelateMask = ImageProcessor.copyBitmap(px),
            blurMask = ImageProcessor.copyBitmap(bl),
            solidMask = ImageProcessor.copyBitmap(sl),
            roseMask = ImageProcessor.copyBitmap(rs),
            skinMask = ImageProcessor.copyBitmap(sk),
            skinSettings = _uiState.value.skinToneSettings,
            coverSettings = _uiState.value.coverSettings,
            hasWarpEdits = hasWarpEdits,
        )
    }

    private fun pushUndoSnapshot() {
        val snap = captureSnapshot() ?: return
        undoStack.addLast(snap)
        if (undoStack.size > MAX_HISTORY_STEPS) {
            undoStack.removeFirst().recycle()
        }
        redoStack.forEach { it.recycle() }
        redoStack.clear()
        _uiState.update { it.copy(canUndo = true, canRedo = false) }
    }

    private fun restoreSnapshot(snapshot: EditorSnapshot) {
        renderJob?.cancel()
        val copy = snapshot.deepCopy()
        warpedBase = copy.warpedBase
        pixelateMask = copy.pixelateMask
        blurMask = copy.blurMask
        solidMask = copy.solidMask
        roseMask = copy.roseMask
        skinMask = copy.skinMask
        hasWarpEdits = copy.hasWarpEdits

        _uiState.update {
            it.copy(
                skinToneSettings = copy.skinSettings,
                coverSettings = copy.coverSettings,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleRender()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        captureSnapshot()?.let { redoStack.addLast(it) }
        val prev = undoStack.removeLast()
        restoreSnapshot(prev)
        prev.recycle()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        captureSnapshot()?.let { undoStack.addLast(it) }
        val next = redoStack.removeLast()
        restoreSnapshot(next)
        next.recycle()
    }

    private fun clearHistory() {
        undoStack.forEach { it.recycle() }
        undoStack.clear()
        redoStack.forEach { it.recycle() }
        redoStack.clear()
    }

    // ---- UI toggles & dialogs ----
    fun toggleMaskOverlay() {
        _uiState.update { it.copy(showMaskOverlay = !it.showMaskOverlay) }
        scheduleRender()
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun toggleSplitView() {
        _uiState.update { it.copy(isSplitViewEnabled = !it.isSplitViewEnabled) }
    }

    fun updateSplitFraction(fraction: Float) {
        _uiState.update { it.copy(splitFraction = fraction.coerceIn(0.05f, 0.95f)) }
    }

    fun setSamplesSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSamplesSheet = visible) }
    }

    fun setExportSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showExportSheet = visible) }
    }

    fun setResetDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showResetDialog = visible) }
    }

    fun setExportFormat(format: ExportFormat) {
        _uiState.update { it.copy(exportFormat = format) }
    }

    fun confirmResetAll() {
        val orig = originalBitmap ?: return
        _uiState.update { it.copy(showResetDialog = false) }
        installNewBitmap(ImageProcessor.copyBitmap(orig), _uiState.value.activeSampleId)
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessageRes = null, snackbarMessageDynamic = null) }
    }

    // ---- Export & Share ----
    fun saveToGallery() {
        val base = warpedBase ?: return
        val px = pixelateMask ?: return
        val bl = blurMask ?: return
        val sl = solidMask ?: return
        val rs = roseMask ?: return
        val sk = skinMask ?: return
        val state = _uiState.value
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.PHOTO)) {
            _uiState.update { it.copy(showExportSheet = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val uri = withContext(Dispatchers.IO) {
                val cleanBitmap = ImageProcessor.renderComposite(
                    warpedBase = base,
                    pixelateMask = px,
                    blurMask = bl,
                    solidMask = sl,
                    roseMask = rs,
                    skinMask = sk,
                    coverSettings = state.coverSettings,
                    skinSettings = state.skinToneSettings,
                    showMaskOverlay = false,
                    activeToolIsSkinBrush = false,
                )
                val wm = BrandPrefs.getEffectiveExportWatermark(getApplication())
                val finalBmp = MediaExporter.applyWatermarkCopy(getApplication(), cleanBitmap, wm)
                val saved = MediaExporter.saveToGallery(getApplication(), finalBmp, state.exportFormat)
                if (finalBmp != cleanBitmap) finalBmp.recycle()
                cleanBitmap.recycle()
                saved
            }
            if (uri != null) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.PHOTO)
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    showExportSheet = false,
                    snackbarMessageRes = if (uri != null) R.string.msg_saved_gallery else R.string.msg_save_error,
                )
            }
        }
    }

    fun shareCurrentImage() {
        val base = warpedBase ?: return
        val px = pixelateMask ?: return
        val bl = blurMask ?: return
        val sl = solidMask ?: return
        val rs = roseMask ?: return
        val sk = skinMask ?: return
        val state = _uiState.value
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.PHOTO)) {
            _uiState.update { it.copy(showExportSheet = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val ok = withContext(Dispatchers.IO) {
                val cleanBitmap = ImageProcessor.renderComposite(
                    warpedBase = base,
                    pixelateMask = px,
                    blurMask = bl,
                    solidMask = sl,
                    roseMask = rs,
                    skinMask = sk,
                    coverSettings = state.coverSettings,
                    skinSettings = state.skinToneSettings,
                    showMaskOverlay = false,
                    activeToolIsSkinBrush = false,
                )
                val wm = BrandPrefs.getEffectiveExportWatermark(getApplication())
                val finalBmp = MediaExporter.applyWatermarkCopy(getApplication(), cleanBitmap, wm)
                val shared = MediaExporter.shareImage(getApplication(), finalBmp, state.exportFormat)
                if (finalBmp != cleanBitmap) finalBmp.recycle()
                cleanBitmap.recycle()
                shared
            }
            if (ok) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.PHOTO)
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    showExportSheet = false,
                    snackbarMessageRes = if (!ok) R.string.msg_save_error else null,
                )
            }
        }
    }

    fun exportBeforeAfterVideo() {
        val orig = originalBitmap ?: return
        val base = warpedBase ?: return
        val px = pixelateMask ?: return
        val bl = blurMask ?: return
        val sl = solidMask ?: return
        val rs = roseMask ?: return
        val sk = skinMask ?: return
        val state = _uiState.value
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.VIDEO)) {
            _uiState.update { it.copy(showExportSheet = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExportingClip = true, clipProgressPercent = 0, exportedClipUri = null) }
            val uri = withContext(Dispatchers.IO) {
                val afterBitmap = ImageProcessor.renderComposite(
                    warpedBase = base,
                    pixelateMask = px,
                    blurMask = bl,
                    solidMask = sl,
                    roseMask = rs,
                    skinMask = sk,
                    coverSettings = state.coverSettings,
                    skinSettings = state.skinToneSettings,
                    showMaskOverlay = false,
                    activeToolIsSkinBrush = false,
                )
                val wm = BrandPrefs.getEffectiveExportWatermark(getApplication())
                val saved = ReelExporter.exportBeforeAfterMp4(
                    context = getApplication(),
                    beforeBitmap = orig,
                    afterBitmap = afterBitmap,
                    watermarkText = wm,
                    onProgress = { pct ->
                        _uiState.update { it.copy(clipProgressPercent = pct) }
                    },
                )
                afterBitmap.recycle()
                saved
            }
            if (uri != null) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.PHOTO)
            }
            _uiState.update {
                it.copy(
                    isExportingClip = false,
                    clipProgressPercent = 0,
                    exportedClipUri = uri,
                    showExportSheet = uri == null,
                    snackbarMessageRes = if (uri != null) R.string.msg_clip_saved else R.string.msg_clip_error,
                )
            }
        }
    }

    override fun onCleared() {
        clearHistory()
        super.onCleared()
    }
}
