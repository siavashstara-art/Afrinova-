package com.example.model

data class HairstylePreset(
    val id: String,
    val title: String,
    val description: String,
    val tag: String
)

data class MakeupPreset(
    val id: String,
    val title: String,
    val description: String,
    val hexColor: String
)

object SalonPresetDataProvider {
    val hairstyles = listOf(
        HairstylePreset("h1", "شینیون خطی مدرن و لوکس", "موج‌های ظریف پشت سر با تاج کریستالی", "عروس VIP"),
        HairstylePreset("h2", "موج کلاسیک هالیوودی (کج)", "استایل شیک و موج‌دار روی شانه مناسب لباس دکلته", "مجلسی"),
        HairstylePreset("h3", "نیمه‌باز همراه با بافت فرانسوی", "ترکیب موی باز و بافت‌های ظریف با گل طبیعی", "نامزدی"),
        HairstylePreset("h4", "دم‌اسبی بلند شیک با لایت‌های روشن", "مرتب، کشیده و مدرن مناسب پارت‌های شبانه", "پارتی / فشن")
    )

    val makeups = listOf(
        MakeupPreset("m1", "میکاپ لایت و اروپایی (نود)", "پوست شیشه‌ای، رژ لب گوشتی ملایم و سایه مات", "#E8A598"),
        MakeupPreset("m2", "میکاپ اسموکی شیک (تیره)", "چشمان جذاب دودی، خط چشم کشیده و مژه پرپشت", "#4A3B32"),
        MakeupPreset("m3", "میکاپ کلاسیک عروس (سرخابی/قرمز)", "گونه‌برجسته، رژ لب کلاسیک و شاین خیره‌کننده", "#C23B22"),
        MakeupPreset("m4", "آرایش نچرال و شاداب (برنزه گلویی)", "برنز ملایم، هایلایتر براق و آرایش طبیعی", "#D4A373")
    )
}
