package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.example.model.CoverMode
import com.example.model.CoverSettings
import com.example.model.MaskShape
import com.example.model.ReshapeAxis
import com.example.model.ReshapeMode
import com.example.model.ReshapeSettings
import com.example.model.SkinScope
import com.example.model.SkinToneSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure on-device pixel processing engine for:
 * 1. Privacy pixelation (mosaic with optional bold grid border), blur, and solid cover masks
 * 2. Smooth 2D inverse-displacement body proportion reshaping (expand, shrink, elongate, highlight)
 * 3. YCbCr skin-tone detection + manual mask tan/lighten/warmth/saturation anonymization
 */
object ImageProcessor {

    private const val MAX_WORKING_DIMENSION = 1024

    fun decodeSampleBitmap(context: Context, drawableRes: Int): Bitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, drawableRes, boundsOpts)
        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_WORKING_DIMENSION)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
        return scaleDownIfNeeded(raw, MAX_WORKING_DIMENSION)
    }

    fun decodeUriBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(
                boundsOpts.outWidth,
                boundsOpts.outHeight,
                MAX_WORKING_DIMENSION,
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val orientation = readExifOrientation(context, uri)
            val oriented = applyOrientation(raw, orientation)
            scaleDownIfNeeded(oriented, MAX_WORKING_DIMENSION)
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } else {
                ExifInterface.ORIENTATION_NORMAL
            }
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val maxSide = max(width, height)
        if (maxSide > maxDim) {
            val half = maxSide / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) {
            return if (bitmap.config == Bitmap.Config.ARGB_8888 && bitmap.isMutable) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, true).also {
                    if (it != bitmap && !bitmap.isRecycled) bitmap.recycle()
                }
            }
        }
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = max(1, (bitmap.width * ratio).toInt())
        val targetH = max(1, (bitmap.height * ratio).toInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        val mutable = scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (scaled != bitmap && scaled != mutable) scaled.recycle()
        if (bitmap != mutable) bitmap.recycle()
        return mutable
    }

    fun createEmptyMask(width: Int, height: Int): Bitmap {
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    fun copyBitmap(source: Bitmap): Bitmap {
        return source.copy(Bitmap.Config.ARGB_8888, true)
    }

    fun hasAnyMaskPixels(mask: Bitmap): Boolean {
        val w = mask.width
        val h = mask.height
        val step = max(1, min(w, h) / 64)
        for (y in 0 until h step step) {
            for (x in 0 until w step step) {
                if ((mask.getPixel(x, y) ushr 24) > 8) return true
            }
        }
        return false
    }

    /**
     * Paints a smooth brush stroke or crisp geometric shape onto a mask bitmap.
     * Passing [erase] = true clears alpha back to transparent.
     */
    fun drawBrushStroke(
        mask: Bitmap,
        pointsNormalized: List<Pair<Float, Float>>,
        radiusFraction: Float,
        erase: Boolean,
        softEdge: Boolean = false,
    ) {
        if (pointsNormalized.isEmpty()) return
        val canvas = Canvas(mask)
        val w = mask.width.toFloat()
        val h = mask.height.toFloat()
        val radiusPx = max(6f, min(w, h) * radiusFraction)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = radiusPx * 2f
            if (erase) {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
        }
        if (softEdge && !erase) {
            paint.maskFilter = android.graphics.BlurMaskFilter(
                max(2f, radiusPx * 0.25f),
                android.graphics.BlurMaskFilter.Blur.NORMAL,
            )
        }

        if (pointsNormalized.size == 1) {
            val (nx, ny) = pointsNormalized.first()
            val dotPaint = Paint(paint).apply { style = Paint.Style.FILL }
            canvas.drawCircle(nx * w, ny * h, radiusPx, dotPaint)
        } else {
            val path = Path()
            val (sx, sy) = pointsNormalized.first()
            path.moveTo(sx * w, sy * h)
            for (i in 1 until pointsNormalized.size) {
                val (prevX, prevY) = pointsNormalized[i - 1]
                val (curX, curY) = pointsNormalized[i]
                val midX = (prevX + curX) * 0.5f * w
                val midY = (prevY + curY) * 0.5f * h
                path.quadTo(prevX * w, prevY * h, midX, midY)
            }
            val (lastX, lastY) = pointsNormalized.last()
            path.lineTo(lastX * w, lastY * h)
            canvas.drawPath(path, paint)
        }
    }

    fun drawShapeMask(
        mask: Bitmap,
        startNormalized: Pair<Float, Float>,
        endNormalized: Pair<Float, Float>,
        shape: MaskShape,
        erase: Boolean,
    ) {
        val canvas = Canvas(mask)
        val w = mask.width.toFloat()
        val h = mask.height.toFloat()
        val left = min(startNormalized.first, endNormalized.first) * w
        val right = max(startNormalized.first, endNormalized.first) * w
        val top = min(startNormalized.second, endNormalized.second) * h
        val bottom = max(startNormalized.second, endNormalized.second) * h
        if (right - left < 3f || bottom - top < 3f) return

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            if (erase) {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
        }
        val rect = RectF(left, top, right, bottom)
        when (shape) {
            MaskShape.RECT -> canvas.drawRoundRect(rect, 10f, 10f, paint)
            MaskShape.OVAL -> canvas.drawOval(rect, paint)
            MaskShape.BRUSH -> Unit
        }
    }

    /**
     * Applies one localized inverse-displacement warp operation directly onto a mutable Bitmap
     * using smooth falloff and bilinear sampling so proportions look seamless and organic.
     */
    fun applyWarpOperation(
        bitmap: Bitmap,
        centerXNorm: Float,
        centerYNorm: Float,
        dragDXNorm: Float,
        dragDYNorm: Float,
        settings: ReshapeSettings,
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val cx = centerXNorm * w
        val cy = centerYNorm * h
        val radius = max(16f, min(w, h) * settings.radiusFraction)
        val r2 = radius * radius

        val minX = max(0, floor(cx - radius).toInt())
        val maxX = min(w - 1, (cx + radius).toInt() + 1)
        val minY = max(0, floor(cy - radius).toInt())
        val maxY = min(h - 1, (cy + radius).toInt() + 1)
        val boxW = maxX - minX + 1
        val boxH = maxY - minY + 1
        if (boxW <= 1 || boxH <= 1) return

        val srcPixels = IntArray(boxW * boxH)
        bitmap.getPixels(srcPixels, 0, boxW, minX, minY, boxW, boxH)
        val dstPixels = IntArray(boxW * boxH)

        val axisXScale = if (settings.axis == ReshapeAxis.VERTICAL) 0f else 1f
        val axisYScale = if (settings.axis == ReshapeAxis.HORIZONTAL) 0f else 1f
        val strength = settings.strength.coerceIn(0.05f, 1f)

        val dragX = dragDXNorm * w
        val dragY = dragDYNorm * h

        for (ly in 0 until boxH) {
            val py = minY + ly
            val dy = py - cy
            val dy2 = dy * dy
            val rowOffset = ly * boxW
            for (lx in 0 until boxW) {
                val px = minX + lx
                val dx = px - cx
                val dist2 = dx * dx + dy2

                if (dist2 >= r2) {
                    dstPixels[rowOffset + lx] = srcPixels[rowOffset + lx]
                    continue
                }

                val dist = sqrt(dist2)
                val t = dist / radius
                // Smooth raised-cosine bell falloff (zero gradient at boundary)
                val falloff = 0.5f * (1f + cos(Math.PI.toFloat() * t))

                var srcX = px.toFloat()
                var srcY = py.toFloat()
                var highlightBoost = 0f

                when (settings.mode) {
                    ReshapeMode.EXPAND -> {
                        // Inverse radial push outward -> sample closer to center
                        val factor = 1f - falloff * strength * 0.42f
                        srcX = cx + dx * (1f + (factor - 1f) * axisXScale)
                        srcY = cy + dy * (1f + (factor - 1f) * axisYScale)
                    }
                    ReshapeMode.SHRINK -> {
                        // Inverse pinch inward -> sample further from center
                        val factor = 1f + falloff * strength * 0.48f
                        srcX = cx + dx * (1f + (factor - 1f) * axisXScale)
                        srcY = cy + dy * (1f + (factor - 1f) * axisYScale)
                    }
                    ReshapeMode.ELONGATE -> {
                        val hasDrag = (dragX * dragX + dragY * dragY) > 16f
                        if (hasDrag) {
                            // Directional liquify stretch along drag vector
                            val pull = falloff * falloff * strength * 0.85f
                            srcX = px - dragX * pull * axisXScale
                            srcY = py - dragY * pull * axisYScale
                        } else {
                            // Pure vertical/horizontal elongation when tapped
                            val vFactor = 1f - falloff * strength * 0.36f
                            val hFactor = 1f + falloff * strength * 0.14f
                            if (settings.axis == ReshapeAxis.HORIZONTAL) {
                                srcX = cx + dx * vFactor
                                srcY = cy + dy * hFactor
                            } else {
                                srcX = cx + dx * (if (settings.axis == ReshapeAxis.VERTICAL) 1f else hFactor)
                                srcY = cy + dy * vFactor
                            }
                        }
                    }
                    ReshapeMode.HIGHLIGHT -> {
                        // Bulge volume + subtle luminance contour lift so region stands out
                        val factor = 1f - falloff * strength * 0.34f
                        srcX = cx + dx * (1f + (factor - 1f) * axisXScale)
                        srcY = cy + dy * (1f + (factor - 1f) * axisYScale)
                        highlightBoost = falloff * strength * 16f
                    }
                }

                val sampled = sampleBilinear(
                    srcPixels,
                    boxW,
                    boxH,
                    (srcX - minX).coerceIn(0f, (boxW - 1).toFloat()),
                    (srcY - minY).coerceIn(0f, (boxH - 1).toFloat()),
                )

                dstPixels[rowOffset + lx] = if (highlightBoost > 0.1f) {
                    applyHighlightLift(sampled, highlightBoost)
                } else {
                    sampled
                }
            }
        }

        bitmap.setPixels(dstPixels, 0, boxW, minX, minY, boxW, boxH)
    }

    private fun applyHighlightLift(color: Int, lift: Float): Int {
        val a = (color ushr 24) and 0xFF
        val r = ((color ushr 16) and 0xFF).toFloat()
        val g = ((color ushr 8) and 0xFF).toFloat()
        val b = (color and 0xFF).toFloat()
        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        // Emphasize midtones and gentle highlights naturally
        val weight = (0.35f + lum * 0.65f)
        val delta = lift * weight
        val nr = (r + delta).toInt().coerceIn(0, 255)
        val ng = (g + delta * 0.96f).toInt().coerceIn(0, 255)
        val nb = (b + delta * 0.9f).toInt().coerceIn(0, 255)
        return (a shl 24) or (nr shl 16) or (ng shl 8) or nb
    }

    private fun sampleBilinear(pixels: IntArray, w: Int, h: Int, x: Float, y: Float): Int {
        val x0 = floor(x).toInt().coerceIn(0, w - 1)
        val y0 = floor(y).toInt().coerceIn(0, h - 1)
        val x1 = min(x0 + 1, w - 1)
        val y1 = min(y0 + 1, h - 1)
        val fx = x - x0
        val fy = y - y0

        val c00 = pixels[y0 * w + x0]
        val c10 = pixels[y0 * w + x1]
        val c01 = pixels[y1 * w + x0]
        val c11 = pixels[y1 * w + x1]

        val w00 = (1f - fx) * (1f - fy)
        val w10 = fx * (1f - fy)
        val w01 = (1f - fx) * fy
        val w11 = fx * fy

        val r = (((c00 ushr 16) and 0xFF) * w00 + ((c10 ushr 16) and 0xFF) * w10 +
            ((c01 ushr 16) and 0xFF) * w01 + ((c11 ushr 16) and 0xFF) * w11).toInt().coerceIn(0, 255)
        val g = (((c00 ushr 8) and 0xFF) * w00 + ((c10 ushr 8) and 0xFF) * w10 +
            ((c01 ushr 8) and 0xFF) * w01 + ((c11 ushr 8) and 0xFF) * w11).toInt().coerceIn(0, 255)
        val b = ((c00 and 0xFF) * w00 + (c10 and 0xFF) * w10 +
            (c01 and 0xFF) * w01 + (c11 and 0xFF) * w11).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /**
     * Full non-destructive composition pipeline:
     * warpedBase -> skin tone shift -> privacy cover layers (blur, pixelate, solid, rose).
     */
    fun renderComposite(
        warpedBase: Bitmap,
        pixelateMask: Bitmap,
        blurMask: Bitmap,
        solidMask: Bitmap,
        roseMask: Bitmap,
        skinMask: Bitmap,
        coverSettings: CoverSettings,
        skinSettings: SkinToneSettings,
        showMaskOverlay: Boolean,
        activeToolIsSkinBrush: Boolean,
    ): Bitmap {
        val w = warpedBase.width
        val h = warpedBase.height
        val result = warpedBase.copy(Bitmap.Config.ARGB_8888, true)

        // 1. Skin tone adjustment (tan / lighten / warmth / saturation)
        val hasSkinChange = abs(skinSettings.tanLighten) > 0.01f ||
            abs(skinSettings.warmth) > 0.01f ||
            abs(skinSettings.saturation) > 0.01f
        if (hasSkinChange) {
            applySkinToneAdjustment(result, skinMask, skinSettings)
        }

        // 2. Apply cover layers in crisp order: blur -> pixelate -> solid -> rose
        if (hasAnyMaskPixels(blurMask)) {
            val blurred = createBoxBlurBitmap(result, coverSettings.blurStrength)
            compositeMaskedLayer(result, blurred, blurMask)
            blurred.recycle()
        }

        if (hasAnyMaskPixels(pixelateMask)) {
            val pixelated = createPixelatedBitmap(
                result,
                coverSettings.pixelBlockSize,
                coverSettings.boldGrid,
            )
            compositeMaskedLayer(result, pixelated, pixelateMask)
            pixelated.recycle()
        }

        if (hasAnyMaskPixels(solidMask)) {
            val solidColorBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Canvas(solidColorBitmap).drawColor(coverSettings.solidColorArgb or (0xFF shl 24))
            compositeMaskedLayer(result, solidColorBitmap, solidMask)
            solidColorBitmap.recycle()
        }

        if (hasAnyMaskPixels(roseMask)) {
            val roseLayer = createRosePatternLayer(w, h, roseMask)
            Canvas(result).drawBitmap(roseLayer, 0f, 0f, null)
            roseLayer.recycle()
        }

        // 3. Optional subtle mask preview tint when user toggles "نمایش محدوده قلم"
        if (showMaskOverlay) {
            val overlayCanvas = Canvas(result)
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            if (activeToolIsSkinBrush) {
                tintPaint.colorFilter = android.graphics.PorterDuffColorFilter(
                    Color.argb(120, 226, 180, 122),
                    PorterDuff.Mode.SRC_IN,
                )
                overlayCanvas.drawBitmap(skinMask, 0f, 0f, tintPaint)
            } else {
                tintPaint.colorFilter = android.graphics.PorterDuffColorFilter(
                    Color.argb(95, 226, 180, 122),
                    PorterDuff.Mode.SRC_IN,
                )
                overlayCanvas.drawBitmap(pixelateMask, 0f, 0f, tintPaint)
                tintPaint.colorFilter = android.graphics.PorterDuffColorFilter(
                    Color.argb(95, 111, 207, 151),
                    PorterDuff.Mode.SRC_IN,
                )
                overlayCanvas.drawBitmap(blurMask, 0f, 0f, tintPaint)
                tintPaint.colorFilter = android.graphics.PorterDuffColorFilter(
                    Color.argb(95, 229, 115, 115),
                    PorterDuff.Mode.SRC_IN,
                )
                overlayCanvas.drawBitmap(solidMask, 0f, 0f, tintPaint)
                tintPaint.colorFilter = android.graphics.PorterDuffColorFilter(
                    Color.argb(95, 232, 82, 122),
                    PorterDuff.Mode.SRC_IN,
                )
                overlayCanvas.drawBitmap(roseMask, 0f, 0f, tintPaint)
            }
        }

        return result
    }

    /**
     * Renders crimson botanical roses neatly filling connected mask regions in photo mode.
     */
    private fun createRosePatternLayer(width: Int, height: Int, roseMask: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cellSize = max(48, min(width, height) / 7)
        val stepX = max(1, cellSize / 6)

        val roseBasePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var cy = cellSize / 2
        while (cy < height + cellSize / 2) {
            var cx = cellSize / 2
            while (cx < width + cellSize / 2) {
                var hitCount = 0
                val half = cellSize / 2
                val yStart = max(0, cy - half)
                val yEnd = min(height - 1, cy + half)
                val xStart = max(0, cx - half)
                val xEnd = min(width - 1, cx + half)
                var sy = yStart
                while (sy <= yEnd) {
                    var sx = xStart
                    while (sx <= xEnd) {
                        if ((roseMask.getPixel(sx, sy) ushr 24) > 32) {
                            hitCount++
                            if (hitCount >= 3) break
                        }
                        sx += stepX
                    }
                    if (hitCount >= 3) break
                    sy += stepX
                }
                if (hitCount >= 3) {
                    drawRoseEmblem(
                        canvas = canvas,
                        cx = cx.toFloat(),
                        cy = cy.toFloat(),
                        radius = cellSize * 0.56f,
                        paint = roseBasePaint,
                    )
                }
                cx += cellSize
            }
            cy += cellSize
        }

        // Clip nicely to the user's painted rose mask
        val dstIn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawBitmap(roseMask, 0f, 0f, dstIn)
        return out
    }

    /**
     * Draws a rich, high-contrast botanical crimson rose emblem with layered petals & leaves.
     */
    fun drawRoseEmblem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG),
    ) {
        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL

        // Soft dark backdrop halo for crisp privacy coverage
        paint.color = Color.argb(235, 36, 10, 18)
        canvas.drawCircle(cx, cy, radius * 0.96f, paint)

        // Two subtle emerald leaves peeking behind bottom corners
        paint.color = Color.rgb(46, 108, 68)
        val leafOffsets = listOf(-1f, 1f)
        for (dir in leafOffsets) {
            val leafPath = Path().apply {
                moveTo(cx, cy + radius * 0.35f)
                quadTo(
                    cx + dir * radius * 0.78f,
                    cy + radius * 0.08f,
                    cx + dir * radius * 0.92f,
                    cy + radius * 0.62f,
                )
                quadTo(
                    cx + dir * radius * 0.35f,
                    cy + radius * 0.85f,
                    cx,
                    cy + radius * 0.35f,
                )
                close()
            }
            canvas.drawPath(leafPath, paint)
        }

        // Outer petals (6 layered crimson petals)
        val outerColor = Color.rgb(168, 22, 54)
        val midColor = Color.rgb(212, 42, 74)
        val innerColor = Color.rgb(240, 86, 112)
        val highlightColor = Color.rgb(255, 196, 182)

        for (i in 0 until 6) {
            val angleRad = Math.toRadians((i * 60.0) - 90.0)
            val px = cx + (radius * 0.42f * cos(angleRad)).toFloat()
            val py = cy + (radius * 0.42f * kotlin.math.sin(angleRad)).toFloat()
            paint.color = if (i % 2 == 0) outerColor else Color.rgb(148, 16, 46)
            canvas.drawCircle(px, py, radius * 0.46f, paint)
        }

        // Middle petal ring (5 brighter petals offset)
        for (i in 0 until 5) {
            val angleRad = Math.toRadians((i * 72.0) - 54.0)
            val px = cx + (radius * 0.28f * cos(angleRad)).toFloat()
            val py = cy + (radius * 0.28f * kotlin.math.sin(angleRad)).toFloat()
            paint.color = midColor
            canvas.drawCircle(px, py, radius * 0.36f, paint)
        }

        // Inner swirl ring
        for (i in 0 until 4) {
            val angleRad = Math.toRadians((i * 90.0) - 20.0)
            val px = cx + (radius * 0.14f * cos(angleRad)).toFloat()
            val py = cy + (radius * 0.14f * kotlin.math.sin(angleRad)).toFloat()
            paint.color = innerColor
            canvas.drawCircle(px, py, radius * 0.25f, paint)
        }

        // Central rose bud spiral
        paint.color = Color.rgb(122, 12, 38)
        canvas.drawCircle(cx, cy, radius * 0.15f, paint)
        paint.color = highlightColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1.5f, radius * 0.055f)
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(
            RectF(cx - radius * 0.16f, cy - radius * 0.16f, cx + radius * 0.16f, cy + radius * 0.16f),
            -40f,
            210f,
            false,
            paint,
        )
        canvas.drawArc(
            RectF(cx - radius * 0.34f, cy - radius * 0.34f, cx + radius * 0.34f, cy + radius * 0.34f),
            120f,
            135f,
            false,
            paint,
        )
    }

    /**
     * Fast direct video frame anonymizer supporting pixelate, blur, solid color, and rose emblem covers.
     */
    fun applyVideoFrameMasks(
        source: Bitmap,
        masks: List<com.example.model.VideoFaceMask>,
        style: com.example.model.VideoCoverStyle,
        pixelBlockSize: Int,
        blurStrength: Int,
        boldGrid: Boolean,
        solidColorArgb: Int,
    ): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        if (masks.isEmpty()) return result

        val w = result.width
        val h = result.height
        val canvas = Canvas(result)

        when (style) {
            com.example.model.VideoCoverStyle.PIXELATE -> {
                val maskBitmap = buildVideoMasksAlphaBitmap(w, h, masks)
                val pixelated = createPixelatedBitmap(result, pixelBlockSize, boldGrid)
                compositeMaskedLayer(result, pixelated, maskBitmap)
                pixelated.recycle()
                maskBitmap.recycle()
            }
            com.example.model.VideoCoverStyle.BLUR -> {
                val maskBitmap = buildVideoMasksAlphaBitmap(w, h, masks)
                val blurred = createBoxBlurBitmap(result, blurStrength)
                compositeMaskedLayer(result, blurred, maskBitmap)
                blurred.recycle()
                maskBitmap.recycle()
            }
            com.example.model.VideoCoverStyle.SOLID -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = solidColorArgb or (0xFF shl 24)
                    this.style = Paint.Style.FILL
                }
                for (m in masks) {
                    val rect = RectF(m.leftNorm * w, m.topNorm * h, m.rightNorm * w, m.bottomNorm * h)
                    if (m.isOval) {
                        canvas.drawOval(rect, paint)
                    } else {
                        canvas.drawRoundRect(rect, 12f, 12f, paint)
                    }
                }
            }
            com.example.model.VideoCoverStyle.ROSE -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (m in masks) {
                    val cx = (m.leftNorm + m.rightNorm) * 0.5f * w
                    val cy = (m.topNorm + m.bottomNorm) * 0.5f * h
                    val rad = max((m.rightNorm - m.leftNorm) * w, (m.bottomNorm - m.topNorm) * h) * 0.58f
                    drawRoseEmblem(canvas, cx, cy, rad, paint)
                }
            }
        }
        return result
    }

    private fun buildVideoMasksAlphaBitmap(
        width: Int,
        height: Int,
        masks: List<com.example.model.VideoFaceMask>,
    ): Bitmap {
        val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(maskBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        for (m in masks) {
            val rect = RectF(m.leftNorm * width, m.topNorm * height, m.rightNorm * width, m.bottomNorm * height)
            if (m.isOval) {
                canvas.drawOval(rect, paint)
            } else {
                canvas.drawRoundRect(rect, 12f, 12f, paint)
            }
        }
        return maskBitmap
    }

    /**
     * Real on-device face detection using Android's built-in FaceDetector (zero external dependencies).
     */
    fun detectFacesInBitmap(source: Bitmap, maxFaces: Int = 8): List<com.example.model.VideoFaceMask> {
        return try {
            // FaceDetector requires RGB_565 and even width
            val evenWidth = if (source.width % 2 == 0) source.width else max(2, source.width - 1)
            val rgb565 = Bitmap.createBitmap(evenWidth, source.height, Bitmap.Config.RGB_565)
            Canvas(rgb565).drawBitmap(source, 0f, 0f, null)

            val detector = android.media.FaceDetector(evenWidth, source.height, maxFaces)
            val faces = arrayOfNulls<android.media.FaceDetector.Face>(maxFaces)
            val count = detector.findFaces(rgb565, faces)
            rgb565.recycle()

            val result = mutableListOf<com.example.model.VideoFaceMask>()
            val midPoint = android.graphics.PointF()
            for (i in 0 until count) {
                val face = faces[i] ?: continue
                if (face.confidence() < 0.3f) continue
                face.getMidPoint(midPoint)
                val eyesDist = face.eyesDistance()
                val halfW = eyesDist * 1.25f
                val halfH = eyesDist * 1.55f
                val left = ((midPoint.x - halfW) / source.width).coerceIn(0f, 0.98f)
                val right = ((midPoint.x + halfW) / source.width).coerceIn(left + 0.02f, 1f)
                val top = ((midPoint.y - halfH * 0.92f) / source.height).coerceIn(0f, 0.98f)
                val bottom = ((midPoint.y + halfH * 1.08f) / source.height).coerceIn(top + 0.02f, 1f)
                result.add(
                    com.example.model.VideoFaceMask(
                        id = System.nanoTime() + i,
                        leftNorm = left,
                        topNorm = top,
                        rightNorm = right,
                        bottomNorm = bottom,
                        isOval = true,
                    ),
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun compositeMaskedLayer(target: Bitmap, layer: Bitmap, mask: Bitmap) {
        val masked = layer.copy(Bitmap.Config.ARGB_8888, true)
        val maskCanvas = Canvas(masked)
        val dstInPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        maskCanvas.drawBitmap(mask, 0f, 0f, dstInPaint)
        val outCanvas = Canvas(target)
        outCanvas.drawBitmap(masked, 0f, 0f, null)
        masked.recycle()
    }

    private fun applySkinToneAdjustment(
        bitmap: Bitmap,
        skinMask: Bitmap,
        settings: SkinToneSettings,
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val count = w * h
        val pixels = IntArray(count)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val maskPixels = if (settings.scope == SkinScope.BRUSH) {
            IntArray(count).also { skinMask.getPixels(it, 0, w, 0, 0, w, h) }
        } else {
            null
        }

        val tan = settings.tanLighten.coerceIn(-1f, 1f)
        val warmth = settings.warmth.coerceIn(-1f, 1f)
        val satDelta = settings.saturation.coerceIn(-0.6f, 0.6f)
        val sens = settings.sensitivity.coerceIn(0.2f, 1f)

        // Gamma shift: tan > 0 darkens midtones richly (> 1.0); tan < 0 lifts midtones luminously (< 1.0)
        val gamma = if (tan >= 0f) {
            1f + tan * 0.92f
        } else {
            1f + tan * 0.48f
        }

        // Sigma widens with sensitivity for auto skin-range detection
        val cbSigma = 14f + sens * 20f
        val crSigma = 14f + sens * 22f
        val invTwoCbSigma2 = 1f / (2f * cbSigma * cbSigma)
        val invTwoCrSigma2 = 1f / (2f * crSigma * crSigma)

        for (i in 0 until count) {
            val c = pixels[i]
            val r = ((c ushr 16) and 0xFF).toFloat()
            val g = ((c ushr 8) and 0xFF).toFloat()
            val b = (c and 0xFF).toFloat()

            val weight = if (maskPixels != null) {
                ((maskPixels[i] ushr 24) and 0xFF) / 255f
            } else {
                // YCbCr chrominance skin probability spanning fair -> olive -> tan -> deep brown
                val y = 0.299f * r + 0.587f * g + 0.114f * b
                if (y < 20f || y > 250f) {
                    0f
                } else {
                    val cb = 128f - 0.168736f * r - 0.331264f * g + 0.5f * b
                    val cr = 128f + 0.5f * r - 0.418688f * g - 0.081312f * b
                    val dCb = cb - 106f
                    val dCr = cr - 151f
                    // Reject strongly cool/green/gray neutrals smoothly
                    val prob = exp(-(dCb * dCb * invTwoCbSigma2 + dCr * dCr * invTwoCrSigma2))
                    val lumFade = when {
                        y < 45f -> (y - 20f) / 25f
                        y > 235f -> (250f - y) / 15f
                        else -> 1f
                    }
                    val p = prob * lumFade
                    if (p < 0.06f) 0f else p.coerceIn(0f, 1f)
                }
            }

            if (weight <= 0.005f) continue

            // Normalize -> natural gamma curve for tan vs lighten
            var nr = (r / 255f).pow(gamma) * 255f
            var ng = (g / 255f).pow(gamma) * 255f
            var nb = (b / 255f).pow(gamma) * 255f

            // Add subtle golden melanin warmth when tanning, cleaner neutrality when lightening
            val melaninWarm = tan * 18f + warmth * 22f
            nr += melaninWarm * 0.9f
            ng += melaninWarm * 0.25f
            nb -= melaninWarm * 0.72f

            // Gentle highlight preservation lift for lightening
            if (tan < 0f) {
                val lift = -tan * 18f
                nr += lift * 0.9f
                ng += lift * 0.92f
                nb += lift * 0.98f
            }

            // Natural saturation adjustment
            val lum = 0.299f * nr + 0.587f * ng + 0.114f * nb
            val effectiveSat = 1f + satDelta + (if (tan > 0f) tan * 0.12f else 0f)
            nr = lum + (nr - lum) * effectiveSat
            ng = lum + (ng - lum) * effectiveSat
            nb = lum + (nb - lum) * effectiveSat

            // Blend with original pixel by mask weight
            val outR = (r + (nr - r) * weight).toInt().coerceIn(0, 255)
            val outG = (g + (ng - g) * weight).toInt().coerceIn(0, 255)
            val outB = (b + (nb - b) * weight).toInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun createPixelatedBitmap(
        source: Bitmap,
        blockSizeInput: Int,
        boldGrid: Boolean,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val blockSize = blockSizeInput.coerceIn(6, 60)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val outPixels = IntArray(w * h)
        val borderColor = Color.argb(255, 22, 22, 27)

        var by = 0
        while (by < h) {
            val endY = min(by + blockSize, h)
            var bx = 0
            while (bx < w) {
                val endX = min(bx + blockSize, w)
                var sumR = 0L
                var sumG = 0L
                var sumB = 0L
                var count = 0
                for (y in by until endY) {
                    val row = y * w
                    for (x in bx until endX) {
                        val c = pixels[row + x]
                        sumR += (c ushr 16) and 0xFF
                        sumG += (c ushr 8) and 0xFF
                        sumB += c and 0xFF
                        count++
                    }
                }
                val avgR = (sumR / max(1, count)).toInt()
                val avgG = (sumG / max(1, count)).toInt()
                val avgB = (sumB / max(1, count)).toInt()
                val avgColor = (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB

                for (y in by until endY) {
                    val row = y * w
                    val isYEdge = boldGrid && (y == by || y == endY - 1)
                    for (x in bx until endX) {
                        val isXEdge = boldGrid && (x == bx || x == endX - 1)
                        outPixels[row + x] = if (isYEdge || isXEdge) {
                            blendColor(avgColor, borderColor, 0.36f)
                        } else {
                            avgColor
                        }
                    }
                }
                bx += blockSize
            }
            by += blockSize
        }

        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun blendColor(a: Int, b: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (((a ushr 16) and 0xFF) * inv + ((b ushr 16) and 0xFF) * ratio).toInt().coerceIn(0, 255)
        val g = (((a ushr 8) and 0xFF) * inv + ((b ushr 8) and 0xFF) * ratio).toInt().coerceIn(0, 255)
        val bl = ((a and 0xFF) * inv + (b and 0xFF) * ratio).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }

    /**
     * Fast two-pass separable box blur approximating a rich privacy frost/Gaussian blur.
     * Downscales temporarily for high-radius smoothness and mobile speed.
     */
    private fun createBoxBlurBitmap(source: Bitmap, radiusInput: Int): Bitmap {
        val r = radiusInput.coerceIn(4, 36)
        val scaleFactor = if (r >= 16) 0.25f else 0.4f
        val smallW = max(8, (source.width * scaleFactor).toInt())
        val smallH = max(8, (source.height * scaleFactor).toInt())
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)

        val smallRadius = max(2, (r * scaleFactor * 0.85f).toInt())
        val pixels = IntArray(smallW * smallH)
        small.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val temp = IntArray(smallW * smallH)

        // Two passes of separable horizontal + vertical box blur
        repeat(2) {
            boxBlurHorizontal(pixels, temp, smallW, smallH, smallRadius)
            boxBlurVertical(temp, pixels, smallW, smallH, smallRadius)
        }

        small.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val upscaled = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        if (upscaled != small) small.recycle()
        return upscaled
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val window = radius * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (i in -radius..radius) {
                val c = src[row + i.coerceIn(0, w - 1)]
                sumR += (c ushr 16) and 0xFF
                sumG += (c ushr 8) and 0xFF
                sumB += c and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = (0xFF shl 24) or
                    ((sumR / window) shl 16) or
                    ((sumG / window) shl 8) or
                    (sumB / window)

                val outIdx = (x - radius).coerceIn(0, w - 1)
                val inIdx = (x + radius + 1).coerceIn(0, w - 1)
                val cOut = src[row + outIdx]
                val cIn = src[row + inIdx]
                sumR += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                sumG += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                sumB += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val window = radius * 2 + 1
        for (x in 0 until w) {
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (i in -radius..radius) {
                val c = src[i.coerceIn(0, h - 1) * w + x]
                sumR += (c ushr 16) and 0xFF
                sumG += (c ushr 8) and 0xFF
                sumB += c and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = (0xFF shl 24) or
                    ((sumR / window) shl 16) or
                    ((sumG / window) shl 8) or
                    (sumB / window)

                val outIdx = (y - radius).coerceIn(0, h - 1) * w + x
                val inIdx = (y + radius + 1).coerceIn(0, h - 1) * w + x
                val cOut = src[outIdx]
                val cIn = src[inIdx]
                sumR += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                sumG += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                sumB += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
    }
}
