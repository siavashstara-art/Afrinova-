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

    // Valid authorized agent & VIP representative codes (can be extended or managed via secure backend)
    private val VALID_AGENT_CODES = setOf(
        "SIA010150162027@",
        "AFRI-VIP-2026",
        "SALON-PRO-99",
        "MEZON-VIP-77",
        "ATELIER-GOLD-55",
        "MODELING-PRO-88",
        "AGENT-SIAVASH-1",
    )

    fun isAgentActivated(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AGENT_ACTIVATED, false)

    fun getAgentCodeUsed(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AGENT_CODE_USED, "")
            .orEmpty()

    fun validateAndActivateAgentCode(context: Context, code: String): Boolean {
        val trimmed = code.trim().uppercase()
        if (trimmed in VALID_AGENT_CODES) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_AGENT_ACTIVATED, true)
                .putString(KEY_AGENT_CODE_USED, trimmed)
                .apply()
            return true
        }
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

    fun isWatermarkEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_WATERMARK_ENABLED, false)

    fun getWatermarkText(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_WATERMARK_TEXT, "")
            .orEmpty()

    fun getActiveWatermark(context: Context): String {
        return if (isWatermarkEnabled(context)) getWatermarkText(context).trim() else ""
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
