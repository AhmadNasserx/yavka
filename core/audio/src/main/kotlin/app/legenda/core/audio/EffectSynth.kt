package app.legenda.core.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Synthesises every [Effect] as short mono 16-bit PCM: mallet notes, soft knocks, paper and radio noise. */
internal object EffectSynth {
    const val RATE = 44_100
    private const val CEILING = 0.6f
    private val TWO_PI = 2.0 * PI

    fun samples(ms: Int): Int = ms * RATE / 1000

    fun render(effect: Effect): ShortArray {
        val signal = when (effect) {
            Effect.TAP -> tick(frequency = 1400.0, durationMs = 70, decay = 240.0, amplitude = 0.3)
            Effect.TICK -> tick(frequency = 2300.0, durationMs = 45, decay = 480.0, amplitude = 0.22)
            Effect.CORRECT -> mix(0 to mallet(659.25, 220, 0.28), 110 to mallet(880.0, 300, 0.30))
            Effect.WRONG -> mix(0 to knock(196.0, 120, 0.32), 150 to knock(165.0, 130, 0.28))
            Effect.COMBO -> mix(
                0 to mallet(523.25, 180, 0.24),
                90 to mallet(659.25, 200, 0.26),
                180 to mallet(783.99, 260, 0.28),
            )
            Effect.STAMP -> stamp()
            Effect.FINISH -> mix(
                0 to mallet(523.25, 320, 0.24),
                130 to mallet(659.25, 320, 0.24),
                260 to mallet(783.99, 320, 0.24),
                390 to mallet(1046.5, 420, 0.24),
            )
            Effect.STATIC_BURST -> staticBurst()
        }
        Pcm.edgeFade(signal, inSamples = samples(2), outSamples = samples(15))
        return Pcm.toShorts(signal, CEILING)
    }

    private fun tick(frequency: Double, durationMs: Int, decay: Double, amplitude: Double): FloatArray =
        FloatArray(samples(durationMs)) { i ->
            val t = i.toDouble() / RATE
            (amplitude * exp(-decay * t) * sin(TWO_PI * frequency * t)).toFloat()
        }

    /** A wooden mallet note: fundamental plus a faster-dying inharmonic partial. */
    private fun mallet(frequency: Double, durationMs: Int, amplitude: Double): FloatArray =
        FloatArray(samples(durationMs)) { i ->
            val t = i.toDouble() / RATE
            val attack = min(1.0, t / 0.003)
            val body = sin(TWO_PI * frequency * t) +
                0.22 * exp(-18.0 * t) * sin(TWO_PI * frequency * 2.76 * t)
            (amplitude * attack * exp(-9.0 * t) * body).toFloat()
        }

    /** A muted, low knock with a small downward pitch settle. */
    private fun knock(frequency: Double, durationMs: Int, amplitude: Double): FloatArray {
        val out = FloatArray(samples(durationMs))
        var phase = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            val glide = frequency * (1.0 - 0.12 * min(1.0, t / 0.03))
            phase += TWO_PI * glide / RATE
            out[i] = (amplitude * exp(-34.0 * t) * (sin(phase) + 0.15 * sin(2.0 * phase))).toFloat()
        }
        return out
    }

    /** A heavy thud with a paper rustle on top. */
    private fun stamp(): FloatArray {
        val out = FloatArray(samples(380))
        val random = Random(7)
        var phase = 0.0
        var paper = 0f
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            phase += TWO_PI * (48.0 + 72.0 * exp(-20.0 * t)) / RATE
            val thud = 0.6 * exp(-16.0 * t) * sin(phase)
            paper += 0.18f * ((2f * random.nextFloat() - 1f) - paper)
            val rustle = 0.16 * paper * exp(-26.0 * t)
            out[i] = (thud + rustle).toFloat()
        }
        return out
    }

    /** 250 ms of band-limited radio noise with a quick attack and a decay. */
    private fun staticBurst(): FloatArray {
        val out = FloatArray(samples(250))
        RadioNoise(RATE, seed = 11).fill(out)
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            val attack = min(1.0, t / 0.004)
            out[i] = (0.5 * attack * exp(-5.0 * t) * out[i]).toFloat()
        }
        return out
    }

    private fun mix(vararg parts: Pair<Int, FloatArray>): FloatArray {
        val length = parts.maxOf { (ms, part) -> samples(ms) + part.size }
        val out = FloatArray(length)
        for ((ms, part) in parts) {
            val offset = samples(ms)
            for (i in part.indices) out[offset + i] += part[i]
        }
        return out
    }
}
