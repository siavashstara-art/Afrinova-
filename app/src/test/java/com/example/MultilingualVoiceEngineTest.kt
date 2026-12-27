package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BrandPrefs
import com.example.engine.QuotaFeature
import com.example.engine.UsageQuotaManager
import com.example.engine.VoiceDialectPreset
import com.example.engine.VoiceLanguage
import com.example.engine.VoicePersona
import com.example.engine.VoiceTextNormalizer
import com.example.engine.VoiceToneStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultilingualVoiceEngineTest {

    @Test
    fun normalizePersian_convertsArabicYehKafAndStripsHashtagsAndPipes() {
        val raw = "كيفیت عالي | كالكشن جديد #آفرينوا @afrinova ؟!"
        val clean = VoiceTextNormalizer.normalize(raw, VoiceLanguage.PERSIAN)
        assertTrue(clean.contains("کیفیت عالی"))
        assertTrue(clean.contains("کالکشن جدید"))
        assertFalse(clean.contains("#آفرينوا"))
        assertFalse(clean.contains("@afrinova"))
        assertFalse(clean.contains("|"))
    }

    @Test
    fun normalizeArabic_convertsStrayPersianLettersBackToArabic() {
        val raw = "کیف حالکم اليوم | عرض خاص #إعلان"
        val clean = VoiceTextNormalizer.normalize(raw, VoiceLanguage.ARABIC)
        assertTrue(clean.contains('\u064A')) // Arabic ي
        assertTrue(clean.contains('\u0643')) // Arabic ك
        assertFalse(clean.contains('\u06CC'))
        assertFalse(clean.contains('\u06A9'))
        assertFalse(clean.contains("#إعلان"))
    }

    @Test
    fun normalizeEnglish_cleansQuotesAndDashes() {
        val raw = "Fresh drop \u2014 don\u2019t miss out | @afrinova #style"
        val clean = VoiceTextNormalizer.normalize(raw, VoiceLanguage.ENGLISH)
        assertEquals("Fresh drop, don't miss out", clean)
    }

    @Test
    fun detectPreferredPreset_distinguishesPersianArabicAndEnglish() {
        assertEquals(
            VoiceDialectPreset.FA_IR,
            VoiceTextNormalizer.detectPreferredPreset("پیشنهاد ویژه برای گالری لباس و عکاسی چهره", "fa-IR"),
        )
        assertEquals(
            VoiceDialectPreset.AR_EG,
            VoiceTextNormalizer.detectPreferredPreset("هذا العرض في المتجر مع خدمة سريعة جداً", "ar-EG"),
        )
        assertEquals(
            VoiceDialectPreset.AR_XA,
            VoiceTextNormalizer.detectPreferredPreset("تصميم إعلاني راقٍ مع خدمة التوصيل في المدينة", "fa-IR"),
        )
        assertEquals(
            VoiceDialectPreset.EN_GB,
            VoiceTextNormalizer.detectPreferredPreset("Elevate your studio presentation with timeless warmth", "en-GB"),
        )
    }

    @Test
    fun buildSpeechStyle_includesNativeAccentAndToneGuidance() {
        val style = VoiceTextNormalizer.buildSpeechStyle(
            preset = VoiceDialectPreset.FA_IR,
            persona = VoicePersona.SULAFAT,
            tone = VoiceToneStyle.LUXURY_ELEGANT,
        )
        assertTrue(style.contains("Iranian Persian"))
        assertTrue(style.contains("zero robotic flatness"))
        assertTrue(style.contains("luxury"))
    }

    @Test
    fun inspectWavDurationSec_validatesHeaderAndCalculatesDuration() {
        val payloadSize = 24_000 * 1 * 2 * 3
        val wav = ByteArray(44 + payloadSize)
        val buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        wav[0] = 'R'.code.toByte()
        wav[1] = 'I'.code.toByte()
        wav[2] = 'F'.code.toByte()
        wav[3] = 'F'.code.toByte()
        buf.putInt(4, 36 + payloadSize)
        wav[8] = 'W'.code.toByte()
        wav[9] = 'A'.code.toByte()
        wav[10] = 'V'.code.toByte()
        wav[11] = 'E'.code.toByte()
        buf.putShort(22, 1)
        buf.putInt(24, 24_000)
        buf.putShort(34, 16)

        val sec = VoiceTextNormalizer.inspectWavDurationSec(wav)
        assertNotNull(sec)
        assertEquals(3, sec)
        assertNull(VoiceTextNormalizer.inspectWavDurationSec(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun freeTierWatermark_appliesAutomaticallyAndCombinesWithCustomShopTag() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BrandPrefs.setWatermark(context, enabled = false, text = "")
        assertFalse(BrandPrefs.isProActive(context))
        assertEquals(BrandPrefs.FREE_TIER_WATERMARK, BrandPrefs.getEffectiveExportWatermark(context))

        BrandPrefs.setWatermark(context, enabled = true, text = "@my_salon")
        assertEquals(
            "@my_salon · ${BrandPrefs.FREE_TIER_WATERMARK}",
            BrandPrefs.getEffectiveExportWatermark(context),
        )
    }

    @Test
    fun voiceTtsQuota_startsAtTwoAndPromptsPaywallAfterExhaustion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        UsageQuotaManager.resetAllForTesting(context)
        assertEquals(2, UsageQuotaManager.getRemaining(context, QuotaFeature.VOICE_TTS))
        assertTrue(UsageQuotaManager.requireOrPrompt(context, QuotaFeature.VOICE_TTS))
        UsageQuotaManager.recordSuccess(context, QuotaFeature.VOICE_TTS)
        assertEquals(1, UsageQuotaManager.getRemaining(context, QuotaFeature.VOICE_TTS))
        UsageQuotaManager.recordSuccess(context, QuotaFeature.VOICE_TTS)
        assertEquals(0, UsageQuotaManager.getRemaining(context, QuotaFeature.VOICE_TTS))
        assertFalse(UsageQuotaManager.requireOrPrompt(context, QuotaFeature.VOICE_TTS))
        assertTrue(UsageQuotaManager.paywallVisible.value)
        assertEquals(QuotaFeature.VOICE_TTS, UsageQuotaManager.paywallFeature.value)
    }
}
