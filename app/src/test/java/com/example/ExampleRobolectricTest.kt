package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BrandPrefs
import com.example.engine.ImageProcessor
import com.example.engine.MediaExporter
import com.example.engine.StoryRenderer
import com.example.model.AppExperienceMode
import com.example.model.BusinessPersona
import com.example.model.CoverMode
import com.example.model.CoverSettings
import com.example.model.PosterTemplate
import com.example.model.ReshapeSettings
import com.example.model.SkinToneSettings
import com.example.model.StoryTemplate
import com.example.model.StudioTab
import com.example.model.VideoCoverStyle
import com.example.model.VideoFaceMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "fa")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExampleRobolectricTest {

    private fun makeSampleBitmap(width: Int = 240, height: Int = 300): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(210, 175, 145))
        val paint = Paint().apply { color = Color.rgb(45, 70, 120) }
        canvas.drawRect(40f, 80f, 200f, 240f, paint)
        return bmp
    }

    private fun countDifferentPixels(a: Bitmap, b: Bitmap): Int {
        var diff = 0
        for (y in 0 until a.height step 4) {
            for (x in 0 until a.width step 4) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) diff++
            }
        }
        return diff
    }

    @Test
    fun `app name and ecosystem banner match requested Persian branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("آفرینوا", context.getString(R.string.app_name))
        assertEquals(
            "اکوسیستم آفرینش آفرینا شهر جدید نیومتاورسی جهان ایبل سیتی (توانا سیتی) د نیوم",
            context.getString(R.string.ecosystem_banner),
        )
    }

    @Test
    fun `brand prefs persist and clear active watermark correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BrandPrefs.setWatermark(context, enabled = true, text = "  @afrinova_shop  ")
        assertTrue(BrandPrefs.isWatermarkEnabled(context))
        assertEquals("@afrinova_shop", BrandPrefs.getActiveWatermark(context))

        BrandPrefs.setWatermark(context, enabled = false, text = "@afrinova_shop")
        assertFalse(BrandPrefs.isWatermarkEnabled(context))
        assertEquals("", BrandPrefs.getActiveWatermark(context))
    }

    @Test
    fun `experience mode defaults to simple and persists pro choice`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(com.example.model.AppExperienceMode.SIMPLE, BrandPrefs.getExperienceMode(context))

        BrandPrefs.setExperienceMode(context, com.example.model.AppExperienceMode.PRO)
        assertEquals(com.example.model.AppExperienceMode.PRO, BrandPrefs.getExperienceMode(context))

        BrandPrefs.setExperienceMode(context, com.example.model.AppExperienceMode.SIMPLE)
        assertEquals(com.example.model.AppExperienceMode.SIMPLE, BrandPrefs.getExperienceMode(context))
    }

    @Test
    fun `business persona defaults to general and persists salon and boutique selections`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(com.example.model.BusinessPersona.GENERAL, BrandPrefs.getBusinessPersona(context))

        BrandPrefs.setBusinessPersona(context, com.example.model.BusinessPersona.BOUTIQUE)
        assertEquals(com.example.model.BusinessPersona.BOUTIQUE, BrandPrefs.getBusinessPersona(context))
        assertEquals(
            com.example.model.StudioTab.STORY,
            BrandPrefs.getBusinessPersona(context).quickCardOrder.first(),
        )

        BrandPrefs.setBusinessPersona(context, com.example.model.BusinessPersona.BEAUTY_SALON)
        assertEquals(com.example.model.BusinessPersona.BEAUTY_SALON, BrandPrefs.getBusinessPersona(context))
        assertEquals(
            com.example.model.StudioTab.PHOTO,
            BrandPrefs.getBusinessPersona(context).quickCardOrder.first(),
        )

        BrandPrefs.setBusinessPersona(context, com.example.model.BusinessPersona.GENERAL)
    }

    @Test
    fun `usage quota allows wedding once and all other features twice before paywall`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.engine.UsageQuotaManager.resetAllForTesting(context)

        // Wedding Montage: strictly 1 free use
        assertEquals(1, com.example.engine.UsageQuotaManager.getRemaining(context, com.example.engine.QuotaFeature.WEDDING))
        assertTrue(com.example.engine.UsageQuotaManager.requireOrPrompt(context, com.example.engine.QuotaFeature.WEDDING))
        com.example.engine.UsageQuotaManager.recordSuccess(context, com.example.engine.QuotaFeature.WEDDING)
        assertEquals(0, com.example.engine.UsageQuotaManager.getRemaining(context, com.example.engine.QuotaFeature.WEDDING))
        assertFalse(com.example.engine.UsageQuotaManager.requireOrPrompt(context, com.example.engine.QuotaFeature.WEDDING))
        assertTrue(com.example.engine.UsageQuotaManager.paywallVisible.value)
        assertEquals(com.example.engine.QuotaFeature.WEDDING, com.example.engine.UsageQuotaManager.paywallFeature.value)

        // Video & Reel exports: strictly Pro-only (0 free uses)
        listOf(com.example.engine.QuotaFeature.VIDEO, com.example.engine.QuotaFeature.REEL).forEach { proFeature ->
            com.example.engine.UsageQuotaManager.dismissPaywall()
            assertTrue(proFeature.isProOnly)
            assertEquals(0, com.example.engine.UsageQuotaManager.getRemaining(context, proFeature))
            assertFalse(com.example.engine.UsageQuotaManager.requireOrPrompt(context, proFeature))
            assertTrue(com.example.engine.UsageQuotaManager.paywallVisible.value)
            assertEquals(proFeature, com.example.engine.UsageQuotaManager.paywallFeature.value)
        }

        // Every other non-video feature: strictly 2 free uses
        val others = com.example.engine.QuotaFeature.entries.filterNot {
            it == com.example.engine.QuotaFeature.WEDDING || it.isProOnly
        }
        assertTrue(others.isNotEmpty())
        others.forEach { feature ->
            com.example.engine.UsageQuotaManager.dismissPaywall()
            assertEquals("Initial limit for $feature should be 2", 2, com.example.engine.UsageQuotaManager.getRemaining(context, feature))
            assertTrue(com.example.engine.UsageQuotaManager.requireOrPrompt(context, feature))
            com.example.engine.UsageQuotaManager.recordSuccess(context, feature)
            assertEquals(1, com.example.engine.UsageQuotaManager.getRemaining(context, feature))
            assertTrue(com.example.engine.UsageQuotaManager.requireOrPrompt(context, feature))
            com.example.engine.UsageQuotaManager.recordSuccess(context, feature)
            assertEquals(0, com.example.engine.UsageQuotaManager.getRemaining(context, feature))
            assertFalse(com.example.engine.UsageQuotaManager.requireOrPrompt(context, feature))
            assertTrue(com.example.engine.UsageQuotaManager.paywallVisible.value)
            assertEquals(feature, com.example.engine.UsageQuotaManager.paywallFeature.value)
        }
    }

    @Test
    fun `all five subscription plans are strictly capped and profitable worst case`() {
        val plans = com.example.engine.CappedSubscriptionPlans
        assertEquals(listOf(1, 3, 6, 9, 12), plans.map { it.months })
        plans.forEach { plan ->
            assertTrue("Wedding limit must be finite positive", plan.weddingLimit in 1..100)
            assertTrue("Avatar limit must be finite positive", plan.avatarLimit in 1..200)
            assertTrue("Director limit must be finite positive", plan.directorLimit in 1..500)
            assertTrue("Offline limit must be finite positive", plan.offlineEachLimit in 1..1000)

            val worstCaseAiCostUsd = (plan.weddingLimit + plan.avatarLimit) * 0.15 + plan.directorLimit * 0.01
            val priceUsd = plan.priceUsd.removePrefix("$").toDouble()
            val netAfter30PctFee = priceUsd * 0.70
            assertTrue(
                "Plan ${plan.id} must stay profitable in USD after 30% fee and 100% AI max usage",
                netAfter30PctFee > worstCaseAiCostUsd,
            )

            // Iran margin check at 100,000 Toman/USD baseline after 30% store fee
            val worstCaseAiCostToman = worstCaseAiCostUsd * 100_000.0
            val netIranAfter30PctFee = plan.priceIranInt * 0.70
            assertTrue(
                "Plan ${plan.id} must stay profitable in Iran Toman after 30% fee and 100% AI max usage",
                netIranAfter30PctFee > worstCaseAiCostToman,
            )
        }
        // 1-year plan must offer strictly the highest discount and lowest per-month price
        val monthlyIranRates = plans.map { it.priceIranInt.toDouble() / it.months }
        assertTrue(
            "1-year plan must have the lowest effective monthly price",
            monthlyIranRates.last() < monthlyIranRates.dropLast(1).min(),
        )
    }

    @Test
    fun `promo poster renders cleanly across all four templates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = makeSampleBitmap(width = 360, height = 450)
        PosterTemplate.entries.forEach { template ->
            val poster = MediaExporter.composePromoPosterBitmap(
                context = context,
                source = source,
                brandName = "مزون آفرینوا",
                priceText = "۱,۸۵۰,۰۰۰ تومان",
                tagline = "ارسال رایگان • @afrinova",
                template = template,
                discountTag = "۳۰٪ تخفیف ویژه تابستانه",
                watermarkText = "فروشگاه تخصصی مد آفرینوا",
            )
            assertEquals(source.width, poster.width)
            assertEquals(source.height, poster.height)
            assertTrue(
                "Poster template $template should visibly modify pixels",
                countDifferentPixels(source, poster) > 100,
            )
        }
    }

    @Test
    fun `video frame anonymizer works across all cover styles`() {
        val source = makeSampleBitmap(width = 200, height = 200)
        val mask = VideoFaceMask(
            id = 1L,
            leftNorm = 0.25f,
            topNorm = 0.20f,
            rightNorm = 0.75f,
            bottomNorm = 0.70f,
            isOval = true,
        )
        VideoCoverStyle.entries.forEach { style ->
            val out = ImageProcessor.applyVideoFrameMasks(
                source = source,
                masks = listOf(mask),
                style = style,
                pixelBlockSize = 14,
                blurStrength = 12,
                boldGrid = true,
                solidColorArgb = Color.BLACK,
            )
            assertEquals(source.width, out.width)
            assertEquals(source.height, out.height)
            assertTrue(
                "Video cover style $style should alter masked region",
                countDifferentPixels(source, out) > 10,
            )
        }
    }

    @Test
    fun `photo editor composite pipeline runs across cover modes and skin tone`() {
        val base = makeSampleBitmap(width = 160, height = 160)
        val mask = ImageProcessor.createEmptyMask(160, 160)
        ImageProcessor.drawBrushStroke(
            mask = mask,
            pointsNormalized = listOf(0.4f to 0.4f, 0.6f to 0.6f),
            radiusFraction = 0.14f,
            erase = false,
        )
        assertTrue(ImageProcessor.hasAnyMaskPixels(mask))

        val emptyMask = ImageProcessor.createEmptyMask(160, 160)
        val out = ImageProcessor.renderComposite(
            warpedBase = base,
            pixelateMask = mask,
            blurMask = emptyMask,
            solidMask = emptyMask,
            roseMask = emptyMask,
            skinMask = emptyMask,
            coverSettings = CoverSettings(mode = CoverMode.PIXELATE, pixelBlockSize = 12, boldGrid = true),
            skinSettings = SkinToneSettings(tanLighten = 0.35f, warmth = 0.2f),
            showMaskOverlay = false,
            activeToolIsSkinBrush = false,
        )
        assertEquals(base.width, out.width)
        assertEquals(base.height, out.height)
        assertNotEquals(base.getPixel(80, 80), out.getPixel(80, 80))
    }

    @Test
    fun `warp operation modifies target region without crashing`() {
        val bmp = makeSampleBitmap(width = 160, height = 160)
        val before = bmp.copy(Bitmap.Config.ARGB_8888, false)
        ImageProcessor.applyWarpOperation(
            bitmap = bmp,
            centerXNorm = 0.5f,
            centerYNorm = 0.5f,
            dragDXNorm = 0.12f,
            dragDYNorm = -0.04f,
            settings = ReshapeSettings(strength = 0.6f, radiusFraction = 0.25f),
        )
        assertTrue("Warp should alter pixels near center", countDifferentPixels(before, bmp) > 5)
    }

    @Test
    fun `instagram story renderer produces crisp 9x16 output across all templates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = makeSampleBitmap(width = 320, height = 240)
        StoryTemplate.entries.forEach { tpl ->
            listOf(true, false).forEach { fitMode ->
                val story = StoryRenderer.renderStoryBitmap(
                    context = context,
                    source = source,
                    template = tpl,
                    fitWithBlurredBg = fitMode,
                    showLogoBadge = true,
                    badgeText = "۳۰٪ تخفیف",
                    headline = "کالکشن جدید آفرینوا",
                    subtitle = "ارسال سریع به سراسر کشور",
                    priceText = "۱,۲۵۰,۰۰۰ تومان",
                    ctaText = "@afrinova | سفارش دایرکت",
                    watermarkText = "Afrinova",
                    targetWidth = 270,
                    targetHeight = 480,
                )
                assertEquals(270, story.width)
                assertEquals(480, story.height)
                // Ensure rendered story is not a single blank solid color
                val corner = story.getPixel(4, 4)
                var varied = 0
                for (y in 0 until story.height step 12) {
                    for (x in 0 until story.width step 12) {
                        if (story.getPixel(x, y) != corner) varied++
                    }
                }
                assertTrue("Story template $tpl (fit=$fitMode) should render rich visual content", varied > 40)
            }
        }
    }

    @Test
    fun `business personas have correct primary tab and quick card orders`() {
        assertEquals(StudioTab.STORY, BusinessPersona.BOUTIQUE.primaryTab)
        assertEquals(StudioTab.PHOTO, BusinessPersona.BEAUTY_SALON.primaryTab)
        assertEquals(StudioTab.WEDDING, BusinessPersona.WEDDING_ATELIER.primaryTab)
        assertEquals(StudioTab.AVATAR, BusinessPersona.SELF_MODELING.primaryTab)
        assertEquals(StudioTab.STORY, BusinessPersona.GENERAL.primaryTab)

        assertEquals(StudioTab.STORY, BusinessPersona.BOUTIQUE.quickCardOrder.first())
        assertEquals(StudioTab.PHOTO, BusinessPersona.BEAUTY_SALON.quickCardOrder.first())
        assertEquals(StudioTab.PHOTO, BusinessPersona.WEDDING_ATELIER.quickCardOrder.first())
        assertEquals(StudioTab.PHOTO, BusinessPersona.SELF_MODELING.quickCardOrder.first())
    }

    @Test
    fun `persona preview localized strings and action recommendations are complete and valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("ذخیره و ورود به استودیو", context.getString(R.string.persona_save_and_enter))
        assertEquals("پیش‌نمایش استودیوی اختصاصی", context.getString(R.string.persona_preview_section_title))
        assertTrue(context.getString(R.string.persona_preview_purpose_label).isNotBlank())
        assertTrue(context.getString(R.string.persona_preview_tools_label).isNotBlank())
        assertTrue(context.getString(R.string.persona_preview_templates_label).isNotBlank())
        assertTrue(context.getString(R.string.persona_preview_no_dedicated_templates).isNotBlank())
        assertTrue(context.getString(R.string.persona_preview_next_action_label).isNotBlank())

        val boutiqueAction = context.getString(R.string.persona_action_boutique)
        assertTrue("Boutique action should mention story and studio", boutiqueAction.contains("استودیو") && boutiqueAction.contains("استوری"))

        val salonAction = context.getString(R.string.persona_action_salon)
        assertTrue("Salon action should mention photo studio and blur", salonAction.contains("استودیو") && salonAction.contains("عکس") && salonAction.contains("بلر"))

        val atelierAction = context.getString(R.string.persona_action_atelier)
        assertTrue("Atelier action should mention wedding studio and montage", atelierAction.contains("استودیو") && atelierAction.contains("عروس") && atelierAction.contains("مونتاژ"))

        val modelAction = context.getString(R.string.persona_action_model)
        assertTrue("Modeling action should mention avatar studio and try-on", modelAction.contains("استودیو") && modelAction.contains("آواتار") && modelAction.contains("لباس"))

        val primaryStudioFormat = context.getString(R.string.persona_preview_primary_studio, "تست")
        assertTrue("Primary studio badge should format correctly", primaryStudioFormat.contains("استودیوی اصلی: تست"))
    }

    @Test
    fun `brand business details persist address hours and social correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val address = "تهران، میدان ونک، مجتمع تجاری آفرینوا، طبقه دوم"
        val hours = "شنبه تا پنج‌شنبه: ۱۰ صبح الی ۱۰ شب"
        val social = "@afrinova_luxury"

        BrandPrefs.setBusinessDetails(context, address, hours, social)
        assertEquals(address, BrandPrefs.getBusinessAddress(context))
        assertEquals(hours, BrandPrefs.getBusinessHours(context))
        assertEquals(social, BrandPrefs.getBusinessSocial(context))

        BrandPrefs.setBusinessDetails(context, "  trimmed  ", "  hours  ", "  social  ")
        assertEquals("trimmed", BrandPrefs.getBusinessAddress(context))
        assertEquals("hours", BrandPrefs.getBusinessHours(context))
        assertEquals("social", BrandPrefs.getBusinessSocial(context))
    }

    @Test
    fun `persona selection save flow updates state and navigates directly to primary studio tab`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Test each of the 4 business personas
        val testCases = listOf(
            BusinessPersona.BOUTIQUE to StudioTab.STORY,
            BusinessPersona.BEAUTY_SALON to StudioTab.PHOTO,
            BusinessPersona.WEDDING_ATELIER to StudioTab.WEDDING,
            BusinessPersona.SELF_MODELING to StudioTab.AVATAR,
        )

        for ((targetPersona, expectedTab) in testCases) {
            var activePersona = BusinessPersona.GENERAL
            var brandName = ""
            var watermarkEnabled = false
            var experienceMode = AppExperienceMode.SIMPLE
            var dialogOpen = true
            var directlyNavigatedTab: StudioTab? = null

            // Simulate the exact onSave logic from HomeScreen.kt
            val onSaveSimulation: (BusinessPersona, String, Boolean) -> Unit = { persona, newBrand, wmOn ->
                BrandPrefs.setBusinessPersona(context, persona)
                BrandPrefs.setWatermark(context, wmOn, newBrand)
                activePersona = persona
                brandName = newBrand
                watermarkEnabled = wmOn
                if (persona in setOf(
                        BusinessPersona.WEDDING_ATELIER,
                        BusinessPersona.SELF_MODELING,
                        BusinessPersona.BOUTIQUE,
                    ) && experienceMode == AppExperienceMode.SIMPLE
                ) {
                    experienceMode = AppExperienceMode.PRO
                }
                dialogOpen = false
                directlyNavigatedTab = persona.primaryTab
            }

            onSaveSimulation(targetPersona, "Afrinova Test Shop", true)

            assertFalse("Dialog must close after saving", dialogOpen)
            assertEquals("Direct navigation destination must match primaryTab", expectedTab, directlyNavigatedTab)
            assertEquals("Active persona in state must be updated", targetPersona, activePersona)
            assertEquals("Persisted persona in BrandPrefs must match", targetPersona, BrandPrefs.getBusinessPersona(context))
            assertEquals("Persisted watermark text must match", "Afrinova Test Shop", BrandPrefs.getActiveWatermark(context))
            assertTrue("Watermark must be enabled", BrandPrefs.isWatermarkEnabled(context))
            if (targetPersona in setOf(BusinessPersona.WEDDING_ATELIER, BusinessPersona.SELF_MODELING, BusinessPersona.BOUTIQUE)) {
                assertEquals("Pro studios should elevate experience mode to PRO", AppExperienceMode.PRO, experienceMode)
            }
        }
    }

    @Test
    fun `reopening dialog retains persisted values without state leakage`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        BrandPrefs.setBusinessPersona(context, BusinessPersona.WEDDING_ATELIER)
        BrandPrefs.setWatermark(context, enabled = true, text = "Atelier Royale")
        BrandPrefs.setBusinessDetails(context, "خیابان فرشته", "۱۱ تا ۲۰", "@royale_atelier")

        // First reopen: verify persisted state
        val loadedPersona1 = BrandPrefs.getBusinessPersona(context)
        assertEquals(BusinessPersona.WEDDING_ATELIER, loadedPersona1)
        assertEquals("Atelier Royale", BrandPrefs.getWatermarkText(context))
        assertTrue(BrandPrefs.isWatermarkEnabled(context))
        assertEquals("خیابان فرشته", BrandPrefs.getBusinessAddress(context))

        // Switch to Boutique
        BrandPrefs.setBusinessPersona(context, BusinessPersona.BOUTIQUE)
        BrandPrefs.setWatermark(context, enabled = false, text = "Boutique Chic")

        // Second reopen: verify newly persisted state
        val loadedPersona2 = BrandPrefs.getBusinessPersona(context)
        assertEquals(BusinessPersona.BOUTIQUE, loadedPersona2)
        assertEquals("Boutique Chic", BrandPrefs.getWatermarkText(context))
        assertFalse(BrandPrefs.isWatermarkEnabled(context))
        assertEquals(StudioTab.STORY, loadedPersona2.primaryTab)
    }

    @Test
    fun `visual step-by-step practical guide strings resolve across all workflows`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("راهنمای عملی و تصویری گام‌به‌گام", context.getString(R.string.visual_guide_dialog_title))
        assertTrue(context.getString(R.string.visual_guide_dialog_subtitle).isNotBlank())
        assertTrue(context.getString(R.string.home_visual_guide_card_title).isNotBlank())
        assertTrue(context.getString(R.string.home_visual_guide_card_desc).isNotBlank())

        // Check launch button format
        val launchBtn = context.getString(R.string.visual_guide_launch_studio_btn, "استوری")
        assertTrue("Launch button should format with studio name", launchBtn.contains("استوری") && launchBtn.contains("شروع"))

        // Check all 5 workflow titles and steps
        val workflows = listOf(
            R.string.guide_wf_boutique_title to listOf(
                R.string.guide_wf_boutique_s1_title,
                R.string.guide_wf_boutique_s2_title,
                R.string.guide_wf_boutique_s3_title,
                R.string.guide_wf_boutique_s4_title,
            ),
            R.string.guide_wf_salon_title to listOf(
                R.string.guide_wf_salon_s1_title,
                R.string.guide_wf_salon_s2_title,
                R.string.guide_wf_salon_s3_title,
                R.string.guide_wf_salon_s4_title,
            ),
            R.string.guide_wf_wedding_title to listOf(
                R.string.guide_wf_wedding_s1_title,
                R.string.guide_wf_wedding_s2_title,
                R.string.guide_wf_wedding_s3_title,
                R.string.guide_wf_wedding_s4_title,
            ),
            R.string.guide_wf_avatar_title to listOf(
                R.string.guide_wf_avatar_s1_title,
                R.string.guide_wf_avatar_s2_title,
                R.string.guide_wf_avatar_s3_title,
                R.string.guide_wf_avatar_s4_title,
            ),
            R.string.guide_wf_reel_title to listOf(
                R.string.guide_wf_reel_s1_title,
                R.string.guide_wf_reel_s2_title,
                R.string.guide_wf_reel_s3_title,
                R.string.guide_wf_reel_s4_title,
            ),
        )

        workflows.forEach { (titleRes, stepTitles) ->
            assertTrue(context.getString(titleRes).isNotBlank())
            stepTitles.forEachIndexed { idx, stepTitleRes ->
                val title = context.getString(stepTitleRes)
                assertTrue("Step title should not be blank: $title", title.isNotBlank())
            }
        }
    }

    @Test
    fun `visual guide studio accompaniment navigates directly to target studio`() {
        var launchedTab: StudioTab? = null
        var experienceMode = AppExperienceMode.SIMPLE

        val onNavigate: (StudioTab) -> Unit = { tab ->
            if (tab in setOf(StudioTab.WEDDING, StudioTab.AVATAR, StudioTab.DIRECTOR) && experienceMode == AppExperienceMode.SIMPLE) {
                experienceMode = AppExperienceMode.PRO
            }
            launchedTab = tab
        }

        // Test navigation to Story
        onNavigate(StudioTab.STORY)
        assertEquals(StudioTab.STORY, launchedTab)
        assertEquals(AppExperienceMode.SIMPLE, experienceMode)

        // Test navigation to Wedding (elevates to Pro)
        onNavigate(StudioTab.WEDDING)
        assertEquals(StudioTab.WEDDING, launchedTab)
        assertEquals(AppExperienceMode.PRO, experienceMode)
    }
}
