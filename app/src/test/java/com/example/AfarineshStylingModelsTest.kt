package com.example

import com.example.model.AfarineshEyeLens
import com.example.model.AfarineshHairColor
import com.example.model.AfarineshHairStyle
import com.example.model.AfarineshMakeupStyle
import com.example.model.AfarineshPromptBuilder
import com.example.model.AfarineshWardrobePreset
import com.example.model.AvatarAccessory
import com.example.model.AvatarBodyType
import com.example.model.StudioBackgroundPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AfarineshStylingModelsTest {

    @Test
    fun buildBeautyAndHairPrompt_includesLensMakeupHairAndBronzeSilhouette() {
        val prompt = AfarineshPromptBuilder.buildBeautyAndHairPrompt(
            eyeLens = AfarineshEyeLens.EMERALD_GREEN,
            makeup = AfarineshMakeupStyle.WARM_BRONZE,
            hairStyle = AfarineshHairStyle.ROYAL_CHIGNON,
            hairColor = AfarineshHairColor.HONEY_HIGHLIGHTS,
            skinGlowAdjust = 0.65f,
            silhouetteElongate = 0.7f,
        )
        assertTrue(prompt.contains("emerald green", ignoreCase = true))
        assertTrue(prompt.contains("bronze", ignoreCase = true))
        assertTrue(prompt.contains("chignon", ignoreCase = true))
        assertTrue(prompt.contains("highlights", ignoreCase = true))
        assertTrue(prompt.contains("elongated", ignoreCase = true))
    }

    @Test
    fun buildBeautyAndHairPrompt_fairerComplexionWhenNegativeGlow() {
        val prompt = AfarineshPromptBuilder.buildBeautyAndHairPrompt(
            eyeLens = AfarineshEyeLens.SAPPHIRE_BLUE,
            makeup = AfarineshMakeupStyle.BRIDAL_ROSE,
            hairStyle = AfarineshHairStyle.SLEEK_BOB,
            hairColor = AfarineshHairColor.ASH_BALAYAGE,
            skinGlowAdjust = -0.55f,
            silhouetteElongate = 0.1f,
        )
        assertTrue(prompt.contains("porcelain-fair", ignoreCase = true))
        assertTrue(prompt.contains("balanced natural sculpted", ignoreCase = true))
    }

    @Test
    fun resolveOutfitDescription_prioritizesGalleryGarmentOverPreset() {
        val fromGallery = AfarineshPromptBuilder.resolveOutfitDescription(
            preset = AfarineshWardrobePreset.CHADOR_HIJAB,
            hasGalleryGarment = true,
            customDescription = "black satin abaya from gallery",
        )
        assertEquals("black satin abaya from gallery", fromGallery)

        val fromPreset = AfarineshPromptBuilder.resolveOutfitDescription(
            preset = AfarineshWardrobePreset.ISLAMIC_HIJAB_SET,
            hasGalleryGarment = false,
            customDescription = "",
        )
        assertTrue(fromPreset.contains("Islamic hijab", ignoreCase = true))
    }

    @Test
    fun wardrobeIncludesModestIslamicAndCatalogMannequinModes() {
        assertFalse(AfarineshWardrobePreset.CHADOR_HIJAB.usesCatalogMannequin)
        assertFalse(AfarineshWardrobePreset.MANTEAU_SCARF.usesCatalogMannequin)
        assertFalse(AfarineshWardrobePreset.ISLAMIC_HIJAB_SET.usesCatalogMannequin)
        assertFalse(AfarineshWardrobePreset.CHIC_ABAYA_MANTEAU.usesCatalogMannequin)
        assertFalse(AfarineshWardrobePreset.MODEST_SWIMWEAR_BURKINI.usesCatalogMannequin)

        assertTrue(AfarineshWardrobePreset.ONE_PIECE_SWIM_RESORT.usesCatalogMannequin)
        assertTrue(AfarineshWardrobePreset.SWIMWEAR_TWO_PIECE_CATALOG.usesCatalogMannequin)
        assertTrue(AfarineshWardrobePreset.INTIMATE_BOUTIQUE_MANNEQUIN.usesCatalogMannequin)
        assertTrue(
            AfarineshWardrobePreset.INTIMATE_BOUTIQUE_MANNEQUIN.promptEn.contains(
                "Al-Yasin",
                ignoreCase = true,
            ),
        )
    }

    @Test
    fun studioModelsIncludeNewBodyShapesAccessoriesAndShowroomBackdrops() {
        assertTrue(AvatarBodyType.entries.contains(AvatarBodyType.HOURGLASS))
        assertTrue(AvatarBodyType.entries.contains(AvatarBodyType.TALL_RUNWAY))

        assertTrue(AvatarAccessory.entries.contains(AvatarAccessory.HEADBAND))
        assertTrue(AvatarAccessory.entries.contains(AvatarAccessory.LUXURY_BAG))
        assertTrue(AvatarAccessory.entries.contains(AvatarAccessory.SILK_SHAWL))
        assertTrue(AvatarAccessory.entries.contains(AvatarAccessory.KHALEEJI_VEIL))
        assertTrue(AvatarAccessory.entries.contains(AvatarAccessory.MASQUERADE))

        val presetIds = StudioBackgroundPresets.map { it.id }.toSet()
        assertTrue("dubai_skyline" in presetIds)
        assertTrue("royal_boutique" in presetIds)
        assertTrue("alyasin_showroom" in presetIds)
    }
}
