package com.example.engine

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Three-tier commercial model (FREE / PLUS / PRO):
 * - FREE: All offline tools available with practical monthly caps + tiny AI trial counts.
 * - PLUS: Affordable single-shop plan (690k Toman/mo / $9.99).
 * - PRO: Full studio & comprehensive AI assistant plan (1,490k Toman/mo / $19.99).
 *
 * Bonus days ("اشانتیون زمانی") extend subscription access & offline tool window
 * WITHOUT raising the hard AI image/director cap ($0 extra worst-case AI cost).
 *
 * NOTE: On-device SharedPreferences enforce limits during local/beta use.
 * For public production release, mirror these counters server-side (e.g. Firestore + UID)
 * so clearing app data or reinstalling cannot reset quotas.
 */
enum class SubscriptionTier {
    FREE,
    PLUS,
    PRO,
}

enum class QuotaFeature(
    val prefKey: String,
    val maxFreeUses: Int,
    @StringRes val titleRes: Int,
    val isProOnly: Boolean = false,
) {
    PHOTO("quota_used_photo", 15, R.string.home_card_photo_title),
    STORY("quota_used_story", 10, R.string.home_card_story_title),
    VIDEO("quota_used_video", 3, R.string.home_card_video_title),
    REEL("quota_used_reel", 3, R.string.tab_reel),
    AVATAR("quota_used_avatar", 1, R.string.home_card_avatar_title),
    DIRECTOR("quota_used_director", 3, R.string.home_card_director_title),
    VOICE_TTS("quota_used_voice_tts", 2, R.string.voice_studio_title),
    WEDDING("quota_used_wedding", 1, R.string.home_card_wedding_title),
    AI_BACKGROUND("quota_used_ai_bg", 2, R.string.label_bg_presets),
}

/**
 * Strictly capped subscription plans (NO unlimited AI tier anywhere).
 * Conservative worst-case AI cost budgeting (after 30% store fee, 100,000 Toman/USD):
 * - AI Image (Wedding / Avatar / AI Background): $0.15/use max
 * - AI Ad Director: $0.01/use max
 * - Offline tools (Photo / Story / Video / Reel / QR): $0 server cost, still cleanly tiered
 */
data class SubscriptionPlan(
    val id: String,
    val tier: SubscriptionTier = SubscriptionTier.PRO,
    val months: Int,
    @StringRes val labelRes: Int,
    val weddingLimit: Int,
    val avatarLimit: Int,
    val aiBackgroundLimit: Int = 0,
    val directorLimit: Int,
    val offlineEachLimit: Int,
    val photoLimit: Int = offlineEachLimit,
    val storyLimit: Int = offlineEachLimit,
    val videoLimit: Int = offlineEachLimit / 3,
    val reelLimit: Int = offlineEachLimit / 3,
    val voiceTtsLimit: Int = 0,
    val priceUsd: String,
    val monthlyUsd: String,
    val priceIranToman: String,
    val priceIranInt: Int,
    val monthlyIranToman: String,
    val discountPct: Int = 0,
    val bonusDays: Int = 0,
    val hasAnnualBonus: Boolean = false,
    val isBestValue: Boolean = false,
    val hasComprehensiveAssistant: Boolean = false,
)

/**
 * Plus tier plans (1m, 6m + 10 bonus days, 12m + 30 bonus days).
 * Worst-case AI cost/month = (2 + 3 + 6) * $0.15 + 15 * $0.01 = $1.80 (180,000 Toman).
 */
val PlusSubscriptionPlans = listOf(
    SubscriptionPlan(
        id = "plus_1m",
        tier = SubscriptionTier.PLUS,
        months = 1,
        labelRes = R.string.plan_1m,
        weddingLimit = 2,
        avatarLimit = 3,
        aiBackgroundLimit = 6,
        directorLimit = 15,
        offlineEachLimit = 30,
        photoLimit = 30,
        storyLimit = 30,
        videoLimit = 10,
        reelLimit = 10,
        voiceTtsLimit = 10,
        priceUsd = "$9.99",
        monthlyUsd = "$9.99",
        priceIranToman = "۶۹۰,۰۰۰ تومان",
        priceIranInt = 690_000,
        monthlyIranToman = "۶۹۰,۰۰۰ تومان",
        discountPct = 0,
        bonusDays = 0,
    ),
    SubscriptionPlan(
        id = "plus_6m",
        tier = SubscriptionTier.PLUS,
        months = 6,
        labelRes = R.string.plan_6m,
        weddingLimit = 12,
        avatarLimit = 18,
        aiBackgroundLimit = 36,
        directorLimit = 90,
        offlineEachLimit = 180,
        photoLimit = 180,
        storyLimit = 180,
        videoLimit = 60,
        reelLimit = 60,
        voiceTtsLimit = 60,
        priceUsd = "$49.99",
        monthlyUsd = "$8.33",
        priceIranToman = "۳,۴۹۰,۰۰۰ تومان",
        priceIranInt = 3_490_000,
        monthlyIranToman = "۵۸۲,۰۰۰ تومان",
        discountPct = 16,
        bonusDays = 10,
    ),
    SubscriptionPlan(
        id = "plus_12m",
        tier = SubscriptionTier.PLUS,
        months = 12,
        labelRes = R.string.plan_12m,
        weddingLimit = 24,
        avatarLimit = 36,
        aiBackgroundLimit = 72,
        directorLimit = 180,
        offlineEachLimit = 360,
        photoLimit = 360,
        storyLimit = 360,
        videoLimit = 120,
        reelLimit = 120,
        voiceTtsLimit = 120,
        priceUsd = "$84.99",
        monthlyUsd = "$7.08",
        priceIranToman = "۵,۹۹۰,۰۰۰ تومان",
        priceIranInt = 5_990_000,
        monthlyIranToman = "۴۹۹,۰۰۰ تومان",
        discountPct = 28,
        bonusDays = 30,
        isBestValue = true,
    ),
)

/**
 * Pro tier plans (1m, 3m, 6m + 10 bonus days, 9m + 15 bonus days, 12m + 30 bonus days).
 * Full studio output, proportional AI background limits, and comprehensive AI assistant.
 */
val CappedSubscriptionPlans = listOf(
    SubscriptionPlan(
        id = "pro_1m",
        tier = SubscriptionTier.PRO,
        months = 1,
        labelRes = R.string.plan_1m,
        weddingLimit = 6,
        avatarLimit = 10,
        aiBackgroundLimit = 18,
        directorLimit = 25,
        offlineEachLimit = 100,
        photoLimit = 100,
        storyLimit = 90,
        videoLimit = 30,
        reelLimit = 30,
        voiceTtsLimit = 30,
        priceUsd = "$19.99",
        monthlyUsd = "$19.99",
        priceIranToman = "۱,۴۹۰,۰۰۰ تومان",
        priceIranInt = 1_490_000,
        monthlyIranToman = "۱,۴۹۰,۰۰۰ تومان",
        discountPct = 0,
        bonusDays = 0,
        hasComprehensiveAssistant = true,
    ),
    SubscriptionPlan(
        id = "pro_3m",
        tier = SubscriptionTier.PRO,
        months = 3,
        labelRes = R.string.plan_3m,
        weddingLimit = 18,
        avatarLimit = 30,
        aiBackgroundLimit = 54,
        directorLimit = 75,
        offlineEachLimit = 300,
        photoLimit = 300,
        storyLimit = 270,
        videoLimit = 90,
        reelLimit = 90,
        voiceTtsLimit = 90,
        priceUsd = "$54.99",
        monthlyUsd = "$18.33",
        priceIranToman = "۳,۹۹۰,۰۰۰ تومان",
        priceIranInt = 3_990_000,
        monthlyIranToman = "۱,۳۳۰,۰۰۰ تومان",
        discountPct = 11,
        bonusDays = 0,
        hasComprehensiveAssistant = true,
    ),
    SubscriptionPlan(
        id = "pro_6m",
        tier = SubscriptionTier.PRO,
        months = 6,
        labelRes = R.string.plan_6m,
        weddingLimit = 36,
        avatarLimit = 60,
        aiBackgroundLimit = 108,
        directorLimit = 150,
        offlineEachLimit = 600,
        photoLimit = 600,
        storyLimit = 540,
        videoLimit = 180,
        reelLimit = 180,
        voiceTtsLimit = 180,
        priceUsd = "$99.99",
        monthlyUsd = "$16.67",
        priceIranToman = "۷,۱۹۰,۰۰۰ تومان",
        priceIranInt = 7_190_000,
        monthlyIranToman = "۱,۱۹۸,۰۰۰ تومان",
        discountPct = 20,
        bonusDays = 10,
        hasComprehensiveAssistant = true,
    ),
    SubscriptionPlan(
        id = "pro_9m",
        tier = SubscriptionTier.PRO,
        months = 9,
        labelRes = R.string.plan_9m,
        weddingLimit = 54,
        avatarLimit = 90,
        aiBackgroundLimit = 162,
        directorLimit = 225,
        offlineEachLimit = 900,
        photoLimit = 900,
        storyLimit = 810,
        videoLimit = 270,
        reelLimit = 270,
        voiceTtsLimit = 270,
        priceUsd = "$139.99",
        monthlyUsd = "$15.55",
        priceIranToman = "۹,۹۹۰,۰۰۰ تومان",
        priceIranInt = 9_990_000,
        monthlyIranToman = "۱,۱۱۰,۰۰۰ تومان",
        discountPct = 26,
        bonusDays = 15,
        hasComprehensiveAssistant = true,
    ),
    SubscriptionPlan(
        id = "pro_12m",
        tier = SubscriptionTier.PRO,
        months = 12,
        labelRes = R.string.plan_12m,
        weddingLimit = 78,
        avatarLimit = 132,
        aiBackgroundLimit = 216,
        directorLimit = 350,
        offlineEachLimit = 1000,
        photoLimit = 1000,
        storyLimit = 1000,
        videoLimit = 360,
        reelLimit = 360,
        voiceTtsLimit = 360,
        priceUsd = "$169.99",
        monthlyUsd = "$14.17",
        priceIranToman = "۱۲,۴۹۰,۰۰۰ تومان",
        priceIranInt = 12_490_000,
        monthlyIranToman = "۱,۰۴۱,۰۰۰ تومان",
        discountPct = 30,
        bonusDays = 30,
        hasAnnualBonus = true,
        isBestValue = true,
        hasComprehensiveAssistant = true,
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

    /** For Robolectric unit testing reset only. */
    internal fun resetAllForTesting(context: Context) {
        prefs(context).edit().clear().apply()
        _paywallVisible.value = false
        _paywallFeature.value = null
        refresh(context)
    }
}
