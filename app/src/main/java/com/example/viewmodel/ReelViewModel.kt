package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.MultilingualVoiceEngine
import com.example.engine.ReelExporter
import com.example.engine.VoiceBlockReason
import com.example.engine.VoiceDialectPreset
import com.example.engine.VoiceEngineSource
import com.example.engine.VoicePersona
import com.example.engine.VoiceSynthesisResult
import com.example.engine.VoiceTextNormalizer
import com.example.engine.VoiceToneStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "ReelViewModel"

enum class ReelAudioSource(@StringRes val labelRes: Int) {
    MIXED(R.string.audio_source_mixed),
    VOICE(R.string.audio_source_voice),
    MUSIC(R.string.audio_source_music),
    NONE(R.string.audio_source_none),
}

@Immutable
data class ReelSlide(
    val id: Long,
    val bitmap: Bitmap,
)

@Immutable
data class ReelUiState(
    val slides: List<ReelSlide> = emptyList(),
    val secondsPerSlide: Int = 3,
    val headline: String = "",
    val ctaText: String = "",
    val subtitleScript: String = "",
    val enableDucking: Boolean = true,
    val audioSource: ReelAudioSource = ReelAudioSource.VOICE,
    val isRecording: Boolean = false,
    val recordingElapsedSec: Int = 0,
    val voiceDurationSec: Int = 0,
    val hasRecordedVoice: Boolean = false,
    val musicUri: Uri? = null,
    val musicName: String? = null,
    val isPlayingAudio: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgressPercent: Int = 0,
    val exportedVideoUri: Uri? = null,
    val statusMessageRes: Int? = null,
    val aiVoiceoverScript: String = "",
    val aiMusicMood: String = "",
    val voiceScriptDraft: String = "",
    val voiceDialectPreset: VoiceDialectPreset = VoiceDialectPreset.FA_IR,
    val voicePersona: VoicePersona = VoicePersona.SULAFAT,
    val voiceToneStyle: VoiceToneStyle = VoiceToneStyle.COMMERCIAL_WARM,
    val isSynthesizingVoice: Boolean = false,
    val generatedVoiceBadge: String? = null,
    val voiceErrorText: String? = null,
)

class ReelViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ReelUiState())
    val uiState: StateFlow<ReelUiState> = _uiState.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var timerJob: Job? = null
    private var voiceFile: File? = null

    fun addSlidesFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    ImageProcessor.decodeUriBitmap(getApplication(), uri)?.let { bmp ->
                        ReelSlide(id = System.nanoTime() + uri.hashCode(), bitmap = bmp)
                    }
                }
            }
            if (loaded.isNotEmpty()) {
                _uiState.update {
                    it.copy(slides = (it.slides + loaded).take(10))
                }
            }
        }
    }

    fun removeSlide(slideId: Long) {
        _uiState.update { state ->
            state.copy(slides = state.slides.filterNot { it.id == slideId })
        }
    }

    fun applyAiCampaign(
        bitmaps: List<Bitmap>,
        headline: String,
        ctaText: String,
        subtitleLines: List<String>,
        secondsPerSlide: Int,
        voiceoverScript: String = "",
        musicMood: String = "",
    ) {
        val newSlides = bitmaps.take(10).mapIndexed { idx, bmp ->
            ReelSlide(id = System.nanoTime() + idx, bitmap = bmp)
        }
        _uiState.update {
            it.copy(
                slides = newSlides,
                headline = headline,
                ctaText = ctaText,
                subtitleScript = subtitleLines.joinToString("\n"),
                secondsPerSlide = secondsPerSlide.coerceIn(2, 6),
                aiVoiceoverScript = voiceoverScript,
                aiMusicMood = musicMood,
                voiceScriptDraft = if (voiceoverScript.isNotBlank()) voiceoverScript else it.voiceScriptDraft,
                voiceDialectPreset = if (voiceoverScript.isNotBlank()) {
                    VoiceTextNormalizer.detectPreferredPreset(
                        voiceoverScript,
                        getApplication<Application>().resources.configuration.locales.get(0)?.toLanguageTag().orEmpty(),
                    )
                } else {
                    it.voiceDialectPreset
                },
                exportedVideoUri = null,
            )
        }
    }

    fun loadAfrinovaPromoPreset() {
        viewModelScope.launch {
            val sampleResIds = listOf(
                R.drawable.img_sample_studio_1_1798062090117,
                R.drawable.img_sample_studio_2_1798062090522,
            )
            val loaded = withContext(Dispatchers.IO) {
                sampleResIds.mapNotNull { resId ->
                    try {
                        ImageProcessor.decodeSampleBitmap(getApplication(), resId)?.let { bmp ->
                            ReelSlide(id = System.nanoTime() + resId, bitmap = bmp)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }
            if (loaded.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        slides = loaded,
                        headline = "استودیوی خلاقیت و حریم خصوصی آفرینوا • Afrinova",
                        ctaText = "نصب رایگان و شروع ویرایش | @afrinova",
                        subtitleScript = "شطرنجی و مات‌سازی چهره آفلاین\nمونتاژ عروس و داماد و آواتار مد\nصنعت استوری‌ساز حرفه‌ای اینستاگرام\nساخت تیزر ویدیویی و صداگذاری",
                        secondsPerSlide = 5,
                        exportedVideoUri = null,
                        statusMessageRes = R.string.msg_bg_success,
                    )
                }
            }
        }
    }

    fun setSecondsPerSlide(sec: Int) {
        _uiState.update { it.copy(secondsPerSlide = sec.coerceIn(2, 6)) }
    }

    fun updateHeadline(text: String) {
        _uiState.update { it.copy(headline = text) }
    }

    fun updateCtaText(text: String) {
        _uiState.update { it.copy(ctaText = text) }
    }

    fun updateSubtitleScript(text: String) {
        _uiState.update { it.copy(subtitleScript = text) }
    }

    fun setDuckingEnabled(enabled: Boolean) {
        _uiState.update { it.copy(enableDucking = enabled) }
    }

    fun selectAudioSource(source: ReelAudioSource) {
        stopAudioPlayback()
        _uiState.update { it.copy(audioSource = source) }
    }

    fun updateVoiceScriptDraft(text: String) {
        _uiState.update { it.copy(voiceScriptDraft = text.take(1800), voiceErrorText = null) }
    }

    fun selectVoiceDialect(preset: VoiceDialectPreset) {
        _uiState.update { it.copy(voiceDialectPreset = preset, voiceErrorText = null) }
    }

    fun selectVoicePersona(persona: VoicePersona) {
        _uiState.update { it.copy(voicePersona = persona) }
    }

    fun selectVoiceTone(tone: VoiceToneStyle) {
        _uiState.update { it.copy(voiceToneStyle = tone) }
    }

    fun autoDetectVoiceDialect() {
        val current = _uiState.value
        val sample = current.voiceScriptDraft.ifBlank { current.aiVoiceoverScript }
        val appTag = getApplication<Application>().resources.configuration.locales.get(0)?.toLanguageTag().orEmpty()
        val detected = VoiceTextNormalizer.detectPreferredPreset(sample, appTag)
        _uiState.update { it.copy(voiceDialectPreset = detected, voiceErrorText = null) }
    }

    fun generateOnlineVoiceover() {
        val state = _uiState.value
        if (state.isSynthesizingVoice) return
        val script = state.voiceScriptDraft.ifBlank { state.aiVoiceoverScript }.trim()
        if (script.isEmpty()) {
            _uiState.update { it.copy(voiceErrorText = getApplication<Application>().getString(R.string.voice_err_empty_text)) }
            return
        }
        val app = getApplication<Application>()
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(app, com.example.engine.QuotaFeature.VOICE_TTS)) {
            return
        }
        stopAudioPlayback()
        _uiState.update { it.copy(isSynthesizingVoice = true, voiceErrorText = null) }
        viewModelScope.launch {
            val result = MultilingualVoiceEngine.synthesizeOnlineStudio(
                context = getApplication(),
                rawText = script,
                preset = state.voiceDialectPreset,
                persona = state.voicePersona,
                tone = state.voiceToneStyle,
            )
            applyVoiceSynthesisResult(result)
        }
    }

    fun generateOfflineVoiceover() {
        val state = _uiState.value
        if (state.isSynthesizingVoice) return
        val script = state.voiceScriptDraft.ifBlank { state.aiVoiceoverScript }.trim()
        if (script.isEmpty()) {
            _uiState.update { it.copy(voiceErrorText = getApplication<Application>().getString(R.string.voice_err_empty_text)) }
            return
        }
        stopAudioPlayback()
        _uiState.update { it.copy(isSynthesizingVoice = true, voiceErrorText = null) }
        viewModelScope.launch {
            val result = MultilingualVoiceEngine.synthesizeOfflineDevice(
                context = getApplication(),
                rawText = script,
                preset = state.voiceDialectPreset,
                tone = state.voiceToneStyle,
            )
            applyVoiceSynthesisResult(result)
        }
    }

    private fun applyVoiceSynthesisResult(result: VoiceSynthesisResult) {
        val app = getApplication<Application>()
        when (result) {
            is VoiceSynthesisResult.Success -> {
                val outFile = File(result.wavFilePath)
                if (outFile.exists() && outFile.length() > 0L) {
                    voiceFile?.delete()
                    voiceFile = outFile
                }
                if (result.source == VoiceEngineSource.GEMINI_STUDIO_TTS || result.source == VoiceEngineSource.GEMINI_LITE_TTS) {
                    com.example.engine.UsageQuotaManager.recordSuccess(app, com.example.engine.QuotaFeature.VOICE_TTS)
                }
                val sourceLabel = when (result.source) {
                    VoiceEngineSource.GEMINI_STUDIO_TTS -> app.getString(R.string.voice_badge_gemini_studio)
                    VoiceEngineSource.GEMINI_LITE_TTS -> app.getString(R.string.voice_badge_gemini_lite)
                    VoiceEngineSource.DEVICE_OFFLINE_TTS -> app.getString(R.string.voice_badge_device_offline)
                }
                val badge = "$sourceLabel · ${result.voiceQualityNote.orEmpty()} (${result.durationSec}s)"
                _uiState.update {
                    it.copy(
                        isSynthesizingVoice = false,
                        hasRecordedVoice = true,
                        voiceDurationSec = result.durationSec,
                        audioSource = if (it.musicUri != null) ReelAudioSource.MIXED else ReelAudioSource.VOICE,
                        generatedVoiceBadge = badge,
                        voiceErrorText = null,
                        statusMessageRes = R.string.voice_ready_toast,
                    )
                }
            }
            is VoiceSynthesisResult.Blocked -> {
                val res = when (result.reason) {
                    VoiceBlockReason.EMPTY_TEXT -> R.string.voice_err_empty_text
                    VoiceBlockReason.PRIVACY_FULL_OFFLINE -> R.string.voice_blocked_full_offline
                    VoiceBlockReason.MISSING_CONSENT -> R.string.voice_blocked_no_consent
                    VoiceBlockReason.NO_NETWORK -> R.string.voice_blocked_no_network
                    VoiceBlockReason.NONE -> R.string.voice_err_generic
                }
                _uiState.update { it.copy(isSynthesizingVoice = false, voiceErrorText = app.getString(res)) }
            }
            is VoiceSynthesisResult.MissingOfflineVoice -> {
                val dialectName = app.getString(result.preset.labelRes)
                _uiState.update {
                    it.copy(
                        isSynthesizingVoice = false,
                        voiceErrorText = app.getString(R.string.voice_missing_offline_pack, dialectName),
                    )
                }
            }
            is VoiceSynthesisResult.Error -> {
                val msg = result.message ?: app.getString(result.messageRes ?: R.string.voice_err_generic)
                _uiState.update { it.copy(isSynthesizingVoice = false, voiceErrorText = msg) }
            }
        }
    }

    fun setMusicUri(uri: Uri) {
        stopAudioPlayback()
        val displayName = queryFileName(uri) ?: "audio"
        _uiState.update {
            it.copy(
                musicUri = uri,
                musicName = displayName,
                audioSource = if (it.hasRecordedVoice) ReelAudioSource.MIXED else ReelAudioSource.MUSIC,
            )
        }
    }

    fun clearMusic() {
        stopAudioPlayback()
        _uiState.update {
            it.copy(
                musicUri = null,
                musicName = null,
                audioSource = if (it.hasRecordedVoice) ReelAudioSource.VOICE else ReelAudioSource.NONE,
            )
        }
    }

    fun startRecording() {
        stopAudioPlayback()
        if (_uiState.value.isRecording) return

        val app = getApplication<Application>()
        val file = File(app.cacheDir, "voiceover_${System.currentTimeMillis()}.m4a")
        try {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(app)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioSamplingRate(44100)
            rec.setAudioEncodingBitRate(96000)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()

            recorder = rec
            voiceFile?.delete()
            voiceFile = file

            _uiState.update {
                it.copy(
                    isRecording = true,
                    recordingElapsedSec = 0,
                    audioSource = ReelAudioSource.VOICE,
                )
            }

            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                var sec = 0
                while (_uiState.value.isRecording) {
                    delay(1000L)
                    sec++
                    _uiState.update { it.copy(recordingElapsedSec = sec) }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            file.delete()
            _uiState.update {
                it.copy(isRecording = false, statusMessageRes = R.string.msg_record_error)
            }
        }
    }

    fun stopRecording() {
        if (!_uiState.value.isRecording) return
        timerJob?.cancel()
        val duration = _uiState.value.recordingElapsedSec.coerceAtLeast(1)
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
        }
        val valid = voiceFile?.exists() == true && (voiceFile?.length() ?: 0L) > 0L
        _uiState.update {
            it.copy(
                isRecording = false,
                hasRecordedVoice = valid,
                voiceDurationSec = if (valid) duration else 0,
                audioSource = when {
                    valid && it.musicUri != null -> ReelAudioSource.MIXED
                    valid -> ReelAudioSource.VOICE
                    else -> it.audioSource
                },
            )
        }
    }

    fun toggleAudioPreview() {
        if (_uiState.value.isPlayingAudio) {
            stopAudioPlayback()
            return
        }
        val state = _uiState.value
        val app = getApplication<Application>()
        try {
            val mp = MediaPlayer()
            when (state.audioSource) {
                ReelAudioSource.MIXED, ReelAudioSource.VOICE -> {
                    val vf = voiceFile?.takeIf { it.exists() && it.length() > 0L }
                    if (vf != null) {
                        mp.setDataSource(vf.absolutePath)
                    } else if (state.audioSource == ReelAudioSource.MIXED && state.musicUri != null) {
                        mp.setDataSource(app, state.musicUri)
                    } else {
                        mp.release()
                        return
                    }
                }
                ReelAudioSource.MUSIC -> {
                    val uri = state.musicUri ?: return
                    mp.setDataSource(app, uri)
                }
                ReelAudioSource.NONE -> return
            }
            mp.setOnCompletionListener { stopAudioPlayback() }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            _uiState.update { it.copy(isPlayingAudio = true) }
        } catch (e: Exception) {
            Log.e(TAG, "Audio preview failed", e)
            stopAudioPlayback()
        }
    }

    fun stopAudioPlayback() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _uiState.update { it.copy(isPlayingAudio = false) }
    }

    fun exportReel() {
        stopAudioPlayback()
        if (_uiState.value.isRecording) stopRecording()

        val state = _uiState.value
        if (state.slides.isEmpty()) {
            _uiState.update { it.copy(statusMessageRes = R.string.msg_reel_need_slides) }
            return
        }
        if (!com.example.engine.UsageQuotaManager.requireOrPrompt(getApplication(), com.example.engine.QuotaFeature.REEL)) {
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isExporting = true, exportProgressPercent = 0, exportedVideoUri = null)
            }
            val selectedAudioFile = when (state.audioSource) {
                ReelAudioSource.VOICE, ReelAudioSource.MIXED -> voiceFile
                else -> null
            }
            val selectedAudioUri = when (state.audioSource) {
                ReelAudioSource.MUSIC, ReelAudioSource.MIXED -> state.musicUri
                else -> null
            }
            val subLines = state.subtitleScript
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val outUri = withContext(Dispatchers.IO) {
                ReelExporter.exportPromoReelMp4(
                    context = getApplication(),
                    slides = state.slides.map { it.bitmap },
                    secondsPerSlide = state.secondsPerSlide,
                    headline = state.headline,
                    ctaText = state.ctaText,
                    subtitleLines = subLines,
                    audioUri = selectedAudioUri,
                    audioFile = selectedAudioFile,
                    enableDucking = state.enableDucking,
                    watermarkText = BrandPrefs.getEffectiveExportWatermark(getApplication()),
                    onProgress = { pct ->
                        _uiState.update { it.copy(exportProgressPercent = pct) }
                    },
                )
            }

            if (outUri != null) {
                com.example.engine.UsageQuotaManager.recordSuccess(getApplication(), com.example.engine.QuotaFeature.REEL)
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    exportProgressPercent = 0,
                    exportedVideoUri = outUri,
                    statusMessageRes = if (outUri != null) R.string.msg_reel_saved else R.string.msg_reel_export_error,
                )
            }
        }
    }

    fun notifyMicPermissionDenied() {
        _uiState.update { it.copy(statusMessageRes = R.string.msg_mic_permission_needed) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null) }
    }

    private fun queryFileName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        stopAudioPlayback()
        try { recorder?.release() } catch (_: Exception) {}
        super.onCleared()
    }
}
