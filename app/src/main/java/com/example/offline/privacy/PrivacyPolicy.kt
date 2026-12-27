package com.example.offline.privacy

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.offline.models.PrivacyMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ConsentState(
    val allowCloudImageUpload: Boolean = false,
    val allowCloudTextUpload: Boolean = false,
    val consentTimestampEpochMs: Long? = null,
)

data class PrivacyAuditNotice(
    val engineLevelOfflineEnforced: Boolean,
    val sdkLevelZeroTrafficGuaranteed: Boolean,
    val uiNoticeFa: String,
)

object PrivacyPolicy {

    fun describeGuarantee(mode: PrivacyMode): PrivacyAuditNotice = when (mode) {
        PrivacyMode.FULL_OFFLINE -> PrivacyAuditNotice(
            engineLevelOfflineEnforced = true,
            sdkLevelZeroTrafficGuaranteed = false,
            uiNoticeFa = "در این حالت، موتورهای آفرینوا هیچ تصویر یا پروژه کاربری را به سرور ارسال نمی‌کنند و سرویس‌های ابری غیرفعال‌اند.",
        )
        PrivacyMode.HYBRID -> PrivacyAuditNotice(
            engineLevelOfflineEnforced = false,
            sdkLevelZeroTrafficGuaranteed = false,
            uiNoticeFa = "حالت ترکیبی: ابزارهای آفلاین روی گوشی اجرا می‌شوند و سرویس‌های ابری فقط با اینترنت و انتخاب شما فعال‌اند.",
        )
        PrivacyMode.FULL_ONLINE -> PrivacyAuditNotice(
            engineLevelOfflineEnforced = false,
            sdkLevelZeroTrafficGuaranteed = false,
            uiNoticeFa = "حالت آنلاین: قابلیت‌های ابری در صورت اتصال اینترنت فعال‌اند؛ ابزارهای آفلاین همچنان روی گوشی اجرا می‌شوند.",
        )
    }

    fun canSendUserMediaToCloud(
        mode: PrivacyMode,
        consent: ConsentState,
    ): Boolean = mode != PrivacyMode.FULL_OFFLINE && consent.allowCloudImageUpload
}

/**
 * Lightweight, synchronous-read preference holder driving reactive [PrivacyMode]
 * across all studios without blocking offline startup.
 */
object PrivacyModeStore {
    private const val PREFS_NAME = "afrinova_privacy_mode_prefs"
    private const val KEY_PRIVACY_MODE = "privacy_mode"
    private const val KEY_CLOUD_CONSENT = "cloud_upload_consent"

    private val _mode = MutableStateFlow(PrivacyMode.HYBRID)
    val mode: StateFlow<PrivacyMode> = _mode.asStateFlow()

    private val _cloudConsent = MutableStateFlow(false)
    val cloudConsent: StateFlow<Boolean> = _cloudConsent.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawMode = prefs.getString(KEY_PRIVACY_MODE, PrivacyMode.HYBRID.name)
        _mode.value = PrivacyMode.entries.firstOrNull { it.name == rawMode } ?: PrivacyMode.HYBRID
        _cloudConsent.value = prefs.getBoolean(KEY_CLOUD_CONSENT, false)
    }

    fun getMode(context: Context): PrivacyMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PRIVACY_MODE, PrivacyMode.HYBRID.name)
        return PrivacyMode.entries.firstOrNull { it.name == raw } ?: PrivacyMode.HYBRID
    }

    fun setMode(context: Context, mode: PrivacyMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRIVACY_MODE, mode.name)
            .apply()
        _mode.value = mode
    }

    fun getConsent(context: Context): ConsentState {
        val allowed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CLOUD_CONSENT, false)
        return ConsentState(
            allowCloudImageUpload = allowed,
            allowCloudTextUpload = allowed,
        )
    }

    fun setCloudConsent(context: Context, allowed: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CLOUD_CONSENT, allowed)
            .apply()
        _cloudConsent.value = allowed
    }
}

object NetworkStatusHelper {
    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }
}
