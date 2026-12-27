package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private const val AUDIO_TAG = "AudioMixerEngine"

/**
 * Pure Android MediaExtractor + MediaCodec audio pipeline supporting:
 * 1. Decoding MP3 / M4A / AAC / WAV / OGG audio tracks to 16-bit mono PCM.
 * 2. Real envelope-following Audio Ducking (music smoothly dips while voice is active).
 * 3. Encoding mixed or transcoded PCM into MP4-compatible AAC M4A.
 */
object AudioMixerEngine {

    const val TARGET_SAMPLE_RATE = 44_100
    private const val AAC_BIT_RATE = 96_000
    private const val DECODE_TIMEOUT_US = 10_000L

    fun prepareMixedAacM4a(
        context: Context,
        voiceFile: File?,
        musicUri: Uri?,
        maxDurationMs: Long,
        enableDucking: Boolean,
        outputFile: File,
    ): Boolean {
        val voicePcm = if (voiceFile != null && voiceFile.exists() && voiceFile.length() > 0L) {
            decodeToMonoPcm(context, file = voiceFile, uri = null, maxDurationMs = maxDurationMs)
        } else {
            null
        }
        val musicPcm = if (musicUri != null) {
            decodeToMonoPcm(context, file = null, uri = musicUri, maxDurationMs = maxDurationMs)
        } else {
            null
        }
        if (voicePcm == null && musicPcm == null) return false

        val totalSamples = ((maxDurationMs.coerceAtLeast(1000L) * TARGET_SAMPLE_RATE) / 1000L).toInt()
        val mixed = mixWithDucking(
            voicePcm = voicePcm,
            musicPcm = musicPcm,
            totalSamples = totalSamples,
            enableDucking = enableDucking,
        )
        return encodePcmToAacM4a(mixed, TARGET_SAMPLE_RATE, outputFile)
    }

    fun transcodeUriAudioToM4a(
        context: Context,
        sourceUri: Uri,
        maxDurationMs: Long,
        outputFile: File,
    ): Boolean {
        val pcm = decodeToMonoPcm(context, file = null, uri = sourceUri, maxDurationMs = maxDurationMs)
            ?: return false
        return encodePcmToAacM4a(pcm, TARGET_SAMPLE_RATE, outputFile)
    }

    fun transcodeFileAudioToM4a(
        context: Context,
        sourceFile: File,
        maxDurationMs: Long,
        outputFile: File,
    ): Boolean {
        val pcm = decodeToMonoPcm(context, file = sourceFile, uri = null, maxDurationMs = maxDurationMs)
            ?: return false
        return encodePcmToAacM4a(pcm, TARGET_SAMPLE_RATE, outputFile)
    }

    /**
     * Decodes a video's or audio file's track, applies an offline DSP voice anonymizer
     * (electronic ring-modulation robot voice or bit-crushed deep computer voice),
     * and encodes it back into an MP4-compatible AAC M4A track.
     */
    fun transcodeWithVoiceEffect(
        context: Context,
        sourceUri: Uri,
        maxDurationMs: Long,
        effect: com.example.model.VideoVoiceEffect,
        outputFile: File,
    ): Boolean {
        val pcm = decodeToMonoPcm(context, file = null, uri = sourceUri, maxDurationMs = maxDurationMs)
            ?: return false
        val processed = applyVoiceEffect(pcm, TARGET_SAMPLE_RATE, effect)
        return encodePcmToAacM4a(processed, TARGET_SAMPLE_RATE, outputFile)
    }

    fun applyVoiceEffect(
        pcm: ShortArray,
        sampleRate: Int,
        effect: com.example.model.VideoVoiceEffect,
    ): ShortArray {
        return when (effect) {
            com.example.model.VideoVoiceEffect.ORIGINAL -> pcm
            com.example.model.VideoVoiceEffect.MUTE -> ShortArray(pcm.size)
            com.example.model.VideoVoiceEffect.ROBOTIC -> {
                // Real electronic/robotic voice: dual ring modulation + subtle metallic echo + quantization
                val out = ShortArray(pcm.size)
                val carrier1 = 48.0
                val carrier2 = 132.0
                val echoDelay = max(1, (sampleRate * 0.011).toInt()) // 11ms robotic comb resonance
                val twoPiOverSr = (2.0 * Math.PI) / sampleRate.toDouble()
                for (i in pcm.indices) {
                    val s = pcm[i].toDouble()
                    val mod = 0.72 * kotlin.math.sin(twoPiOverSr * carrier1 * i) +
                        0.28 * kotlin.math.sin(twoPiOverSr * carrier2 * i)
                    val echo = if (i >= echoDelay) out[i - echoDelay] * 0.30 else 0.0
                    val ring = s * mod * 0.95 + s * 0.20 + echo
                    // Crisp step quantization (light vocoder character)
                    val quantized = ((ring / 384.0).toInt() * 384.0)
                    out[i] = quantized.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                out
            }
            com.example.model.VideoVoiceEffect.COMPUTER -> {
                // Real computer/synthesized voice: frame-locked pitch-down (keeps exact lip-sync length)
                // + sample-and-hold decimation + hard digital bit-crush + metallic comb feedback
                val out = ShortArray(pcm.size)
                val holdFactor = 4 // lowers effective bandwidth for crisp computer timbre
                val grainLen = max(128, (sampleRate * 0.032).toInt()) // 32ms grain
                val pitchRatio = 0.76
                val combDelay = max(1, (sampleRate * 0.008).toInt()) // 8ms metallic formant
                var held = 0.0
                for (i in pcm.indices) {
                    val grainStart = (i / grainLen) * grainLen
                    val offsetInGrain = i - grainStart
                    val srcPos = grainStart + (offsetInGrain * pitchRatio).toInt()
                    val raw = if (srcPos < pcm.size) pcm[srcPos].toDouble() else 0.0

                    // Sample-and-hold + mild bit-crush
                    if (i % holdFactor == 0) {
                        held = ((raw / 512.0).toInt() * 512.0)
                    }
                    // Subtle sine shimmer for synthetic electronic texture
                    val synth = held * (0.85 + 0.15 * kotlin.math.sin(2.0 * Math.PI * 62.0 * i / sampleRate))
                    val comb = if (i >= combDelay) out[i - combDelay] * 0.28 else 0.0
                    out[i] = (synth * 1.12 + comb).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                out
            }
            com.example.model.VideoVoiceEffect.CHILD -> {
                // Smooth granular overlap-add pitch-up (~1.48x) preserving exact video duration
                val pitchRatio = 1.48
                val grainLen = max(256, (sampleRate * 0.036).toInt()) // 36ms grain
                val hop = grainLen / 2
                val acc = FloatArray(pcm.size)
                val weight = FloatArray(pcm.size)
                val window = FloatArray(grainLen) { idx ->
                    (0.5 * (1.0 - kotlin.math.cos(2.0 * Math.PI * idx / (grainLen - 1)))).toFloat()
                }
                var pos = 0
                while (pos < pcm.size) {
                    val grainMax = min(grainLen, pcm.size - pos)
                    for (k in 0 until grainMax) {
                        val srcF = pos + k * pitchRatio
                        val i0 = srcF.toInt().coerceIn(0, pcm.size - 1)
                        val i1 = min(pcm.size - 1, i0 + 1)
                        val frac = (srcF - i0).toFloat()
                        val sample = pcm[i0] + (pcm[i1] - pcm[i0]) * frac
                        val w = window[k]
                        val dst = pos + k
                        acc[dst] += sample * w
                        weight[dst] += w
                    }
                    pos += hop
                }
                val out = ShortArray(pcm.size)
                for (i in pcm.indices) {
                    val v = if (weight[i] > 0.001f) (acc[i] / weight[i]) * 1.05f else pcm[i].toFloat()
                    out[i] = v.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                out
            }
        }
    }

    fun decodeToMonoPcm(
        context: Context,
        file: File?,
        uri: Uri?,
        maxDurationMs: Long,
    ): ShortArray? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        return try {
            if (file != null) {
                extractor.setDataSource(file.absolutePath)
            } else if (uri != null) {
                extractor.setDataSource(context, uri, null)
            } else {
                return null
            }

            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val srcSampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else {
                TARGET_SAMPLE_RATE
            }
            val srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            extractor.selectTrack(audioTrack)
            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(format, null, null, 0)
            codec.start()

            val maxOutSamples = ((maxDurationMs.coerceAtLeast(1000L) * TARGET_SAMPLE_RATE) / 1000L).toInt()
            var maxSrcFrames = ((maxDurationMs.coerceAtLeast(1000L) * srcSampleRate) / 1000L).toInt()
            var collected = ShortArray(min(maxSrcFrames, TARGET_SAMPLE_RATE * 10).coerceAtLeast(1024))
            var collectedSize = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var currentChannels = srcChannels
            var currentSampleRate = srcSampleRate
            var isFloatPcm = false
            var idleIterations = 0

            while (!outputDone && collectedSize < maxSrcFrames && idleIterations < 400) {
                var madeProgress = false
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(DECODE_TIMEOUT_US)
                    if (inIdx >= 0) {
                        madeProgress = true
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, DECODE_TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        madeProgress = true
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            currentChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            currentSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                            maxSrcFrames = ((maxDurationMs.coerceAtLeast(1000L) * currentSampleRate) / 1000L).toInt()
                        }
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                            outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            isFloatPcm = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING) ==
                                android.media.AudioFormat.ENCODING_PCM_FLOAT
                        }
                    }
                    outIdx >= 0 -> {
                        madeProgress = true
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            if (isFloatPcm) {
                                val floatBuf = outBuf.asFloatBuffer()
                                val frameCount = floatBuf.remaining() / currentChannels
                                if (collectedSize + frameCount > collected.size) {
                                    val newCap = max(collected.size * 2, collectedSize + frameCount)
                                    collected = collected.copyOf(min(newCap, maxSrcFrames))
                                }
                                for (f in 0 until frameCount) {
                                    if (collectedSize >= maxSrcFrames || collectedSize >= collected.size) break
                                    var sum = 0f
                                    for (c in 0 until currentChannels) {
                                        sum += floatBuf.get(f * currentChannels + c)
                                    }
                                    val scaled = ((sum / currentChannels) * Short.MAX_VALUE)
                                        .toInt()
                                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                    collected[collectedSize++] = scaled.toShort()
                                }
                            } else {
                                val shortBuf = outBuf.asShortBuffer()
                                val frameCount = shortBuf.remaining() / currentChannels
                                if (collectedSize + frameCount > collected.size) {
                                    val newCap = max(collected.size * 2, collectedSize + frameCount)
                                    collected = collected.copyOf(min(newCap, maxSrcFrames))
                                }
                                for (f in 0 until frameCount) {
                                    if (collectedSize >= maxSrcFrames || collectedSize >= collected.size) break
                                    var sum = 0
                                    for (c in 0 until currentChannels) {
                                        sum += shortBuf.get(f * currentChannels + c).toInt()
                                    }
                                    collected[collectedSize++] = (sum / currentChannels).toShort()
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
                idleIterations = if (madeProgress) 0 else idleIterations + 1
            }

            if (collectedSize == 0) return null
            val rawMono = collected.copyOf(collectedSize)
            val resampled = if (currentSampleRate == TARGET_SAMPLE_RATE) {
                rawMono
            } else {
                resampleLinear(rawMono, currentSampleRate, TARGET_SAMPLE_RATE)
            }
            return if (resampled.size > maxOutSamples) {
                resampled.copyOf(maxOutSamples)
            } else {
                resampled
            }
        } catch (e: Exception) {
            Log.w(AUDIO_TAG, "Audio decode failed", e)
            null
        } finally {
            try { decoder?.stop(); decoder?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun resampleLinear(src: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (src.isEmpty() || srcRate == dstRate) return src
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val dstLen = max(1, (src.size / ratio).toInt())
        val out = ShortArray(dstLen)
        val maxIdx = src.size - 1
        for (i in 0 until dstLen) {
            val pos = i * ratio
            val i0 = pos.toInt().coerceIn(0, maxIdx)
            val i1 = min(maxIdx, i0 + 1)
            val frac = (pos - i0).toFloat()
            val v = src[i0] + (src[i1] - src[i0]) * frac
            out[i] = v.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Mixes voice-over and background music PCM arrays with smooth envelope-following ducking:
     * when voice RMS exceeds speech threshold, music smoothly drops to ~22% volume.
     */
    fun mixWithDucking(
        voicePcm: ShortArray?,
        musicPcm: ShortArray?,
        totalSamples: Int,
        enableDucking: Boolean = true,
        musicBaseGain: Float = 0.68f,
        duckGain: Float = 0.22f,
        voiceGain: Float = 1.08f,
    ): ShortArray {
        val len = max(1, totalSamples)
        val out = ShortArray(len)
        val windowSize = TARGET_SAMPLE_RATE / 20 // 50ms RMS window
        var currentMusicGain = musicBaseGain
        val attackCoeff = 0.0025f
        val releaseCoeff = 0.00045f

        var rmsThreshold = 900.0
        var windowIdx = 0
        var isVoiceActive = false

        for (i in 0 until len) {
            if (enableDucking && voicePcm != null && i >= windowIdx) {
                val end = min(voicePcm.size, i + windowSize)
                if (i < end) {
                    var sumSq = 0.0
                    for (j in i until end) {
                        val s = voicePcm[j].toDouble()
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / (end - i))
                    isVoiceActive = rms > rmsThreshold
                } else {
                    isVoiceActive = false
                }
                windowIdx = i + windowSize
            }

            val targetGain = if (voicePcm != null && enableDucking && isVoiceActive) {
                duckGain
            } else {
                musicBaseGain
            }
            val coeff = if (targetGain < currentMusicGain) attackCoeff else releaseCoeff
            currentMusicGain += (targetGain - currentMusicGain) * coeff

            val vSample = if (voicePcm != null && i < voicePcm.size) voicePcm[i] * voiceGain else 0f
            val mSample = if (musicPcm != null && musicPcm.isNotEmpty()) {
                // Loop background music gently if shorter than reel
                val idx = i % musicPcm.size
                // Gentle fade-out on last 0.8s
                val remaining = len - i
                val fadeOut = if (remaining < TARGET_SAMPLE_RATE * 0.8f) {
                    (remaining / (TARGET_SAMPLE_RATE * 0.8f)).coerceIn(0f, 1f)
                } else {
                    1f
                }
                musicPcm[idx] * currentMusicGain * fadeOut
            } else {
                0f
            }

            val combined = (vSample + mSample).toInt()
            out[i] = combined.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    fun encodePcmToAacM4a(
        pcm: ShortArray,
        sampleRate: Int,
        outputFile: File,
    ): Boolean {
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        return try {
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, AAC_BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder = codec
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val outMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = outMuxer
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            var sampleCursor = 0
            val chunkSamples = 1024
            val scratchBuf = ByteBuffer.allocate(chunkSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
            var inputDone = false
            var outputDone = false
            var ptsUs = 0L
            var idleIterations = 0

            while (!outputDone && idleIterations < 400) {
                var madeProgress = false
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(DECODE_TIMEOUT_US)
                    if (inIdx >= 0) {
                        madeProgress = true
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            if (sampleCursor >= pcm.size) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                val maxSamplesInBuf = (inBuf.remaining() / 2).coerceAtLeast(1)
                                val count = min(min(chunkSamples, maxSamplesInBuf), pcm.size - sampleCursor)
                                scratchBuf.clear()
                                for (k in 0 until count) {
                                    scratchBuf.putShort(pcm[sampleCursor + k])
                                }
                                inBuf.put(scratchBuf.array(), 0, count * 2)
                                codec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                                sampleCursor += count
                                ptsUs = (sampleCursor * 1_000_000L) / sampleRate
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, DECODE_TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        madeProgress = true
                        if (!muxerStarted) {
                            trackIndex = outMuxer.addTrack(codec.outputFormat)
                            outMuxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        madeProgress = true
                        val encoded = codec.getOutputBuffer(outIdx)
                        if (encoded != null && bufferInfo.size > 0 && muxerStarted) {
                            val isCfg = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isCfg) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                outMuxer.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
                idleIterations = if (madeProgress) 0 else idleIterations + 1
            }

            try { codec.stop() } catch (_: Exception) {}
            try { codec.release(); encoder = null } catch (_: Exception) {}
            try { if (muxerStarted) outMuxer.stop() } catch (_: Exception) {}
            try { outMuxer.release(); muxer = null } catch (_: Exception) {}
            outputFile.exists() && outputFile.length() > 0L
        } catch (e: Exception) {
            Log.e(AUDIO_TAG, "AAC encode failed", e)
            if (outputFile.exists()) outputFile.delete()
            false
        } finally {
            try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    /**
     * Quick check whether a URI's first audio track is already AAC/M4A (can be stream-copied).
     */
    fun isAacAudioTrack(context: Context, uri: Uri): Boolean {
        val ex = MediaExtractor()
        return try {
            ex.setDataSource(context, uri, null)
            for (i in 0 until ex.trackCount) {
                val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    return mime.startsWith("audio/mp4a") || mime.contains("aac")
                }
            }
            false
        } catch (_: Exception) {
            false
        } finally {
            try { ex.release() } catch (_: Exception) {}
        }
    }
}
