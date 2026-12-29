package com.example

import android.graphics.Bitmap
import com.example.engine.AiImageResult
import com.example.engine.AiImageStudioService
import com.example.engine.QuotaFeature
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.FeatureId
import com.example.offline.models.PrivacyMode
import com.example.offline.privacy.ConsentState
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Verifies:
 * 1. EngineSelector enforces FULL_OFFLINE, consent, and network rules for AI_BACKGROUND_REPLACE.
 * 2. AiImageStudioService itself aborts immediately when privacyGuard blocks (defense-in-depth).
 * 3. QuotaFeature.AI_BACKGROUND is isolated from PHOTO and VIDEO quotas.
 */
@RunWith(RobolectricTestRunner::class)
class PrivacyConsentGateTest {

    @Test
    fun aiBackgroundReplace_isBlockedInFullOfflineEvenWithConsentAndNetwork() {
        val decision = EngineSelector.select(
            featureId = FeatureId.AI_BACKGROUND_REPLACE,
            privacyMode = PrivacyMode.FULL_OFFLINE,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = true, allowCloudTextUpload = true),
            requiresImageUpload = true,
        )
        assertTrue(decision is SelectionDecision.Blocked)
        assertEquals(EngineFailureReason.BLOCKED_BY_PRIVACY_MODE, (decision as SelectionDecision.Blocked).reason)
    }

    @Test
    fun aiBackgroundReplace_isBlockedWithoutExplicitImageConsent() {
        val decision = EngineSelector.select(
            featureId = FeatureId.AI_BACKGROUND_REPLACE,
            privacyMode = PrivacyMode.HYBRID,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = false, allowCloudTextUpload = true),
            requiresImageUpload = true,
        )
        assertTrue(decision is SelectionDecision.Blocked)
        assertEquals(EngineFailureReason.MISSING_CLOUD_CONSENT, (decision as SelectionDecision.Blocked).reason)
    }

    @Test
    fun aiBackgroundReplace_isBlockedWhenNetworkUnavailable() {
        val decision = EngineSelector.select(
            featureId = FeatureId.AI_BACKGROUND_REPLACE,
            privacyMode = PrivacyMode.FULL_ONLINE,
            isNetworkAvailable = false,
            consent = ConsentState(allowCloudImageUpload = true, allowCloudTextUpload = true),
            requiresImageUpload = true,
        )
        assertTrue(decision is SelectionDecision.Blocked)
        assertEquals(EngineFailureReason.NO_NETWORK, (decision as SelectionDecision.Blocked).reason)
    }

    @Test
    fun aiBackgroundReplace_allowsCloudOnlyWithOnlineModeConsentAndNetwork() {
        val decision = EngineSelector.select(
            featureId = FeatureId.AI_BACKGROUND_REPLACE,
            privacyMode = PrivacyMode.HYBRID,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = true, allowCloudTextUpload = false),
            requiresImageUpload = true,
        )
        assertTrue(decision is SelectionDecision.UseEngine)
        assertEquals(EngineKind.CLOUD_ONLINE, (decision as SelectionDecision.UseEngine).engine)
    }

    @Test
    fun aiImageService_replaceBackground_abortsBeforeFirebaseWhenPrivacyGuardBlocks() = runTest {
        val service = AiImageStudioService()
        val dummyBitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val result = service.replaceBackground(
            subjectBitmap = dummyBitmap,
            backgroundPrompt = "studio",
            privacyGuard = { "BLOCKED_TEST_REASON" },
        )
        assertTrue(result is AiImageResult.Error)
        assertEquals("BLOCKED_TEST_REASON", (result as AiImageResult.Error).message)
    }

    @Test
    fun aiBackgroundQuota_isIsolatedFromPhotoAndVideo() {
        assertNotEquals(QuotaFeature.AI_BACKGROUND.prefKey, QuotaFeature.PHOTO.prefKey)
        assertNotEquals(QuotaFeature.AI_BACKGROUND.prefKey, QuotaFeature.VIDEO.prefKey)
        assertFalse(QuotaFeature.AI_BACKGROUND.isProOnly)
        assertTrue(QuotaFeature.AI_BACKGROUND.maxFreeUses > 0)
    }
}
