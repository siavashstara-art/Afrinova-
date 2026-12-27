package com.example.offline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BrandPrefs
import com.example.engine.StarterCreditPacks
import com.example.model.AvatarBodyType
import com.example.model.AvatarSkinTone
import com.example.model.BusinessPersona
import com.example.model.WeddingScene
import com.example.offline.account.LocalAccountManager
import com.example.offline.advertising.OfflineAdBrief
import com.example.offline.advertising.OfflineAdDirector
import com.example.offline.fashion.FashionAvatarRequest
import com.example.offline.fashion.OfflineFashionAvatar
import com.example.offline.image.ColorGradeParams
import com.example.offline.image.ColorGradingEngine
import com.example.offline.image.LayerCompositor
import com.example.offline.image.ManualMaskTool
import com.example.offline.image.MaskProcessor
import com.example.offline.image.MaskUtils
import com.example.offline.models.CurrencyConfig
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.FeatureId
import com.example.offline.models.LayerSpec
import com.example.offline.models.LightDir
import com.example.offline.models.LocalProfile
import com.example.offline.models.NormalizedRect
import com.example.offline.models.PrivacyMode
import com.example.offline.models.SceneSlot
import com.example.offline.models.SceneTemplate
import com.example.offline.privacy.ConsentState
import com.example.offline.registry.EngineSelector
import com.example.offline.registry.SelectionDecision
import com.example.offline.wedding.SceneTemplateRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OfflineEngineUnitTests {

    @Test
    fun `maskUtils keeps opaque alpha clears zero and preserves caller bitmaps`() {
        val source = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val mask = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.TRANSPARENT)
            setPixel(0, 0, Color.argb(255, 255, 255, 255))
            setPixel(1, 0, Color.argb(128, 255, 255, 255))
        }
        val outcome = MaskUtils.applyMask(source, mask)
        assertTrue(outcome is EngineOutcome.Success)
        val masked = (outcome as EngineOutcome.Success).value

        assertFalse(source.isRecycled)
        assertFalse(mask.isRecycled)
        assertEquals(255, Color.alpha(masked.getPixel(0, 0)))
        assertEquals(0, Color.alpha(masked.getPixel(3, 3)))
        assertTrue(Color.alpha(masked.getPixel(1, 0)) in 100..155)
        masked.recycle()
        source.recycle()
        mask.recycle()
    }

    @Test
    fun `maskProcessor converts floatBuffer and mlKitByteBuffer with little endian order`() {
        val values = floatArrayOf(0.0f, 0.5f, 1.0f, 0.25f)
        val floatBuffer = FloatBuffer.wrap(values)
        val maskOutcome = MaskProcessor.floatBufferToAlphaMask(
            floatBuffer = floatBuffer,
            maskWidth = 2,
            maskHeight = 2,
            softEdges = true,
        )
        assertTrue(maskOutcome is EngineOutcome.Success)
        val mask = (maskOutcome as EngineOutcome.Success).value
        assertEquals(0, Color.alpha(mask.getPixel(0, 0)))
        assertEquals(255, Color.alpha(mask.getPixel(0, 1)))
        assertTrue(Color.alpha(mask.getPixel(1, 0)) in 120..135)
        mask.recycle()

        val byteBuffer = ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        values.forEach { byteBuffer.putFloat(it) }
        byteBuffer.rewind()
        val mlKitOutcome = MaskProcessor.mlKitByteBufferToAlphaMask(byteBuffer, 2, 2)
        assertTrue(mlKitOutcome is EngineOutcome.Success)
        val mlKitMask = (mlKitOutcome as EngineOutcome.Success).value
        assertEquals(0, Color.alpha(mlKitMask.getPixel(0, 0)))
        assertEquals(255, Color.alpha(mlKitMask.getPixel(0, 1)))
        mlKitMask.recycle()
    }

    @Test
    fun `manualMaskTool supports draw erase and explicit dispose`() {
        val tool = ManualMaskTool.create(width = 32, height = 32, initiallyKeepAll = false)
        tool.drawStroke(
            pointsPx = listOf(4f to 4f, 12f to 12f, 20f to 20f),
            strokeWidthPx = 10f,
            erase = false,
        )
        assertTrue(Color.alpha(tool.peekMask().getPixel(12, 12)) > 0)

        tool.drawStroke(
            pointsPx = listOf(12f to 12f),
            strokeWidthPx = 12f,
            erase = true,
        )
        assertEquals(0, Color.alpha(tool.peekMask().getPixel(12, 12)))

        tool.dispose()
        assertTrue(tool.isDisposed)
    }

    @Test
    fun `layerCompositor calculates power-of-two sample size and composes layers safely`() = runTest {
        val sample = LayerCompositor.calculateInSampleSize(srcWidth = 4000, srcHeight = 3000, maxDim = 1000)
        assertTrue(sample >= 2)

        val layerBmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val outcome = LayerCompositor.compose(
            outputWidth = 64,
            outputHeight = 64,
            backgroundColor = Color.BLACK,
            layers = listOf(LayerSpec(id = "layer1", bitmap = layerBmp, translateX = 16f, translateY = 16f)),
        )
        assertTrue(outcome is EngineOutcome.Success)
        val out = (outcome as EngineOutcome.Success).value
        assertEquals(64, out.width)
        assertFalse(layerBmp.isRecycled)
        out.recycle()
        layerBmp.recycle()
    }

    @Test
    fun `colorGradingEngine applies color matrix without overwriting prior adjustments`() {
        val source = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(120, 120, 120))
        }
        val outcome = ColorGradingEngine.applyGrade(
            source = source,
            params = ColorGradeParams(
                brightness = 0.08f,
                contrast = 0.1f,
                warmth = 0.25f,
                sceneTone = LightDir.WARM_GOLDEN,
                sceneToneStrength = 0.5f,
            ),
        )
        assertTrue(outcome is EngineOutcome.Success)
        val graded = (outcome as EngineOutcome.Success).value
        val pixel = graded.getPixel(4, 4)
        assertTrue("Warm tone should boost red over blue", Color.red(pixel) > Color.blue(pixel))
        assertFalse(source.isRecycled)
        graded.recycle()
        source.recycle()
    }

    @Test
    fun `offlineAdDirector validates Persian prices and never fabricates expiry`() {
        val outcome = OfflineAdDirector.buildPlan(
            brief = OfflineAdBrief(
                persona = BusinessPersona.BEAUTY_SALON,
                productName = "پکیج میکاپ عروس",
                imageCount = 4,
                rawPrice = "۲,۵۰۰,۰۰۰",
                currency = CurrencyConfig(displayUnitFa = "تومان"),
                offerExpiryDateFa = null,
                shopWatermark = "@TestSalon",
            ),
            availableMusicAssetPaths = emptyList(),
        )
        assertTrue(outcome is EngineOutcome.Success)
        val plan = (outcome as EngineOutcome.Success).value
        assertTrue(plan.isRuleBased)
        assertEquals(4, plan.slides.size)
        assertTrue(plan.formattedPrice.contains("2,500,000"))
        assertFalse(plan.badgeText.contains("فقط امروز"))
        assertTrue(plan.warnings.isNotEmpty())
        assertEquals(4, plan.toReelDraft().subtitleLines.size)
    }

    @Test
    fun `offlineFashionAvatar explicitly marks output as non-generative`() = runTest {
        val base = Bitmap.createBitmap(32, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }
        val garment = Bitmap.createBitmap(16, 20, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.MAGENTA) }
        val outcome = OfflineFashionAvatar.renderLayeredAvatar(
            FashionAvatarRequest(
                outputWidth = 64,
                outputHeight = 96,
                baseAvatar = base,
                bodyType = AvatarBodyType.FIT,
                skinTone = AvatarSkinTone.WHEAT,
                garment = garment,
            ),
        )
        assertTrue(outcome is EngineOutcome.Success)
        val result = (outcome as EngineOutcome.Success).value
        assertFalse(result.isGenerativeAi)
        result.bitmap.recycle()
        base.recycle()
        garment.recycle()
    }

    @Test
    fun `engineSelector enforces offline-only online-only consent and hybrid fallback`() {
        val offlineDecision = EngineSelector.select(
            featureId = FeatureId.STORY_MAKER,
            privacyMode = PrivacyMode.FULL_ONLINE,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = true, allowCloudTextUpload = true),
        )
        assertEquals(SelectionDecision.UseEngine(EngineKind.LOCAL_OFFLINE), offlineDecision)

        val blockedCloudAuth = EngineSelector.select(
            featureId = FeatureId.CLOUD_AUTH,
            privacyMode = PrivacyMode.FULL_OFFLINE,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = true, allowCloudTextUpload = true),
        )
        assertTrue(blockedCloudAuth is SelectionDecision.Blocked)
        assertEquals(
            EngineFailureReason.BLOCKED_BY_PRIVACY_MODE,
            (blockedCloudAuth as SelectionDecision.Blocked).reason,
        )

        val hybridNoConsent = EngineSelector.select(
            featureId = FeatureId.WEDDING_MONTAGE,
            privacyMode = PrivacyMode.HYBRID,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = false, allowCloudTextUpload = false),
        )
        assertTrue(hybridNoConsent is SelectionDecision.UseEngine)
        assertEquals(EngineKind.LOCAL_OFFLINE, (hybridNoConsent as SelectionDecision.UseEngine).engine)

        val hybridOnlineAllowed = EngineSelector.select(
            featureId = FeatureId.WEDDING_MONTAGE,
            privacyMode = PrivacyMode.HYBRID,
            isNetworkAvailable = true,
            consent = ConsentState(allowCloudImageUpload = true, allowCloudTextUpload = true),
        )
        assertEquals(SelectionDecision.UseEngine(EngineKind.CLOUD_ONLINE), hybridOnlineAllowed)
    }

    @Test
    fun `sceneTemplateRepository preserves legacy wedding scenes and rejects duplicates`() {
        val repo = SceneTemplateRepository()
        WeddingScene.entries.forEach { scene ->
            assertNotNull("Legacy template missing for $scene", repo.getForWeddingScene(scene))
        }
        val duplicate = SceneTemplate(
            id = "legacy_wedding_${WeddingScene.WEDDING_CAR.name.lowercase()}",
            titleFa = "تکراری",
            descriptionFa = "تست جلوگیری از شناسه تکراری",
            persona = BusinessPersona.WEDDING_ATELIER,
            slots = listOf(SceneSlot("s1", "عروس", NormalizedRect(0.1f, 0.1f, 0.5f, 0.9f))),
        )
        assertTrue(repo.register(duplicate).isFailure)
    }

    @Test
    fun `localAccountManager persists and clears local profile via DataStore`() = runTest {
        val tempFile = File.createTempFile("afrinova_profile_test_", ".preferences_pb")
        tempFile.deleteOnExit()
        val testStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { tempFile }
        val manager = LocalAccountManager(testStore)

        val profile = LocalProfile(
            displayName = "سالن تست",
            businessPersona = BusinessPersona.BEAUTY_SALON,
            watermarkEnabled = true,
            watermarkText = "@test",
            businessSocial = "@test",
        )
        assertTrue(manager.saveProfile(profile) is EngineOutcome.Success)
        val loaded = manager.profileFlow.first()
        assertEquals("سالن تست", loaded.displayName)
        assertEquals(BusinessPersona.BEAUTY_SALON, loaded.businessPersona)

        assertTrue(manager.clearProfile() is EngineOutcome.Success)
        assertEquals("", manager.profileFlow.first().displayName)
    }

    @Test
    fun `brandPrefs rejects hardcoded VIP activation codes and credit packs stay profitable`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BrandPrefs.revokeAgentActivation(context)
        listOf("SIA010150162027@", "AFRI-VIP-2026", "SALON-PRO-99", "AGENT-SIAVASH-1").forEach { code ->
            assertFalse("Client-side hardcoded code must be rejected: $code", BrandPrefs.validateAndActivateAgentCode(context, code))
        }
        assertFalse(BrandPrefs.isAgentActivated(context))

        StarterCreditPacks.forEach { pack ->
            val worstCaseCostToman = pack.aiCredits * 0.15 * 100_000.0
            val netAfter30PctFee = pack.priceIranInt * 0.70
            assertTrue(
                "Credit pack ${pack.id} must remain profitable after 30% fee",
                netAfter30PctFee > worstCaseCostToman,
            )
        }
    }
}
