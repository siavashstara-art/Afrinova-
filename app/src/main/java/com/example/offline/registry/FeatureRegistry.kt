package com.example.offline.registry

import com.example.offline.models.EngineAvailability
import com.example.offline.models.FeatureId
import com.example.offline.models.ImplementationStatus
import com.example.offline.models.TestStatus

data class FeatureDescriptor(
    val id: FeatureId,
    val displayNameFa: String,
    val implementationStatus: ImplementationStatus,
    val availability: EngineAvailability,
    val hasLocalEngine: Boolean,
    val hasCloudEngine: Boolean,
    val testStatus: TestStatus,
    val limitations: List<String> = emptyList(),
)

/**
 * Single source of truth describing AFRINOVA capabilities honestly.
 */
object FeatureRegistry {

    private val entries: List<FeatureDescriptor> = listOf(
        FeatureDescriptor(
            id = FeatureId.HOME_DASHBOARD,
            displayNameFa = "خانه و انتخاب پرسونا",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("تست بصری روی دستگاه واقعی انجام نشده است."),
        ),
        FeatureDescriptor(
            id = FeatureId.PHOTO_PRIVACY_EDITOR,
            displayNameFa = "استودیوی عکس و حریم خصوصی",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNTESTED_ON_DEVICE,
            limitations = listOf("تشخیص چهره از android.media.FaceDetector استفاده می‌کند."),
        ),
        FeatureDescriptor(
            id = FeatureId.STORY_MAKER,
            displayNameFa = "استودیوی استوری ۹:۱۶",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
        ),
        FeatureDescriptor(
            id = FeatureId.VIDEO_PRIVACY_STUDIO,
            displayNameFa = "استودیوی ویدئو و تغییر صدا",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNTESTED_ON_DEVICE,
            limitations = listOf("سقف فعلی خروجی ۱۲ ثانیه است."),
        ),
        FeatureDescriptor(
            id = FeatureId.REEL_STUDIO,
            displayNameFa = "استودیوی ریلز تبلیغاتی",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("خروجی MP4 روی سخت‌افزار واقعی آزمایش نشده است."),
        ),
        FeatureDescriptor(
            id = FeatureId.LAYER_COMPOSITOR,
            displayNameFa = "موتور ترکیب لایه‌ها",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
        ),
        FeatureDescriptor(
            id = FeatureId.MASK_PROCESSOR,
            displayNameFa = "ماسک دستی و تبدیل FloatBuffer",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("مدل خودکار ML Kit اختیاری و فعلاً غیرفعال است؛ در صورت فعال‌سازی فقط برای انسان است."),
        ),
        FeatureDescriptor(
            id = FeatureId.COLOR_GRADING,
            displayNameFa = "تن رنگ صحنه",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("تغییر توازن کانال رنگی است؛ نورپردازی مکانی واقعی نیست."),
        ),
        FeatureDescriptor(
            id = FeatureId.OFFLINE_AD_DIRECTOR,
            displayNameFa = "کارگردان تبلیغ قاعده‌محور آفلاین",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.HYBRID,
            hasLocalEngine = true,
            hasCloudEngine = true,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("هوش مصنوعی مولد نیست."),
        ),
        FeatureDescriptor(
            id = FeatureId.OFFLINE_FASHION_AVATAR,
            displayNameFa = "آواتار لایه‌ای آفلاین",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.HYBRID,
            hasLocalEngine = true,
            hasCloudEngine = true,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("شامل AI Virtual Try-On، تطبیق هوشمند لباس، تغییر شکل پارچه، Landmark یا Warp نیست."),
        ),
        FeatureDescriptor(
            id = FeatureId.LOCAL_ACCOUNT,
            displayNameFa = "پروفایل محلی فروشگاه (DataStore)",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.OFFLINE_ONLY,
            hasLocalEngine = true,
            hasCloudEngine = false,
            testStatus = TestStatus.UNIT_TESTED,
            limitations = listOf("جایگزین احراز هویت Gmail/SMS نیست."),
        ),
        FeatureDescriptor(
            id = FeatureId.WEDDING_MONTAGE,
            displayNameFa = "آتلیه عروس (هیبرید: لایه‌ای آفلاین / AI آنلاین)",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.HYBRID,
            hasLocalEngine = true,
            hasCloudEngine = true,
            testStatus = TestStatus.UNTESTED_E2E,
            limitations = listOf("حالت فوتورئال نیازمند اینترنت است؛ حالت آفلاین ترکیب لایه‌ای روی قالب است."),
        ),
        FeatureDescriptor(
            id = FeatureId.FASHION_AVATAR_AI,
            displayNameFa = "آواتار و مد (هیبرید: لایه‌ای آفلاین / AI آنلاین)",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.HYBRID,
            hasLocalEngine = true,
            hasCloudEngine = true,
            testStatus = TestStatus.UNTESTED_E2E,
            limitations = listOf("حالت هوشمند نیازمند اینترنت است؛ حالت آفلاین ترکیب لایه‌ای و پوستر است."),
        ),
        FeatureDescriptor(
            id = FeatureId.AD_DIRECTOR_AI,
            displayNameFa = "کارگردان تبلیغ (هیبرید: قاعده‌محور آفلاین / AI آنلاین)",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.HYBRID,
            hasLocalEngine = true,
            hasCloudEngine = true,
            testStatus = TestStatus.UNTESTED_E2E,
            limitations = listOf("در نبود اینترنت یا در حالت تمام‌آفلاین، به موتور قاعده‌محور بازمی‌گردد."),
        ),
        FeatureDescriptor(
            id = FeatureId.AI_BACKGROUND_REPLACE,
            displayNameFa = "تعویض هوشمند پس‌زمینه (Firebase AI)",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.ONLINE_ONLY,
            hasLocalEngine = false,
            hasCloudEngine = true,
            testStatus = TestStatus.UNTESTED_E2E,
            limitations = listOf("نیازمند اینترنت، رضایت صریح ارسال تصویر و فعال‌بودن Firebase/App Check است."),
        ),
        FeatureDescriptor(
            id = FeatureId.CLOUD_AUTH,
            displayNameFa = "ورود با گوگل / پیامک ایران (Firebase Auth)",
            implementationStatus = ImplementationStatus.IMPLEMENTED_IN_REPO,
            availability = EngineAvailability.ONLINE_ONLY,
            hasLocalEngine = false,
            hasCloudEngine = true,
            testStatus = TestStatus.UNTESTED_E2E,
            limitations = listOf("ذاتاً آنلاین است و در حالت تمام‌آفلاین اجرا نمی‌شود."),
        ),
    )

    private val byId: Map<FeatureId, FeatureDescriptor> = entries.associateBy { it.id }

    fun all(): List<FeatureDescriptor> = entries

    fun get(id: FeatureId): FeatureDescriptor? = byId[id]
}
