package com.example.model

data class BridalDressOption(
    val id: String,
    val title: String,
    val description: String,
    val priceEstimate: String
)

data class BridalPackageOption(
    val id: String,
    val title: String,
    val inclusions: String,
    val price: String
)

object BridalDataProvider {
    val dresses = listOf(
        BridalDressOption("d1", "لباس عروس پرنسسی (پفی مجلل)", "تور دانتل فرانسوی، دنباله بلند و تن‌پور سلطنتی", "۲۵,۰۰۰,۰۰۰ تومان"),
        BridalDressOption("d2", "لباس عروس ماهی (دانتل جذب)", "طراحی مدرن، برجسته‌کننده فرم اندام با برش‌های ظریف", "۲۸,۰۰۰,۰۰۰ تومان"),
        BridalDressOption("d3", "لباس عروس پوشیده آستین‌دار (مجلسی)", "گیپور ترک، حریر ابریشمی و پوشش کامل با شیک‌ترین استایل", "۲۲,۰۰۰,۰۰۰ تومان"),
        BridalDressOption("d4", "لباس عروس مینیمال کرپ (اروپایی)", "ساده، شیک، بدون پف با برش‌های هندسی مدرن", "۱۹,۰۰۰,۰۰۰ تومان")
    )

    val packages = listOf(
        BridalPackageOption("p1", "پکیج VIP طلایی عروس", "میکاپ تخصصی + شینیون خطی + پرو لباس عروس + تاج و تور رایگان + عکاسی فضای باز", "۴۵,۰۰۰,۰۰۰ تومان"),
        BridalPackageOption("p2", "پکیج نقره‌ای عروس", "میکاپ تخصصی نامزدی/عقد + شینیون مدرن + پرو لباس + اکسسوری", "۳۰,۰۰۰,۰۰۰ تومان"),
        BridalPackageOption("p3", "پکیج اقتصادی سالن", "میکاپ روز + شینیون ساده + لباس کرپ", "۱۸,۰۰۰,۰۰۰ تومان")
    )
}
