package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Ready-made storefront templates for field sales reps (ویزیتورها) to instantly
 * personalize Afrinova's home screen inside any visited shop, salon, or maison.
 */
enum class StorefrontCategory(
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
    val mappedPersona: BusinessPersona,
    val primaryTab: StudioTab,
    val accentColor: Color,
    val sampleNameFa: String,
    val sampleAddressFa: String,
    val sampleHoursFa: String,
    val sampleEmailTeamFa: String,
    val sampleInstagram: String,
    val sampleTelegram: String,
) {
    MAISON(
        labelRes = R.string.storefront_cat_maison,
        subtitleRes = R.string.storefront_cat_maison_sub,
        mappedPersona = BusinessPersona.WEDDING_ATELIER,
        primaryTab = StudioTab.AVATAR,
        accentColor = Color(0xFFE2B47A),
        sampleNameFa = "مزون تخصصی عروس و لباس شب",
        sampleAddressFa = "تهران، بلوار فرشته، پلاک ۲۴، طبقه ۲",
        sampleHoursFa = "شنبه تا پنج‌شنبه ۱۰ تا ۲۰ (با وقت قبلی)",
        sampleEmailTeamFa = "info@maison-vip.ir • تیم طراحی و دوخت",
        sampleInstagram = "@maison_vip",
        sampleTelegram = "@maison_vip_channel",
    ),
    BOUTIQUE(
        labelRes = R.string.storefront_cat_boutique,
        subtitleRes = R.string.storefront_cat_boutique_sub,
        mappedPersona = BusinessPersona.BOUTIQUE,
        primaryTab = StudioTab.STORY,
        accentColor = Color(0xFFD99A6C),
        sampleNameFa = "بوتیک پوشاک لوکس بانوان",
        sampleAddressFa = "تهران، خیابان ولیعصر، پاساژ مدرن، طبقه همکف",
        sampleHoursFa = "همه‌روزه ۱۰:۳۰ تا ۲۱:۳۰",
        sampleEmailTeamFa = "sales@luxury-boutique.ir • مدیریت فروش",
        sampleInstagram = "@luxury_boutique",
        sampleTelegram = "@luxury_boutique_tg",
    ),
    BEAUTY_SALON(
        labelRes = R.string.storefront_cat_salon,
        subtitleRes = R.string.storefront_cat_salon_sub,
        mappedPersona = BusinessPersona.BEAUTY_SALON,
        primaryTab = StudioTab.PHOTO,
        accentColor = Color(0xFFE5A4B4),
        sampleNameFa = "سالن زیبایی و میکاپ تخصصی",
        sampleAddressFa = "تهران، سعادت‌آباد، سرو غربی، واحد ۶",
        sampleHoursFa = "همه‌روزه ۹ تا ۱۹ (پذیرش با رزرو قبلی)",
        sampleEmailTeamFa = "booking@beauty-vip.ir • تیم میکاپ و شینیون",
        sampleInstagram = "@beauty_vip_salon",
        sampleTelegram = "@beauty_vip_tg",
    ),
    CLOTHING_STORE(
        labelRes = R.string.storefront_cat_clothing,
        subtitleRes = R.string.storefront_cat_clothing_sub,
        mappedPersona = BusinessPersona.GENERAL,
        primaryTab = StudioTab.STORY,
        accentColor = Color(0xFF7CA7C8),
        sampleNameFa = "فروشگاه پوشاک و کت‌وشلوار",
        sampleAddressFa = "تهران، خیابان جمهوری، مرکز خرید، پلاک ۱۲",
        sampleHoursFa = "شنبه تا جمعه ۱۰ تا ۲۱",
        sampleEmailTeamFa = "shop@clothing-center.ir • تیم فروش",
        sampleInstagram = "@clothing_center",
        sampleTelegram = "@clothing_center_tg",
    ),
    INTIMATE_AL_YASIN(
        labelRes = R.string.storefront_cat_intimate,
        subtitleRes = R.string.storefront_cat_intimate_sub,
        mappedPersona = BusinessPersona.SELF_MODELING,
        primaryTab = StudioTab.AVATAR,
        accentColor = Color(0xFFC98DB8),
        sampleNameFa = "پخش لباس زیر بازار آل یاسین",
        sampleAddressFa = "تهران، بازار بزرگ، سرای آل یاسین، پلاک ۱۸",
        sampleHoursFa = "شنبه تا چهارشنبه ۹ تا ۱۷ | پنج‌شنبه تا ۱۴",
        sampleEmailTeamFa = "orders@alyasin-shop.ir • تیم پخش عمده",
        sampleInstagram = "@alyasin_lingerie",
        sampleTelegram = "@alyasin_wholesale",
    );

    fun createSampleProfile(): StorefrontProfile = StorefrontProfile(
        category = this,
        storeName = sampleNameFa,
        address = sampleAddressFa,
        receptionHours = sampleHoursFa,
        emailOrTeam = sampleEmailTeamFa,
        instagramHandle = sampleInstagram,
        telegramChannel = sampleTelegram,
        applyWatermark = true,
    )
}

/**
 * Persisted personalized business identity shown at the top of HomeScreen
 * for instant in-store visitor demos and reusable across posters/captions.
 */
@Immutable
data class StorefrontProfile(
    val category: StorefrontCategory = StorefrontCategory.BOUTIQUE,
    val storeName: String = "",
    val address: String = "",
    val receptionHours: String = "",
    val emailOrTeam: String = "",
    val instagramHandle: String = "",
    val telegramChannel: String = "",
    val applyWatermark: Boolean = true,
) {
    val hasCustomInfo: Boolean
        get() = storeName.isNotBlank() ||
            address.isNotBlank() ||
            receptionHours.isNotBlank() ||
            emailOrTeam.isNotBlank() ||
            instagramHandle.isNotBlank() ||
            telegramChannel.isNotBlank()

    fun formattedSocialSummary(): String = buildList {
        instagramHandle.trim().takeIf { it.isNotBlank() }?.let { add("IG: $it") }
        telegramChannel.trim().takeIf { it.isNotBlank() }?.let { add("TG: $it") }
    }.joinToString(" | ")
}

/**
 * Pure Kotlin formatter creating a clean shareable contact card string
 * for Telegram, Instagram bio/DM, and WhatsApp follow-ups after a shop visit.
 */
object StorefrontBrandCardFormatter {
    fun buildContactCard(profile: StorefrontProfile): String {
        val lines = mutableListOf<String>()
        if (profile.storeName.isNotBlank()) {
            lines.add("✨ ${profile.storeName.trim()}")
        }
        if (profile.address.isNotBlank()) {
            lines.add("📍 آدرس: ${profile.address.trim()}")
        }
        if (profile.receptionHours.isNotBlank()) {
            lines.add("🕒 ایام و ساعات پذیرایی: ${profile.receptionHours.trim()}")
        }
        if (profile.emailOrTeam.isNotBlank()) {
            lines.add("✉️ ایمیل / تیم: ${profile.emailOrTeam.trim()}")
        }
        if (profile.instagramHandle.isNotBlank()) {
            lines.add("📷 اینستاگرام: ${profile.instagramHandle.trim()}")
        }
        if (profile.telegramChannel.isNotBlank()) {
            lines.add("✈️ کانال تلگرام: ${profile.telegramChannel.trim()}")
        }
        return lines.joinToString("\n")
    }
}
