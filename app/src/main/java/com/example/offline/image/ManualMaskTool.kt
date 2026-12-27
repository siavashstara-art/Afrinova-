package com.example.offline.image

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import kotlin.math.max

/**
 * Stateful manual mask painter drawing continuous quadratic-bezier strokes.
 * Caller MUST invoke [dispose] when the editing session ends.
 */
class ManualMaskTool private constructor(
    private var maskBitmap: Bitmap,
) {
    private val canvas = Canvas(maskBitmap)
    private var disposed = false

    val width: Int get() = maskBitmap.width
    val height: Int get() = maskBitmap.height
    val isDisposed: Boolean get() = disposed || maskBitmap.isRecycled

    fun peekMask(): Bitmap {
        check(!isDisposed) { "ManualMaskTool has been disposed." }
        return maskBitmap
    }

    fun copyMask(): Bitmap {
        check(!isDisposed) { "ManualMaskTool has been disposed." }
        return maskBitmap.copy(Bitmap.Config.ARGB_8888, true)
    }

    fun fillAllKeep() {
        check(!isDisposed) { "ManualMaskTool has been disposed." }
        canvas.drawColor(Color.WHITE, PorterDuff.Mode.SRC)
    }

    fun clearAll() {
        check(!isDisposed) { "ManualMaskTool has been disposed." }
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    }

    fun drawStroke(
        pointsPx: List<Pair<Float, Float>>,
        strokeWidthPx: Float,
        erase: Boolean,
        softEdge: Boolean = false,
    ) {
        check(!isDisposed) { "ManualMaskTool has been disposed." }
        if (pointsPx.isEmpty()) return

        val clampedWidth = strokeWidthPx.coerceIn(2f, max(width, height).toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = clampedWidth
            if (erase) {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            } else if (softEdge) {
                maskFilter = BlurMaskFilter(max(1.5f, clampedWidth * 0.25f), BlurMaskFilter.Blur.NORMAL)
            }
        }

        val saveCount = canvas.save()
        try {
            if (pointsPx.size == 1) {
                val (x, y) = pointsPx.first()
                val fillPaint = Paint(paint).apply { style = Paint.Style.FILL }
                canvas.drawCircle(x, y, clampedWidth * 0.5f, fillPaint)
            } else {
                val path = Path()
                val (startX, startY) = pointsPx.first()
                path.moveTo(startX, startY)
                for (i in 1 until pointsPx.size) {
                    val (prevX, prevY) = pointsPx[i - 1]
                    val (curX, curY) = pointsPx[i]
                    val midX = (prevX + curX) * 0.5f
                    val midY = (prevY + curY) * 0.5f
                    path.quadTo(prevX, prevY, midX, midY)
                }
                val (endX, endY) = pointsPx.last()
                path.lineTo(endX, endY)
                canvas.drawPath(path, paint)
            }
        } finally {
            canvas.restoreToCount(saveCount)
        }
    }

    fun dispose() {
        if (!disposed) {
            disposed = true
            if (!maskBitmap.isRecycled) {
                maskBitmap.recycle()
            }
        }
    }

    companion object {
        fun create(width: Int, height: Int, initiallyKeepAll: Boolean = false): ManualMaskTool {
            val validation = MaskUtils.validateDimensions(width, height)
            require(validation == null) { validation ?: "Invalid mask size" }
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            return ManualMaskTool(bmp).apply {
                if (initiallyKeepAll) fillAllKeep() else clearAll()
            }
        }
    }
}
