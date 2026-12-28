package app.legenda.core.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalTest {

    private val rate = 22_050

    @Test
    fun fadeEnvelopeRisesIn120ms() {
        val envelope = FadeEnvelope(rate)
        var last = 0f
        repeat(samplesFor(60)) { last = envelope.next() }
        assertTrue("should be partway up at 60 ms, was $last", last in 0.4f..0.6f)
        repeat(samplesFor(60)) { last = envelope.next() }
        assertEquals(1f, last, 0.001f)
        assertTrue(!envelope.isSilent)
    }

    @Test
    fun fadeEnvelopeFallsToZeroIn200msAfterStop() {
        val envelope = FadeEnvelope(rate)
        repeat(samplesFor(150)) { envelope.next() }
        envelope.requestStop()
        var previous = envelope.value
        repeat(samplesFor(200) + 2) {
            val now = envelope.next()
            assertTrue("envelope must not rise after stop", now <= previous + 1e-6f)
            previous = now
        }
        assertEquals(0f, envelope.value, 0f)
        assertTrue(envelope.isSilent)
    }

    @Test
    fun radioNoiseStaysInRangeAndIsNotSilent() {
        val noise = RadioNoise(rate, seed = 3)
        val buffer = FloatArray(rate)
        noise.fill(buffer)
        assertTrue(buffer.all { it in -1f..1f })
        val meanAbs = buffer.map { abs(it) }.average()
        assertTrue("noise too quiet: $meanAbs", meanAbs > 0.05)
    }

    @Test
    fun radioNoiseHasNoDcOffset() {
        val noise = RadioNoise(rate, seed = 9)
        val buffer = FloatArray(rate * 2)
        noise.fill(buffer)
        val mean = buffer.average()
        assertTrue("dc offset $mean", abs(mean) < 0.03)
    }

    @Test
    fun radioNoiseIsDeterministicForASeed() {
        val a = FloatArray(1000).also { RadioNoise(rate, 5).fill(it) }
        val b = FloatArray(1000).also { RadioNoise(rate, 5).fill(it) }
        assertTrue(a.contentEquals(b))
    }

    @Test
    fun staticStreamRendersRequestedLengthWithoutClipping() {
        val stream = StaticStream(rate, seed = 1, initialVolume = 1f)
        val block = ShortArray(512)
        var peak = 0
        repeat(rate / 512) {
            stream.render(block)
            peak = maxOf(peak, block.maxOf { abs(it.toInt()) })
        }
        assertEquals(512, block.size)
        assertTrue("peak $peak", peak < 0.95 * 32_767)
    }

    @Test
    fun staticStreamVolumeZeroIsSilent() {
        val stream = StaticStream(rate, seed = 2, initialVolume = 0f)
        val block = ShortArray(2048)
        stream.render(block)
        assertTrue(block.all { it.toInt() == 0 })
    }

    @Test
    fun staticStreamFinishesAfterFadeOut() {
        val stream = StaticStream(rate, seed = 4, initialVolume = 0.8f)
        val block = ShortArray(512)
        repeat(samplesFor(150) / 512 + 1) { stream.render(block) }
        stream.requestStop()
        var guard = 0
        while (!stream.finished && guard++ < 100) stream.render(block)
        assertTrue("stream should finish", stream.finished)
        assertTrue(guard < 100)
    }

    @Test
    fun pcmConversionClampsAndEdgeFadesEndOnZero() {
        assertEquals(32_767.toShort(), Pcm.toShort(1.5f))
        assertEquals((-32_767).toShort(), Pcm.toShort(-2f))
        val signal = FloatArray(100) { 1f }
        Pcm.edgeFade(signal, inSamples = 10, outSamples = 10)
        assertEquals(0f, signal.first(), 0f)
        assertEquals(0f, signal.last(), 0f)
        assertEquals(1f, signal[50], 0f)
    }

    private fun samplesFor(ms: Int): Int = ms * rate / 1000
}
