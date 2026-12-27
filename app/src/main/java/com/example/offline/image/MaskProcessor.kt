package com.example.offline.image

import android.graphics.Bitmap
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import kotlin.math.roundToInt

/**
 * Optional provider contract for human-only selfie segmentation (e.g. ML Kit Selfie Segmentation).
 * Keeping this behind an interface avoids bloating the APK until the owner enables ML Kit.
 *
 * IMPORTANT: Selfie segmentation models are ONLY for human subjects, NOT garments on racks/mannequins.
 */
interface HumanSegmenterProvider {
    suspend fun segment(source: Bitmap, softEdges: Boolean = true): EngineOutcome<Bitmap>
}

object MaskProcessor {

    /**
     * Converts a float confidence buffer (such as ML Kit's `SegmentationMask.buffer`)
     * into an ARGB_8888 alpha mask matching [MaskUtils]'s contract.
     */
    fun floatBufferToAlphaMask(
        floatBuffer: FloatBuffer,
        maskWidth: Int,
        maskHeight: Int,
        targetWidth: Int = maskWidth,
        targetHeight: Int = maskHeight,
        softEdges: Boolean = true,
        binaryThreshold: Float = 0.5f,
    ): EngineOutcome<Bitmap> {
        MaskUtils.validateDimensions(maskWidth, maskHeight)?.let {
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, it)
        }
        MaskUtils.validateDimensions(targetWidth, targetHeight)?.let {
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, it)
        }
        val expectedPixelsLong = maskWidth.toLong() * maskHeight.toLong()
        if (expectedPixelsLong <= 0L || expectedPixelsLong > Int.MAX_VALUE) {
            return EngineOutcome.Failure(EngineFailureReason.INVALID_INPUT, "تعداد پیکسل‌های ماسک نامعتبر است.")
        }
        val expectedPixels = expectedPixelsLong.toInt()
        if (floatBuffer.remaining() < expectedPixels) {
            return EngineOutcome.Failure(
                EngineFailureReason.INVALID_INPUT,
                "اندازه FloatBuffer (${floatBuffer.remaining()}) کمتر از ابعاد ماسک ($expectedPixels) است.",
            )
        }

        var rawMask: Bitmap? = null
        return try {
            val pixels = IntArray(expectedPixels)
            val duplicated = floatBuffer.duplicate()
            for (i in 0 until expectedPixels) {
                val rawConfidence = duplicated.get()
                val clamped = if (rawConfidence.isNaN()) 0f else rawConfidence.coerceIn(0f, 1f)
                val alpha = if (softEdges) {
                    (clamped * 255f).roundToInt().coerceIn(0, 255)
                } else {
                    if (clamped >= binaryThreshold) 255 else 0
                }
                pixels[i] = (alpha shl 24) or 0xFFFFFF
            }
            val base = Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
            rawMask = base
            base.setPixels(pixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)

            if (maskWidth == targetWidth && maskHeight == targetHeight) {
                EngineOutcome.Success(base, EngineKind.LOCAL_OFFLINE)
            } else {
                val scaled = Bitmap.createScaledBitmap(base, targetWidth, targetHeight, true)
                if (scaled !== base && !base.isRecycled) base.recycle()
                EngineOutcome.Success(scaled, EngineKind.LOCAL_OFFLINE)
            }
        } catch (oom: OutOfMemoryError) {
            rawMask?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.OUT_OF_MEMORY,
                message = "حافظه کافی برای تبدیل ماسک FloatBuffer وجود ندارد.",
                cause = oom,
            )
        } catch (e: Exception) {
            rawMask?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                reason = EngineFailureReason.PROCESSING_FAILED,
                message = "خطا در تبدیل ماسک جداسازی: ${e.message ?: "نامشخص"}",
                cause = e,
            )
        }
    }

    /** Preserves ByteBuffer endianness before interpreting contents as IEEE-754 floats. */
    fun mlKitByteBufferToAlphaMask(
        byteBuffer: ByteBuffer,
        maskWidth: Int,
        maskHeight: Int,
        targetWidth: Int = maskWidth,
        targetHeight: Int = maskHeight,
        softEdges: Boolean = true,
    ): EngineOutcome<Bitmap> {
        val dup = byteBuffer.duplicate().order(byteBuffer.order())
        dup.rewind()
        return floatBufferToAlphaMask(
            floatBuffer = dup.asFloatBuffer(),
            maskWidth = maskWidth,
            maskHeight = maskHeight,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
            softEdges = softEdges,
        )
    }

    suspend fun segmentHumanSubject(
        source: Bitmap,
        provider: HumanSegmenterProvider? = null,
        softEdges: Boolean = true,
    ): EngineOutcome<Bitmap> = withContext(Dispatchers.Default) {
        if (source.isRecycled) {
            return@withContext EngineOutcome.Failure(
                EngineFailureReason.INVALID_INPUT,
                "تصویر منبع آزاد شده است.",
            )
        }
        if (provider == null) {
            return@withContext EngineOutcome.Failure(
                EngineFailureReason.MODEL_UNAVAILABLE,
                "ماژول جداسازی خودکار چهره فعال نیست؛ از ابزار ماسک دستی استفاده کنید.",
            )
        }
        try {
            provider.segment(source, softEdges)
        } catch (ce: CancellationException) {
            throw ce
        } catch (oom: OutOfMemoryError) {
            EngineOutcome.Failure(
                EngineFailureReason.OUT_OF_MEMORY,
                "حافظه کافی برای جداسازی سوژه وجود ندارد.",
                oom,
            )
        } catch (e: Exception) {
            EngineOutcome.Failure(
                EngineFailureReason.PROCESSING_FAILED,
                "جداسازی خودکار ناموفق بود: ${e.message ?: "نامشخص"}",
                e,
            )
        }
    }

    fun applyMaskToSource(source: Bitmap, mask: Bitmap): EngineOutcome<Bitmap> =
        MaskUtils.applyMask(source, mask)
}
