package com.example

import com.example.engine.AudioMixerEngine
import com.example.model.VideoVoiceEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioMixerEngineTest {

    private fun sineWave(
        sampleRate: Int = AudioMixerEngine.TARGET_SAMPLE_RATE,
        durationSec: Double = 0.5,
        freqHz: Double = 220.0,
        amplitude: Double = 14_000.0,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toInt().toShort()
        }
    }

    private fun rms(samples: ShortArray, start: Int = 0, end: Int = samples.size): Double {
        if (end <= start) return 0.0
        var sumSq = 0.0
        for (i in start until end) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        return sqrt(sumSq / (end - start))
    }

    private fun zeroCrossings(samples: ShortArray): Int {
        var crossings = 0
        for (i in 1 until samples.size) {
            if ((samples[i - 1] < 0 && samples[i] >= 0) || (samples[i - 1] >= 0 && samples[i] < 0)) {
                crossings++
            }
        }
        return crossings
    }

    @Test
    fun `original voice effect returns unchanged samples`() {
        val input = sineWave()
        val out = AudioMixerEngine.applyVoiceEffect(input, AudioMixerEngine.TARGET_SAMPLE_RATE, VideoVoiceEffect.ORIGINAL)
        assertEquals(input.size, out.size)
        assertTrue(input.contentEquals(out))
    }

    @Test
    fun `mute voice effect produces exact silence`() {
        val input = sineWave()
        val out = AudioMixerEngine.applyVoiceEffect(input, AudioMixerEngine.TARGET_SAMPLE_RATE, VideoVoiceEffect.MUTE)
        assertEquals(input.size, out.size)
        assertEquals(0.0, rms(out), 0.0001)
    }

    @Test
    fun `robotic voice effect preserves length and transforms waveform without clipping`() {
        val input = sineWave(amplitude = 18_000.0)
        val out = AudioMixerEngine.applyVoiceEffect(input, AudioMixerEngine.TARGET_SAMPLE_RATE, VideoVoiceEffect.ROBOTIC)
        assertEquals(input.size, out.size)
        assertTrue("Robotic output should be audible", rms(out) > 1000.0)
        assertFalse("Robotic output must differ from original", input.contentEquals(out))
        val saturated = out.count { abs(it.toInt()) >= Short.MAX_VALUE }
        assertTrue("Robotic output should not excessively clip: $saturated", saturated < out.size / 10)
    }

    @Test
    fun `computer voice effect preserves length and alters timbre`() {
        val input = sineWave(amplitude = 14_000.0)
        val out = AudioMixerEngine.applyVoiceEffect(input, AudioMixerEngine.TARGET_SAMPLE_RATE, VideoVoiceEffect.COMPUTER)
        assertEquals(input.size, out.size)
        assertTrue("Computer output should be audible", rms(out) > 1000.0)
        assertFalse("Computer output must differ from original", input.contentEquals(out))
    }

    @Test
    fun `child voice effect raises perceived pitch while preserving exact length`() {
        val input = sineWave(freqHz = 220.0, amplitude = 14_000.0)
        val out = AudioMixerEngine.applyVoiceEffect(input, AudioMixerEngine.TARGET_SAMPLE_RATE, VideoVoiceEffect.CHILD)
        assertEquals(input.size, out.size)
        assertTrue("Child output should be audible", rms(out) > 1000.0)
        val inZcr = zeroCrossings(input)
        val outZcr = zeroCrossings(out)
        assertTrue("Expected higher zero-crossing rate for child voice: in=$inZcr out=$outZcr", outZcr > (inZcr * 1.25).toInt())
        assertNotEquals(inZcr, outZcr)
    }

    @Test
    fun `all voice effects handle empty input safely`() {
        val empty = ShortArray(0)
        VideoVoiceEffect.entries.forEach { fx ->
            val out = AudioMixerEngine.applyVoiceEffect(empty, AudioMixerEngine.TARGET_SAMPLE_RATE, fx)
            assertEquals("Expected empty output for $fx", 0, out.size)
        }
    }

    @Test
    fun `mixWithDucking lowers music volume while voice is active`() {
        val sr = AudioMixerEngine.TARGET_SAMPLE_RATE
        val total = sr * 2 // 2 seconds
        val music = sineWave(sampleRate = sr, durationSec = 2.0, freqHz = 440.0, amplitude = 10_000.0)
        // Voice silent for first 0.5s, loud middle 1.0s (using a constant RMS > 900 threshold), silent end
        val voice = ShortArray(total)
        val ducked = AudioMixerEngine.mixWithDucking(
            voicePcm = ShortArray(total) { i ->
                if (i in (sr / 2) until (sr * 3 / 2)) 8_000 else 0
            },
            musicPcm = music,
            totalSamples = total,
            enableDucking = true,
        )
        assertEquals(total, ducked.size)
        // Subtract the constant voice contribution in the active middle to inspect music gain
        val quietStartRms = rms(ducked, sr / 10, sr * 4 / 10)
        // With active voice at 8000 * 1.08 = 8640 DC offset, measure AC variance of middle music
        val midStart = sr * 9 / 10
        val midEnd = sr * 11 / 10
        val meanMid = (midStart until midEnd).map { ducked[it].toDouble() }.average()
        val midAcRms = sqrt((midStart until midEnd).map { val d = ducked[it] - meanMid; d * d }.average())
        assertTrue(
            "Music should duck during active voice: quiet=$quietStartRms midAc=$midAcRms",
            midAcRms < quietStartRms * 0.65,
        )
    }

    @Test
    fun `mixWithDucking loops shorter music cleanly when voice is absent`() {
        val sr = AudioMixerEngine.TARGET_SAMPLE_RATE
        val shortMusic = sineWave(sampleRate = sr, durationSec = 0.25, freqHz = 330.0, amplitude = 10_000.0)
        val out = AudioMixerEngine.mixWithDucking(
            voicePcm = null,
            musicPcm = shortMusic,
            totalSamples = sr,
            enableDucking = false,
        )
        assertEquals(sr, out.size)
        // Verify looped region (around 0.5s) is still audible
        assertTrue("Looped music should remain audible at 0.5s", rms(out, sr / 2, sr * 3 / 4) > 2000.0)
    }
}
