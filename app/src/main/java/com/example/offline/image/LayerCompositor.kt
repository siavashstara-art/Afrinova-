package com.example.offline.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.net.Uri
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.LayerSpec
import com.example.offline.models.MemoryProfile
import com.example.offline.models.ProcessingQuality
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Memory-conscious offline layer compositor.
 * Never calls `readBytes()` on images, never recycles caller bitmaps, and guards Canvas save/restore.
 */
object LayerCompositor {

    fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, maxDim: Int): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || maxDim <= 0) return 1
        var sample = 1
        val largest = max(srcWidth, srcHeight)
        while ((largest / sample) > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    suspend fun decodeUriScaled(
        context: Context,
        uri: Uri,
        quality: ProcessingQuality = ProcessingQuality.PREVIEW,
        memoryProfile: MemoryProfile = MemoryProfile.resolve(context),
    ): EngineOutcome<Bitmap> = withContext(Dispatchers.IO) {
        val maxDim = memoryProfile.maxDimensionFor(quality)
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext EngineOutcome.Failure(
                EngineFailureReason.IO_ERROR,
                "دسترسی به فایل تصویری ممکن نشد.",
            )

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext EngineOutcome.Failure(
                    EngineFailureReason.INVALID_INPUT,
                    "فرمت یا ابعاد فایل تصویری نامعتبر است.",
                )
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext EngineOutcome.Failure(
                EngineFailureReason.IO_ERROR,
                "خواندن تصویر با خطا مواجه شد.",
            )

            val maxSide = max(decoded.width, decoded.height)
            if (maxSide <= maxDim) {
                EngineOutcome.Success(decoded, EngineKind.LOCAL_OFFLINE)
            } else {
                val ratio = maxDim.toFloat() / maxSide.toFloat()
                val targetW = max(1, (decoded.width * ratio).roundToInt())
                val targetH = max(1, (decoded.height * ratio).roundToInt())
                val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (scaled !== decoded && !decoded.isRecycled) decoded.recycle()
                EngineOutcome.Success(scaled, EngineKind.LOCAL_OFFLINE)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (oom: OutOfMemoryError) {
            EngineOutcome.Failure(
                EngineFailureReason.OUT_OF_MEMORY,
                "حافظه کافی برای بارگذاری این تصویر وجود ندارد.",
                oom,
            )
        } catch (e: Exception) {
            EngineOutcome.Failure(
                EngineFailureReason.IO_ERROR,
                "خطا در بارگذاری تصویر: ${e.message ?: "نامشخص"}",
                e,
            )
        }
    }

    suspend fun decodeAssetScaled(
        context: Context,
        assetPath: String,
        maxDim: Int,
    ): EngineOutcome<Bitmap> = withContext(Dispatchers.IO) {
        if (assetPath.isBlank()) {
            return@withContext EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, "مسیر Asset خالی است.")
        }
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext EngineOutcome.Failure(
                    EngineFailureReason.INVALID_INPUT,
                    "ابعاد Asset '$assetPath' نامعتبر است.",
                )
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@withContext EngineOutcome.Failure(
                    EngineFailureReason.ASSET_NOT_FOUND,
                    "فایل Asset '$assetPath' قابل رمزگشایی نیست.",
                )
            EngineOutcome.Success(decoded, EngineKind.LOCAL_OFFLINE)
        } catch (ce: CancellationException) {
            throw ce
        } catch (oom: OutOfMemoryError) {
            EngineOutcome.Failure(
                EngineFailureReason.OUT_OF_MEMORY,
                "حافظه کافی برای خواندن Asset '$assetPath' وجود ندارد.",
                oom,
            )
        } catch (e: FileNotFoundException) {
            EngineOutcome.Failure(
                EngineFailureReason.ASSET_NOT_FOUND,
                "فایل Asset '$assetPath' پیدا نشد.",
                e,
            )
        } catch (e: Exception) {
            EngineOutcome.Failure(
                EngineFailureReason.IO_ERROR,
                "خطا در خواندن Asset '$assetPath': ${e.message ?: "نامشخص"}",
                e,
            )
        }
    }

    suspend fun compose(
        outputWidth: Int,
        outputHeight: Int,
        background: Bitmap? = null,
        backgroundColor: Int = Color.TRANSPARENT,
        layers: List<LayerSpec>,
        maxAllowedDimension: Int = MaskUtils.MAX_SAFE_DIMENSION,
    ): EngineOutcome<Bitmap> = withContext(Dispatchers.Default) {
        MaskUtils.validateDimensions(outputWidth, outputHeight, maxAllowedDimension)?.let { msg ->
            return@withContext EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, msg)
        }
        if (background != null && background.isRecycled) {
            return@withContext EngineOutcome.Failure(
                EngineFailureReason.INVALID_INPUT,
                "تصویر پس‌زمینه قبلاً آزاد شده است.",
            )
        }

        val warnings = mutableListOf<String>()
        var output: Bitmap? = null

        try {
            val canvasBmp = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
            output = canvasBmp
            val canvas = Canvas(canvasBmp)
            canvas.drawColor(backgroundColor, PorterDuff.Mode.SRC)

            if (background != null) {
                val bgMatrix = buildCenterCropMatrix(background.width, background.height, outputWidth, outputHeight)
                val bgSave = canvas.save()
                try {
                    canvas.drawBitmap(background, bgMatrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                } finally {
                    canvas.restoreToCount(bgSave)
                }
            }

            for (layer in layers) {
                if (layer.bitmap.isRecycled) {
                    warnings += "لایه '${layer.id}' آزاد شده بود و نادیده گرفته شد."
                    continue
                }
                val alphaByte = (layer.alpha.coerceIn(0f, 1f) * 255f).roundToInt()
                if (alphaByte == 0) continue

                var tempMaskedLayer: Bitmap? = null
                try {
                    val bitmapToDraw: Bitmap = if (layer.maskBitmap != null) {
                        when (val maskResult = MaskUtils.applyMask(layer.bitmap, layer.maskBitmap)) {
                            is EngineOutcome.Success -> {
                                tempMaskedLayer = maskResult.value
                                maskResult.value
                            }
                            is EngineOutcome.FallbackSuccess -> {
                                tempMaskedLayer = maskResult.value
                                maskResult.value
                            }
                            is EngineOutcome.Failure -> {
                                canvasBmp.recycle()
                                return@withContext maskResult
                            }
                            EngineOutcome.Cancelled -> {
                                canvasBmp.recycle()
                                return@withContext EngineOutcome.Cancelled
                            }
                        }
                    } else {
                        layer.bitmap
                    }

                    val matrix = Matrix().apply {
                        val cx = bitmapToDraw.width * 0.5f
                        val cy = bitmapToDraw.height * 0.5f
                        postTranslate(-cx, -cy)
                        val safeScale = layer.scale.coerceIn(0.05f, 10f)
                        postScale(safeScale, safeScale)
                        postRotate(layer.rotationDegrees)
                        postTranslate(cx + layer.translateX, cy + layer.translateY)
                    }

                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = alphaByte
                    }
                    val saveCount = canvas.save()
                    try {
                        canvas.drawBitmap(bitmapToDraw, matrix, paint)
                    } finally {
                        canvas.restoreToCount(saveCount)
                    }
                } finally {
                    tempMaskedLayer?.let { if (!it.isRecycled) it.recycle() }
                }
            }

            EngineOutcome.Success(canvasBmp, EngineKind.LOCAL_OFFLINE, warnings)
        } catch (ce: CancellationException) {
            output?.let { if (!it.isRecycled) it.recycle() }
            throw ce
        } catch (oom: OutOfMemoryError) {
            output?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.OUT_OF_MEMORY,
                message = "حافظه کافی برای ترکیب لایه‌ها وجود ندارد.",
                cause = oom,
            )
        } catch (e: Exception) {
            output?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.PROCESSING_FAILED,
                message = "خطا در ترکیب لایه‌ها: ${e.message ?: "نامشخص"}",
                cause = e,
            )
        }
    }

    private fun buildCenterCropMatrix(srcW: Int, srcH: Int, dstW: Int, dstH: Int): Matrix {
        val scale = max(dstW.toFloat() / srcW.coerceAtLeast(1), dstH.toFloat() / srcH.coerceAtLeast(1))
        val dx = (dstW - srcW * scale) * 0.5f
        val dy = (dstH - srcH * scale) * 0.5f
        return Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
    }
}
