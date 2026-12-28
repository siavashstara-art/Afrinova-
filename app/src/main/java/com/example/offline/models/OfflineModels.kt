package com.example.offline.models

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import com.example.model.BusinessPersona

/**
 * Runtime privacy preference chosen by the user.
 *
 * IMPORTANT SECURITY HONESTY NOTE:
 * Setting [FULL_OFFLINE] prevents AFRINOVA's offline/hybrid engines from sending user images
 * or project data to cloud APIs and skips starting cloud calls in dual-mode studios.
 * It does NOT guarantee zero background traffic from bundled system/Firebase libraries unless
 * Firebase initialization itself is also disabled before process startup.
 */
enum class PrivacyMode {
    FULL_OFFLINE,
    HYBRID,
    FULL_ONLINE,
}

enum class EngineKind {
    LOCAL_OFFLINE,
    CLOUD_ONLINE,
}

enum class EngineAvailability {
    OFFLINE_ONLY,
    ONLINE_ONLY,
    HYBRID,
}

enum class ImplementationStatus {
    IMPLEMENTED_IN_REPO,
    PLANNED_FUTURE,
}

enum class TestStatus {
    UNIT_TESTED,
    UNTESTED_E2E,
    UNTESTED_ON_DEVICE,
}

enum class FeatureId {
    HOME_DASHBOARD,
    PHOTO_PRIVACY_EDITOR,
    STORY_MAKER,
    VIDEO_PRIVACY_STUDIO,
    REEL_STUDIO,
    LAYER_COMPOSITOR,
    MASK_PROCESSOR,
    COLOR_GRADING,
    OFFLINE_AD_DIRECTOR,
    OFFLINE_FASHION_AVATAR,
    LOCAL_ACCOUNT,
    WEDDING_MONTAGE,
    FASHION_AVATAR_AI,
    AD_DIRECTOR_AI,
    AI_BACKGROUND_REPLACE,
    CLOUD_AUTH,
}

enum class EngineFailureReason {
    BLOCKED_BY_PRIVACY_MODE,
    MISSING_CLOUD_CONSENT,
    NO_NETWORK,
    INVALID_INPUT,
    ASSET_NOT_FOUND,
    OUT_OF_MEMORY,
    MODEL_UNAVAILABLE,
    PROCESSING_FAILED,
    IO_ERROR,
}

sealed interface EngineOutcome<out T> {
    data class Success<T>(
        val value: T,
        val engineUsed: EngineKind,
        val warnings: List<String> = emptyList(),
    ) : EngineOutcome<T>

    data class FallbackSuccess<T>(
        val value: T,
        val engineUsed: EngineKind,
        val fallbackFrom: EngineKind,
        val reason: String,
    ) : EngineOutcome<T>

    data class Failure(
        val reason: EngineFailureReason,
        val message: String,
        val cause: Throwable? = null,
    ) : EngineOutcome<Nothing>

    data object Cancelled : EngineOutcome<Nothing>
}

/**
 * Scene color-channel tint preset ("تن رنگ صحنه"), NOT spatial directional relighting.
 */
enum class LightDir(val labelFa: String) {
    NEUTRAL("تن رنگ طبیعی صحنه"),
    WARM_GOLDEN("تن رنگ گرم و طلایی"),
    COOL_STUDIO("تن رنگ سرد استودیویی"),
    SOFT_ROSE("تن رنگ ملایم رزگلد"),
    HIGH_CONTRAST_NOIR("تن رنگ کنتراست تیره"),
}

data class CurrencyConfig(
    val code: String = "IRT",
    val displayUnitFa: String = "تومان",
) {
    init {
        require(code.isNotBlank()) { "Currency code must not be blank" }
        require(displayUnitFa.isNotBlank()) { "Currency display unit must not be blank" }
    }
}

data class LocalProfile(
    val displayName: String = "",
    val businessPersona: BusinessPersona = BusinessPersona.GENERAL,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "",
    val businessAddress: String = "",
    val businessHours: String = "",
    val businessSocial: String = "",
    val updatedAtEpochMs: Long = 0L,
)

enum class ProcessingQuality {
    PREVIEW,
    EXPORT,
}

/**
 * Memory-aware processing limits derived dynamically from device memory class.
 */
data class MemoryProfile(
    val memoryClassMb: Int,
    val isLowRamDevice: Boolean,
    val maxPreviewDimension: Int,
    val maxExportDimension: Int,
) {
    fun maxDimensionFor(quality: ProcessingQuality): Int =
        if (quality == ProcessingQuality.PREVIEW) maxPreviewDimension else maxExportDimension

    companion object {
        fun resolve(context: Context): MemoryProfile {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memClass = am?.memoryClass ?: 128
            val lowRam = am?.isLowRamDevice ?: (memClass <= 128)
            return when {
                lowRam || memClass <= 128 -> MemoryProfile(
                    memoryClassMb = memClass,
                    isLowRamDevice = true,
                    maxPreviewDimension = 540,
                    maxExportDimension = 1024,
                )
                memClass <= 256 -> MemoryProfile(
                    memoryClassMb = memClass,
                    isLowRamDevice = false,
                    maxPreviewDimension = 720,
                    maxExportDimension = 1440,
                )
                else -> MemoryProfile(
                    memoryClassMb = memClass,
                    isLowRamDevice = false,
                    maxPreviewDimension = 960,
                    maxExportDimension = 1920,
                )
            }
        }
    }
}

data class LayerSpec(
    val id: String,
    val bitmap: Bitmap,
    val maskBitmap: Bitmap? = null,
    val translateX: Float = 0f,
    val translateY: Float = 0f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val alpha: Float = 1f,
)
