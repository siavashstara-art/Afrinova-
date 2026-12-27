package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.annotation.StringRes
import com.example.R
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.VoiceLanguage
import com.example.model.StoryTemplate
import com.example.offline.advertising.OfflineAdBrief
import com.example.offline.advertising.OfflineAdDirector
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.FeatureId
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val DIRECTOR_TAG = "AdDirectorViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_MEDIA_ITEMS = 6
private const val AI_IMAGE_MAX_DIM = 720

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

@Immutable
data class DirectorMediaItem(
    val id: Long,
    val bitmap: Bitmap,
    val isFromVideo: Boolean,
)

@Immutable
data class AiAdCampaign(
    val headline: String,
    val badge: String,
    val cta: String,
    val voiceoverScript: String,
    val slideSubtitles: List<String>,
    val recommendedSecondsPerSlide: Int,
    val recommendedTemplate: StoryTemplate,
    val musicMood: String,
    val hashtags: String,
)

enum class AdTargetFormat(@StringRes val labelRes: Int, val promptHint: String) {
    AD_CAMPAIGN(R.string.director_format_ad, "comprehensive promotional ad campaign"),
    STORY(R.string.director_format_story, "9:16 Instagram Story sequence with instant hook and tap-friendly CTA"),
    REEL(R.string.director_format_reel, "dynamic vertical video Reel with voiceover narration, pacing, and subtitles"),
    POSTER(R.string.director_format_poster, "bold commercial poster / flyer with crisp headline, badge, and price/CTA"),
}

@Immutable
data class AdDirectorUiState(
    val mediaItems: List<DirectorMediaItem> = emptyList(),
    val productBrief: String = "",
    val targetFormat: AdTargetFormat = AdTargetFormat.AD_CAMPAIGN,
    val scriptLanguage: VoiceLanguage = VoiceLanguage.PERSIAN,
    val isGenerating: Boolean = false,
    val campaign: AiAdCampaign? = null,
    val errorRes: Int? = null,
    val errorDynamic: String? = null,
    val statusRes: Int? = null,
    val isOfflineResult: Boolean = false,
    val offlineNote: String? = null,
)

class AdDirectorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AdDirectorUiState())
    val uiState: StateFlow<AdDirectorUiState> = _uiState.asStateFlow()

    private val campaignSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "Short punchy advertising headline in the requested language (max 32 chars)"),
                "badge" to Schema.string(description = "Short corner badge in the requested language like فروش ویژه / عرض خاص / New (max 16 chars)"),
                "cta" to Schema.string(description = "Short call-to-action or price prompt in the requested language (max 36 chars)"),
                "voiceoverScript" to Schema.string(description = "Natural native persuasive voice-over narration script (2 to 4 sentences) in the requested language, clean of hashtags/emojis"),
                "slideSubtitles" to Schema.array(
                    items = Schema.string(),
                    description = "One short subtitle per uploaded media slide in the requested language",
                ),
                "recommendedSecondsPerSlide" to Schema.integer(description = "Recommended edit pacing between 2 and 6 seconds"),
                "recommendedTemplate" to Schema.enumeration(
                    values = listOf("LUXURY_FRAME", "SALE_PROMO", "MINIMAL_POLAROID", "NEON_NIGHT"),
                    description = "Best visual story template matching the product mood",
                ),
                "musicMood" to Schema.string(description = "Short recommendation for background music mood and tempo in the requested language"),
                "hashtags" to Schema.string(description = "4 to 6 relevant hashtags separated by spaces in the requested language"),
            ),
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = campaignSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are AFRINOVA's expert creative director, copywriter, and video editor for Ads, Instagram Stories, Reels, and Posters. " +
                        "Analyze the provided product photos and video keyframes carefully, then return a concise, high-converting, " +
                        "strictly JSON creative package with realistic native copy, narration script, editing direction, and music mood. " +
                        "Always write all text fields (except recommendedTemplate) in the EXACT requested output language " +
                        "(natural Iranian Persian, natural modern Arabic, or natural English) with healthy, native phrasing.",
                )
            },
        )

    private val primaryModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) {
                uris.take(MAX_MEDIA_ITEMS).mapNotNull { uri ->
                    ImageProcessor.decodeUriBitmap(getApplication(), uri)?.let { bmp ->
                        DirectorMediaItem(
                            id = System.nanoTime() + uri.hashCode(),
                            bitmap = scaleForDirector(bmp),
                            isFromVideo = false,
                        )
                    }
                }
            }
            if (added.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        mediaItems = (it.mediaItems + added).take(MAX_MEDIA_ITEMS),
                        errorRes = null,
                        errorDynamic = null,
                    )
                }
            }
        }
    }

    fun addVideoKeyframe(uri: Uri) {
        viewModelScope.launch {
            val frames = withContext(Dispatchers.IO) {
                extractSafeKeyframes(uri)
            }
            if (frames.isNotEmpty()) {
                val items = frames.mapIndexed { idx, bmp ->
                    DirectorMediaItem(
                        id = System.nanoTime() + uri.hashCode() + idx,
                        bitmap = scaleForDirector(bmp),
                        isFromVideo = true,
                    )
                }
                _uiState.update {
                    it.copy(
                        mediaItems = (it.mediaItems + items).take(MAX_MEDIA_ITEMS),
                        statusRes = R.string.director_video_added,
                        errorRes = null,
                        errorDynamic = null,
                    )
                }
            } else {
                _uiState.update { it.copy(statusRes = R.string.director_video_error) }
            }
        }
    }

    fun removeMedia(id: Long) {
        _uiState.update { state ->
            state.copy(mediaItems = state.mediaItems.filterNot { it.id == id })
        }
    }

    fun updateBrief(value: String) {
        _uiState.update { it.copy(productBrief = value.take(240)) }
    }

    fun selectTargetFormat(format: AdTargetFormat) {
        _uiState.update { it.copy(targetFormat = format) }
    }

    fun selectScriptLanguage(language: VoiceLanguage) {
        _uiState.update { it.copy(scriptLanguage = language) }
    }

    fun consumeStatus() {
        _uiState.update { it.copy(statusRes = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorRes = null, errorDynamic = null) }
    }

    fun generateCampaign() {
        val state = _uiState.value
        if (state.isGenerating) return
        if (state.mediaItems.isEmpty()) {
            _uiState.update { it.copy(statusRes = R.string.director_need_media) }
            return
        }
        val app = getApplication<Application>()
        val decision = EngineSelector.select(
            featureId = FeatureId.AD_DIRECTOR_AI,
            privacyMode = PrivacyModeStore.getMode(app),
            isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
            consent = PrivacyModeStore.getConsent(app),
            requiresImageUpload = true,
        )
        when (decision) {
            is SelectionDecision.UseEngine -> if (decision.engine == EngineKind.LOCAL_OFFLINE) {
                generateOfflineCampaign(decision.fallbackNote)
                return
            }
            is SelectionDecision.Blocked -> {
                generateOfflineCampaign(decision.messageFa)
                return
            }
        }
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(app, com.example.engine.QuotaFeature.DIRECTOR)) {
            return
        }

        _uiState.update {
            it.copy(isGenerating = true, errorRes = null, errorDynamic = null, offlineNote = null)
        }

        viewModelScope.launch {
            try {
                val prompt = content {
                    state.mediaItems.forEachIndexed { idx, item ->
                        val kind = if (item.isFromVideo) "video keyframe" else "photo"
                        text("Slide ${idx + 1} ($kind):")
                        image(item.bitmap)
                    }
                    val brief = state.productBrief.trim()
                    val langInstruction = when (state.scriptLanguage) {
                        VoiceLanguage.PERSIAN -> "Iranian Persian (Farsi)"
                        VoiceLanguage.ARABIC -> "Modern Standard Arabic"
                        VoiceLanguage.ENGLISH -> "Natural English"
                    }
                    text(
                        "Output language: $langInstruction. Target format: ${state.targetFormat.promptHint}. " +
                            if (brief.isNotEmpty()) {
                                "Product / campaign brief from user: $brief. Create ${state.mediaItems.size} slide subtitles."
                            } else {
                                "Create a compelling creative package for these ${state.mediaItems.size} slides."
                            },
                    )
                }

                val jsonString = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _uiState.update {
                        it.copy(isGenerating = false, errorRes = R.string.director_error_empty)
                    }
                    return@launch
                }

                val parsed = parseCampaignJson(jsonString, state.mediaItems.size)
                com.example.engine.UsageQuotaManager.recordSuccess(app, com.example.engine.QuotaFeature.DIRECTOR)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        campaign = parsed,
                        isOfflineResult = false,
                        offlineNote = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(DIRECTOR_TAG, "AI Director timed out after fallback", e)
                _uiState.update {
                    it.copy(isGenerating = false, errorRes = R.string.director_error_timeout)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(DIRECTOR_TAG, "AI Director generation failed", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorDynamic = e.localizedMessage?.takeIf { m -> m.isNotBlank() },
                        errorRes = if (e.localizedMessage.isNullOrBlank()) R.string.director_error_empty else null,
                    )
                }
            }
        }
    }

    fun generateOfflineCampaign(fallbackNote: String? = null) {
        val state = _uiState.value
        if (state.isGenerating) return
        if (state.mediaItems.isEmpty()) {
            _uiState.update { it.copy(statusRes = R.string.director_need_media) }
            return
        }
        val app = getApplication<Application>()
        val productName = state.productBrief.trim().ifEmpty {
            app.getString(R.string.offline_director_default_product)
        }
        val musicAssets = OfflineAdDirector.discoverBundledMusicAssets(app)
        val outcome = OfflineAdDirector.buildPlan(
            brief = OfflineAdBrief(
                persona = BrandPrefs.getBusinessPersona(app),
                productName = productName,
                imageCount = state.mediaItems.size,
                shopWatermark = BrandPrefs.getEffectiveExportWatermark(app),
            ),
            availableMusicAssetPaths = musicAssets,
        )
        when (outcome) {
            is EngineOutcome.Success -> {
                val plan = outcome.value
                val reelDraft = plan.toReelDraft()
                val mapped = when (state.scriptLanguage) {
                    VoiceLanguage.PERSIAN -> AiAdCampaign(
                        headline = plan.headline,
                        badge = plan.badgeText,
                        cta = plan.ctaText,
                        voiceoverScript = listOf(plan.headline, plan.subtitle, plan.ctaText)
                            .filter { it.isNotBlank() }
                            .joinToString(". "),
                        slideSubtitles = reelDraft.subtitleLines,
                        recommendedSecondsPerSlide = reelDraft.secondsPerSlide,
                        recommendedTemplate = plan.recommendedStoryTemplate,
                        musicMood = plan.suggestedMusicAssetPath?.substringAfterLast('/')
                            ?: app.getString(R.string.offline_director_music_note),
                        hashtags = app.getString(R.string.offline_director_hashtags),
                    )
                    VoiceLanguage.ARABIC -> AiAdCampaign(
                        headline = "عرض خاص: $productName",
                        badge = if (state.targetFormat == AdTargetFormat.POSTER) "تصميم حصري" else "جديد",
                        cta = "اطلب الآن أو تواصل معنا للأسعار",
                        voiceoverScript = "اكتشف $productName بجودة استثنائية وتفاصيل راقية. اطلب الآن عبر الرسائل الخاصة.",
                        slideSubtitles = List(state.mediaItems.size) { idx ->
                            when (idx) {
                                0 -> productName
                                state.mediaItems.lastIndex -> "اطلب الآن"
                                else -> "جودة عالية وتفاصيل مميزة"
                            }
                        },
                        recommendedSecondsPerSlide = reelDraft.secondsPerSlide,
                        recommendedTemplate = plan.recommendedStoryTemplate,
                        musicMood = plan.suggestedMusicAssetPath?.substringAfterLast('/')
                            ?: "إيقاع هادئ وأنيق (محلي)",
                        hashtags = "#تصميم #إعلان #عروض #آفرينوفا",
                    )
                    VoiceLanguage.ENGLISH -> AiAdCampaign(
                        headline = "Featured: $productName",
                        badge = if (state.targetFormat == AdTargetFormat.POSTER) "LIMITED" else "NEW",
                        cta = "Message us now to order",
                        voiceoverScript = "Discover $productName, crafted with care and refined style. Reach out now to reserve yours.",
                        slideSubtitles = List(state.mediaItems.size) { idx ->
                            when (idx) {
                                0 -> productName
                                state.mediaItems.lastIndex -> "Order yours today"
                                else -> "Clean quality & standout design"
                            }
                        },
                        recommendedSecondsPerSlide = reelDraft.secondsPerSlide,
                        recommendedTemplate = plan.recommendedStoryTemplate,
                        musicMood = plan.suggestedMusicAssetPath?.substringAfterLast('/')
                            ?: "Warm modern beat (offline)",
                        hashtags = "#afrinova #promo #design #reels",
                    )
                }
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        campaign = mapped,
                        errorRes = null,
                        errorDynamic = null,
                        isOfflineResult = true,
                        offlineNote = fallbackNote ?: plan.warnings.firstOrNull(),
                        statusRes = R.string.director_offline_ready,
                    )
                }
            }
            is EngineOutcome.Failure -> _uiState.update {
                it.copy(isGenerating = false, errorDynamic = outcome.message)
            }
            else -> Unit
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(DIRECTOR_TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(DIRECTOR_TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun parseCampaignJson(rawJson: String, slideCount: Int): AiAdCampaign {
        val obj = JSONObject(rawJson)
        val subtitlesArr = obj.optJSONArray("slideSubtitles")
        val subtitles = if (subtitlesArr != null) {
            (0 until subtitlesArr.length()).mapNotNull { idx ->
                subtitlesArr.optString(idx).trim().takeIf { it.isNotEmpty() }
            }
        } else {
            emptyList()
        }
        val tplName = obj.optString("recommendedTemplate", "LUXURY_FRAME")
        val tpl = StoryTemplate.entries.firstOrNull { it.name == tplName } ?: StoryTemplate.LUXURY_FRAME
        return AiAdCampaign(
            headline = obj.optString("headline").trim().take(40),
            badge = obj.optString("badge").trim().take(24),
            cta = obj.optString("cta").trim().take(42),
            voiceoverScript = obj.optString("voiceoverScript").trim(),
            slideSubtitles = subtitles.take(max(1, slideCount)),
            recommendedSecondsPerSlide = obj.optInt("recommendedSecondsPerSlide", 3).coerceIn(2, 6),
            recommendedTemplate = tpl,
            musicMood = obj.optString("musicMood").trim(),
            hashtags = obj.optString("hashtags").trim(),
        )
    }

    private fun extractSafeKeyframes(uri: Uri): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(getApplication<Application>(), uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val targetTimestampsUs = if (durationMs > 3000L) {
                listOf(
                    (durationMs * 0.15 * 1000.0).toLong(),
                    (durationMs * 0.50 * 1000.0).toLong(),
                    (durationMs * 0.85 * 1000.0).toLong(),
                )
            } else {
                listOf(0L)
            }
            val frames = mutableListOf<Bitmap>()
            for (timestampUs in targetTimestampsUs) {
                val frame = retriever.getFrameAtTime(timestampUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    frames.add(frame)
                }
            }
            if (frames.isEmpty()) {
                retriever.frameAtTime?.let { frames.add(it) }
            }
            frames
        } catch (e: Exception) {
            Log.w(DIRECTOR_TAG, "Failed extracting video keyframes", e)
            emptyList()
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun scaleForDirector(bmp: Bitmap): Bitmap {
        val maxSide = max(bmp.width, bmp.height)
        if (maxSide <= AI_IMAGE_MAX_DIM) return bmp
        val ratio = AI_IMAGE_MAX_DIM.toFloat() / maxSide.toFloat()
        val targetW = max(1, (bmp.width * ratio).toInt())
        val targetH = max(1, (bmp.height * ratio).toInt())
        return Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
    }
}
