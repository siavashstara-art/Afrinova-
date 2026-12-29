package com.example.offline.qr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.StorefrontBrandCardFormatter
import com.example.model.StorefrontProfile
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Pure offline QR code generator backed by ZXing core.
 * Produces crisp, scannable black-on-white QR bitmaps with UTF-8 encoding
 * and quiet-zone margin so any Android or iOS camera can scan them directly.
 */
object QrCodeGenerator {

    fun buildStorefrontQrPayload(profile: StorefrontProfile): String {
        val ig = profile.instagramHandle.trim().removePrefix("@").trim()
        if (ig.isNotBlank() && !ig.contains(' ')) {
            return if (ig.startsWith("http://") || ig.startsWith("https://")) {
                ig
            } else {
                "https://instagram.com/$ig"
            }
        }

        val tg = profile.telegramChannel.trim().removePrefix("@").trim()
        if (tg.isNotBlank() && !tg.contains(' ')) {
            return if (tg.startsWith("http://") || tg.startsWith("https://")) {
                tg
            } else {
                "https://t.me/$tg"
            }
        }

        val card = StorefrontBrandCardFormatter.buildContactCard(profile)
        return card.ifBlank {
            "آفرینُوا • استودیو طراحی و پرو مجازی"
        }
    }

    fun encodeBitMatrix(content: String, sizePx: Int = 512): BitMatrix {
        val safeContent = content.ifBlank { "https://afrinova.app" }
        val safeSize = sizePx.coerceIn(128, 2048)
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
        )
        return QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, safeSize, safeSize, hints)
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val matrix = encodeBitMatrix(content, sizePx)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun saveQrPngToGallery(context: Context, bitmap: Bitmap, fileNamePrefix: String = "afrinova_qr"): Boolean {
        val displayName = "${fileNamePrefix}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Afrinova")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val mediaStoreSaved = runCatching {
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@runCatching false
            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IllegalStateException("PNG compression failed")
                    }
                } ?: throw IllegalStateException("Unable to open output stream")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val completedValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, completedValues, null, null)
                }
                true
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        }.getOrDefault(false)

        if (mediaStoreSaved) return true

        // Safe fallback on Android 7–9 (API 24–28) where MediaStore write may throw SecurityException
        // without runtime WRITE_EXTERNAL_STORAGE permission.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return runCatching {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                val dir = java.io.File(baseDir, "Afrinova").apply { mkdirs() }
                val file = java.io.File(dir, displayName)
                file.outputStream().use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            }.getOrDefault(false)
        }

        return false
    }
}
