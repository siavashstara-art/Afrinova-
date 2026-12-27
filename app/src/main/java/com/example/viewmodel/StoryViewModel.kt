package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.MediaExporter
import com.example.engine.StoryRenderer
import com.example.model.ExportFormat
import com.example.model.StoryTemplate
import com.example.model.StoryUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StoryViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(
        StoryUiState(
            headline = application.getString(R.string.story_default_headline),
            ctaText = application.getString(R.string.story_default_cta),
        ),
    )
    val uiState: StateFlow<StoryUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null

    init {
        loadInitialSample()
    }

    private fun loadInitialSample() {
        viewModelScope.launch {
            val sample = withContext(Dispatchers.IO) {
                try {
                    ImageProcessor.decodeSampleBitmap(
                        getApplication(),
                        R.drawable.img_sample_studio_1_1798062090117,
                    )
                } catch (_: Exception) {
                    null
                }
            }
            if (sample != null) {
                _uiState.update { it.copy(sourceBitmap = sample) }
                rebuildPreview()
            }
        }
    }

    fun loadFromUri(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) {
                ImageProcessor.decodeUriBitmap(getApplication(), uri)
            }
            if (decoded != null) {
                _uiState.update { it.copy(sourceBitmap = decoded) }
                rebuildPreview()
            } else {
                _uiState.update { it.copy(statusMessageRes = R.string.msg_load_error) }
            }
        }
    }

    fun loadExternalBitmap(bitmap: Bitmap) {
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        _uiState.update { it.copy(sourceBitmap = copy) }
        rebuildPreview()
    }

    fun applyAiStory(
        bitmap: Bitmap,
        template: StoryTemplate,
        badge: String,
        headline: String,
        subtitle: String,
        cta: String,
    ) {
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        _uiState.update {
            it.copy(
                sourceBitmap = copy,
                template = template,
                badgeText = badge.take(28),
                headline = headline.take(40),
                subtitle = subtitle.take(64),
                ctaText = cta.take(42),
            )
        }
        rebuildPreview()
    }

    fun setTemplate(template: StoryTemplate) {
        _uiState.update { it.copy(template = template) }
        rebuildPreview()
    }

    fun toggleFitMode() {
        _uiState.update { it.copy(fitWithBlurredBg = !it.fitWithBlurredBg) }
        rebuildPreview()
    }

    fun toggleLogoBadge() {
        _uiState.update { it.copy(showLogoBadge = !it.showLogoBadge) }
        rebuildPreview()
    }

    fun setBadgeText(value: String) {
        _uiState.update { it.copy(badgeText = value.take(28)) }
        rebuildPreview()
    }

    fun setHeadline(value: String) {
        _uiState.update { it.copy(headline = value.take(40)) }
        rebuildPreview()
    }

    fun setSubtitle(value: String) {
        _uiState.update { it.copy(subtitle = value.take(64)) }
        rebuildPreview()
    }

    fun setPriceText(value: String) {
        _uiState.update { it.copy(priceText = value.take(32)) }
        rebuildPreview()
    }

    fun setCtaText(value: String) {
        _uiState.update { it.copy(ctaText = value.take(42)) }
        rebuildPreview()
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null) }
    }

    private fun rebuildPreview() {
        previewJob?.cancel()
        val state = _uiState.value
        val src = state.sourceBitmap ?: return
        previewJob = viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                StoryRenderer.renderStoryBitmap(
                    context = getApplication(),
                    source = src,
                    template = state.template,
                    fitWithBlurredBg = state.fitWithBlurredBg,
                    showLogoBadge = state.showLogoBadge,
                    badgeText = state.badgeText,
                    headline = state.headline,
                    subtitle = state.subtitle,
                    priceText = state.priceText,
                    ctaText = state.ctaText,
                    watermarkText = BrandPrefs.getEffectiveExportWatermark(getApplication()),
                    targetWidth = 540,
                    targetHeight = 960,
                )
            }
            _uiState.update { it.copy(previewBitmap = rendered) }
        }
    }

    fun saveStoryToGallery() {
        val state = _uiState.value
        val src = state.sourceBitmap ?: return
        if (state.isExporting) return
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.STORY)) {
            return
        }
        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val full = renderFullSize(state, src)
                val uri = MediaExporter.saveToGallery(getApplication(), full, ExportFormat.JPEG_HIGH)
                uri != null
            }
            if (saved) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.STORY)
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    statusMessageRes = if (saved) R.string.msg_story_saved else R.string.msg_story_error,
                )
            }
        }
    }

    fun shareStoryToInstagram() {
        val state = _uiState.value
        val src = state.sourceBitmap ?: return
        if (state.isExporting) return
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.STORY)) {
            return
        }
        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            val openedDirect = withContext(Dispatchers.IO) {
                val full = renderFullSize(state, src)
                MediaExporter.shareToInstagramStory(getApplication(), full)
            }
            com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.STORY)
            _uiState.update {
                it.copy(
                    isExporting = false,
                    statusMessageRes = if (!openedDirect) R.string.msg_share_fallback else null,
                )
            }
        }
    }

    private fun renderFullSize(state: StoryUiState, src: Bitmap): Bitmap {
        return StoryRenderer.renderStoryBitmap(
            context = getApplication(),
            source = src,
            template = state.template,
            fitWithBlurredBg = state.fitWithBlurredBg,
            showLogoBadge = state.showLogoBadge,
            badgeText = state.badgeText,
            headline = state.headline,
            subtitle = state.subtitle,
            priceText = state.priceText,
            ctaText = state.ctaText,
            watermarkText = BrandPrefs.getEffectiveExportWatermark(getApplication()),
            targetWidth = StoryRenderer.STORY_WIDTH,
            targetHeight = StoryRenderer.STORY_HEIGHT,
        )
    }
}
