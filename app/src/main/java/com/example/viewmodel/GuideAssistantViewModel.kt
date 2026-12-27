package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.BrandPrefs
import com.example.model.BusinessPersona
import com.example.model.StudioTab
import com.example.offline.models.PrivacyMode
import com.example.offline.privacy.ConsentState
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val ASSISTANT_TAG = "GuideAssistantVM"
private const val ASSISTANT_PRIMARY_TIMEOUT_MS = 25_000L
private const val ASSISTANT_FALLBACK_TIMEOUT_MS = 35_000L

private val ASSISTANT_TRANSIENT_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val ASSISTANT_NON_TRANSIENT_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val ASSISTANT_TRANSIENT_PHRASES = listOf(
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

enum class AssistantBlockReason {
    NONE,
    PRIVACY_FULL_OFFLINE,
    MISSING_CONSENT,
    NO_NETWORK,
}

object GuideAssistantPolicy {
    fun evaluate(
        privacyMode: PrivacyMode,
        isNetworkAvailable: Boolean,
        consent: ConsentState,
    ): AssistantBlockReason = when {
        privacyMode == PrivacyMode.FULL_OFFLINE -> AssistantBlockReason.PRIVACY_FULL_OFFLINE
        !consent.allowCloudTextUpload -> AssistantBlockReason.MISSING_CONSENT
        !isNetworkAvailable -> AssistantBlockReason.NO_NETWORK
        else -> AssistantBlockReason.NONE
    }
}

@Immutable
data class AssistantAdvice(
    val summary: String,
    val steps: List<String>,
    val recommendedTab: StudioTab?,
    val privacyTip: String,
    val quickActionLabel: String,
)

@Immutable
data class AssistantEntry(
    val id: Long,
    val question: String,
    val advice: AssistantAdvice,
)

@Immutable
data class GuideAssistantUiState(
    val queryInput: String = "",
    val isLoading: Boolean = false,
    val entries: List<AssistantEntry> = emptyList(),
    val blockReason: AssistantBlockReason = AssistantBlockReason.NONE,
    val errorRes: Int? = null,
    val errorDynamic: String? = null,
)

object GuideAssistantJsonParser {
    private val allowedTabs = mapOf(
        "PHOTO" to StudioTab.PHOTO,
        "STORY" to StudioTab.STORY,
        "WEDDING" to StudioTab.WEDDING,
        "AVATAR" to StudioTab.AVATAR,
        "VIDEO" to StudioTab.VIDEO,
        "REEL" to StudioTab.REEL,
        "DIRECTOR" to StudioTab.DIRECTOR,
    )

    fun parse(rawJson: String): AssistantAdvice? {
        if (rawJson.isBlank()) return null
        return try {
            val obj = JSONObject(rawJson)
            val summary = obj.optString("summary").trim()
            if (summary.isEmpty()) return null
            val stepsArr = obj.optJSONArray("steps")
            val steps = if (stepsArr != null) {
                (0 until stepsArr.length())
                    .mapNotNull { idx -> stepsArr.optString(idx).trim().takeIf { it.isNotEmpty() } }
                    .take(6)
            } else {
                emptyList()
            }
            val rawTab = obj.optString("recommendedTab").trim().uppercase()
            val tab = allowedTabs[rawTab]
            AssistantAdvice(
                summary = summary,
                steps = steps,
                recommendedTab = tab,
                privacyTip = obj.optString("privacyTip").trim(),
                quickActionLabel = obj.optString("quickActionLabel").trim(),
            )
        } catch (_: Exception) {
            null
        }
    }
}

class GuideAssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(GuideAssistantUiState())
    val uiState: StateFlow<GuideAssistantUiState> = _uiState.asStateFlow()

    private val adviceSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "Concise, helpful Persian explanation answering the user's question (2-3 sentences max)"),
                "steps" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 clear, actionable step-by-step instructions inside AFRINOVA in natural Persian",
                ),
                "recommendedTab" to Schema.enumeration(
                    values = listOf("PHOTO", "STORY", "WEDDING", "AVATAR", "VIDEO", "REEL", "DIRECTOR", "NONE"),
                    description = "Best AFRINOVA studio tab to open next to automate the user's goal",
                ),
                "privacyTip" to Schema.string(description = "Short practical tip about privacy or offline/online usage inside AFRINOVA"),
                "quickActionLabel" to Schema.string(description = "Short button label in Persian to open the recommended studio (max 28 chars)"),
            ),
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = adviceSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are AFRINOVA's in-app workflow automation guide and practical consultant for Persian-speaking businesses " +
                        "(beauty salons, boutiques, wedding ateliers, self-modeling creators, and general shops). " +
                        "Real studios in AFRINOVA: PHOTO (offline face blur/pixelate/rose + skin retouch), " +
                        "STORY (offline 9:16 templates with price/CTA/watermark), " +
                        "WEDDING (hybrid: offline layered collage or online AI montage), " +
                        "AVATAR (hybrid: offline layered poster or online AI fashion try-on), " +
                        "VIDEO (offline moving face mask + voice effects, max 12s export), " +
                        "REEL (offline multi-slide MP4 teaser with voiceover ducking and subtitles), " +
                        "DIRECTOR (hybrid: offline rule-based ad plan or online AI campaign JSON that sends directly to Story/Reel). " +
                        "Be completely honest about what is offline vs online. Never invent non-existent features or medical claims. " +
                        "Respond strictly as JSON with all text fields in natural modern Persian (Farsi), except recommendedTab.",
                )
            },
        )

    private val primaryModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun refreshAvailability() {
        val app = getApplication<Application>()
        val reason = GuideAssistantPolicy.evaluate(
            privacyMode = PrivacyModeStore.getMode(app),
            isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
            consent = PrivacyModeStore.getConsent(app),
        )
        _uiState.update { it.copy(blockReason = reason) }
    }

    fun updateQuery(text: String) {
        _uiState.update { it.copy(queryInput = text.take(360)) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorRes = null, errorDynamic = null) }
    }

    fun askAssistant(overridePrompt: String? = null) {
        val current = _uiState.value
        if (current.isLoading) return
        val question = (overridePrompt ?: current.queryInput).trim()
        if (question.isEmpty()) return

        val app = getApplication<Application>()
        val blockReason = GuideAssistantPolicy.evaluate(
            privacyMode = PrivacyModeStore.getMode(app),
            isNetworkAvailable = NetworkStatusHelper.isNetworkAvailable(app),
            consent = PrivacyModeStore.getConsent(app),
        )
        if (blockReason != AssistantBlockReason.NONE) {
            _uiState.update { it.copy(blockReason = blockReason, errorRes = null, errorDynamic = null) }
            return
        }

        val persona: BusinessPersona = BrandPrefs.getBusinessPersona(app)
        val privacyMode = PrivacyModeStore.getMode(app)

        _uiState.update {
            it.copy(
                isLoading = true,
                queryInput = if (overridePrompt != null) "" else it.queryInput,
                blockReason = AssistantBlockReason.NONE,
                errorRes = null,
                errorDynamic = null,
            )
        }

        viewModelScope.launch {
            try {
                val prompt = content {
                    text(
                        "User business persona: ${persona.name}. " +
                            "Current app privacy mode: ${privacyMode.name}. " +
                            "User question or goal: $question",
                    )
                }
                val rawJson = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                val parsed = GuideAssistantJsonParser.parse(rawJson)
                if (parsed == null) {
                    _uiState.update {
                        it.copy(isLoading = false, errorRes = R.string.assistant_error_empty)
                    }
                    return@launch
                }
                val entry = AssistantEntry(
                    id = System.nanoTime(),
                    question = question,
                    advice = parsed,
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        queryInput = "",
                        entries = listOf(entry) + it.entries.take(7),
                        errorRes = null,
                        errorDynamic = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(ASSISTANT_TAG, "Assistant request timed out after fallback", e)
                _uiState.update {
                    it.copy(isLoading = false, errorRes = R.string.assistant_error_timeout)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(ASSISTANT_TAG, "Assistant request failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorDynamic = e.localizedMessage?.takeIf { m -> m.isNotBlank() },
                        errorRes = if (e.localizedMessage.isNullOrBlank()) R.string.assistant_error_empty else null,
                    )
                }
            }
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(ASSISTANT_PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(ASSISTANT_TAG, "Primary assistant model timed out; switching to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(ASSISTANT_TAG, "Primary assistant model transient failure; switching to flash-lite", e)
        }
        return withTimeout(ASSISTANT_FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || ASSISTANT_NON_TRANSIENT_STATUS_REGEX.containsMatchIn(msg)) return false
            return ASSISTANT_TRANSIENT_STATUS_REGEX.containsMatchIn(msg) ||
                ASSISTANT_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }
}
