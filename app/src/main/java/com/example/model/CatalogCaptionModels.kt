package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

/**
 * Color dot options rendered directly on wholesale/retail catalog posters
 * and listed automatically inside Telegram/Instagram sales captions.
 */
enum class CatalogColorSwatch(
    @StringRes val labelRes: Int,
    val labelFa: String,
    val argb: Int,
) {
    BLACK(R.string.catalog_color_black, "مشکی", 0xFF17171B.toInt()),
    WHITE(R.string.catalog_color_white, "سفید", 0xFFF7F4EE.toInt()),
    CREAM(R.string.catalog_color_cream, "کرم", 0xFFE6D2B5.toInt()),
    RED(R.string.catalog_color_red, "قرمز", 0xFFC62839.toInt()),
    BURGUNDY(R.string.catalog_color_burgundy, "زرشکی", 0xFF6E1D2C.toInt()),
    NAVY(R.string.catalog_color_navy, "سرمه‌ای", 0xFF1E3252.toInt()),
    BLUSH_PINK(R.string.catalog_color_pink, "صورتی", 0xFFE5A4B4.toInt()),
    EMERALD(R.string.catalog_color_emerald, "سبز", 0xFF1F6E56.toInt()),
    GOLD(R.string.catalog_color_gold, "طلایی", 0xFFD4AF6A.toInt()),
    BROWN(R.string.catalog_color_brown, "قهوه‌ای", 0xFF6E4B3A.toInt()),
}

/**
 * Optional wholesale/retail product catalog metadata stamped onto promo posters
 * (designed for Al-Yasin market lingerie/underwear merchants, boutiques, salons, and groom shops).
 */
@Immutable
data class CatalogOverlaySpecs(
    val enabled: Boolean = false,
    val productCode: String = "",
    val sizeRange: String = "",
    val wholesalePrice: String = "",
    val antiCopyContact: String = "",
    val shippingNote: String = "",
    val colorSwatches: Set<CatalogColorSwatch> = emptySet(),
) {
    val hasAnyContent: Boolean
        get() = productCode.isNotBlank() ||
            sizeRange.isNotBlank() ||
            wholesalePrice.isNotBlank() ||
            antiCopyContact.isNotBlank() ||
            shippingNote.isNotBlank() ||
            colorSwatches.isNotEmpty()
}

/**
 * Pure Kotlin generator for ready-to-publish Telegram wholesale & Instagram sales captions.
 */
object SalesCaptionBuilder {

    fun buildCaption(
        brandName: String,
        retailPrice: String,
        tagline: String,
        discountTag: String,
        catalog: CatalogOverlaySpecs,
        isMenswear: Boolean = false,
        isAlYasinCatalog: Boolean = false,
    ): String {
        val lines = mutableListOf<String>()

        if (brandName.isNotBlank()) {
            lines.add("✨ ${brandName.trim()}")
        }
        if (discountTag.isNotBlank()) {
            lines.add("🔥 ${discountTag.trim()}")
        }
        if (catalog.productCode.isNotBlank()) {
            lines.add("کد مدل: ${catalog.productCode.trim()}")
        }
        if (catalog.sizeRange.isNotBlank()) {
            lines.add("سایزبندی: ${catalog.sizeRange.trim()}")
        }
        if (catalog.colorSwatches.isNotEmpty()) {
            val colors = catalog.colorSwatches.joinToString("، ") { it.labelFa }
            lines.add("رنگ‌بندی: $colors")
        }
        if (retailPrice.isNotBlank()) {
            lines.add("قیمت تک: ${retailPrice.trim()}")
        }
        if (catalog.wholesalePrice.isNotBlank()) {
            lines.add("قیمت عمده: ${catalog.wholesalePrice.trim()}")
        }
        if (catalog.shippingNote.isNotBlank()) {
            lines.add("📦 ${catalog.shippingNote.trim()}")
        }
        val contact = catalog.antiCopyContact.trim().ifBlank { tagline.trim() }
        if (contact.isNotBlank()) {
            lines.add("📩 سفارش و استعلام: $contact")
        }
        if (tagline.isNotBlank() && tagline.trim() != contact) {
            lines.add(tagline.trim())
        }

        val hashtags = buildList {
            if (isAlYasinCatalog) {
                add("#آل_یاسین")
                add("#بازار_آل_یاسین")
                add("#عمده_فروشی")
                add("#لباس_زیر")
            } else if (isMenswear) {
                add("#کت_شلوار_دامادی")
                add("#داماد")
                add("#پوشاک_مردانه")
            } else {
                add("#مزون")
                add("#بوتیک")
                add("#مد_و_لباس")
            }
            add("#آفرینوا")
        }
        lines.add(hashtags.joinToString(" "))

        return lines.joinToString("\n")
    }
}
