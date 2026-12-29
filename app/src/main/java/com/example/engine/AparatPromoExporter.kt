package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and shares an exact 1920x1080 (16:9 Full HD) dark promotional banner
 * compliant with Aparat widescreen display/player safe-zone standards.
 *
 * Uses the bundled luxury studio background, custom Afrinova emblem, and Vazirmatn
 * font so Persian RTL typography is crisp for both in-app display and external posting
 * (Aparat, Instagram, Telegram, WhatsApp, etc.).
 */
object AparatPromoExporter {
    const val APARAT_WIDTH = 1920
    const val APARAT_HEIGHT = 1080
    private const val EXPORT_FILE_NAME = "Afrinova_Aparat_Ad_1920x1080.png"

    fun renderBannerBitmap(
        context: Context,
        width: Int = APARAT_WIDTH,
        height: Int = APARAT_HEIGHT,
    ): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val scale = width / APARAT_WIDTH.toFloat()

        // 1) Base obsidian canvas
        canvas.drawColor(Color.parseColor("#0A0A0D"))

        // 2) Draw generated 16:9 luxury dark studio background (center-crop)
        val bgRaw = BitmapFactory.decodeResource(context.resources, R.drawable.img_aparat_ad_bg)
        if (bgRaw != null) {
            val srcRatio = bgRaw.width.toFloat() / bgRaw.height.toFloat()
            val dstRatio = width.toFloat() / height.toFloat()
            val dstRect = if (srcRatio > dstRatio) {
                val drawW = height * srcRatio
                val offsetX = (width - drawW) / 2f
                RectF(offsetX, 0f, offsetX + drawW, height.toFloat())
            } else {
                val drawH = width / srcRatio
                val offsetY = (height - drawH) / 2f
                RectF(0f, offsetY, width.toFloat(), offsetY + drawH)
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bgRaw, null, dstRect, bgPaint)
            bgRaw.recycle()
        }

        // 3) Readability scrim on the right two-thirds so Persian text pops on any screen
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                width * 0.22f,
                0f,
                width.toFloat(),
                0f,
                intArrayOf(
                    Color.argb(35, 10, 10, 13),
                    Color.argb(185, 10, 10, 13),
                    Color.argb(232, 10, 10, 13),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)

        // 4) Subtle champagne-gold hairline frame within Aparat safe zone
        val padX = 112f * scale
        val padY = 86f * scale
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * scale
            color = Color.argb(120, 226, 194, 125)
        }
        canvas.drawRoundRect(
            RectF(padX * 0.48f, padY * 0.5f, width - padX * 0.48f, height - padY * 0.5f),
            28f * scale,
            28f * scale,
            framePaint,
        )

        val fontRegular = runCatching {
            ResourcesCompat.getFont(context, R.font.vazirmatn)
        }.getOrNull() ?: Typeface.DEFAULT
        val fontBold = Typeface.create(fontRegular, Typeface.BOLD)

        val goldBright = Color.parseColor("#F0D79E")
        val goldMid = Color.parseColor("#D4B06A")
        val ivory = Color.parseColor("#F6F4EF")
        val muted = Color.parseColor("#B8B2A6")
        val mint = Color.parseColor("#6EE7B7")

        val textAreaLeft = width * 0.34f
        val textAreaRight = width - padX
        val textAreaWidth = (textAreaRight - textAreaLeft).toInt().coerceAtLeast(100)

        // 5) Draw real Afrinova logo mark on the right header area
        val logoSize = (132f * scale).toInt()
        val logoRaw = BitmapFactory.decodeResource(context.resources, R.drawable.img_afrinova_logo)
        val logoTop = padY + 24f * scale
        val logoRight = textAreaRight
        val logoLeft = logoRight - logoSize
        if (logoRaw != null) {
            val logoRect = RectF(logoLeft, logoTop, logoRight, logoTop + logoSize)
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#090D0E")
            }
            val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f * scale
                color = goldBright
            }
            canvas.drawRoundRect(logoRect, 28f * scale, 28f * scale, badgeBg)
            canvas.drawBitmap(logoRaw, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.drawRoundRect(logoRect, 28f * scale, 28f * scale, badgeBorder)
            logoRaw.recycle()
        }

        // Top eyebrow badge left of the logo
        val badgeText = context.getString(R.string.aparat_ad_badge)
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldBright
            textSize = 24f * scale
            typeface = fontBold
            textAlign = Paint.Align.RIGHT
        }
        val badgeTextWidth = badgePaint.measureText(badgeText)
        val pillH = 54f * scale
        val pillRight = logoLeft - 28f * scale
        val pillLeft = pillRight - badgeTextWidth - 52f * scale
        val pillTop = logoTop + (logoSize - pillH) * 0.5f
        val pillRect = RectF(pillLeft, pillTop, pillRight, pillTop + pillH)
        canvas.drawRoundRect(
            pillRect,
            pillH / 2f,
            pillH / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 212, 176, 106) },
        )
        canvas.drawRoundRect(
            pillRect,
            pillH / 2f,
            pillH / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * scale
                color = goldMid
            },
        )
        canvas.drawText(
            badgeText,
            pillRight - 26f * scale,
            pillTop + pillH * 0.66f,
            badgePaint,
        )

        // 6) Headline: آفرینوا — استودیو هوشمند فروشگاهی
        val headlineY = logoTop + logoSize + 52f * scale
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivory
            textSize = 84f * scale
            typeface = fontBold
        }
        val headlineLayout = StaticLayout.Builder
            .obtain(context.getString(R.string.aparat_ad_headline), 0, context.getString(R.string.aparat_ad_headline).length, headlinePaint, textAreaWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(6f * scale, 1.0f)
            .build()
        canvas.save()
        canvas.translate(textAreaLeft, headlineY)
        headlineLayout.draw(canvas)
        canvas.restore()

        // 7) Subtitle
        val subtitleY = headlineY + headlineLayout.height + 28f * scale
        val subtitleText = context.getString(R.string.aparat_ad_subtitle)
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 34f * scale
            typeface = fontRegular
        }
        val subtitleLayout = StaticLayout.Builder
            .obtain(subtitleText, 0, subtitleText.length, subtitlePaint, textAreaWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(12f * scale, 1.05f)
            .build()
        canvas.save()
        canvas.translate(textAreaLeft, subtitleY)
        subtitleLayout.draw(canvas)
        canvas.restore()

        // 8) Three feature highlight chips (horizontal RTL row)
        val chipsY = subtitleY + subtitleLayout.height + 48f * scale
        val chipLabels = listOf(
            context.getString(R.string.aparat_ad_chip_1),
            context.getString(R.string.aparat_ad_chip_2),
            context.getString(R.string.aparat_ad_chip_3),
        )
        val chipTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldBright
            textSize = 25f * scale
            typeface = fontBold
            textAlign = Paint.Align.RIGHT
        }
        val chipHeight = 62f * scale
        var cursorRight = textAreaRight
        chipLabels.forEach { label ->
            val tw = chipTextPaint.measureText(label)
            val cw = tw + 56f * scale
            if (cursorRight - cw >= textAreaLeft - 40f * scale) {
                val r = RectF(cursorRight - cw, chipsY, cursorRight, chipsY + chipHeight)
                canvas.drawRoundRect(
                    r,
                    18f * scale,
                    18f * scale,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(210, 22, 22, 28) },
                )
                canvas.drawRoundRect(
                    r,
                    18f * scale,
                    18f * scale,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f * scale
                        color = Color.argb(145, 212, 176, 106)
                    },
                )
                canvas.drawText(label, cursorRight - 28f * scale, chipsY + chipHeight * 0.65f, chipTextPaint)
                cursorRight -= (cw + 18f * scale)
            }
        }

        // 9) Bottom CTA bar inside Aparat safe zone
        val ctaH = 92f * scale
        val ctaBottom = height - padY - 12f * scale
        val ctaTop = ctaBottom - ctaH
        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                textAreaLeft,
                ctaTop,
                textAreaRight,
                ctaTop,
                intArrayOf(Color.parseColor("#C8A252"), goldBright),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        val ctaRect = RectF(textAreaRight - 640f * scale, ctaTop, textAreaRight, ctaBottom)
        canvas.drawRoundRect(ctaRect, 24f * scale, 24f * scale, ctaPaint)

        val ctaTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A0A0D")
            textSize = 31f * scale
            typeface = fontBold
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.aparat_ad_cta),
            ctaRect.centerX(),
            ctaTop + ctaH * 0.63f,
            ctaTextPaint,
        )

        // Brand footer note to the left of CTA inside safe zone
        val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mint
            textSize = 24f * scale
            typeface = fontBold
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            context.getString(R.string.aparat_ad_footer_spec),
            ctaRect.left - 32f * scale,
            ctaTop + ctaH * 0.62f,
            footPaint,
        )

        return output
    }

    /**
     * Saves the rendered 1920x1080 PNG to Gallery (Pictures/Afrinova) with API 24-28 fallback.
     * Returns true when saved successfully.
     */
    fun saveBannerToGallery(context: Context): Boolean {
        val bitmap = renderBannerBitmap(context)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, EXPORT_FILE_NAME)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Afrinova")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                val inserted = runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, EXPORT_FILE_NAME)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@runCatching false
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } != null
                }.getOrDefault(false)
                if (inserted) return true

                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Afrinova").apply { mkdirs() }
                val file = File(dir, EXPORT_FILE_NAME)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Writes the 1920x1080 PNG to cacheDir/exports and launches Android share sheet
     * so users can post/send it to Aparat, Telegram, WhatsApp, Instagram, or anywhere.
     */
    fun shareBanner(context: Context): Boolean {
        val bitmap = renderBannerBitmap(context)
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, EXPORT_FILE_NAME)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, context.getString(R.string.aparat_ad_share_caption))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, context.getString(R.string.aparat_ad_share_btn)),
            )
            true
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }
}
