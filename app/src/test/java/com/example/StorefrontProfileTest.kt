package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BrandPrefs
import com.example.model.StorefrontBrandCardFormatter
import com.example.model.StorefrontCategory
import com.example.model.StorefrontProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StorefrontProfileTest {

    @Test
    fun saveAndLoadStorefrontProfile_persistsAllVisitorFieldsAndSyncsLegacyPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profile = StorefrontProfile(
            category = StorefrontCategory.INTIMATE_AL_YASIN,
            storeName = "گالری پخش آل یاسین",
            address = "تهران، بازار بزرگ، سرای آل یاسین، پلاک ۱۲",
            receptionHours = "شنبه تا پنج‌شنبه ۹ تا ۱۷",
            emailOrTeam = "orders@alyasin.ir • تیم پخش",
            instagramHandle = "@alyasin_gallery",
            telegramChannel = "@alyasin_wholesale",
            applyWatermark = true,
        )

        BrandPrefs.saveStorefrontProfile(context, profile)
        val loaded = BrandPrefs.getStorefrontProfile(context)

        assertEquals(StorefrontCategory.INTIMATE_AL_YASIN, loaded.category)
        assertEquals("گالری پخش آل یاسین", loaded.storeName)
        assertEquals("تهران، بازار بزرگ، سرای آل یاسین، پلاک ۱۲", loaded.address)
        assertEquals("شنبه تا پنج‌شنبه ۹ تا ۱۷", loaded.receptionHours)
        assertEquals("orders@alyasin.ir • تیم پخش", loaded.emailOrTeam)
        assertEquals("@alyasin_gallery", loaded.instagramHandle)
        assertEquals("@alyasin_wholesale", loaded.telegramChannel)
        assertTrue(loaded.applyWatermark)

        // Verify sync with legacy BrandPrefs accessors
        assertEquals("گالری پخش آل یاسین", BrandPrefs.getWatermarkText(context))
        assertTrue(BrandPrefs.isWatermarkEnabled(context))
        assertEquals(StorefrontCategory.INTIMATE_AL_YASIN.mappedPersona, BrandPrefs.getBusinessPersona(context))
        assertEquals("IG: @alyasin_gallery | TG: @alyasin_wholesale", BrandPrefs.getBusinessSocial(context))
    }

    @Test
    fun contactCardFormatter_outputsAllFilledBusinessFields() {
        val sample = StorefrontCategory.BEAUTY_SALON.createSampleProfile()
        val card = StorefrontBrandCardFormatter.buildContactCard(sample)

        assertTrue(card.contains(sample.storeName))
        assertTrue(card.contains(sample.address))
        assertTrue(card.contains(sample.receptionHours))
        assertTrue(card.contains(sample.emailOrTeam))
        assertTrue(card.contains(sample.instagramHandle))
        assertTrue(card.contains(sample.telegramChannel))
    }

    @Test
    fun allFiveVisitorCategoriesProvideCompleteSampleTemplates() {
        assertEquals(5, StorefrontCategory.entries.size)
        StorefrontCategory.entries.forEach { cat ->
            val sample = cat.createSampleProfile()
            assertTrue(sample.hasCustomInfo)
            assertTrue(sample.storeName.isNotBlank())
            assertTrue(sample.address.isNotBlank())
            assertTrue(sample.receptionHours.isNotBlank())
            assertTrue(sample.emailOrTeam.isNotBlank())
            assertTrue(sample.instagramHandle.isNotBlank())
            assertTrue(sample.telegramChannel.isNotBlank())
        }
        assertFalse(StorefrontProfile().hasCustomInfo)
    }
}
