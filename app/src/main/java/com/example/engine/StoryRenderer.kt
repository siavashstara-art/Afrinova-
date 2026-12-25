package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.StoryTemplate
import kotlin.math.max
import kotlin.math.min

/**
 * Pure offline 9:16 Instagram Story (1080x1920) canvas renderer with 4 distinct luxury
 * editorial templates, fit-with-blurred-background support, optional Afrinova logo emblem,
 * shop watermark, and RTL Persian typography via bundled Vazirmatn font.
 */
object StoryRenderer {

    const val STORY_WIDTH = 1080
    const val STORY_HEIGHT = 1920

    fun renderStoryBitmap(
        context: Context,
        source: Bitmap,
        template: StoryTemplate,
        fitWithBlurredBg: Boolean,
        showLogoBadge: Boolean,
        badgeText: String,
        headline: String,
        subtitle: String,
        priceText: String,
        ctaText: String,
        watermarkText: String = "",
        targetWidth: Int = STORY_WIDTH,
        targetHeight: Int = STORY_HEIGHT,
    ): Bitmap {
        val w = targetWidth.coerceAtLeast(180)
        val h = targetHeight.coerceAtLeast(320)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val typeface = try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }

        val wf = w.toFloat()
        val hf = h.toFloat()

        when (template) {
            StoryTemplate.LUXURY_FRAME, StoryTemplate.BEAUTY_SALON_GLAM -> drawLuxuryFrameTemplate(
                canvas, source, w, h, fitWithBlurredBg,
            )
            StoryTemplate.SALE_PROMO, StoryTemplate.MAISON_CHIC -> drawSalePromoTemplate(
                canvas, source, w, h, fitWithBlurredBg,
            )
            StoryTemplate.MINIMAL_POLAROID -> drawMinimalPolaroidTemplate(
                canvas, source, w, h, fitWithBlurredBg,
            )
            StoryTemplate.NEON_NIGHT, StoryTemplate.AFRINOVA_PROMO -> drawNeonNightTemplate(
                canvas, source, w, h, fitWithBlurredBg,
            )
        }

        // Top logo emblem (left corner so top-right stays clean for discount/status badge)
        val safeTop = hf * 0.068f
        val sidePad = wf * 0.065f
        if (showLogoBadge) {
            drawAfrinovaLogoEmblem(context, canvas, sidePad, safeTop, wf * 0.115f, watermarkText, typeface, template)
        } else if (watermarkText.isNotBlank()) {
            drawWatermarkPill(canvas, watermarkText.trim(), sidePad, safeTop, wf, typeface, template)
        }

        // Top-right badge pill (e.g. جدید / فروش ویژه / ۳۰٪ تخفیف)
        val badge = badgeText.trim()
        if (badge.isNotEmpty()) {
            drawTopRightBadge(canvas, badge, wf, safeTop, sidePad, typeface, template)
        }

        // Bottom caption stack (headline, subtitle, price pill, CTA banner)
        drawCaptionStack(
            canvas = canvas,
            wf = wf,
            hf = hf,
            sidePad = sidePad,
            headline = headline.trim(),
            subtitle = subtitle.trim(),
            priceText = priceText.trim(),
            ctaText = ctaText.trim(),
            typeface = typeface,
            template = template,
        )

        return out
    }

    private fun drawCenterCropped(canvas: Canvas, source: Bitmap, rect: RectF, cornerRadius: Float = 0f) {
        val dstW = rect.width()
        val dstH = rect.height()
        val srcW = source.width.toFloat().coerceAtLeast(1f)
        val srcH = source.height.toFloat().coerceAtLeast(1f)
        val scale = max(dstW / srcW, dstH / srcH)
        val dx = rect.left + (dstW - srcW * scale) * 0.5f
        val dy = rect.top + (dstH - srcH * scale) * 0.5f

        canvas.save()
        if (cornerRadius > 0f) {
            val clipPath = Path().apply { addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW) }
            canvas.clipPath(clipPath)
        } else {
            canvas.clipRect(rect)
        }
        val m = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, m, paint)
        canvas.restore()
    }

    private fun drawFitInside(canvas: Canvas, source: Bitmap, rect: RectF, cornerRadius: Float) {
        val dstW = rect.width()
        val dstH = rect.height()
        val srcW = source.width.toFloat().coerceAtLeast(1f)
        val srcH = source.height.toFloat().coerceAtLeast(1f)
        val scale = min(dstW / srcW, dstH / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = rect.left + (dstW - drawW) * 0.5f
        val top = rect.top + (dstH - drawH) * 0.5f
        val targetRect = RectF(left, top, left + drawW, top + drawH)

        canvas.save()
        val clipPath = Path().apply { addRoundRect(targetRect, cornerRadius, cornerRadius, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, targetRect, paint)
        canvas.restore()
    }

    private fun drawSoftBlurredBackdrop(canvas: Canvas, source: Bitmap, w: Int, h: Int) {
        // Fast downscale-upscale blur (works identically on all Android versions & low-RAM phones)
        val tinyW = 28
        val tinyH = max(48, (tinyW * h) / w)
        val tiny = Bitmap.createScaledBitmap(source, tinyW, tinyH, true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val dst = RectF(0f, 0f, w.toFloat(), h.toFloat())
        canvas.drawBitmap(tiny, null, dst, paint)
        if (tiny != source && !tiny.isRecycled) tiny.recycle()
        canvas.drawColor(Color.argb(145, 8, 8, 12))
    }

    private fun drawLuxuryFrameTemplate(
        canvas: Canvas,
        source: Bitmap,
        w: Int,
        h: Int,
        fitWithBlurredBg: Boolean,
    ) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        canvas.drawColor(Color.rgb(9, 9, 13))

        if (fitWithBlurredBg) {
            drawSoftBlurredBackdrop(canvas, source, w, h)
            val cardRect = RectF(wf * 0.065f, hf * 0.165f, wf * 0.935f, hf * 0.72f)
            drawFitInside(canvas, source, cardRect, wf * 0.045f)
        } else {
            drawCenterCropped(canvas, source, RectF(0f, 0f, wf, hf))
        }

        // Top & bottom rich obsidian scrims
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, hf * 0.24f,
                Color.argb(215, 7, 7, 10),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, wf, hf * 0.24f, scrimPaint)

        scrimPaint.shader = LinearGradient(
            0f, hf * 0.56f, 0f, hf,
            Color.TRANSPARENT,
            Color.argb(242, 7, 7, 10),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, hf * 0.56f, wf, hf, scrimPaint)

        // Elegant champagne gold hairline double frame
        val outerInset = wf * 0.032f
        val strokeOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (wf * 0.0045f).coerceAtLeast(2f)
            shader = LinearGradient(
                0f, 0f, wf, hf,
                Color.rgb(245, 219, 168),
                Color.rgb(168, 122, 68),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(
            RectF(outerInset, outerInset, wf - outerInset, hf - outerInset),
            wf * 0.052f, wf * 0.052f, strokeOuter,
        )
        val innerInset = wf * 0.046f
        strokeOuter.strokeWidth = (wf * 0.0018f).coerceAtLeast(1f)
        strokeOuter.alpha = 115
        canvas.drawRoundRect(
            RectF(innerInset, innerInset, wf - innerInset, hf - innerInset),
            wf * 0.042f, wf * 0.042f, strokeOuter,
        )
    }

    private fun drawSalePromoTemplate(
        canvas: Canvas,
        source: Bitmap,
        w: Int,
        h: Int,
        fitWithBlurredBg: Boolean,
    ) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        canvas.drawColor(Color.rgb(18, 8, 10))
        if (fitWithBlurredBg) {
            drawSoftBlurredBackdrop(canvas, source, w, h)
            drawFitInside(canvas, source, RectF(wf * 0.05f, hf * 0.15f, wf * 0.95f, hf * 0.72f), wf * 0.04f)
        } else {
            drawCenterCropped(canvas, source, RectF(0f, 0f, wf, hf))
        }

        val glow = Paint().apply {
            shader = LinearGradient(
                0f, hf * 0.54f, 0f, hf,
                Color.TRANSPARENT,
                Color.argb(245, 26, 8, 12),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, hf * 0.54f, wf, hf, glow)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (wf * 0.008f).coerceAtLeast(3f)
            color = Color.argb(210, 240, 184, 76)
        }
        val m = wf * 0.025f
        canvas.drawRoundRect(RectF(m, m, wf - m, hf - m), wf * 0.04f, wf * 0.04f, border)
    }

    private fun drawMinimalPolaroidTemplate(
        canvas: Canvas,
        source: Bitmap,
        w: Int,
        h: Int,
        fitWithBlurredBg: Boolean,
    ) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        // Warm luxury cream editorial backdrop
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, hf,
                Color.rgb(248, 243, 234),
                Color.rgb(234, 224, 207),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, wf, hf, bg)

        val frameRect = RectF(wf * 0.075f, hf * 0.145f, wf * 0.925f, hf * 0.675f)
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 60, 44, 28)
        }
        canvas.drawRoundRect(
            RectF(frameRect.left + wf * 0.01f, frameRect.top + wf * 0.014f, frameRect.right + wf * 0.01f, frameRect.bottom + wf * 0.014f),
            wf * 0.04f, wf * 0.04f, shadow,
        )
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(frameRect, wf * 0.04f, wf * 0.04f, cardFill)

        val inner = RectF(frameRect.left + wf * 0.022f, frameRect.top + wf * 0.022f, frameRect.right - wf * 0.022f, frameRect.bottom - wf * 0.022f)
        if (fitWithBlurredBg) {
            canvas.save()
            val p = Path().apply { addRoundRect(inner, wf * 0.028f, wf * 0.028f, Path.Direction.CW) }
            canvas.clipPath(p)
            canvas.drawColor(Color.rgb(228, 219, 204))
            drawFitInside(canvas, source, inner, wf * 0.02f)
            canvas.restore()
        } else {
            drawCenterCropped(canvas, source, inner, wf * 0.028f)
        }

        // Delicate gold divider rule beneath photo
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(194, 148, 86)
            strokeWidth = (wf * 0.003f).coerceAtLeast(1.5f)
        }
        canvas.drawLine(wf * 0.30f, hf * 0.705f, wf * 0.70f, hf * 0.705f, linePaint)
    }

    private fun drawNeonNightTemplate(
        canvas: Canvas,
        source: Bitmap,
        w: Int,
        h: Int,
        fitWithBlurredBg: Boolean,
    ) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        canvas.drawColor(Color.rgb(10, 11, 22))
        if (fitWithBlurredBg) {
            drawSoftBlurredBackdrop(canvas, source, w, h)
        } else {
            drawCenterCropped(canvas, source, RectF(0f, 0f, wf, hf))
        }

        val ambient = Paint().apply {
            shader = RadialGradient(
                wf * 0.5f, hf * 0.12f, wf * 0.9f,
                Color.argb(120, 114, 82, 210),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, wf, hf, ambient)

        if (fitWithBlurredBg) {
            drawFitInside(canvas, source, RectF(wf * 0.06f, hf * 0.155f, wf * 0.94f, hf * 0.705f), wf * 0.045f)
        }

        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f, hf * 0.56f, 0f, hf,
                Color.TRANSPARENT,
                Color.argb(242, 9, 10, 22),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, hf * 0.56f, wf, hf, bottomScrim)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (wf * 0.0055f).coerceAtLeast(2f)
            shader = LinearGradient(
                0f, 0f, wf, hf,
                Color.rgb(168, 128, 255),
                Color.rgb(236, 194, 126),
                Shader.TileMode.CLAMP,
            )
        }
        val m = wf * 0.032f
        canvas.drawRoundRect(RectF(m, m, wf - m, hf - m), wf * 0.048f, wf * 0.048f, border)
    }

    private fun drawAfrinovaLogoEmblem(
        context: Context,
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        watermarkText: String,
        typeface: Typeface,
        template: StoryTemplate,
    ) {
        val rawLogo = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_afrinova_logo_1798063921364)
        } catch (_: Exception) {
            null
        } ?: return

        val scaled = Bitmap.createScaledBitmap(rawLogo, size.toInt().coerceAtLeast(24), size.toInt().coerceAtLeast(24), true)
        val cx = left + size * 0.5f
        val cy = top + size * 0.5f
        val r = size * 0.5f

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 11, 15) }
        canvas.drawCircle(cx, cy, r, bg)

        val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply { setTranslate(left, top) })
            }
        }
        canvas.drawCircle(cx, cy, r, shaderPaint)

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(2f, size * 0.035f)
            color = if (template == StoryTemplate.MINIMAL_POLAROID) {
                Color.rgb(176, 132, 72)
            } else {
                Color.rgb(238, 204, 146)
            }
        }
        canvas.drawCircle(cx, cy, r, ring)

        if (scaled != rawLogo && !scaled.isRecycled) scaled.recycle()
        if (!rawLogo.isRecycled) rawLogo.recycle()

        if (watermarkText.isNotBlank()) {
            drawWatermarkPill(
                canvas,
                watermarkText.trim(),
                left + size + size * 0.16f,
                top + size * 0.22f,
                canvas.width.toFloat(),
                typeface,
                template,
            )
        }
    }

    private fun drawWatermarkPill(
        canvas: Canvas,
        label: String,
        left: Float,
        top: Float,
        wf: Float,
        typeface: Typeface,
        template: StoryTemplate,
    ) {
        val textSize = (wf * 0.028f).coerceIn(13f, 32f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            color = if (template == StoryTemplate.MINIMAL_POLAROID) Color.rgb(54, 42, 28) else Color.rgb(245, 224, 184)
            textAlign = Paint.Align.LEFT
        }
        val tw = min(paint.measureText(label), wf * 0.34f)
        val padH = textSize * 0.65f
        val padV = textSize * 0.32f
        val rect = RectF(left, top, left + tw + padH * 2f, top + textSize + padV * 2f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (template == StoryTemplate.MINIMAL_POLAROID) Color.argb(190, 255, 255, 255) else Color.argb(150, 12, 12, 18)
        }
        canvas.drawRoundRect(rect, rect.height() * 0.5f, rect.height() * 0.5f, bg)
        canvas.save()
        canvas.clipRect(RectF(rect.left + padH * 0.5f, rect.top, rect.right - padH * 0.5f, rect.bottom))
        canvas.drawText(label, rect.left + padH, rect.bottom - padV - textSize * 0.14f, paint)
        canvas.restore()
    }

    private fun drawTopRightBadge(
        canvas: Canvas,
        badge: String,
        wf: Float,
        safeTop: Float,
        sidePad: Float,
        typeface: Typeface,
        template: StoryTemplate,
    ) {
        var textSize = (wf * 0.036f).coerceIn(14f, 40f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            color = when (template) {
                StoryTemplate.SALE_PROMO -> Color.WHITE
                StoryTemplate.NEON_NIGHT -> Color.rgb(18, 12, 34)
                else -> Color.rgb(16, 13, 9)
            }
        }
        val maxW = wf * 0.36f
        var tw = paint.measureText(badge)
        if (tw > maxW && tw > 0f) {
            textSize = (textSize * (maxW / tw)).coerceAtLeast(12f)
            paint.textSize = textSize
            tw = paint.measureText(badge)
        }
        val padH = textSize * 0.85f
        val padV = textSize * 0.44f
        val rect = RectF(
            wf - sidePad - tw - padH * 2f,
            safeTop + wf * 0.012f,
            wf - sidePad,
            safeTop + wf * 0.012f + textSize + padV * 2f,
        )
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (template) {
                StoryTemplate.SALE_PROMO -> Color.rgb(206, 44, 58)
                StoryTemplate.NEON_NIGHT -> Color.rgb(202, 174, 255)
                StoryTemplate.MINIMAL_POLAROID -> Color.rgb(44, 34, 24)
                StoryTemplate.LUXURY_FRAME, StoryTemplate.BEAUTY_SALON_GLAM -> Color.rgb(226, 180, 122)
                StoryTemplate.MAISON_CHIC -> Color.rgb(210, 160, 100)
                StoryTemplate.AFRINOVA_PROMO -> Color.rgb(180, 130, 240)
            }
        }
        if (template == StoryTemplate.MINIMAL_POLAROID) paint.color = Color.rgb(248, 240, 224)
        canvas.drawRoundRect(rect, rect.height() * 0.5f, rect.height() * 0.5f, bg)
        canvas.drawText(badge, rect.centerX(), rect.bottom - padV - textSize * 0.14f, paint)
    }

    private fun drawCaptionStack(
        canvas: Canvas,
        wf: Float,
        hf: Float,
        sidePad: Float,
        headline: String,
        subtitle: String,
        priceText: String,
        ctaText: String,
        typeface: Typeface,
        template: StoryTemplate,
    ) {
        val isLight = template == StoryTemplate.MINIMAL_POLAROID
        val headlineColor = if (isLight) Color.rgb(34, 26, 18) else Color.rgb(250, 232, 198)
        val subtitleColor = if (isLight) Color.rgb(92, 74, 54) else Color.rgb(218, 214, 206)
        val priceBgColor = when (template) {
            StoryTemplate.SALE_PROMO -> Color.rgb(232, 178, 72)
            StoryTemplate.NEON_NIGHT -> Color.rgb(168, 128, 255)
            StoryTemplate.MINIMAL_POLAROID -> Color.rgb(42, 32, 22)
            StoryTemplate.LUXURY_FRAME, StoryTemplate.BEAUTY_SALON_GLAM -> Color.rgb(226, 180, 122)
            StoryTemplate.MAISON_CHIC -> Color.rgb(210, 160, 100)
            StoryTemplate.AFRINOVA_PROMO -> Color.rgb(180, 130, 240)
        }
        val priceTextColor = when (template) {
            StoryTemplate.MINIMAL_POLAROID -> Color.rgb(248, 241, 228)
            else -> Color.rgb(14, 12, 10)
        }
        val ctaBgColor = when (template) {
            StoryTemplate.MINIMAL_POLAROID -> Color.rgb(226, 180, 122)
            StoryTemplate.SALE_PROMO -> Color.argb(230, 206, 44, 58)
            StoryTemplate.NEON_NIGHT -> Color.argb(215, 28, 24, 58)
            StoryTemplate.LUXURY_FRAME, StoryTemplate.BEAUTY_SALON_GLAM -> Color.argb(210, 24, 22, 28)
            StoryTemplate.MAISON_CHIC -> Color.argb(210, 40, 30, 20)
            StoryTemplate.AFRINOVA_PROMO -> Color.argb(215, 40, 20, 70)
        }
        val ctaTextColor = when (template) {
            StoryTemplate.MINIMAL_POLAROID -> Color.rgb(22, 18, 12)
            else -> Color.rgb(247, 230, 198)
        }

        val maxTextW = wf - sidePad * 2.4f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }

        fun fitSize(text: String, startSize: Float, minSize: Float): Float {
            var s = startSize
            paint.textSize = s
            val measured = paint.measureText(text)
            if (measured > maxTextW && measured > 0f) {
                s = (s * (maxTextW / measured)).coerceAtLeast(minSize)
            }
            return s
        }

        // Start anchored cleanly above Instagram Story reply bar safe zone
        var cursorY = hf * 0.91f

        if (ctaText.isNotEmpty()) {
            val s = fitSize(ctaText, (wf * 0.042f).coerceIn(14f, 46f), 13f)
            paint.textSize = s
            val tw = paint.measureText(ctaText)
            val padH = s * 1.15f
            val pillH = s * 2.0f
            val rect = RectF(
                (wf * 0.5f - tw * 0.5f - padH).coerceAtLeast(sidePad),
                cursorY - pillH,
                (wf * 0.5f + tw * 0.5f + padH).coerceAtMost(wf - sidePad),
                cursorY,
            )
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ctaBgColor }
            canvas.drawRoundRect(rect, pillH * 0.5f, pillH * 0.5f, bg)
            if (template == StoryTemplate.LUXURY_FRAME || template == StoryTemplate.NEON_NIGHT) {
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = max(1.5f, wf * 0.003f)
                    color = if (template == StoryTemplate.NEON_NIGHT) Color.rgb(184, 148, 255) else Color.rgb(226, 180, 122)
                }
                canvas.drawRoundRect(rect, pillH * 0.5f, pillH * 0.5f, stroke)
            }
            paint.color = ctaTextColor
            canvas.drawText(ctaText, wf * 0.5f, rect.centerY() + s * 0.34f, paint)
            cursorY = rect.top - hf * 0.022f
        }

        if (priceText.isNotEmpty()) {
            val s = fitSize(priceText, (wf * 0.056f).coerceIn(16f, 62f), 14f)
            paint.textSize = s
            val tw = paint.measureText(priceText)
            val padH = s * 0.9f
            val pillH = s * 1.75f
            val rect = RectF(
                (wf * 0.5f - tw * 0.5f - padH).coerceAtLeast(sidePad),
                cursorY - pillH,
                (wf * 0.5f + tw * 0.5f + padH).coerceAtMost(wf - sidePad),
                cursorY,
            )
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = priceBgColor }
            canvas.drawRoundRect(rect, pillH * 0.5f, pillH * 0.5f, bg)
            paint.color = priceTextColor
            canvas.drawText(priceText, wf * 0.5f, rect.centerY() + s * 0.34f, paint)
            cursorY = rect.top - hf * 0.024f
        }

        if (subtitle.isNotEmpty()) {
            val s = fitSize(subtitle, (wf * 0.039f).coerceIn(13f, 44f), 12f)
            paint.textSize = s
            paint.color = subtitleColor
            if (!isLight) paint.setShadowLayer(6f, 0f, 2f, Color.argb(175, 0, 0, 0))
            canvas.drawText(subtitle, wf * 0.5f, cursorY, paint)
            paint.clearShadowLayer()
            cursorY -= s * 1.55f
        }

        if (headline.isNotEmpty()) {
            val s = fitSize(headline, (wf * 0.072f).coerceIn(18f, 80f), 15f)
            paint.textSize = s
            paint.color = headlineColor
            if (!isLight) paint.setShadowLayer(10f, 0f, 4f, Color.argb(195, 0, 0, 0))
            canvas.drawText(headline, wf * 0.5f, cursorY, paint)
            paint.clearShadowLayer()
        }
    }
}
