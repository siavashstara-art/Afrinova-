package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.ExportFormat
import java.io.File
import java.io.FileOutputStream

object MediaExporter {

    private const val GALLERY_FOLDER = "Afrinova"

    fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
    ): Uri? {
        val timestamp = System.currentTimeMillis()
        val displayName = "afrinova_${timestamp}.${format.extension}"
        val compressFormat = when (format) {
            ExportFormat.JPEG_HIGH -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG_LOSSLESS -> Bitmap.CompressFormat.PNG
        }
        val quality = if (format == ExportFormat.JPEG_HIGH) 95 else 100

        return try {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$GALLERY_FOLDER",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return null

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(compressFormat, quality, out)
            } ?: run {
                resolver.delete(uri, null, null)
                return null
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun shareImage(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
    ): Boolean {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            // Keep cache tidy by removing older temporary share files
            exportDir.listFiles()?.forEach { oldFile ->
                if (System.currentTimeMillis() - oldFile.lastModified() > 3_600_000L) {
                    oldFile.delete()
                }
            }

            val outFile = File(exportDir, "pixelpoosh_share_${System.currentTimeMillis()}.${format.extension}")
            val compressFormat = when (format) {
                ExportFormat.JPEG_HIGH -> Bitmap.CompressFormat.JPEG
                ExportFormat.PNG_LOSSLESS -> Bitmap.CompressFormat.PNG
            }
            val quality = if (format == ExportFormat.JPEG_HIGH) 95 else 100
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(compressFormat, quality, stream)
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                context.getString(R.string.share_chooser_title),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Stamps a clean, translucent obsidian-and-gold shop signature watermark on a Canvas.
     */
    fun drawWatermarkBadge(
        context: Context,
        canvas: android.graphics.Canvas,
        watermarkText: String,
    ) {
        val label = watermarkText.trim()
        if (label.isEmpty()) return
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val typeface = try {
            androidx.core.content.res.ResourcesCompat.getFont(context, R.font.vazirmatn)
                ?: android.graphics.Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            android.graphics.Typeface.DEFAULT_BOLD
        }
        var textSize = (w * 0.028f).coerceIn(14f, 34f)
        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            color = android.graphics.Color.argb(235, 243, 207, 160)
            textAlign = android.graphics.Paint.Align.LEFT
        }
        val margin = w * 0.032f
        val maxBadgeTextW = w * 0.40f
        var tw = textPaint.measureText(label)
        if (tw > maxBadgeTextW && tw > 0f) {
            textSize = (textSize * (maxBadgeTextW / tw)).coerceAtLeast(12f)
            textPaint.textSize = textSize
            tw = textPaint.measureText(label)
        }
        val padH = textSize * 0.7f
        val padV = textSize * 0.35f
        val rect = android.graphics.RectF(
            margin,
            margin,
            margin + tw + padH * 2f,
            margin + textSize + padV * 2f,
        )
        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(150, 14, 14, 18)
            style = android.graphics.Paint.Style.FILL
        }
        val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(165, 226, 180, 122)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = (w * 0.0025f).coerceAtLeast(1.5f)
        }
        val radius = rect.height() * 0.5f
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
        canvas.drawText(label, rect.left + padH, rect.bottom - padV - textSize * 0.14f, textPaint)
    }

    /**
     * Returns a copy of [source] with the shop watermark badge stamped if non-blank.
     */
    fun applyWatermarkCopy(
        context: Context,
        source: Bitmap,
        watermarkText: String,
    ): Bitmap {
        if (watermarkText.isBlank()) return source
        val copy = source.copy(Bitmap.Config.ARGB_8888, true)
        drawWatermarkBadge(context, android.graphics.Canvas(copy), watermarkText)
        return copy
    }

    /**
     * Composes a crisp Persian RTL advertising poster supporting 4 luxury retail templates,
     * optional discount/size corner badge, price pill, tagline/handle, and shop watermark.
     */
    fun composePromoPosterBitmap(
        context: Context,
        source: Bitmap,
        brandName: String,
        priceText: String,
        tagline: String,
        template: com.example.model.PosterTemplate = com.example.model.PosterTemplate.ROYAL_GOLD,
        discountTag: String = "",
        watermarkText: String = "",
        catalogSpecs: com.example.model.CatalogOverlaySpecs = com.example.model.CatalogOverlaySpecs(),
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width
        val h = out.height
        val canvas = android.graphics.Canvas(out)

        val activeCatalog = catalogSpecs.takeIf { it.enabled && it.hasAnyContent }
        val hasAny = brandName.isNotBlank() || priceText.isNotBlank() ||
            tagline.isNotBlank() || discountTag.isNotBlank() ||
            watermarkText.isNotBlank() || activeCatalog != null
        if (!hasAny) return out

        val typeface = try {
            androidx.core.content.res.ResourcesCompat.getFont(context, R.font.vazirmatn)
                ?: android.graphics.Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            android.graphics.Typeface.DEFAULT_BOLD
        }

        // Template palette colors
        val gradBottomColor: Int
        val borderColor: Int
        val brandColor: Int
        val pillBgColor: Int
        val pillTextColor: Int
        val taglineColor: Int
        val discountBgColor: Int
        val discountTextColor: Int

        when (template) {
            com.example.model.PosterTemplate.ROYAL_GOLD -> {
                gradBottomColor = android.graphics.Color.argb(238, 12, 12, 16)
                borderColor = android.graphics.Color.argb(190, 226, 180, 122)
                brandColor = android.graphics.Color.rgb(243, 207, 160)
                pillBgColor = android.graphics.Color.rgb(226, 180, 122)
                pillTextColor = android.graphics.Color.rgb(14, 14, 18)
                taglineColor = android.graphics.Color.rgb(244, 239, 234)
                discountBgColor = android.graphics.Color.rgb(200, 152, 88)
                discountTextColor = android.graphics.Color.rgb(14, 14, 18)
            }
            com.example.model.PosterTemplate.MINIMAL_CREAM -> {
                gradBottomColor = android.graphics.Color.argb(242, 244, 236, 224)
                borderColor = android.graphics.Color.argb(200, 122, 96, 68)
                brandColor = android.graphics.Color.rgb(48, 36, 26)
                pillBgColor = android.graphics.Color.rgb(48, 36, 26)
                pillTextColor = android.graphics.Color.rgb(248, 242, 233)
                taglineColor = android.graphics.Color.rgb(78, 60, 44)
                discountBgColor = android.graphics.Color.rgb(154, 114, 72)
                discountTextColor = android.graphics.Color.rgb(252, 248, 242)
            }
            com.example.model.PosterTemplate.SPECIAL_SALE -> {
                gradBottomColor = android.graphics.Color.argb(240, 74, 14, 26)
                borderColor = android.graphics.Color.argb(220, 242, 198, 128)
                brandColor = android.graphics.Color.rgb(255, 228, 178)
                pillBgColor = android.graphics.Color.rgb(218, 48, 68)
                pillTextColor = android.graphics.Color.rgb(255, 250, 244)
                taglineColor = android.graphics.Color.rgb(248, 235, 228)
                discountBgColor = android.graphics.Color.rgb(220, 38, 60)
                discountTextColor = android.graphics.Color.rgb(255, 248, 238)
            }
            com.example.model.PosterTemplate.BOUTIQUE_NOIR -> {
                gradBottomColor = android.graphics.Color.argb(245, 6, 6, 8)
                borderColor = android.graphics.Color.argb(215, 238, 206, 152)
                brandColor = android.graphics.Color.rgb(250, 236, 212)
                pillBgColor = android.graphics.Color.rgb(26, 24, 28)
                pillTextColor = android.graphics.Color.rgb(243, 207, 160)
                taglineColor = android.graphics.Color.rgb(210, 198, 184)
                discountBgColor = android.graphics.Color.rgb(22, 20, 24)
                discountTextColor = android.graphics.Color.rgb(243, 207, 160)
            }
        }

        // Optional anti-copy repeating diagonal merchant watermark across the photo area
        val antiCopy = activeCatalog?.antiCopyContact?.trim().orEmpty()
        if (antiCopy.isNotBlank()) {
            val wmTextPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textSize = (w * 0.036f).coerceIn(16f, 40f)
                color = android.graphics.Color.argb(58, 255, 250, 240)
                textAlign = android.graphics.Paint.Align.CENTER
                setShadowLayer(2f, 0f, 1f, android.graphics.Color.argb(45, 0, 0, 0))
            }
            canvas.save()
            canvas.rotate(-26f, w * 0.5f, h * 0.45f)
            val stepX = (w * 0.54f).coerceAtLeast(180f)
            val stepY = (h * 0.22f).coerceAtLeast(120f)
            var y = -h * 0.1f
            while (y < h * 1.15f) {
                var x = -w * 0.2f
                while (x < w * 1.3f) {
                    canvas.drawText(antiCopy, x, y, wmTextPaint)
                    x += stepX
                }
                y += stepY
            }
            canvas.restore()
        }

        // Bottom vignette gradient when any bottom text or catalog detail is present
        val hasBottomCatalog = activeCatalog != null && (
            activeCatalog.sizeRange.isNotBlank() ||
                activeCatalog.wholesalePrice.isNotBlank() ||
                activeCatalog.shippingNote.isNotBlank() ||
                activeCatalog.colorSwatches.isNotEmpty()
            )
        if (brandName.isNotBlank() || priceText.isNotBlank() || tagline.isNotBlank() || hasBottomCatalog) {
            val gradTop = if (hasBottomCatalog) h * 0.48f else h * 0.58f
            val bgPaint = android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, gradTop, 0f, h.toFloat(),
                    android.graphics.Color.TRANSPARENT,
                    gradBottomColor,
                    android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, gradTop, w.toFloat(), h.toFloat(), bgPaint)
        }

        // Template frame accent
        val borderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = (w * 0.005f).coerceAtLeast(2f)
        }
        val inset = w * 0.032f
        if (template == com.example.model.PosterTemplate.BOUTIQUE_NOIR) {
            // Double hairline luxury frame
            canvas.drawRect(inset, inset, w - inset, h - inset, borderPaint)
            val innerInset = inset * 1.45f
            borderPaint.strokeWidth = (w * 0.0022f).coerceAtLeast(1.2f)
            canvas.drawRect(innerInset, innerInset, w - innerInset, h - innerInset, borderPaint)
        } else {
            canvas.drawRoundRect(
                android.graphics.RectF(inset, inset, w - inset, h - inset),
                w * 0.025f,
                w * 0.025f,
                borderPaint,
            )
            // Subtle top editorial divider ornament
            val topLineY = inset * 1.9f
            canvas.drawLine(w * 0.34f, topLineY, w * 0.66f, topLineY, borderPaint)
        }

        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = android.graphics.Paint.Align.CENTER
        }

        val maxTextWidth = w - inset * 3.2f
        fun fitTextSize(text: String, preferredSize: Float, minSize: Float): Float {
            textPaint.textSize = preferredSize
            val measured = textPaint.measureText(text)
            return if (measured > maxTextWidth && measured > 0f) {
                (preferredSize * (maxTextWidth / measured)).coerceAtLeast(minSize)
            } else {
                preferredSize
            }
        }

        // Optional top-right discount / size ribbon badge (capped to avoid colliding with top-left watermark)
        if (discountTag.isNotBlank()) {
            val d = discountTag.trim()
            val maxBadgeW = w * 0.42f
            var dSize = (w * 0.036f).coerceIn(16f, 42f)
            textPaint.textSize = dSize
            val rawW = textPaint.measureText(d)
            if (rawW > maxBadgeW && rawW > 0f) {
                dSize = (dSize * (maxBadgeW / rawW)).coerceAtLeast(13f)
                textPaint.textSize = dSize
            }
            val dtw = textPaint.measureText(d)
            val dPadH = dSize * 0.75f
            val dPillH = dSize * 1.65f
            val rightEdge = w - inset * 1.35f
            val leftEdge = (rightEdge - dtw - dPadH * 2f).coerceAtLeast(w * 0.50f)
            val topEdge = inset * 1.45f
            val badgeRect = android.graphics.RectF(leftEdge, topEdge, rightEdge, topEdge + dPillH)
            val badgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = discountBgColor
                style = android.graphics.Paint.Style.FILL
            }
            canvas.drawRoundRect(badgeRect, dPillH * 0.35f, dPillH * 0.35f, badgePaint)
            if (template == com.example.model.PosterTemplate.BOUTIQUE_NOIR) {
                val badgeStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderColor
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = (w * 0.003f).coerceAtLeast(1.5f)
                }
                canvas.drawRoundRect(badgeRect, dPillH * 0.35f, dPillH * 0.35f, badgeStroke)
            }
            textPaint.color = discountTextColor
            canvas.drawText(d, badgeRect.centerX(), badgeRect.centerY() + dSize * 0.34f, textPaint)
        }

        // Reusable shop watermark in top-left corner
        if (watermarkText.isNotBlank()) {
            drawWatermarkBadge(context, canvas, watermarkText)
        }

        // Optional product code chip (positioned cleanly below the top-left watermark badge)
        val prodCode = activeCatalog?.productCode?.trim().orEmpty()
        if (prodCode.isNotBlank()) {
            val codeLabel = "کد: $prodCode"
            val cSize = (w * 0.032f).coerceIn(14f, 34f)
            textPaint.textSize = cSize
            val ctw = textPaint.measureText(codeLabel)
            val cPadH = cSize * 0.7f
            val cPillH = cSize * 1.55f
            val leftEdge = inset * 1.35f
            val topEdge = if (watermarkText.isNotBlank()) inset * 3.85f else inset * 1.45f
            val codeRect = android.graphics.RectF(
                leftEdge,
                topEdge,
                (leftEdge + ctw + cPadH * 2f).coerceAtMost(w * 0.48f),
                topEdge + cPillH,
            )
            val codeBg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(195, 16, 16, 20)
                style = android.graphics.Paint.Style.FILL
            }
            val codeStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = (w * 0.0026f).coerceAtLeast(1.4f)
            }
            canvas.drawRoundRect(codeRect, cPillH * 0.35f, cPillH * 0.35f, codeBg)
            canvas.drawRoundRect(codeRect, cPillH * 0.35f, cPillH * 0.35f, codeStroke)
            textPaint.color = android.graphics.Color.rgb(245, 224, 184)
            canvas.drawText(codeLabel, codeRect.centerX(), codeRect.centerY() + cSize * 0.34f, textPaint)
        }

        var cursorY = h - h * 0.052f

        // Optional shipping / wholesale note at the very bottom
        val shippingNote = activeCatalog?.shippingNote?.trim().orEmpty()
        if (shippingNote.isNotBlank()) {
            textPaint.color = taglineColor
            textPaint.alpha = 215
            textPaint.textSize = fitTextSize(shippingNote, (w * 0.028f).coerceIn(13f, 30f), 12f)
            canvas.drawText(shippingNote, w * 0.5f, cursorY, textPaint)
            textPaint.alpha = 255
            cursorY -= textPaint.textSize * 1.6f
        }

        // Tagline / Instagram & Telegram handle
        if (tagline.isNotBlank()) {
            val t = tagline.trim()
            textPaint.color = taglineColor
            textPaint.textSize = fitTextSize(t, (w * 0.036f).coerceIn(18f, 44f), 14f)
            canvas.drawText(t, w * 0.5f, cursorY, textPaint)
            cursorY -= textPaint.textSize * 1.65f
        }

        // Price pill badge
        if (priceText.isNotBlank()) {
            val p = priceText.trim()
            val priceSize = fitTextSize(p, (w * 0.044f).coerceIn(20f, 54f), 16f)
            textPaint.textSize = priceSize
            textPaint.color = pillTextColor
            val txtW = textPaint.measureText(p)
            val padH = w * 0.045f
            val pillH = priceSize * 1.55f
            val pillRect = android.graphics.RectF(
                (w * 0.5f - txtW * 0.5f - padH).coerceAtLeast(inset * 1.4f),
                cursorY - pillH * 0.72f,
                (w * 0.5f + txtW * 0.5f + padH).coerceAtMost(w - inset * 1.4f),
                cursorY + pillH * 0.28f,
            )
            val pillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = pillBgColor
                style = android.graphics.Paint.Style.FILL
            }
            canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, pillPaint)
            if (template == com.example.model.PosterTemplate.BOUTIQUE_NOIR) {
                val pillStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderColor
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = (w * 0.003f).coerceAtLeast(1.5f)
                }
                canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, pillStroke)
            }
            canvas.drawText(p, w * 0.5f, cursorY, textPaint)
            cursorY -= pillH * 1.18f
        }

        // Optional Size & Wholesale spec line
        val specParts = buildList {
            activeCatalog?.sizeRange?.trim()?.takeIf { it.isNotBlank() }?.let { add("سایز: $it") }
            activeCatalog?.wholesalePrice?.trim()?.takeIf { it.isNotBlank() }?.let { add("عمده: $it") }
        }
        if (specParts.isNotEmpty()) {
            val specLine = specParts.joinToString("  •  ")
            textPaint.color = brandColor
            textPaint.textSize = fitTextSize(specLine, (w * 0.032f).coerceIn(14f, 34f), 12f)
            canvas.drawText(specLine, w * 0.5f, cursorY, textPaint)
            cursorY -= textPaint.textSize * 1.65f
        }

        // Optional color swatch dots row
        val swatches = activeCatalog?.colorSwatches?.toList().orEmpty()
        if (swatches.isNotEmpty()) {
            val dotRadius = (w * 0.019f).coerceIn(8f, 20f)
            val gap = dotRadius * 0.9f
            val totalW = swatches.size * dotRadius * 2f + (swatches.size - 1) * gap
            var cx = w * 0.5f - totalW * 0.5f + dotRadius
            val cy = cursorY - dotRadius * 0.8f
            val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
            }
            val dotStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(225, 240, 224, 194)
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = (w * 0.0028f).coerceAtLeast(1.4f)
            }
            swatches.forEach { swatch ->
                dotPaint.color = swatch.argb
                canvas.drawCircle(cx, cy, dotRadius, dotPaint)
                canvas.drawCircle(cx, cy, dotRadius, dotStroke)
                cx += dotRadius * 2f + gap
            }
            cursorY -= dotRadius * 2.9f
        }

        // Brand / Shop headline
        if (brandName.isNotBlank()) {
            val b = brandName.trim()
            textPaint.color = brandColor
            textPaint.textSize = fitTextSize(b, (w * 0.062f).coerceIn(28f, 74f), 20f)
            if (template != com.example.model.PosterTemplate.MINIMAL_CREAM) {
                textPaint.setShadowLayer(8f, 0f, 3f, android.graphics.Color.argb(180, 0, 0, 0))
            }
            canvas.drawText(b, w * 0.5f, cursorY, textPaint)
            textPaint.clearShadowLayer()
        }

        return out
    }

    private fun writeTempShareFile(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            exportDir.listFiles()?.forEach { oldFile ->
                if (System.currentTimeMillis() - oldFile.lastModified() > 3_600_000L) {
                    oldFile.delete()
                }
            }
            val outFile = File(exportDir, "pixelpoosh_poster_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Returns true if Telegram opened directly, false if it fell back to the generic share sheet. */
    fun shareToTelegram(context: Context, bitmap: Bitmap, caption: String = ""): Boolean {
        val uri = writeTempShareFile(context, bitmap) ?: return false
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                setPackage("org.telegram.messenger")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                shareImage(context, bitmap, ExportFormat.JPEG_HIGH)
                false
            }
        } catch (_: Exception) {
            shareImage(context, bitmap, ExportFormat.JPEG_HIGH)
            false
        }
    }

    /** Returns true if Instagram Stories opened directly, false if it fell back to the generic share sheet. */
    fun shareToInstagramStory(context: Context, bitmap: Bitmap): Boolean {
        val uri = writeTempShareFile(context, bitmap) ?: return false
        return try {
            val storyIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
                setDataAndType(uri, "image/jpeg")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.grantUriPermission(
                "com.instagram.android",
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            if (storyIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(storyIntent)
                true
            } else {
                shareImage(context, bitmap, ExportFormat.JPEG_HIGH)
                false
            }
        } catch (_: Exception) {
            shareImage(context, bitmap, ExportFormat.JPEG_HIGH)
            false
        }
    }
}
