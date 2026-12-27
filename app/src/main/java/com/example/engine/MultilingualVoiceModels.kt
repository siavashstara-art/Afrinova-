package com.example.engine

import androidx.annotation.StringRes
import com.example.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/**
 * Core languages supported by the AFRINOVA multilingual voice engine.
 */
enum class VoiceLanguage(
    val code: String,
    @StringRes val labelRes: Int,
) {
    PERSIAN("fa", R.string.voice_lang_fa),
    ARABIC("ar", R.string.voice_lang_ar),
    ENGLISH("en", R.string.voice_lang_en),
}

/**
 * Regional dialects and BCP-47 locales calibrated for authentic, natural native accents
 * in Gemini 3.8 TTS and on-device TextToSpeech.
 */
enum class VoiceDialectPreset(
    val language: VoiceLanguage,
    val bcp47: String,
    val fallbackBcp47List: List<String>,
    @StringRes val labelRes: Int,
    val accentDirection: String,
) {
    FA_IR(
        language = VoiceLanguage.PERSIAN,
        bcp47 = "fa-IR",
        fallbackBcp47List = listOf("fa-IR", "fa"),
        labelRes = R.string.voice_dialect_fa_ir,
        accentDirection = "Native Iranian Persian (Tehran standard) accent, crisp Persian ezafe rhythm, natural soft vowel harmony, clear consonants (گ، چ، پ، ژ), zero foreign cadence",
    ),
    FA_AF(
        language = VoiceLanguage.PERSIAN,
        bcp47 = "fa-AF",
        fallbackBcp47List = listOf("fa-AF", "prs-AF", "fa"),
        labelRes = R.string.voice_dialect_fa_af,
        accentDirection = "Native Afghan Persian (Dari / Kabul standard) accent, warm classical vowel articulation, natural respectful pacing",
    ),
    AR_XA(
        language = VoiceLanguage.ARABIC,
        bcp47 = "ar-XA",
        fallbackBcp47List = listOf("ar-XA", "ar-001", "ar-SA", "ar"),
        labelRes = R.string.voice_dialect_ar_msa,
        accentDirection = "Native Modern Standard Arabic (Al-Fusha broadcast standard), accurate pharyngeal and emphatic consonants, healthy case endings at pauses, clear studio diction",
    ),
    AR_EG(
        language = VoiceLanguage.ARABIC,
        bcp47 = "ar-EG",
        fallbackBcp47List = listOf("ar-EG", "ar-XA", "ar"),
        labelRes = R.string.voice_dialect_ar_eg,
        accentDirection = "Native Egyptian Arabic (Cairo standard) accent, warm friendly phrasing, authentic soft jim pronunciation, lively natural cadence",
    ),
    AR_SA(
        language = VoiceLanguage.ARABIC,
        bcp47 = "ar-SA",
        fallbackBcp47List = listOf("ar-SA", "ar-AE", "ar-XA", "ar"),
        labelRes = R.string.voice_dialect_ar_gulf,
        accentDirection = "Native Gulf Arabic (Saudi/Khaleeji refined commercial accent), poised welcoming tone, natural regional cadence and crisp consonants",
    ),
    EN_US(
        language = VoiceLanguage.ENGLISH,
        bcp47 = "en-US",
        fallbackBcp47List = listOf("en-US", "en"),
        labelRes = R.string.voice_dialect_en_us,
        accentDirection = "Native General American English accent, natural connected speech, balanced warmth and crisp studio articulation",
    ),
    EN_GB(
        language = VoiceLanguage.ENGLISH,
        bcp47 = "en-GB",
        fallbackBcp47List = listOf("en-GB", "en"),
        labelRes = R.string.voice_dialect_en_gb,
        accentDirection = "Native Modern British English (Southern Standard) accent, poised refined editorial phrasing, natural intonation",
    ),
    ;

    companion object {
        fun defaultForLanguageTag(tag: String): VoiceDialectPreset {
            val normalized = tag.trim().lowercase()
            return when {
                normalized.startsWith("fa-af") || normalized.startsWith("prs") -> FA_AF
                normalized.startsWith("fa") -> FA_IR
                normalized.startsWith("ar-eg") -> AR_EG
                normalized.startsWith("ar-sa") || normalized.startsWith("ar-ae") -> AR_SA
                normalized.startsWith("ar") -> AR_XA
                normalized.startsWith("en-gb") -> EN_GB
                normalized.startsWith("en") -> EN_US
                else -> FA_IR
            }
        }
    }
}

/**
 * Verified core prebuilt voices supported by Gemini 3.8 TTS models.
 */
enum class VoicePersona(
    val voiceName: String,
    @StringRes val labelRes: Int,
    val styleHint: String,
) {
    SULAFAT(
        voiceName = "Sulafat",
        labelRes = R.string.voice_persona_sulafat,
        styleHint = "warm, velvety female studio narrator",
    ),
    ERINOME(
        voiceName = "Erinome",
        labelRes = R.string.voice_persona_erinome,
        styleHint = "clear, articulate female presenter",
    ),
    AOEDE(
        voiceName = "Aoede",
        labelRes = R.string.voice_persona_aoede,
        styleHint = "breezy, approachable female creator",
    ),
    ALGIEBA(
        voiceName = "Algieba",
        labelRes = R.string.voice_persona_algieba,
        styleHint = "smooth, reassuring male commercial voice",
    ),
    CHARON(
        voiceName = "Charon",
        labelRes = R.string.voice_persona_charon,
        styleHint = "informative, confident male broadcaster",
    ),
}

/**
 * Delivery tone metadata passed strictly via SpeechMetadata(style = ...),
 * never embedded into the verbatim spoken transcript.
 */
enum class VoiceToneStyle(
    @StringRes val labelRes: Int,
    val deliveryDirection: String,
    val localRate: Float,
    val localPitch: Float,
) {
    COMMERCIAL_WARM(
        labelRes = R.string.voice_tone_commercial,
        deliveryDirection = "warm, persuasive, upbeat social commercial energy with clean natural pauses",
        localRate = 0.98f,
        localPitch = 1.0f,
    ),
    LUXURY_ELEGANT(
        labelRes = R.string.voice_tone_luxury,
        deliveryDirection = "calm, poised, velvety luxury atelier and boutique elegance, unhurried breath control",
        localRate = 0.92f,
        localPitch = 0.96f,
    ),
    FRIENDLY_CONVERSATIONAL(
        labelRes = R.string.voice_tone_friendly,
        deliveryDirection = "friendly, relaxed, authentic everyday conversation without sounding scripted",
        localRate = 1.0f,
        localPitch = 1.02f,
    ),
    CLEAR_GUIDE(
        labelRes = R.string.voice_tone_guide,
        deliveryDirection = "clear, calm, reassuring step-by-step instructional tone with crisp enunciation",
        localRate = 0.95f,
        localPitch = 1.0f,
    ),
}

enum class VoiceEngineSource {
    GEMINI_STUDIO_TTS,
    GEMINI_LITE_TTS,
    DEVICE_OFFLINE_TTS,
}

enum class VoiceBlockReason {
    NONE,
    EMPTY_TEXT,
    PRIVACY_FULL_OFFLINE,
    MISSING_CONSENT,
    NO_NETWORK,
}

sealed interface VoiceSynthesisResult {
    data class Success(
        val wavFilePath: String,
        val durationSec: Int,
        val source: VoiceEngineSource,
        val preset: VoiceDialectPreset,
        val persona: VoicePersona,
        val voiceQualityNote: String? = null,
    ) : VoiceSynthesisResult

    data class Blocked(
        val reason: VoiceBlockReason,
    ) : VoiceSynthesisResult

    data class MissingOfflineVoice(
        val preset: VoiceDialectPreset,
    ) : VoiceSynthesisResult

    data class Error(
        val message: String? = null,
        val messageRes: Int? = null,
    ) : VoiceSynthesisResult
}

/**
 * Pure Kotlin text normalizer, accent-direction builder, script detector,
 * and WAV header validator for Persian, Arabic, and English speech output.
 */
object VoiceTextNormalizer {

    private val PERSIAN_UNIQUE_REGEX = Regex("[پچژگ]")
    private val ARABIC_UNIQUE_REGEX = Regex("[ةىئؤء]|\\b(?:ال|هذا|هذه|في|من|على|مع)\\b")
    private val ARABIC_SCRIPT_REGEX = Regex("[\\u0600-\\u06FF]")
    private val LATIN_LETTER_REGEX = Regex("[A-Za-z]")
    private val HASHTAG_REGEX = Regex("#[\\p{L}\\p{N}_]+")
    private val URL_REGEX = Regex("https?://\\S+|www\\.\\S+")
    private val HANDLE_REGEX = Regex("@[A-Za-z0-9._]+")
    private val EMOJI_AND_SYMBOL_REGEX = Regex("[\\p{So}\\p{Cs}]+")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val PIPE_OR_BULLET_REGEX = Regex("\\s*[|•▪◦·]+\\s*")
    private val STRAY_PUNCT_SPACE_REGEX = Regex("\\s+([،؛؟,.!?])")

    /**
     * Normalizes orthography and removes visual tokens that degrade TTS pronunciation
     * across Persian, Arabic, and English.
     */
    fun normalize(rawText: String, language: VoiceLanguage): String {
        if (rawText.isBlank()) return ""
        var text = rawText
            .replace("\u0640", "") // Remove tatweel elongation
            .replace("\u200B", "") // Remove zero-width space
            .replace("\uFEFF", "") // Remove BOM
        text = URL_REGEX.replace(text, " ")
        text = HASHTAG_REGEX.replace(text, " ")
        text = HANDLE_REGEX.replace(text, " ")
        text = EMOJI_AND_SYMBOL_REGEX.replace(text, " ")

        text = when (language) {
            VoiceLanguage.PERSIAN -> text
                // Convert Arabic Yeh/Kaf forms to standard Persian letters for healthy pronunciation
                .replace('\u064A', '\u06CC') // ي -> ی
                .replace('\u0649', '\u06CC') // ى -> ی
                .replace('\u0643', '\u06A9') // ك -> ک
                .replace('\u06C0', '\u0647') // ۀ -> ه
                .replace(',', '،')
                .replace(';', '؛')
                .replace('?', '؟')
                .replace(PIPE_OR_BULLET_REGEX, "، ")
                .replace('«', ' ')
                .replace('»', ' ')
            VoiceLanguage.ARABIC -> text
                // Convert stray Persian Yeh/Kaf back to standard Arabic forms for proper vowels
                .replace('\u06CC', '\u064A') // ی -> ي
                .replace('\u06A9', '\u0643') // ک -> ك
                .replace(',', '،')
                .replace(';', '؛')
                .replace('?', '؟')
                .replace(PIPE_OR_BULLET_REGEX, "، ")
                .replace('«', ' ')
                .replace('»', ' ')
            VoiceLanguage.ENGLISH -> text
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\u201C', '"')
                .replace('\u201D', '"')
                .replace("\u2014", ", ")
                .replace("\u2013", ", ")
                .replace(PIPE_OR_BULLET_REGEX, ", ")
        }

        text = text
            .replace("\r\n", ". ")
            .replace('\n', ' ')
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(STRAY_PUNCT_SPACE_REGEX, "$1")
            .trim()
            .trim(',', '،', '؛', '|', '•')
            .trim()

        return text.take(1800)
    }

    /**
     * Suggests the best regional dialect preset from the script content and current app locale.
     */
    fun detectPreferredPreset(rawText: String, fallbackAppTag: String): VoiceDialectPreset {
        val sample = rawText.trim()
        if (sample.isEmpty()) return VoiceDialectPreset.defaultForLanguageTag(fallbackAppTag)

        val arabicScriptCount = ARABIC_SCRIPT_REGEX.findAll(sample).count()
        val latinCount = LATIN_LETTER_REGEX.findAll(sample).count()

        return when {
            latinCount > arabicScriptCount * 2 && latinCount >= 3 -> {
                if (fallbackAppTag.lowercase().startsWith("en-gb")) {
                    VoiceDialectPreset.EN_GB
                } else {
                    VoiceDialectPreset.EN_US
                }
            }
            arabicScriptCount > 0 -> {
                val hasPersianSpecific = PERSIAN_UNIQUE_REGEX.containsMatchIn(sample) ||
                    sample.contains('\u06CC') || sample.contains('\u06A9')
                val hasArabicSpecific = ARABIC_UNIQUE_REGEX.containsMatchIn(sample) ||
                    sample.contains('\u064A') || sample.contains('\u0643')
                when {
                    hasPersianSpecific && !hasArabicSpecific -> {
                        if (fallbackAppTag.lowercase().startsWith("fa-af")) {
                            VoiceDialectPreset.FA_AF
                        } else {
                            VoiceDialectPreset.FA_IR
                        }
                    }
                    hasArabicSpecific && !hasPersianSpecific -> {
                        when {
                            fallbackAppTag.lowercase().startsWith("ar-eg") -> VoiceDialectPreset.AR_EG
                            fallbackAppTag.lowercase().startsWith("ar-sa") -> VoiceDialectPreset.AR_SA
                            else -> VoiceDialectPreset.AR_XA
                        }
                    }
                    fallbackAppTag.lowercase().startsWith("ar") -> VoiceDialectPreset.defaultForLanguageTag(fallbackAppTag)
                    else -> VoiceDialectPreset.FA_IR
                }
            }
            else -> VoiceDialectPreset.defaultForLanguageTag(fallbackAppTag)
        }
    }

    /**
     * Builds the turn-level SpeechMetadata style instruction combining voice character,
     * authentic native regional accent, and studio delivery tone.
     */
    fun buildSpeechStyle(
        preset: VoiceDialectPreset,
        persona: VoicePersona,
        tone: VoiceToneStyle,
    ): String {
        return "${preset.accentDirection}. Speak as a ${persona.styleHint} with ${tone.deliveryDirection}. " +
            "Maintain natural breath pauses, zero robotic flatness, and authentic local pronunciation."
    }

    /**
     * Validates a RIFF/WAVE byte array returned by Gemini 3.8 TTS unary generation
     * and computes its accurate playback duration in seconds.
     */
    fun inspectWavDurationSec(bytes: ByteArray): Int? {
        if (bytes.size < 44) return null
        val isRiff = bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        val isWave = bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
        if (!isRiff || !isWave) return null

        val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        val sampleRate = header.getInt(24).coerceAtLeast(8_000)
        val channels = header.getShort(22).toInt().coerceAtLeast(1)
        val bitsPerSample = header.getShort(34).toInt().coerceAtLeast(8)
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val payloadBytes = (bytes.size - 44).coerceAtLeast(0)
        if (byteRate <= 0 || payloadBytes <= 0) return null
        val sec = (payloadBytes.toDouble() / byteRate.toDouble())
        return max(1, kotlin.math.ceil(sec).toInt())
    }
}
