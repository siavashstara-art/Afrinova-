package com.example.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Log
import com.example.R
import com.example.offline.models.PrivacyMode
import com.example.offline.privacy.NetworkStatusHelper
import com.example.offline.privacy.PrivacyModeStore
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.SpeechMetadata
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

private const val VOICE_TAG = "MultilingualVoiceEngine"
private const val TTS_PRIMARY_MODEL = "gemini-3.8-flash-tts"
private const val TTS_FALLBACK_MODEL = "gemini-3.8-flash-lite-tts"
private const val TTS_PRIMARY_TIMEOUT_MS = 25_000L
private const val TTS_FALLBACK_TIMEOUT_MS = 35_000L

private val TTS_TRANSIENT_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val TTS_NON_TRANSIENT_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TTS_TRANSIENT_PHRASES = listOf(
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

/**
 * Dual-mode multilingual voice synthesizer delivering native-quality Persian (fa-IR / fa-AF),
 * Arabic (ar-XA / ar-EG / ar-SA), and English (en-US / en-GB) narration.
 *
 * Online: Gemini 3.8 Flash TTS via Firebase AI Logic (no API key required) returning 24kHz WAV,
 *         with split-timeout failover to Gemini 3.8 Flash-Lite TTS on transient errors only.
 * Offline: On-device TextToSpeech selecting the highest-quality installed local voice for the
 *          requested dialect, transparently reporting when a native offline pack is missing.
 */
@OptIn(PublicPreviewAPI::class)
object MultilingualVoiceEngine {

    /**
     * Synthesizes natural native speech online using Gemini 3.8 TTS.
     * Respects Full Offline privacy mode, cloud consent, and connectivity transparently.
     */
    suspend fun synthesizeOnlineStudio(
        context: Context,
        rawText: String,
        preset: VoiceDialectPreset,
        persona: VoicePersona,
        tone: VoiceToneStyle,
    ): VoiceSynthesisResult {
        val normalized = VoiceTextNormalizer.normalize(rawText, preset.language)
        if (normalized.isEmpty()) {
            return VoiceSynthesisResult.Blocked(VoiceBlockReason.EMPTY_TEXT)
        }

        val privacyMode = PrivacyModeStore.getMode(context)
        val consent = PrivacyModeStore.getConsent(context)
        val isOnline = NetworkStatusHelper.isNetworkAvailable(context)

        when {
            privacyMode == PrivacyMode.FULL_OFFLINE -> {
                return VoiceSynthesisResult.Blocked(VoiceBlockReason.PRIVACY_FULL_OFFLINE)
            }
            !consent.allowCloudTextUpload -> {
                return VoiceSynthesisResult.Blocked(VoiceBlockReason.MISSING_CONSENT)
            }
            !isOnline -> {
                return VoiceSynthesisResult.Blocked(VoiceBlockReason.NO_NETWORK)
            }
        }

        val styleDirection = VoiceTextNormalizer.buildSpeechStyle(preset, persona, tone)

        return try {
            val (wavBytes, source) = runWithFailover(
                preset = preset,
                persona = persona,
                transcript = normalized,
                styleDirection = styleDirection,
            )
            if (wavBytes == null || wavBytes.size < 44) {
                return VoiceSynthesisResult.Error(messageRes = R.string.voice_err_empty_audio)
            }
            val durationSec = VoiceTextNormalizer.inspectWavDurationSec(wavBytes) ?: 1
            val outFile = File(context.cacheDir, "afrinova_tts_${preset.name.lowercase()}_${System.currentTimeMillis()}.wav")
            withContext(Dispatchers.IO) {
                outFile.writeBytes(wavBytes)
            }
            VoiceSynthesisResult.Success(
                wavFilePath = outFile.absolutePath,
                durationSec = durationSec,
                source = source,
                preset = preset,
                persona = persona,
                voiceQualityNote = "WAV 24kHz · ${preset.bcp47} · ${persona.voiceName}",
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(VOICE_TAG, "Gemini TTS timed out after fallback", e)
            VoiceSynthesisResult.Error(messageRes = R.string.voice_err_timeout)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Gemini TTS failed", e)
            VoiceSynthesisResult.Error(
                message = e.localizedMessage?.takeIf { it.isNotBlank() },
                messageRes = if (e.localizedMessage.isNullOrBlank()) R.string.voice_err_generic else null,
            )
        }
    }

    /**
     * Synthesizes speech fully on-device into a WAV file using the highest-quality local voice
     * installed on the phone for the selected language & dialect. Never silently falls back to
     * a wrong language or robotically mangled English voice for Persian/Arabic scripts.
     */
    suspend fun synthesizeOfflineDevice(
        context: Context,
        rawText: String,
        preset: VoiceDialectPreset,
        tone: VoiceToneStyle,
    ): VoiceSynthesisResult {
        val normalized = VoiceTextNormalizer.normalize(rawText, preset.language)
        if (normalized.isEmpty()) {
            return VoiceSynthesisResult.Blocked(VoiceBlockReason.EMPTY_TEXT)
        }

        val appCtx = context.applicationContext
        val outFile = File(appCtx.cacheDir, "afrinova_local_tts_${preset.name.lowercase()}_${System.currentTimeMillis()}.wav")

        return withTimeout(25_000L) {
            suspendCancellableCoroutine { cont ->
                var ttsRef: TextToSpeech? = null
                fun cleanup() {
                    try {
                        ttsRef?.stop()
                        ttsRef?.shutdown()
                    } catch (_: Exception) {
                    }
                    ttsRef = null
                }

                cont.invokeOnCancellation { cleanup() }

                val engine = TextToSpeech(appCtx) { status ->
                    if (!cont.isActive) {
                        cleanup()
                        return@TextToSpeech
                    }
                    val tts = ttsRef
                    if (status != TextToSpeech.SUCCESS || tts == null) {
                        cleanup()
                        cont.resume(VoiceSynthesisResult.Error(messageRes = R.string.voice_err_local_unavailable))
                        return@TextToSpeech
                    }

                    val selectedVoice = findBestLocalVoice(tts, preset)
                    if (selectedVoice != null) {
                        tts.voice = selectedVoice
                    } else {
                        val localeMatch = findBestAvailableLocale(tts, preset)
                        if (localeMatch == null) {
                            cleanup()
                            outFile.delete()
                            cont.resume(VoiceSynthesisResult.MissingOfflineVoice(preset))
                            return@TextToSpeech
                        }
                        tts.language = localeMatch
                    }

                    tts.setSpeechRate(tone.localRate)
                    tts.setPitch(tone.localPitch)

                    val utteranceId = "afrinova_${System.nanoTime()}"
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}

                        override fun onDone(id: String?) {
                            if (id != utteranceId) return
                            val duration = try {
                                val bytes = if (outFile.exists() && outFile.length() >= 44L) outFile.readBytes() else null
                                bytes?.let { VoiceTextNormalizer.inspectWavDurationSec(it) } ?: estimateSpeechSec(normalized)
                            } catch (_: Exception) {
                                estimateSpeechSec(normalized)
                            }
                            cleanup()
                            if (cont.isActive) {
                                if (outFile.exists() && outFile.length() >= 44L) {
                                    cont.resume(
                                        VoiceSynthesisResult.Success(
                                            wavFilePath = outFile.absolutePath,
                                            durationSec = duration,
                                            source = VoiceEngineSource.DEVICE_OFFLINE_TTS,
                                            preset = preset,
                                            persona = VoicePersona.ERINOME,
                                            voiceQualityNote = selectedVoice?.name ?: preset.bcp47,
                                        ),
                                    )
                                } else {
                                    cont.resume(VoiceSynthesisResult.Error(messageRes = R.string.voice_err_local_unavailable))
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) {
                            if (id != utteranceId) return
                            cleanup()
                            outFile.delete()
                            if (cont.isActive) {
                                cont.resume(VoiceSynthesisResult.Error(messageRes = R.string.voice_err_local_unavailable))
                            }
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            if (id != utteranceId) return
                            cleanup()
                            outFile.delete()
                            if (cont.isActive) {
                                cont.resume(VoiceSynthesisResult.Error(messageRes = R.string.voice_err_local_unavailable))
                            }
                        }
                    })

                    val synthResult = tts.synthesizeToFile(normalized, Bundle(), outFile, utteranceId)
                    if (synthResult != TextToSpeech.SUCCESS) {
                        cleanup()
                        outFile.delete()
                        if (cont.isActive) {
                            cont.resume(VoiceSynthesisResult.Error(messageRes = R.string.voice_err_local_unavailable))
                        }
                    }
                }
                ttsRef = engine
            }
        }
    }

    private fun buildTtsModel(
        modelName: String,
        preset: VoiceDialectPreset,
        persona: VoicePersona,
    ): GenerativeModel {
        // NOTE: Gemini 3.8 TTS models reject systemInstruction, temperature, topP, topK, and thinkingConfig with HTTP 400.
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(
                voice = Voice(persona.voiceName),
                languageCode = preset.bcp47,
            )
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config,
        )
    }

    private suspend fun runWithFailover(
        preset: VoiceDialectPreset,
        persona: VoicePersona,
        transcript: String,
        styleDirection: String,
    ): Pair<ByteArray?, VoiceEngineSource> {
        val prompt = content {
            text(
                text = transcript,
                speechMetadata = SpeechMetadata(style = styleDirection),
            )
        }

        try {
            val primary = buildTtsModel(TTS_PRIMARY_MODEL, preset, persona)
            val bytes = withTimeout(TTS_PRIMARY_TIMEOUT_MS) {
                extractWavBytes(primary.generateContent(prompt))
            }
            return bytes to VoiceEngineSource.GEMINI_STUDIO_TTS
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(VOICE_TAG, "Primary TTS ($TTS_PRIMARY_MODEL) timed out; falling back to $TTS_FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(VOICE_TAG, "Primary TTS transient failure; falling back to $TTS_FALLBACK_MODEL", e)
        }

        val fallback = buildTtsModel(TTS_FALLBACK_MODEL, preset, persona)
        val fallbackBytes = withTimeout(TTS_FALLBACK_TIMEOUT_MS) {
            extractWavBytes(fallback.generateContent(prompt))
        }
        return fallbackBytes to VoiceEngineSource.GEMINI_LITE_TTS
    }

    private fun extractWavBytes(response: com.google.firebase.ai.type.GenerateContentResponse): ByteArray? {
        val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
        for (part in parts) {
            if (part is InlineDataPart && part.inlineData.isNotEmpty()) {
                return part.inlineData
            }
        }
        return null
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || TTS_NON_TRANSIENT_STATUS_REGEX.containsMatchIn(msg)) return false
            return TTS_TRANSIENT_STATUS_REGEX.containsMatchIn(msg) ||
                TTS_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun findBestLocalVoice(tts: TextToSpeech, preset: VoiceDialectPreset): AndroidTtsVoice? {
        val availableVoices = try {
            tts.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        if (availableVoices.isEmpty()) return null

        val localVoices = availableVoices.filter { !it.isNetworkConnectionRequired }
        for (tag in preset.fallbackBcp47List) {
            val target = Locale.forLanguageTag(tag)
            val exact = localVoices
                .filter { v ->
                    v.locale.language.equals(target.language, ignoreCase = true) &&
                        (target.country.isEmpty() || v.locale.country.equals(target.country, ignoreCase = true))
                }
                .maxByOrNull { it.quality }
            if (exact != null) return exact
        }
        return localVoices
            .filter { it.locale.language.equals(preset.language.code, ignoreCase = true) }
            .maxByOrNull { it.quality }
    }

    private fun findBestAvailableLocale(tts: TextToSpeech, preset: VoiceDialectPreset): Locale? {
        for (tag in preset.fallbackBcp47List) {
            val candidate = Locale.forLanguageTag(tag)
            val availability = tts.isLanguageAvailable(candidate)
            if (availability == TextToSpeech.LANG_AVAILABLE ||
                availability == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                availability == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
            ) {
                return candidate
            }
        }
        return null
    }

    private fun estimateSpeechSec(text: String): Int {
        val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
        return (words / 2.2).toInt().coerceAtLeast(1)
    }
}
