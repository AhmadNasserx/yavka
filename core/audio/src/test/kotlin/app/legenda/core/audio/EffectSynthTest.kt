package app.legenda.core.audio

import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectSynthTest {

    private val ceiling = 0.6 * 32_767 + 1

    @Test
    fun everyEffectStaysBelowCeilingAndIsAudible() {
        for (effect in Effect.values()) {
            val pcm = EffectSynth.render(effect)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("$effect clips or is too loud: $peak", peak <= ceiling)
            assertTrue("$effect is silent", peak > 0.02 * 32_767)
        }
    }

    @Test
    fun effectsStartAndEndOnZero() {
        for (effect in Effect.values()) {
            val pcm = EffectSynth.render(effect)
            assertEquals("$effect first sample", 0, pcm.first().toInt())
            assertEquals("$effect last sample", 0, pcm.last().toInt())
        }
    }

    @Test
    fun lengthsMatchTheirDurations() {
        assertEquals(EffectSynth.samples(250), EffectSynth.render(Effect.STATIC_BURST).size)
        assertEquals(EffectSynth.samples(380), EffectSynth.render(Effect.STAMP).size)
        assertEquals(EffectSynth.samples(70), EffectSynth.render(Effect.TAP).size)
        assertTrue(EffectSynth.render(Effect.FINISH).size > EffectSynth.render(Effect.CORRECT).size)
    }

    @Test
    fun renderingIsDeterministic() {
        for (effect in Effect.values()) {
            assertArrayEquals("$effect", EffectSynth.render(effect), EffectSynth.render(effect))
        }
    }
}
