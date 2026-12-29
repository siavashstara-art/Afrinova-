package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.Surface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.TimeoutException
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

private const val TAG = "ReelExporter"

object ReelExporter {

    private const val REEL_WIDTH = 720
    private const val REEL_HEIGHT = 1280
    private const val FPS = 12
    private const val GALLERY_FOLDER = "Afrinova"

    /**
     * Combines multiple photos with Ken Burns zoom, cross-dissolve transitions, luxury RTL
     * promo headline/CTA, animated golden per-slide subtitles, shop watermark, and real
     * audio mixing with MP3/WAV/M4A decoding and envelope-following Audio Ducking.
     */
    fun exportPromoReelMp4(
        context: Context,
        slides: List<Bitmap>,
        secondsPerSlide: Int,
        headline: String,
        ctaText: String,
        subtitleLines: List<String> = emptyList(),
        audioUri: Uri?,
        audioFile: File?,
        enableDucking: Boolean = true,
        watermarkText: String = "",
        onProgress: (Int) -> Unit,
    ): Uri? {
        if (slides.isEmpty()) return null
        val tempVideoFile = File(context.cacheDir, "pixelpoosh_reel_${System.currentTimeMillis()}.mp4")
        val tempMixedAudio = File(context.cacheDir, "pixelpoosh_mix_${System.currentTimeMillis()}.m4a")
        var encoder: MediaCodec? = null
        var encoderInputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var audioExtractor: MediaExtractor? = null

        return try {
            val typeface = loadVazirmatn(context)
            val slideSec = secondsPerSlide.coerceIn(2, 6)
            val framesPerSlide = slideSec * FPS
            val fadeFrames = min(6, framesPerSlide / 3)
            val totalFrames = slides.size * framesPerSlide
            val frameIntervalUs = 1_000_000L / FPS
            val totalDurationMs = totalFrames * (1000L / FPS)
            val totalDurationUs = totalFrames * frameIntervalUs

            // Prepare MP4-compatible AAC audio track:
            // - Both voice & music -> decode both, apply Audio Ducking, encode AAC M4A
            // - Non-AAC music (e.g., MP3/WAV/OGG) -> transcode to AAC M4A
            // - Single AAC voice or M4A music -> stream-copy directly
            val preparedAudioFile: File? = when {
                audioFile != null && audioUri != null -> {
                    val ok = AudioMixerEngine.prepareMixedAacM4a(
                        context = context,
                        voiceFile = audioFile,
                        musicUri = audioUri,
                        maxDurationMs = totalDurationMs,
                        enableDucking = enableDucking,
                        outputFile = tempMixedAudio,
                    )
                    if (ok) tempMixedAudio else audioFile
                }
                audioFile != null && audioFile.exists() -> {
                    val lower = audioFile.name.lowercase()
                    if (lower.endsWith(".m4a") || lower.endsWith(".aac") || lower.endsWith(".mp4")) {
                        audioFile
                    } else {
                        val ok = AudioMixerEngine.transcodeFileAudioToM4a(
                            context = context,
                            sourceFile = audioFile,
                            maxDurationMs = totalDurationMs,
                            outputFile = tempMixedAudio,
                        )
                        if (ok) tempMixedAudio else null
                    }
                }
                audioUri != null -> {
                    if (AudioMixerEngine.isAacAudioTrack(context, audioUri)) {
                        null
                    } else {
                        val ok = AudioMixerEngine.transcodeUriAudioToM4a(
                            context = context,
                            sourceUri = audioUri,
                            maxDurationMs = totalDurationMs,
                            outputFile = tempMixedAudio,
                        )
                        if (ok) tempMixedAudio else null
                    }
                }
                else -> null
            }

            var audioTrackIndexSrc = -1
            var audioFormat: MediaFormat? = null
            if (preparedAudioFile != null && preparedAudioFile.exists() && preparedAudioFile.length() > 0L) {
                val ex = openAacExtractor(file = preparedAudioFile, uri = null, context = context)
                if (ex != null) {
                    audioExtractor = ex.first
                    audioTrackIndexSrc = ex.second
                    audioFormat = ex.third
                }
            } else if (audioUri != null) {
                val ex = openAacExtractor(file = null, uri = audioUri, context = context)
                if (ex != null) {
                    audioExtractor = ex.first
                    audioTrackIndexSrc = ex.second
                    audioFormat = ex.third
                }
            }

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, REEL_WIDTH, REEL_HEIGHT).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_800_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder = codec
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            encoderInputSurface = inputSurface
            codec.start()

            val outputMuxer = MediaMuxer(tempVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = outputMuxer

            var videoTrackIndexOut = -1
            var audioTrackIndexOut = -1
            var muxerStarted = false
            var writtenVideoFrames = 0L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainVideo(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                val deadlineNs = System.nanoTime() + (if (endOfStream) 30_000_000_000L else 5_000_000_000L)
                var emptyPolls = 0
                val maxEmptyPolls = if (endOfStream) 3000 else 500
                while (true) {
                    if (System.nanoTime() > deadlineNs) {
                        throw TimeoutException("MediaCodec drainVideo timed out (endOfStream=$endOfStream)")
                    }
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                            emptyPolls++
                            if (emptyPolls >= maxEmptyPolls) {
                                throw TimeoutException("MediaCodec reel encoder did not emit EOS within retry limit")
                            }
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) break
                            videoTrackIndexOut = outputMuxer.addTrack(codec.outputFormat)
                            if (audioFormat != null && audioTrackIndexSrc >= 0) {
                                audioTrackIndexOut = try {
                                    outputMuxer.addTrack(audioFormat)
                                } catch (_: Exception) {
                                    -1
                                }
                            }
                            outputMuxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val data = codec.getOutputBuffer(outIdx)
                            if (data != null && bufferInfo.size > 0 && muxerStarted) {
                                val isCfg = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (!isCfg) {
                                    data.position(bufferInfo.offset)
                                    data.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = writtenVideoFrames * frameIntervalUs
                                    writtenVideoFrames++
                                    outputMuxer.writeSampleData(videoTrackIndexOut, data, bufferInfo)
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val slidePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            var frameCounter = 0

            for (sIdx in slides.indices) {
                val cur = slides[sIdx]
                val next = slides.getOrNull(sIdx + 1)
                val slideSub = subtitleLines.getOrNull(sIdx)?.trim().orEmpty()

                for (f in 0 until framesPerSlide) {
                    val progress = f.toFloat() / max(1, framesPerSlide - 1).toFloat()
                    val zoom = 1.0f + progress * 0.06f

                    val canvas: Canvas = inputSurface.lockCanvas(null)
                    canvas.drawColor(Color.rgb(12, 12, 16))
                    drawCoverBitmapZoom(canvas, cur, zoom, 255, slidePaint)

                    if (next != null && f >= framesPerSlide - fadeFrames) {
                        val fadeT = (f - (framesPerSlide - fadeFrames) + 1).toFloat() / fadeFrames.toFloat()
                        val alpha = (fadeT.coerceIn(0f, 1f) * 255).toInt()
                        drawCoverBitmapZoom(canvas, next, 1.0f, alpha, slidePaint)
                    }

                    // Animated subtitle fade-in/out for this slide
                    if (slideSub.isNotEmpty()) {
                        val subAlpha = when {
                            f < 4 -> ((f + 1) / 4f * 255f).toInt()
                            f > framesPerSlide - 5 -> ((framesPerSlide - f) / 5f * 255f).toInt().coerceAtLeast(0)
                            else -> 255
                        }
                        drawAnimatedSubtitle(canvas, typeface, slideSub, subAlpha)
                    }

                    drawPromoCaption(canvas, typeface, headline, ctaText)
                    if (watermarkText.isNotBlank()) {
                        MediaExporter.drawWatermarkBadge(context, canvas, watermarkText)
                    }
                    inputSurface.unlockCanvasAndPost(canvas)

                    drainVideo(endOfStream = false)
                    frameCounter++
                    onProgress(((frameCounter * 85) / totalFrames).coerceIn(1, 85))
                }
            }

            drainVideo(endOfStream = true)

            val ex = audioExtractor
            if (muxerStarted && ex != null && audioTrackIndexOut >= 0) {
                val audioBuf = ByteBuffer.allocate(256 * 1024)
                val audioInfo = MediaCodec.BufferInfo()
                var lastAudioPtsUs = -1L
                while (true) {
                    val sampleSize = ex.readSampleData(audioBuf, 0)
                    if (sampleSize < 0) break
                    val sampleTime = ex.sampleTime
                    if (sampleTime > totalDurationUs) break
                    val safePts = max(lastAudioPtsUs + 1L, max(0L, sampleTime))
                    lastAudioPtsUs = safePts
                    audioInfo.offset = 0
                    audioInfo.size = sampleSize
                    audioInfo.presentationTimeUs = safePts
                    audioInfo.flags = if ((ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    outputMuxer.writeSampleData(audioTrackIndexOut, audioBuf, audioInfo)
                    ex.advance()
                }
            }
            onProgress(95)

            try { codec.stop() } catch (_: Exception) {}
            try { codec.release(); encoder = null } catch (_: Exception) {}
            try { if (muxerStarted) outputMuxer.stop() } catch (_: Exception) {}
            try { outputMuxer.release(); muxer = null } catch (_: Exception) {}

            val saved = saveMp4ToGallery(context, tempVideoFile, "pixelpoosh_ad")
            onProgress(100)
            saved
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export promotional reel MP4", e)
            null
        } finally {
            runCatching { audioExtractor?.release() }
            runCatching { encoderInputSurface?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { muxer?.release() }
            if (tempVideoFile.exists()) tempVideoFile.delete()
            if (tempMixedAudio.exists()) tempMixedAudio.delete()
        }
    }

    /**
     * Generates a sleek 5-second H.264 MP4 Before/After comparison clip with a smooth
     * sweeping champagne-gold divider bar ideal for Instagram Stories and Telegram.
     */
    fun exportBeforeAfterMp4(
        context: Context,
        beforeBitmap: Bitmap,
        afterBitmap: Bitmap,
        watermarkText: String = "",
        onProgress: (Int) -> Unit,
    ): Uri? {
        val tempFile = File(context.cacheDir, "pixelpoosh_ba_${System.currentTimeMillis()}.mp4")
        var encoder: MediaCodec? = null
        var baInputSurface: Surface? = null
        var muxer: MediaMuxer? = null

        return try {
            val width = 720
            val height = 960
            val fps = 12
            val totalFrames = fps * 5 // 5 seconds
            val frameIntervalUs = 1_000_000L / fps
            val typeface = loadVazirmatn(context)

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_400_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder = codec
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            baInputSurface = inputSurface
            codec.start()

            val outMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = outMuxer
            var trackIdx = -1
            var started = false
            var writtenFrames = 0L
            val info = MediaCodec.BufferInfo()

            fun drain(eos: Boolean) {
                if (eos) codec.signalEndOfInputStream()
                val deadlineNs = System.nanoTime() + (if (eos) 30_000_000_000L else 5_000_000_000L)
                var emptyPolls = 0
                val maxEmptyPolls = if (eos) 3000 else 500
                while (true) {
                    if (System.nanoTime() > deadlineNs) {
                        throw TimeoutException("MediaCodec before/after drain timed out (eos=$eos)")
                    }
                    val idx = codec.dequeueOutputBuffer(info, 10_000L)
                    when {
                        idx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!eos) break
                            emptyPolls++
                            if (emptyPolls >= maxEmptyPolls) {
                                throw TimeoutException("MediaCodec before/after encoder did not emit EOS within retry limit")
                            }
                        }
                        idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!started) {
                                trackIdx = outMuxer.addTrack(codec.outputFormat)
                                outMuxer.start()
                                started = true
                            }
                        }
                        idx >= 0 -> {
                            val buf = codec.getOutputBuffer(idx)
                            if (buf != null && info.size > 0 && started) {
                                val isCfg = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (!isCfg) {
                                    buf.position(info.offset)
                                    buf.limit(info.offset + info.size)
                                    info.presentationTimeUs = writtenFrames * frameIntervalUs
                                    writtenFrames++
                                    outMuxer.writeSampleData(trackIdx, buf, info)
                                }
                            }
                            codec.releaseOutputBuffer(idx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(243, 207, 160)
                strokeWidth = 6f
            }
            val labelText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 14, 14, 18)
                style = Paint.Style.FILL
            }
            val labelBefore = context.getString(R.string.label_before)
            val labelAfter = context.getString(R.string.label_after)

            for (i in 0 until totalFrames) {
                val t = i.toFloat() / max(1, totalFrames - 1).toFloat()
                // Smooth sweep: pause briefly at before, sweep to after, hold, sweep back
                val split = when {
                    t < 0.12f -> 0.08f
                    t < 0.50f -> 0.08f + 0.84f * easeInOut((t - 0.12f) / 0.38f)
                    t < 0.68f -> 0.92f
                    else -> 0.92f - 0.84f * easeInOut((t - 0.68f) / 0.32f)
                }
                val splitX = (width * split).coerceIn(2f, width - 2f)

                val canvas = inputSurface.lockCanvas(null)
                canvas.drawColor(Color.rgb(12, 12, 16))
                // Base: original (before)
                drawCoverBitmapZoom(canvas, beforeBitmap, 1f, 255, bmpPaint)
                // Clipped right/left reveal: edited (after) on left of divider
                canvas.save()
                canvas.clipRect(0f, 0f, splitX, height.toFloat())
                drawCoverBitmapZoom(canvas, afterBitmap, 1f, 255, bmpPaint)
                canvas.restore()

                // Sweeping champagne-gold divider bar & handle
                canvas.drawLine(splitX, 0f, splitX, height.toFloat(), linePaint)
                val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(226, 180, 122)
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(splitX, height * 0.5f, 18f, knobPaint)

                // Top "بعد" / "قبل" badges
                val afterRect = RectF(24f, height - 86f, 130f, height - 36f)
                canvas.drawRoundRect(afterRect, 25f, 25f, pillBg)
                labelText.color = Color.rgb(243, 207, 160)
                canvas.drawText(labelAfter, afterRect.centerX(), afterRect.centerY() + 10f, labelText)

                val beforeRect = RectF(width - 130f, height - 86f, width - 24f, height - 36f)
                canvas.drawRoundRect(beforeRect, 25f, 25f, pillBg)
                labelText.color = Color.rgb(244, 239, 234)
                canvas.drawText(labelBefore, beforeRect.centerX(), beforeRect.centerY() + 10f, labelText)

                if (watermarkText.isNotBlank()) {
                    MediaExporter.drawWatermarkBadge(context, canvas, watermarkText)
                }

                inputSurface.unlockCanvasAndPost(canvas)
                drain(eos = false)
                onProgress(((i + 1) * 95) / totalFrames)
            }

            drain(eos = true)
            try { codec.stop() } catch (_: Exception) {}
            try { codec.release(); encoder = null } catch (_: Exception) {}
            try { if (started) outMuxer.stop() } catch (_: Exception) {}
            try { outMuxer.release(); muxer = null } catch (_: Exception) {}

            val saved = saveMp4ToGallery(context, tempFile, "pixelpoosh_before_after")
            onProgress(100)
            saved
        } catch (e: Exception) {
            Log.e(TAG, "Before/After MP4 export failed", e)
            null
        } finally {
            runCatching { baInputSurface?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { muxer?.release() }
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private fun easeInOut(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return (0.5 - 0.5 * cos(Math.PI * c)).toFloat()
    }

    private fun openAacExtractor(
        file: File?,
        uri: Uri?,
        context: Context,
    ): Triple<MediaExtractor, Int, MediaFormat>? {
        val ex = MediaExtractor()
        return try {
            if (file != null) ex.setDataSource(file.absolutePath)
            else if (uri != null) ex.setDataSource(context, uri, null)
            else return null
            for (i in 0 until ex.trackCount) {
                val fmt = ex.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/mp4a") || mime.contains("aac")) {
                    ex.selectTrack(i)
                    return Triple(ex, i, fmt)
                }
            }
            ex.release()
            null
        } catch (_: Exception) {
            try { ex.release() } catch (_: Exception) {}
            null
        }
    }

    private fun loadVazirmatn(context: Context): Typeface = try {
        ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }

    private fun drawCoverBitmapZoom(
        canvas: Canvas,
        bmp: Bitmap,
        zoom: Float,
        alpha: Int,
        paint: Paint,
    ) {
        val cw = canvas.width.toFloat()
        val ch = canvas.height.toFloat()
        val bmpAspect = bmp.width.toFloat() / bmp.height.toFloat()
        val canvasAspect = cw / ch

        val baseW: Float
        val baseH: Float
        if (bmpAspect > canvasAspect) {
            baseH = ch
            baseW = ch * bmpAspect
        } else {
            baseW = cw
            baseH = cw / bmpAspect
        }

        val drawW = baseW * zoom
        val drawH = baseH * zoom
        val left = (cw - drawW) * 0.5f
        val top = (ch - drawH) * 0.5f
        paint.alpha = alpha
        canvas.drawBitmap(
            bmp,
            Rect(0, 0, bmp.width, bmp.height),
            RectF(left, top, left + drawW, top + drawH),
            paint,
        )
        paint.alpha = 255
    }

    private fun drawAnimatedSubtitle(
        canvas: Canvas,
        typeface: Typeface,
        subtitle: String,
        alpha: Int,
    ) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = 32f
            color = Color.argb(alpha, 243, 207, 160)
        }
        val measured = textPaint.measureText(subtitle)
        if (measured > w - 110f && measured > 0f) {
            textPaint.textSize = (32f * (w - 110f) / measured).coerceAtLeast(18f)
        }
        val tw = textPaint.measureText(subtitle)
        val cy = h * 0.68f
        val pill = RectF(w * 0.5f - tw * 0.5f - 28f, cy - 36f, w * 0.5f + tw * 0.5f + 28f, cy + 16f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.72f).toInt(), 12, 12, 16)
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.6f).toInt(), 226, 180, 122)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(pill, 22f, 22f, bg)
        canvas.drawRoundRect(pill, 22f, 22f, stroke)
        canvas.drawText(subtitle, w * 0.5f, cy, textPaint)
    }

    private fun drawPromoCaption(
        canvas: Canvas,
        typeface: Typeface,
        headline: String,
        ctaText: String,
    ) {
        if (headline.isBlank() && ctaText.isBlank()) return
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()

        val gradPaint = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.66f, 0f, h,
                Color.TRANSPARENT,
                Color.argb(232, 12, 12, 16),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, h * 0.66f, w, h, gradPaint)

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 226, 180, 122)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(24f, 24f, w - 24f, h - 24f), 20f, 20f, framePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        var cy = h - 78f

        if (ctaText.isNotBlank()) {
            val t = ctaText.trim()
            textPaint.textSize = 30f
            val measured = textPaint.measureText(t)
            if (measured > w - 120f && measured > 0f) {
                textPaint.textSize = (30f * (w - 120f) / measured).coerceAtLeast(18f)
            }
            val tw = textPaint.measureText(t)
            val pillRect = RectF(w * 0.5f - tw * 0.5f - 30f, cy - 38f, w * 0.5f + tw * 0.5f + 30f, cy + 16f)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(226, 180, 122)
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(pillRect, 27f, 27f, pillPaint)
            textPaint.color = Color.rgb(14, 14, 18)
            canvas.drawText(t, w * 0.5f, cy, textPaint)
            cy -= 76f
        }

        if (headline.isNotBlank()) {
            val hd = headline.trim()
            textPaint.textSize = 44f
            val measured = textPaint.measureText(hd)
            if (measured > w - 100f && measured > 0f) {
                textPaint.textSize = (44f * (w - 100f) / measured).coerceAtLeast(22f)
            }
            textPaint.color = Color.rgb(244, 239, 234)
            textPaint.setShadowLayer(8f, 0f, 3f, Color.argb(200, 0, 0, 0))
            canvas.drawText(hd, w * 0.5f, cy, textPaint)
            textPaint.clearShadowLayer()
        }
    }

    private fun saveMp4ToGallery(context: Context, file: File, prefix: String): Uri? {
        if (!file.exists() || file.length() == 0L) return null
        val displayName = "${prefix}_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$GALLERY_FOLDER")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: run {
                resolver.delete(uri, null, null)
                return null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }
}
