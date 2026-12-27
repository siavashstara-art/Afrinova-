package com.example.offline.advertising

import android.content.Context
import com.example.model.BusinessPersona
import com.example.model.StoryTemplate
import com.example.offline.models.CurrencyConfig
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome

data class OfflineAdBrief(
    val persona: BusinessPersona,
    val productName: String,
    val imageCount: Int,
    val rawPrice: String = "",
    val currency: CurrencyConfig = CurrencyConfig(),
    val offerExpiryDateFa: String? = null,
    val discountPercent: Int? = null,
    val shopWatermark: String = "",
)

data class OfflineAdSlidePlan(
    val slideIndex: Int,
    val sourceImageIndex: Int,
    val durationSeconds: Int,
    val captionFa: String,
)

data class StoryRenderDraft(
    val template: StoryTemplate,
    val badgeText: String,
    val headline: String,
    val subtitle: String,
    val priceText: String,
    val ctaText: String,
)

data class ReelExportDraft(
    val secondsPerSlide: Int,
    val headline: String,
    val ctaText: String,
    val subtitleLines: List<String>,
    val slideOrderIndices: List<Int>,
    val suggestedMusicAssetPath: String?,
)

data class OfflineAdPlan(
    val headline: String,
    val subtitle: String,
    val badgeText: String,
    val ctaText: String,
    val formattedPrice: String,
    val slides: List<OfflineAdSlidePlan>,
    val suggestedMusicAssetPath: String?,
    val recommendedStoryTemplate: StoryTemplate,
    val isRuleBased: Boolean = true,
    val warnings: List<String> = emptyList(),
) {
    fun toStoryDraft(): StoryRenderDraft = StoryRenderDraft(
        template = recommendedStoryTemplate,
        badgeText = badgeText,
        headline = headline,
        subtitle = subtitle,
        priceText = formattedPrice,
        ctaText = ctaText,
    )

    fun toReelDraft(): ReelExportDraft {
        val avgSec = slides.map { it.durationSeconds }.average().toInt().coerceIn(2, 6)
        return ReelExportDraft(
            secondsPerSlide = avgSec,
            headline = headline,
            ctaText = ctaText,
            subtitleLines = slides.map { it.captionFa },
            slideOrderIndices = slides.map { it.sourceImageIndex },
            suggestedMusicAssetPath = suggestedMusicAssetPath,
        )
    }
}

/**
 * Deterministic rule-based offline ad planner (NOT generative AI).
 */
object OfflineAdDirector {

    private const val MUSIC_ASSET_DIR = "music"
    private val SUPPORTED_AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "ogg")

    fun buildPlan(
        brief: OfflineAdBrief,
        availableMusicAssetPaths: List<String> = emptyList(),
    ): EngineOutcome<OfflineAdPlan> {
        val safeName = brief.productName.trim()
        if (safeName.isEmpty()) {
            return EngineOutcome.Failure(
                EngineFailureReason.INVALID_INPUT,
                "نام محصول یا خدمت برای تولید سناریوی تبلیغاتی الزامی است.",
            )
        }
        if (brief.imageCount <= 0) {
            return EngineOutcome.Failure(
                EngineFailureReason.INVALID_INPUT,
                "حداقل یک تصویر برای ساخت طرح تبلیغاتی لازم است.",
            )
        }
        val count = brief.imageCount.coerceIn(1, 10)
        val warnings = mutableListOf<String>()
        if (brief.imageCount > 10) {
            warnings += "حداکثر ۱۰ تصویر در هر ریلز پشتیبانی می‌شود؛ تعداد به ۱۰ محدود شد."
        }

        val formattedPrice = formatValidatedPrice(brief.rawPrice, brief.currency, warnings)
        val validDiscount = brief.discountPercent?.takeIf { it in 1..90 }
        val validExpiry = brief.offerExpiryDateFa?.trim()?.takeIf { it.isNotEmpty() }

        val badge = when {
            validDiscount != null && validExpiry != null -> "${validDiscount}% تخفیف تا $validExpiry"
            validDiscount != null -> "${validDiscount}% تخفیف"
            else -> when (brief.persona) {
                BusinessPersona.BEAUTY_SALON -> "نمونه‌کار واقعی"
                BusinessPersona.WEDDING_ATELIER -> "کالکشن عروس"
                BusinessPersona.SELF_MODELING -> "پوستر مدلینگ"
                BusinessPersona.BOUTIQUE, BusinessPersona.GENERAL -> "کالکشن جدید"
            }
        }

        val template = when (brief.persona) {
            BusinessPersona.BEAUTY_SALON -> StoryTemplate.LUXURY_FRAME
            BusinessPersona.BOUTIQUE -> StoryTemplate.SALE_PROMO
            BusinessPersona.WEDDING_ATELIER -> StoryTemplate.MINIMAL_POLAROID
            BusinessPersona.SELF_MODELING -> StoryTemplate.NEON_NIGHT
            BusinessPersona.GENERAL -> StoryTemplate.LUXURY_FRAME
        }

        val headline = when (brief.persona) {
            BusinessPersona.BEAUTY_SALON -> "خدمات تخصصی $safeName"
            BusinessPersona.WEDDING_ATELIER -> "طراحی اختصاصی $safeName"
            BusinessPersona.SELF_MODELING -> "استایل روز: $safeName"
            BusinessPersona.BOUTIQUE, BusinessPersona.GENERAL -> safeName.take(36)
        }

        val subtitle = buildString {
            when (brief.persona) {
                BusinessPersona.BEAUTY_SALON -> append("با حفظ کامل حریم خصوصی مشتریان")
                BusinessPersona.WEDDING_ATELIER -> append("ثبت لحظه‌های ماندگار")
                BusinessPersona.SELF_MODELING -> append("ترکیب حرفه‌ای با برند شما")
                BusinessPersona.BOUTIQUE, BusinessPersona.GENERAL -> append("کیفیت منتخب برای استایل شما")
            }
            if (validExpiry != null) {
                append(" • معتبر تا ").append(validExpiry)
            }
        }

        val cta = if (brief.shopWatermark.isNotBlank()) {
            "سفارش و مشاوره در ${brief.shopWatermark.trim()}"
        } else {
            "برای قیمت و سفارش دایرکت دهید"
        }

        val perSlideSec = when {
            count <= 2 -> 4
            count <= 5 -> 3
            else -> 2
        }
        val slides = (0 until count).map { pos ->
            val caption = when (pos) {
                0 -> headline
                count - 1 -> if (formattedPrice.isNotEmpty()) "$formattedPrice • $cta" else cta
                else -> "نمایش جزئیات ${pos + 1} از $count — $safeName"
            }
            OfflineAdSlidePlan(
                slideIndex = pos,
                sourceImageIndex = pos,
                durationSeconds = perSlideSec,
                captionFa = caption.take(64),
            )
        }

        val verifiedMusic = availableMusicAssetPaths.firstOrNull { path ->
            val ext = path.substringAfterLast('.', "").lowercase()
            path.isNotBlank() && ext in SUPPORTED_AUDIO_EXTENSIONS
        }
        if (verifiedMusic == null) {
            warnings += "فایل موسیقی در assets/music یافت نشد؛ می‌توانید موزیک دلخواه خود را از گوشی انتخاب کنید."
        }

        return EngineOutcome.Success(
            value = OfflineAdPlan(
                headline = headline,
                subtitle = subtitle,
                badgeText = badge,
                ctaText = cta,
                formattedPrice = formattedPrice,
                slides = slides,
                suggestedMusicAssetPath = verifiedMusic,
                recommendedStoryTemplate = template,
                isRuleBased = true,
                warnings = warnings,
            ),
            engineUsed = EngineKind.LOCAL_OFFLINE,
            warnings = warnings,
        )
    }

    fun discoverBundledMusicAssets(context: Context): List<String> = try {
        context.assets.list(MUSIC_ASSET_DIR)
            ?.filter { name -> name.substringAfterLast('.', "").lowercase() in SUPPORTED_AUDIO_EXTENSIONS }
            ?.sorted()
            ?.map { "$MUSIC_ASSET_DIR/$it" }
            .orEmpty()
    } catch (_: Exception) {
        emptyList()
    }

    fun formatValidatedPrice(
        rawPrice: String,
        currency: CurrencyConfig,
        warnings: MutableList<String>,
    ): String {
        val normalized = rawPrice
            .trim()
            .replace(",", "")
            .replace("،", "")
            .replace(" ", "")
            .map { ch ->
                when (ch) {
                    in '۰'..'۹' -> ('0' + (ch - '۰'))
                    in '٠'..'٩' -> ('0' + (ch - '٠'))
                    else -> ch
                }
            }
            .joinToString("")

        if (normalized.isEmpty()) return ""
        val numeric = normalized.toLongOrNull()
        if (numeric == null || numeric <= 0L) {
            warnings += "مقدار قیمت نامعتبر بود و در طرح تبلیغاتی درج نشد."
            return ""
        }
        val grouped = "%,d".format(java.util.Locale.US, numeric)
        return "$grouped ${currency.displayUnitFa}"
    }
}
