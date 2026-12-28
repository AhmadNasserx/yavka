package app.legenda.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private val TWO_PI = 2.0 * PI

/** Float to 16-bit PCM conversion and edge shaping. */
internal object Pcm {
    private const val FULL_SCALE = 32_767f

    fun toShort(value: Float): Short = (value * FULL_SCALE).roundToInt().coerceIn(-32_767, 32_767).toShort()

    /** Scales the whole signal down only when its peak exceeds [ceiling]; never boosts. */
    fun toShorts(signal: FloatArray, ceiling: Float): ShortArray {
        val peak = signal.maxOfOrNull { abs(it) } ?: 0f
        val gain = if (peak > ceiling) ceiling / peak else 1f
        return ShortArray(signal.size) { toShort(signal[it] * gain) }
    }

    /** Linear fade in over [inSamples] and fade out over the last [outSamples], ending on exact zero. */
    fun edgeFade(signal: FloatArray, inSamples: Int, outSamples: Int) {
        val n = signal.size
        for (i in 0 until min(inSamples, n)) signal[i] *= i.toFloat() / inSamples
        for (k in 0 until min(outSamples, n)) signal[n - 1 - k] *= k.toFloat() / outSamples
    }
}

/** Linear ramp between 0 and 1: rises over [fadeInMs] and falls to zero over [fadeOutMs] after [requestStop]. */
internal class FadeEnvelope(sampleRate: Int, fadeInMs: Int = 120, fadeOutMs: Int = 200) {
    private val rise = 1f / (fadeInMs * sampleRate / 1000f)
    private val fall = 1f / (fadeOutMs * sampleRate / 1000f)

    @Volatile
    private var stopping = false

    @Volatile
    var value: Float = 0f
        private set

    val isSilent: Boolean get() = stopping && value <= 0f

    fun requestStop() {
        stopping = true
    }

    /** Advances one sample and returns the new gain. */
    fun next(): Float {
        value = if (stopping) max(0f, value - fall) else min(1f, value + rise)
        return value
    }
}

/**
 * Band-limited radio noise: white noise through a one-pole high pass (about 250 Hz) and a one-pole
 * low pass (about 3.8 kHz), a slow random amplitude flutter and occasional soft crackles.
 */
internal class RadioNoise(sampleRate: Int, seed: Int) {
    private val rate = sampleRate
    private val random = Random(seed)
    private val highPassAlpha = (sampleRate / (sampleRate + TWO_PI * HIGH_PASS_HZ)).toFloat()
    private val lowPassStep = (1.0 - exp(-TWO_PI * LOW_PASS_HZ / sampleRate)).toFloat()
    private val flutterStep = (1.0 - exp(-1.0 / (FLUTTER_SECONDS * sampleRate))).toFloat()
    private val crackleChance = (CRACKLES_PER_SECOND / sampleRate).toFloat()

    private var previousInput = 0f
    private var highPassed = 0f
    private var lowPassed = 0f
    private var flutter = 1f
    private var flutterTarget = 1f
    private var flutterSamplesLeft = 0
    private var crackleAge = 0
    private var crackleLength = 0
    private var crackleGain = 0f

    fun next(): Float {
        if (flutterSamplesLeft <= 0) {
            flutterTarget = 0.55f + 0.45f * random.nextFloat()
            flutterSamplesLeft = (rate * (0.4 + 1.2 * random.nextDouble())).toInt()
        }
        flutterSamplesLeft--
        flutter += (flutterTarget - flutter) * flutterStep

        val white = 2f * random.nextFloat() - 1f
        highPassed = highPassAlpha * (highPassed + white - previousInput)
        previousInput = white
        lowPassed += lowPassStep * (highPassed - lowPassed)

        return (lowPassed * flutter * NOISE_GAIN + crackle()).coerceIn(-1f, 1f)
    }

    fun fill(out: FloatArray, from: Int = 0, to: Int = out.size) {
        for (i in from until to) out[i] = next()
    }

    private fun crackle(): Float {
        if (crackleLength == 0 && random.nextFloat() < crackleChance) {
            crackleLength = (rate * (0.004 + 0.012 * random.nextDouble())).toInt().coerceAtLeast(1)
            crackleAge = 0
            crackleGain = 0.35f + 0.4f * random.nextFloat()
        }
        if (crackleLength == 0) return 0f
        val fade = 1f - crackleAge.toFloat() / crackleLength
        val value = crackleGain * fade * fade * (2f * random.nextFloat() - 1f)
        crackleAge++
        if (crackleAge >= crackleLength) crackleLength = 0
        return value
    }

    private companion object {
        const val HIGH_PASS_HZ = 250.0
        const val LOW_PASS_HZ = 3_800.0
        const val FLUTTER_SECONDS = 0.25
        const val CRACKLES_PER_SECOND = 2.0
        const val NOISE_GAIN = 1f
    }
}

/** Radio static as 16-bit mono samples, scaled by [volume] and by a fade envelope. */
internal class StaticStream(sampleRate: Int, seed: Int, initialVolume: Float) {
    private val noise = RadioNoise(sampleRate, seed)
    private val envelope = FadeEnvelope(sampleRate)

    @Volatile
    var volume: Float = initialVolume.coerceIn(0f, 1f)

    val finished: Boolean get() = envelope.isSilent

    fun requestStop() = envelope.requestStop()

    /** Fills the first [count] samples of [out]. */
    fun render(out: ShortArray, count: Int = out.size) {
        for (i in 0 until count) {
            val gain = envelope.next() * volume * LEVEL
            out[i] = Pcm.toShort(noise.next() * gain)
        }
    }

    private companion object {
        const val LEVEL = 0.6f
    }
}
