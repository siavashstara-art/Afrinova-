package com.example.offline.registry

import com.example.offline.models.EngineAvailability
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.FeatureId
import com.example.offline.models.PrivacyMode
import com.example.offline.privacy.ConsentState
import com.example.offline.privacy.PrivacyPolicy

sealed interface SelectionDecision {
    data class UseEngine(
        val engine: EngineKind,
        val fallbackNote: String? = null,
    ) : SelectionDecision

    data class Blocked(
        val reason: EngineFailureReason,
        val messageFa: String,
    ) : SelectionDecision
}

/**
 * Runtime selector decoupled from [FeatureRegistry].
 * Enforces:
 * - OFFLINE_ONLY features execute locally even under [PrivacyMode.FULL_ONLINE].
 * - ONLINE_ONLY features never execute under [PrivacyMode.FULL_OFFLINE].
 * - Cloud uploads require explicit consent.
 * - HYBRID cleanly selects LOCAL_OFFLINE with a transparent note whenever offline or blocked.
 */
object EngineSelector {

    fun select(
        featureId: FeatureId,
        privacyMode: PrivacyMode,
        isNetworkAvailable: Boolean,
        consent: ConsentState,
        requiresImageUpload: Boolean = true,
    ): SelectionDecision {
        val descriptor = FeatureRegistry.get(featureId)
            ?: return SelectionDecision.Blocked(
                reason = EngineFailureReason.INVALID_INPUT,
                messageFa = "قابلیت در فهرست مرجع ثبت نشده است.",
            )

        val hasConsent = if (requiresImageUpload) {
            PrivacyPolicy.canSendUserMediaToCloud(privacyMode, consent)
        } else {
            privacyMode != PrivacyMode.FULL_OFFLINE && consent.allowCloudTextUpload
        }

        return when (descriptor.availability) {
            EngineAvailability.OFFLINE_ONLY -> {
                SelectionDecision.UseEngine(EngineKind.LOCAL_OFFLINE)
            }

            EngineAvailability.ONLINE_ONLY -> when {
                privacyMode == PrivacyMode.FULL_OFFLINE -> SelectionDecision.Blocked(
                    reason = EngineFailureReason.BLOCKED_BY_PRIVACY_MODE,
                    messageFa = "این قابلیت آنلاین است و در حالت تمام‌آفلاین اجرا نمی‌شود.",
                )
                !hasConsent -> SelectionDecision.Blocked(
                    reason = EngineFailureReason.MISSING_CLOUD_CONSENT,
                    messageFa = "برای استفاده از پردازش ابری، اجازه ارسال داده لازم است.",
                )
                !isNetworkAvailable -> SelectionDecision.Blocked(
                    reason = EngineFailureReason.NO_NETWORK,
                    messageFa = "اتصال اینترنت در دسترس نیست. پروژه شما بدون تغییر حفظ شده است.",
                )
                else -> SelectionDecision.UseEngine(EngineKind.CLOUD_ONLINE)
            }

            EngineAvailability.HYBRID -> when {
                privacyMode == PrivacyMode.FULL_OFFLINE -> SelectionDecision.UseEngine(
                    engine = EngineKind.LOCAL_OFFLINE,
                    fallbackNote = "اجرا با نسخه آفلاین مطابق تنظیم حریم خصوصی.",
                )
                !isNetworkAvailable -> SelectionDecision.UseEngine(
                    engine = EngineKind.LOCAL_OFFLINE,
                    fallbackNote = "اینترنت در دسترس نیست؛ اجرا با نسخه آفلاین روی گوشی.",
                )
                !hasConsent -> SelectionDecision.UseEngine(
                    engine = EngineKind.LOCAL_OFFLINE,
                    fallbackNote = "برای ارسال به سرویس ابری رضایت فعال نشده؛ اجرا با نسخه آفلاین.",
                )
                else -> SelectionDecision.UseEngine(EngineKind.CLOUD_ONLINE)
            }
        }
    }
}
