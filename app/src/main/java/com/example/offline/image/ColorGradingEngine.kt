package com.example.offline.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.LightDir

data class ColorGradeParams(
    val warmth: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val sceneTone: LightDir = LightDir.NEUTRAL,
    val sceneToneStrength: Float = 0.6f,
) {
    fun clamped(): ColorGradeParams = copy(
        warmth = warmth.coerceIn(-1f, 1f),
        brightness = brightness.coerceIn(-1f, 1f),
        contrast = contrast.coerceIn(-1f, 1f),
        sceneToneStrength = sceneToneStrength.coerceIn(0f, 1f),
    )
}

/**
 * Properly chained [ColorMatrix] engine using [ColorMatrix.postConcat].
 * Note: [LightDir] applies global RGB balance ("تن رنگ صحنه"), not spatial relighting.
 */
object ColorGradingEngine {

    fun buildColorMatrix(params: ColorGradeParams): ColorMatrix {
        val safe = params.clamped()
        val combined = ColorMatrix()

        if (safe.warmth != 0f) {
            val rScale = 1f + safe.warmth * 0.14f
            val gScale = 1f + safe.warmth * 0.03f
            val bScale = 1f - safe.warmth * 0.14f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        rScale, 0f, 0f, 0f, 0f,
                        0f, gScale, 0f, 0f, 0f,
                        0f, 0f, bScale, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        if (safe.contrast != 0f) {
            val c = 1f + safe.contrast * 0.45f
            val t = 128f * (1f - c)
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        if (safe.brightness != 0f) {
            val shift = safe.brightness * 64f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, shift,
                        0f, 1f, 0f, 0f, shift,
                        0f, 0f, 1f, 0f, shift,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        if (safe.sceneTone != LightDir.NEUTRAL && safe.sceneToneStrength > 0f) {
            combined.postConcat(buildSceneToneMatrix(safe.sceneTone, safe.sceneToneStrength))
        }

        return combined
    }

    fun buildSceneToneMatrix(lightDir: LightDir, strength: Float): ColorMatrix {
        val s = strength.coerceIn(0f, 1f)
        val (rTarget, gTarget, bTarget, contrastBoost) = when (lightDir) {
            LightDir.NEUTRAL -> floatArrayOf(1f, 1f, 1f, 0f)
            LightDir.WARM_GOLDEN -> floatArrayOf(1.12f, 1.03f, 0.86f, 0.04f)
            LightDir.COOL_STUDIO -> floatArrayOf(0.90f, 0.99f, 1.12f, 0.03f)
            LightDir.SOFT_ROSE -> floatArrayOf(1.09f, 0.96f, 1.03f, 0f)
            LightDir.HIGH_CONTRAST_NOIR -> floatArrayOf(0.95f, 0.95f, 0.97f, 0.22f)
        }
        val r = 1f + (rTarget - 1f) * s
        val g = 1f + (gTarget - 1f) * s
        val b = 1f + (bTarget - 1f) * s
        val c = 1f + contrastBoost * s
        val t = 128f * (1f - c)
        return ColorMatrix(
            floatArrayOf(
                r * c, 0f, 0f, 0f, t,
                0f, g * c, 0f, 0f, t,
                0f, 0f, b * c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }

    fun applyGrade(source: Bitmap, params: ColorGradeParams): EngineOutcome<Bitmap> {
        if (source.isRecycled) {
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, "تصویر منبع آزاد شده است.")
        }
        MaskUtils.validateDimensions(source.width, source.height)?.let { msg ->
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, msg)
        }

        var output: Bitmap? = null
        return try {
            val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            output = out
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(buildColorMatrix(params))
            }
            val saveCount = canvas.save()
            try {
                canvas.drawBitmap(source, 0f, 0f, paint)
            } finally {
                canvas.restoreToCount(saveCount)
            }
            EngineOutcome.Success(out, EngineKind.LOCAL_OFFLINE)
        } catch (oom: OutOfMemoryError) {
            output?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.OUT_OF_MEMORY,
                message = "حافظه کافی برای اعمال تن رنگ وجود ندارد.",
                cause = oom,
            )
        } catch (e: Exception) {
            output?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.PROCESSING_FAILED,
                message = "خطا در پردازش رنگ: ${e.message ?: "نامشخص"}",
                cause = e,
            )
        }
    }
}
