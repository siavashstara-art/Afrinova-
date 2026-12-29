package com.example.engine

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Per-feature free usage limits for regular (non-subscribed) users:
 * - Bride & Groom Wedding Montage: 1 free use
 * - Every other studio feature: 2 free uses each
 *
 * NOTE: On-device SharedPreferences enforce limits during local/beta use.
 * For public production release, mirror these counters server-side (e.g. Firestore + UID)
 * so clearing app data or reinstalling cannot reset free quotas.
 */
enum class QuotaFeature(
    val prefKey: String,
    val maxFreeUses: Int,
    @StringRes val titleRes: Int,
    val isProOnly: Boolean = false,
) {
    PHOTO("quota_used_photo", 2, R.string.home_card_photo_title),
    STORY("quota_used_story", 2, R.string.home_card_story_title),
    VIDEO("quota_used_video", 0, R.string.home_card_video_title, isProOnly = true),
    REEL("quota_used_reel", 0, R.string.tab_reel, isProOnly = true),
    AVATAR("quota_used_avatar", 2, R.string.home_card_avatar_title),
    DIRECTOR("quota_used_director", 2, R.string.home_card_director_title),
    VOICE_TTS("quota_used_voice_tts", 2, R.string.voice_studio_title),
    WEDDING("quota_used_wedding", 1, R.string.home_card_wedding_title),
    AI_BACKGROUND("quota_used_ai_bg", 2, R.string.label_bg_presets),
}

/**
 * Strictly capped subscription plans (NO unlimited tier anywhere).
 * Conservative worst-case AI cost budgeting (after 30% store fee):
 * - AI Image (Wedding / Avatar): $0.15/use max
 * - AI Ad Director: $0.01/use max
 * - Offline tools (Photo / Story / Video / Reel): $0 server cost, still capped per tier
 */
data class SubscriptionPlan(
    val id: String,
    val months: Int,
    @StringRes val labelRes: Int,
    val weddingLimit: Int,
    val avatarLimit: Int,
    val directorLimit: Int,
    val offlineEachLimit: Int,
    val priceUsd: String,
    val monthlyUsd: String,
    val priceIranToman: String,
    val priceIranInt: Int,
    val monthlyIranToman: String,
    val discountPct: Int = 0,
    val hasAnnualBonus: Boolean = false,
    val isBestValue: Boolean = false,
)

val CappedSubscriptionPlans = listOf(
    SubscriptionPlan(
        id = "pro_1m",
        months = 1,
        labelRes = R.string.plan_1m,
        weddingLimit = 6,
        avatarLimit = 10,
        directorLimit = 25,
        offlineEachLimit = 60,
        priceUsd = "$12.99",
        monthlyUsd = "$12.99",
        priceIranToman = "۷۹۰,۰۰۰ تومان",
        priceIranInt = 790_000,
        monthlyIranToman = "۷۹۰,۰۰۰ تومان",
        discountPct = 0,
    ),
    SubscriptionPlan(
        id = "pro_3m",
        months = 3,
        labelRes = R.string.plan_3m,
        weddingLimit = 18,
        avatarLimit = 30,
        directorLimit = 75,
        offlineEachLimit = 180,
        priceUsd = "$31.99",
        monthlyUsd = "$10.66",
        priceIranToman = "۱,۹۵۰,۰۰۰ تومان",
        priceIranInt = 1_950_000,
        monthlyIranToman = "۶۵۰,۰۰۰ تومان",
        discountPct = 18,
    ),
    SubscriptionPlan(
        id = "pro_6m",
        months = 6,
        labelRes = R.string.plan_6m,
        weddingLimit = 36,
        avatarLimit = 60,
        directorLimit = 150,
        offlineEachLimit = 360,
        priceUsd = "$56.99",
        monthlyUsd = "$9.50",
        priceIranToman = "۳,۴۵۰,۰۰۰ تومان",
        priceIranInt = 3_450_000,
        monthlyIranToman = "۵۷۵,۰۰۰ تومان",
        discountPct = 27,
    ),
    SubscriptionPlan(
        id = "pro_9m",
        months = 9,
        labelRes = R.string.plan_9m,
        weddingLimit = 54,
        avatarLimit = 90,
        directorLimit = 225,
        offlineEachLimit = 540,
        priceUsd = "$79.99",
        monthlyUsd = "$8.89",
        priceIranToman = "۴,۸۹۰,۰۰۰ تومان",
        priceIranInt = 4_890_000,
        monthlyIranToman = "۵۴۳,۰۰۰ تومان",
        discountPct = 31,
    ),
    SubscriptionPlan(
        id = "pro_12m",
        months = 12,
        labelRes = R.string.plan_12m,
        weddingLimit = 78,
        avatarLimit = 132,
        directorLimit = 350,
        offlineEachLimit = 900,
        priceUsd = "$89.99",
        monthlyUsd = "$7.50",
        priceIranToman = "۵,۸۹۰,۰۰۰ تومان",
        priceIranInt = 5_890_000,
        monthlyIranToman = "۴۹۰,۰۰۰ تومان",
        discountPct = 38,
        hasAnnualBonus = true,
        isBestValue = true,
    ),
)

/**
 * Low-friction credit top-up packs (pre-launch estimates; live billing not yet connected).
 * Priced conservatively above $0.15 worst-case AI cost/output after 30% store fee.
 */
data class CreditTopUpPack(
    val id: String,
    @StringRes val labelRes: Int,
    val aiCredits: Int,
    val priceUsd: String,
    val priceIranToman: String,
    val priceIranInt: Int,
)

val StarterCreditPacks = listOf(
    CreditTopUpPack(
        id = "credits_10",
        labelRes = R.string.credit_pack_starter,
        aiCredits = 10,
        priceUsd = "$3.99",
        priceIranToman = "۲۹۰,۰۰۰ تومان",
        priceIranInt = 290_000,
    ),
    CreditTopUpPack(
        id = "credits_25",
        labelRes = R.string.credit_pack_studio,
        aiCredits = 25,
        priceUsd = "$8.99",
        priceIranToman = "۶۹۰,۰۰۰ تومان",
        priceIranInt = 690_000,
    ),
    CreditTopUpPack(
        id = "credits_60",
        labelRes = R.string.credit_pack_salon,
        aiCredits = 60,
        priceUsd = "$19.99",
        priceIranToman = "۱,۵۹۰,۰۰۰ تومان",
        priceIranInt = 1_590_000,
    ),
)

object UsageQuotaManager {
    private const val PREFS_NAME = "afrinova_usage_quota_prefs"

    private val _usedCounts = MutableStateFlow(
        QuotaFeature.entries.associateWith { 0 },
    )
    val usedCounts: StateFlow<Map<QuotaFeature, Int>> = _usedCounts.asStateFlow()

    private val _paywallVisible = MutableStateFlow(false)
    val paywallVisible: StateFlow<Boolean> = _paywallVisible.asStateFlow()

    private val _paywallFeature = MutableStateFlow<QuotaFeature?>(null)
    val paywallFeature: StateFlow<QuotaFeature?> = _paywallFeature.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun refresh(context: Context) {
        val p = prefs(context)
        _usedCounts.value = QuotaFeature.entries.associateWith { feature ->
            p.getInt(feature.prefKey, 0).coerceAtLeast(0)
        }
    }

    fun getUsedCount(context: Context, feature: QuotaFeature): Int =
        prefs(context).getInt(feature.prefKey, 0).coerceAtLeast(0)

    fun getRemaining(context: Context, feature: QuotaFeature): Int {
        if (feature.isProOnly && !BrandPrefs.isProActive(context)) return 0
        return (feature.maxFreeUses - getUsedCount(context, feature)).coerceAtLeast(0)
    }

    fun canUse(context: Context, feature: QuotaFeature): Boolean {
        if (feature.isProOnly) return BrandPrefs.isProActive(context)
        return BrandPrefs.isProActive(context) || getRemaining(context, feature) > 0
    }

    /**
     * Checks quota before starting a feature action. If exhausted or Pro-only on free tier,
     * triggers the global subscription paywall dialog and returns false.
     */
    fun requireOrPrompt(context: Context, feature: QuotaFeature): Boolean {
        return if (canUse(context, feature)) {
            true
        } else {
            _paywallFeature.value = feature
            _paywallVisible.value = true
            false
        }
    }

    /**
     * Increments usage count ONLY after a feature operation actually succeeds so network
     * or save failures never unfairly consume a user's free quota.
     */
    fun recordSuccess(context: Context, feature: QuotaFeature) {
        val p = prefs(context)
        val next = (p.getInt(feature.prefKey, 0) + 1).coerceAtMost(feature.maxFreeUses)
        p.edit().putInt(feature.prefKey, next).apply()
        refresh(context)
    }

    fun openPaywallOverview() {
        _paywallFeature.value = null
        _paywallVisible.value = true
    }

    fun openPaywallForFeature(feature: QuotaFeature) {
        _paywallFeature.value = feature
        _paywallVisible.value = true
    }

    fun dismissPaywall() {
        _paywallVisible.value = false
    }

    fun resetAllForTesting(context: Context) {
        val editor = prefs(context).edit()
        QuotaFeature.entries.forEach { editor.remove(it.prefKey) }
        editor.apply()
        refresh(context)
        _paywallVisible.value = false
        _paywallFeature.value = null
    }
}
