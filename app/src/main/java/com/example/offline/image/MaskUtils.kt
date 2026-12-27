package com.example.offline.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome

/**
 * Single reference mask-application implementation for AFRINOVA offline engines.
 * Canonical mask contract: Alpha=255 keep, Alpha=0 remove, 1..254 soft blend.
 * Never recycles caller-owned [source] or [mask].
 */
object MaskUtils {

    const val MAX_SAFE_DIMENSION = 4096

    fun validateDimensions(width: Int, height: Int, maxDim: Int = MAX_SAFE_DIMENSION): String? = when {
        width <= 0 || height <= 0 -> "ابعاد نامعتبر است: ${width}x${height}."
        width > maxDim || height > maxDim -> "ابعاد تصویر (${width}x${height}) از سقف مجاز ${maxDim}px بیشتر است."
        else -> null
    }

    fun applyMask(
        source: Bitmap,
        mask: Bitmap,
    ): EngineOutcome<Bitmap> {
        if (source.isRecycled) {
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, "تصویر منبع قبلاً آزاد شده است.")
        }
        if (mask.isRecycled) {
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, "ماسک ورودی قبلاً آزاد شده است.")
        }
        validateDimensions(source.width, source.height)?.let { msg ->
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, msg)
        }
        validateDimensions(mask.width, mask.height)?.let { msg ->
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, msg)
        }

        var output: Bitmap? = null
        var tempScaledMask: Bitmap? = null
        return try {
            val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            output = out
            val canvas = Canvas(out)
            val saveCount = canvas.save()
            try {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                canvas.drawBitmap(source, 0f, 0f, null)

                val effectiveMask: Bitmap = if (mask.width == source.width && mask.height == source.height) {
                    mask
                } else {
                    Bitmap.createScaledBitmap(mask, source.width, source.height, true).also {
                        if (it !== mask) tempScaledMask = it
                    }
                }

                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                }
                canvas.drawBitmap(effectiveMask, 0f, 0f, maskPaint)
            } finally {
                canvas.restoreToCount(saveCount)
            }
            EngineOutcome.Success(out, EngineKind.LOCAL_OFFLINE)
        } catch (oom: OutOfMemoryError) {
            output?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.OUT_OF_MEMORY,
                message = "حافظه کافی برای اعمال ماسک وجود ندارد.",
                cause = oom,
            )
        } catch (e: Exception) {
            output?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.PROCESSING_FAILED,
                message = "خطا در اعمال ماسک: ${e.message ?: "نامشخص"}",
                cause = e,
            )
        } finally {
            tempScaledMask?.let { if (!it.isRecycled) it.recycle() }
        }
    }
}
