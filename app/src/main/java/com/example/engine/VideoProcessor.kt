package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.Surface
import com.example.model.VideoCoverStyle
import com.example.model.VideoFaceMask
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.TimeoutException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val TAG = "VideoProcessor"

data class VideoMetadata(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val firstFrame: Bitmap?,
)

object VideoProcessor {

    private const val MAX_PREVIEW_DIM = 720
    private const val MAX_EXPORT_DURATION_MS = 12_000L
    private const val EXPORT_FOLDER = "Afrinova"

    fun loadMetadataAndFirstFrame(context: Context, uri: Uri): VideoMetadata? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val frame = extractScaledFrame(retriever, 0L, MAX_PREVIEW_DIM)
            VideoMetadata(
                durationMs = durationMs,
                width = frame?.width ?: rawW,
                height = frame?.height ?: rawH,
                firstFrame = frame,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read video metadata", e)
            null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    fun extractFrameAt(context: Context, uri: Uri, timeMs: Long): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            extractScaledFrame(retriever, timeMs, MAX_PREVIEW_DIM)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract video frame at ${timeMs}ms", e)
            null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    private fun extractScaledFrame(
        retriever: MediaMetadataRetriever,
        timeMs: Long,
        maxDim: Int,
    ): Bitmap? {
        val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
            ?: return null
        val maxSide = max(raw.width, raw.height)
        if (maxSide <= maxDim) {
            val copy = raw.copy(Bitmap.Config.ARGB_8888, true)
            if (copy != raw) raw.recycle()
            return copy
        }
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = max(16, ((raw.width * ratio).toInt() / 2) * 2)
        val targetH = max(16, ((raw.height * ratio).toInt() / 2) * 2)
        val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
        val mutable = scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (scaled != raw && scaled != mutable) scaled.recycle()
        if (raw != mutable) raw.recycle()
        return mutable
    }

    /**
     * Renders a real H.264 MP4 video with privacy face masks (pixelate, blur, solid, or rose):
     * - Optional periodic on-device face tracking with smooth position interpolation
     * - Preserves original video audio track (copies AAC directly or transcodes non-AAC)
     * - Lite Mode (480p / 8 fps) for fast, cool exports on older devices
     * - Optional shop watermark badge
     */
    fun exportMaskedVideoMp4(
        context: Context,
        sourceUri: Uri,
        durationMs: Long,
        masks: List<VideoFaceMask>,
        style: VideoCoverStyle,
        pixelBlockSize: Int,
        blurStrength: Int,
        boldGrid: Boolean,
        solidColorArgb: Int,
        autoTrackFaces: Boolean = true,
        liteMode: Boolean = false,
        voiceEffect: com.example.model.VideoVoiceEffect = com.example.model.VideoVoiceEffect.ORIGINAL,
        watermarkText: String = "",
        onProgress: (Int) -> Unit,
    ): Uri? {
        val retriever = MediaMetadataRetriever()
        var encoder: MediaCodec? = null
        var encoderInputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var audioExtractor: MediaExtractor? = null
        val tempFile = File(context.cacheDir, "pixelpoosh_video_${System.currentTimeMillis()}.mp4")
        val tempAudioFile = File(context.cacheDir, "pixelpoosh_vaudio_${System.currentTimeMillis()}.m4a")

        return try {
            val maxDim = if (liteMode) 480 else 720
            val exportFps = if (liteMode) 8 else 10
            val effectiveDurationMs = min(max(1000L, durationMs), MAX_EXPORT_DURATION_MS)
            val totalFrames = max(1, ((effectiveDurationMs / 1000f) * exportFps).toInt())
            val frameIntervalUs = 1_000_000L / exportFps
            val totalDurationUs = totalFrames * frameIntervalUs

            retriever.setDataSource(context, sourceUri)
            val sampleFrame = extractScaledFrame(retriever, 0L, maxDim) ?: return null
            val videoW = max(16, (sampleFrame.width / 2) * 2)
            val videoH = max(16, (sampleFrame.height / 2) * 2)
            sampleFrame.recycle()

            // Handle original video audio: keep, apply DSP voice anonymizer (Robotic/Computer/Child), or mute
            var audioFormat: MediaFormat? = null
            if (voiceEffect != com.example.model.VideoVoiceEffect.MUTE) {
                val origEx = MediaExtractor()
                try {
                    origEx.setDataSource(context, sourceUri, null)
                    var srcAudioIdx = -1
                    var srcFmt: MediaFormat? = null
                    for (i in 0 until origEx.trackCount) {
                        val fmt = origEx.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                        if (mime.startsWith("audio/")) {
                            srcAudioIdx = i
                            srcFmt = fmt
                            break
                        }
                    }
                    if (srcAudioIdx >= 0 && srcFmt != null) {
                        val mime = srcFmt.getString(MediaFormat.KEY_MIME).orEmpty()
                        val needsDsp = voiceEffect != com.example.model.VideoVoiceEffect.ORIGINAL
                        if (!needsDsp && (mime.startsWith("audio/mp4a") || mime.contains("aac"))) {
                            origEx.selectTrack(srcAudioIdx)
                            audioExtractor = origEx
                            audioFormat = srcFmt
                        } else {
                            origEx.release()
                            val ok = if (needsDsp) {
                                AudioMixerEngine.transcodeWithVoiceEffect(
                                    context = context,
                                    sourceUri = sourceUri,
                                    maxDurationMs = effectiveDurationMs,
                                    effect = voiceEffect,
                                    outputFile = tempAudioFile,
                                )
                            } else {
                                AudioMixerEngine.transcodeUriAudioToM4a(
                                    context = context,
                                    sourceUri = sourceUri,
                                    maxDurationMs = effectiveDurationMs,
                                    outputFile = tempAudioFile,
                                )
                            }
                            if (ok && tempAudioFile.exists()) {
                                val transEx = MediaExtractor()
                                var matched = false
                                try {
                                    transEx.setDataSource(tempAudioFile.absolutePath)
                                    for (i in 0 until transEx.trackCount) {
                                        val fmt = transEx.getTrackFormat(i)
                                        if (fmt.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                                            transEx.selectTrack(i)
                                            audioExtractor = transEx
                                            audioFormat = fmt
                                            matched = true
                                            break
                                        }
                                    }
                                } finally {
                                    if (!matched) {
                                        try { transEx.release() } catch (_: Exception) {}
                                    }
                                }
                            }
                        }
                    } else {
                        origEx.release()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping original video audio track", e)
                    try { origEx.release() } catch (_: Exception) {}
                }
            }

            val bitRate = if (liteMode) 900_000 else max(1_500_000, videoW * videoH * 4)
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, videoW, videoH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, exportFps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder = codec
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            encoderInputSurface = inputSurface
            codec.start()

            val outputMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = outputMuxer
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            var muxerStarted = false
            var writtenFrames = 0L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                val deadlineNs = System.nanoTime() + (if (endOfStream) 30_000_000_000L else 5_000_000_000L)
                var emptyPolls = 0
                val maxEmptyPolls = if (endOfStream) 3000 else 500
                while (true) {
                    if (System.nanoTime() > deadlineNs) {
                        throw TimeoutException("MediaCodec drainEncoder timed out (endOfStream=$endOfStream)")
                    }
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                            emptyPolls++
                            if (emptyPolls >= maxEmptyPolls) {
                                throw TimeoutException("MediaCodec did not emit EOS within retry limit")
                            }
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) break
                            videoTrackIndex = outputMuxer.addTrack(codec.outputFormat)
                            if (audioFormat != null && audioExtractor != null) {
                                audioTrackIndex = try {
                                    outputMuxer.addTrack(audioFormat)
                                } catch (_: Exception) {
                                    -1
                                }
                            }
                            outputMuxer.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            val encodedData = codec.getOutputBuffer(outIndex)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                val isCodecConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (!isCodecConfig) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = writtenFrames * frameIntervalUs
                                    writtenFrames++
                                    outputMuxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                                }
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            var activeMasks: List<VideoFaceMask> = masks
            val trackInterval = if (liteMode) 4 else 3
            val dstRect = Rect(0, 0, videoW, videoH)

            for (i in 0 until totalFrames) {
                val timeMs = (i * 1000L) / exportFps
                val rawFrame = extractScaledFrame(retriever, timeMs, maxDim) ?: continue

                // Smooth on-device face tracking re-detection every N frames
                if (autoTrackFaces && i % trackInterval == 0) {
                    val detected = ImageProcessor.detectFacesInBitmap(rawFrame, maxFaces = 5)
                    if (detected.isNotEmpty()) {
                        activeMasks = smoothMasks(activeMasks, detected)
                    }
                }

                val maskedFrame = ImageProcessor.applyVideoFrameMasks(
                    source = rawFrame,
                    masks = activeMasks,
                    style = style,
                    pixelBlockSize = pixelBlockSize,
                    blurStrength = blurStrength,
                    boldGrid = boldGrid,
                    solidColorArgb = solidColorArgb,
                )
                rawFrame.recycle()

                val canvas: Canvas? = try {
                    inputSurface.lockCanvas(null)
                } catch (_: Exception) {
                    null
                }
                if (canvas != null) {
                    try {
                        canvas.drawBitmap(maskedFrame, null, dstRect, null)
                        if (watermarkText.isNotBlank()) {
                            MediaExporter.drawWatermarkBadge(context, canvas, watermarkText)
                        }
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                }
                maskedFrame.recycle()

                drainEncoder(endOfStream = false)
                onProgress(((i + 1) * 90 / totalFrames).coerceIn(1, 90))
            }

            drainEncoder(endOfStream = true)

            // Copy original audio track clipped to exported video duration
            val aEx = audioExtractor
            if (muxerStarted && aEx != null && audioTrackIndex >= 0) {
                val audioBuf = ByteBuffer.allocate(256 * 1024)
                val audioInfo = MediaCodec.BufferInfo()
                var lastAudioPtsUs = -1L
                while (true) {
                    val sampleSize = aEx.readSampleData(audioBuf, 0)
                    if (sampleSize < 0) break
                    val sampleTime = aEx.sampleTime
                    if (sampleTime > totalDurationUs) break
                    val safePts = max(lastAudioPtsUs + 1L, max(0L, sampleTime))
                    lastAudioPtsUs = safePts
                    audioInfo.offset = 0
                    audioInfo.size = sampleSize
                    audioInfo.presentationTimeUs = safePts
                    audioInfo.flags = if ((aEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    outputMuxer.writeSampleData(audioTrackIndex, audioBuf, audioInfo)
                    aEx.advance()
                }
            }
            onProgress(96)

            try { codec.stop() } catch (_: Exception) {}
            try { codec.release(); encoder = null } catch (_: Exception) {}
            try { if (muxerStarted) outputMuxer.stop() } catch (_: Exception) {}
            try { outputMuxer.release(); muxer = null } catch (_: Exception) {}

            val savedUri = saveMp4ToGallery(context, tempFile)
            onProgress(100)
            savedUri
        } catch (e: Exception) {
            Log.e(TAG, "Video export failed", e)
            null
        } finally {
            runCatching { retriever.release() }
            runCatching { audioExtractor?.release() }
            runCatching { encoderInputSurface?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { muxer?.release() }
            if (tempFile.exists()) tempFile.delete()
            if (tempAudioFile.exists()) tempAudioFile.delete()
        }
    }

    /**
     * Smoothly interpolates previous face masks toward newly detected faces so moving faces
     * remain covered without harsh frame-to-frame jumping.
     */
    private fun smoothMasks(
        previous: List<VideoFaceMask>,
        detected: List<VideoFaceMask>,
    ): List<VideoFaceMask> {
        if (previous.isEmpty()) return detected
        val alpha = 0.65f
        return detected.map { d ->
            val dcx = (d.leftNorm + d.rightNorm) * 0.5f
            val dcy = (d.topNorm + d.bottomNorm) * 0.5f
            val nearest = previous.minByOrNull { p ->
                val pcx = (p.leftNorm + p.rightNorm) * 0.5f
                val pcy = (p.topNorm + p.bottomNorm) * 0.5f
                abs(dcx - pcx) + abs(dcy - pcy)
            }
            if (nearest != null) {
                val pcx = (nearest.leftNorm + nearest.rightNorm) * 0.5f
                val pcy = (nearest.topNorm + nearest.bottomNorm) * 0.5f
                if (abs(dcx - pcx) + abs(dcy - pcy) < 0.25f) {
                    VideoFaceMask(
                        id = nearest.id,
                        leftNorm = nearest.leftNorm + (d.leftNorm - nearest.leftNorm) * alpha,
                        topNorm = nearest.topNorm + (d.topNorm - nearest.topNorm) * alpha,
                        rightNorm = nearest.rightNorm + (d.rightNorm - nearest.rightNorm) * alpha,
                        bottomNorm = nearest.bottomNorm + (d.bottomNorm - nearest.bottomNorm) * alpha,
                        isOval = true,
                    )
                } else {
                    d
                }
            } else {
                d
            }
        }
    }

    private fun saveMp4ToGallery(context: Context, mp4File: File): Uri? {
        if (!mp4File.exists() || mp4File.length() == 0L) return null
        val displayName = "pixelpoosh_video_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$EXPORT_FOLDER")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                mp4File.inputStream().use { input -> input.copyTo(out) }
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
