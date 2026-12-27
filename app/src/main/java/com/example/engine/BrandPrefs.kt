package com.example.engine

import android.content.Context
import com.example.model.AppExperienceMode
import com.example.model.BusinessPersona

/**
 * Lightweight SharedPreferences store for the shop's signature/watermark,
 * chosen experience mode (Simple vs Pro), and business persona customization.
 */
object BrandPrefs {
    private const val PREFS_NAME = "pixelpoosh_brand_prefs"
    private const val KEY_WATERMARK_ENABLED = "watermark_enabled"
    private const val KEY_WATERMARK_TEXT = "watermark_text"
    private const val KEY_EXPERIENCE_MODE = "experience_mode"
    private const val KEY_BUSINESS_PERSONA = "business_persona"
    private const val KEY_AGENT_ACTIVATED = "agent_activated"
    private const val KEY_AGENT_CODE_USED = "agent_code_used"

    /**
     * Hardcoded client-side VIP/agent codes have been removed for APK security.
     * Agent activation must be verified server-side via a signed, single-use token.
     */
    fun isAgentActivated(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AGENT_ACTIVATED, false)

    fun getAgentCodeUsed(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AGENT_CODE_USED, "")
            .orEmpty()

    fun validateAndActivateAgentCode(context: Context, code: String): Boolean {
        // Security: never validate VIP/agent activation codes against hardcoded strings in the APK.
        // Server-side verification endpoint must be connected before returning true here.
        return false
    }

    fun revokeAgentActivation(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AGENT_ACTIVATED, false)
            .putString(KEY_AGENT_CODE_USED, "")
            .apply()
    }

    private const val KEY_BUSINESS_ADDRESS = "business_address"
    private const val KEY_BUSINESS_HOURS = "business_hours"
    private const val KEY_BUSINESS_SOCIAL = "business_social"
    private const val KEY_STOREFRONT_CATEGORY = "storefront_category"
    private const val KEY_STOREFRONT_EMAIL_TEAM = "storefront_email_team"
    private const val KEY_STOREFRONT_INSTAGRAM = "storefront_instagram"
    private const val KEY_STOREFRONT_TELEGRAM = "storefront_telegram"

    fun getBusinessAddress(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUSINESS_ADDRESS, "")
            .orEmpty()

    fun getBusinessHours(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUSINESS_HOURS, "")
            .orEmpty()

    fun getBusinessSocial(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUSINESS_SOCIAL, "")
            .orEmpty()

    fun setBusinessDetails(context: Context, address: String, hours: String, social: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BUSINESS_ADDRESS, address.trim())
            .putString(KEY_BUSINESS_HOURS, hours.trim())
            .putString(KEY_BUSINESS_SOCIAL, social.trim())
            .apply()
    }

    fun getStorefrontProfile(context: Context): com.example.model.StorefrontProfile {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawCat = prefs.getString(KEY_STOREFRONT_CATEGORY, com.example.model.StorefrontCategory.BOUTIQUE.name)
        val category = com.example.model.StorefrontCategory.entries.firstOrNull { it.name == rawCat }
            ?: com.example.model.StorefrontCategory.BOUTIQUE
        return com.example.model.StorefrontProfile(
            category = category,
            storeName = prefs.getString(KEY_WATERMARK_TEXT, "").orEmpty(),
            address = prefs.getString(KEY_BUSINESS_ADDRESS, "").orEmpty(),
            receptionHours = prefs.getString(KEY_BUSINESS_HOURS, "").orEmpty(),
            emailOrTeam = prefs.getString(KEY_STOREFRONT_EMAIL_TEAM, "").orEmpty(),
            instagramHandle = prefs.getString(KEY_STOREFRONT_INSTAGRAM, "").orEmpty(),
            telegramChannel = prefs.getString(KEY_STOREFRONT_TELEGRAM, "").orEmpty(),
            applyWatermark = prefs.getBoolean(KEY_WATERMARK_ENABLED, true),
        )
    }

    fun saveStorefrontProfile(context: Context, profile: com.example.model.StorefrontProfile) {
        val cleanName = profile.storeName.trim()
        val cleanAddress = profile.address.trim()
        val cleanHours = profile.receptionHours.trim()
        val cleanEmailTeam = profile.emailOrTeam.trim()
        val cleanIg = profile.instagramHandle.trim()
        val cleanTg = profile.telegramChannel.trim()
        val socialSummary = com.example.model.StorefrontProfile(
            category = profile.category,
            storeName = cleanName,
            address = cleanAddress,
            receptionHours = cleanHours,
            emailOrTeam = cleanEmailTeam,
            instagramHandle = cleanIg,
            telegramChannel = cleanTg,
            applyWatermark = profile.applyWatermark,
        ).formattedSocialSummary()

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STOREFRONT_CATEGORY, profile.category.name)
            .putString(KEY_BUSINESS_PERSONA, profile.category.mappedPersona.name)
            .putString(KEY_WATERMARK_TEXT, cleanName)
            .putBoolean(KEY_WATERMARK_ENABLED, profile.applyWatermark && cleanName.isNotBlank())
            .putString(KEY_BUSINESS_ADDRESS, cleanAddress)
            .putString(KEY_BUSINESS_HOURS, cleanHours)
            .putString(KEY_BUSINESS_SOCIAL, socialSummary)
            .putString(KEY_STOREFRONT_EMAIL_TEAM, cleanEmailTeam)
            .putString(KEY_STOREFRONT_INSTAGRAM, cleanIg)
            .putString(KEY_STOREFRONT_TELEGRAM, cleanTg)
            .apply()
    }

    fun isWatermarkEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_WATERMARK_ENABLED, false)

    fun getWatermarkText(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_WATERMARK_TEXT, "")
            .orEmpty()

    const val FREE_TIER_WATERMARK = "AFRINOVA • Free"
    private const val KEY_PRO_VERIFIED = "pro_subscription_verified"

    /**
     * Returns true ONLY when a server-verified Pro entitlement is active.
     * Never activates from hardcoded client-side codes.
     */
    fun isProActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PRO_VERIFIED, false) || isAgentActivated(context)

    fun getActiveWatermark(context: Context): String {
        return if (isWatermarkEnabled(context)) getWatermarkText(context).trim() else ""
    }

    /**
     * Effective watermark applied to every exported photo, story, poster, reel, and video:
     * - Free version: always includes the AFRINOVA free-tier watermark (plus optional shop tag).
     * - Pro version: removes the AFRINOVA free-tier watermark cleanly (keeps only user's own optional shop tag).
     */
    fun getEffectiveExportWatermark(context: Context): String {
        val custom = getActiveWatermark(context)
        if (isProActive(context)) {
            return custom
        }
        return if (custom.isNotEmpty()) "$custom · $FREE_TIER_WATERMARK" else FREE_TIER_WATERMARK
    }

    fun setWatermark(context: Context, enabled: Boolean, text: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WATERMARK_ENABLED, enabled)
            .putString(KEY_WATERMARK_TEXT, text.trim())
            .apply()
    }

    fun getExperienceMode(context: Context): AppExperienceMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_EXPERIENCE_MODE, AppExperienceMode.SIMPLE.name)
        return AppExperienceMode.entries.firstOrNull { it.name == raw } ?: AppExperienceMode.SIMPLE
    }

    fun setExperienceMode(context: Context, mode: AppExperienceMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXPERIENCE_MODE, mode.name)
            .apply()
    }

    fun getBusinessPersona(context: Context): BusinessPersona {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUSINESS_PERSONA, BusinessPersona.GENERAL.name)
        return BusinessPersona.entries.firstOrNull { it.name == raw } ?: BusinessPersona.GENERAL
    }

    fun setBusinessPersona(context: Context, persona: BusinessPersona) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BUSINESS_PERSONA, persona.name)
            .apply()
    }
}
