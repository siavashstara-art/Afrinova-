package com.example.model

data class FestivalBannerTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val discountBadge: String,
    val colorTheme: String
)

object BusinessGrowthDataProvider {
    val festivalTemplates = listOf(
        FestivalBannerTemplate("f1", "جشنواره ویژه نوروز و سال نو", "پکیج کامل عروس و شینیون سالانه", "۳۰٪ تخفیف ویژه", "Gold"),
        FestivalBannerTemplate("f2", "حراج بزرگ پاییزه / زمستانه", "کالکشن جدید مانتو و عبای آل یاسین", "ارسال رایگان", "Burgundy"),
        FestivalBannerTemplate("f3", "تخفیف هفتگی بلک فرایدی", "خدمات VIP میکاپ و پرو لباس عروس", "۵۰٪ تخفیف", "Dark"),
        FestivalBannerTemplate("f4", "جشنواره افتتاحیه فصل جدید", "پرو رایگان لباس و مشاوره تخصصی", "هدیه ویژه", "Mint")
    )
}
