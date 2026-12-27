package com.example

import com.example.model.AfarineshWardrobePreset
import com.example.model.CatalogColorSwatch
import com.example.model.CatalogOverlaySpecs
import com.example.model.SalesCaptionBuilder
import com.example.model.StudioBackgroundPresets
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogAndMenswearTest {

    @Test
    fun salesCaptionBuilder_includesAlYasinWholesaleFieldsAndHashtags() {
        val catalog = CatalogOverlaySpecs(
            enabled = true,
            productCode = "AY-204",
            sizeRange = "75 تا 95",
            wholesalePrice = "۳۵۰,۰۰۰ تومان",
            antiCopyContact = "@alyasin_vip",
            shippingNote = "ارسال فوری به سراسر کشور",
            colorSwatches = setOf(CatalogColorSwatch.BLACK, CatalogColorSwatch.BURGUNDY),
        )
        val caption = SalesCaptionBuilder.buildCaption(
            brandName = "گالری آرا",
            retailPrice = "۴۸۰,۰۰۰ تومان",
            tagline = "@ara_shop",
            discountTag = "فروش ویژه",
            catalog = catalog,
            isMenswear = false,
            isAlYasinCatalog = true,
        )

        assertTrue(caption.contains("گالری آرا"))
        assertTrue(caption.contains("AY-204"))
        assertTrue(caption.contains("75 تا 95"))
        assertTrue(caption.contains("۳۵۰,۰۰۰ تومان"))
        assertTrue(caption.contains("۴۸۰,۰۰۰ تومان"))
        assertTrue(caption.contains("مشکی"))
        assertTrue(caption.contains("زرشکی"))
        assertTrue(caption.contains("@alyasin_vip"))
        assertTrue(caption.contains("#آل_یاسین"))
        assertTrue(caption.contains("#عمده_فروشی"))
    }

    @Test
    fun salesCaptionBuilder_usesGroomHashtagsForMenswear() {
        val caption = SalesCaptionBuilder.buildCaption(
            brandName = "مزون دامادی رویال",
            retailPrice = "۸,۵۰۰,۰۰۰ تومان",
            tagline = "@royal_groom",
            discountTag = "",
            catalog = CatalogOverlaySpecs(),
            isMenswear = true,
            isAlYasinCatalog = false,
        )
        assertTrue(caption.contains("#کت_شلوار_دامادی"))
        assertTrue(caption.contains("#داماد"))
        assertFalse(caption.contains("#آل_یاسین"))
    }

    @Test
    fun catalogOverlaySpecs_tracksHasAnyContentAccurately() {
        assertFalse(CatalogOverlaySpecs().hasAnyContent)
        assertTrue(CatalogOverlaySpecs(productCode = "M-12").hasAnyContent)
        assertTrue(CatalogOverlaySpecs(antiCopyContact = "09120000000").hasAnyContent)
        assertTrue(CatalogOverlaySpecs(colorSwatches = setOf(CatalogColorSwatch.GOLD)).hasAnyContent)
    }

    @Test
    fun menswearPresetsAndGroomLoungeBackdropExist() {
        assertTrue(AfarineshWardrobePreset.GROOM_CLASSIC_TUXEDO.isMenswear)
        assertTrue(AfarineshWardrobePreset.GROOM_ROYAL_NAVY_SUIT.isMenswear)
        assertTrue(AfarineshWardrobePreset.GROOM_IVORY_DINNER_JACKET.isMenswear)
        assertTrue(AfarineshWardrobePreset.MENS_CHARCOAL_BUSINESS_SUIT.isMenswear)
        assertTrue(AfarineshWardrobePreset.MENS_BEIGE_SUMMER_SUIT.isMenswear)

        val presetIds = StudioBackgroundPresets.map { it.id }.toSet()
        assertTrue("groom_lounge" in presetIds)
        assertTrue("alyasin_showroom" in presetIds)
    }
}
