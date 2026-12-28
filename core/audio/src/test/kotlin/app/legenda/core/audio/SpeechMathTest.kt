package app.legenda.core.audio

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechMathTest {

    @Test
    fun levelMapsRmsOntoUnitRange() {
        assertEquals(0f, SpeechMath.levelFromRms(-2f), 1e-6f)
        assertEquals(1f, SpeechMath.levelFromRms(10f), 1e-6f)
        assertEquals(0.5f, SpeechMath.levelFromRms(4f), 1e-6f)
        assertEquals(0f, SpeechMath.levelFromRms(-50f), 0f)
        assertEquals(1f, SpeechMath.levelFromRms(90f), 0f)
        assertEquals(0f, SpeechMath.levelFromRms(Float.NaN), 0f)
    }

    @Test
    fun timeoutGrowsWithLengthAndShrinksWithRate() {
        assertTrue(SpeechMath.speakTimeoutMs(200, 1f) > SpeechMath.speakTimeoutMs(20, 1f))
        assertTrue(SpeechMath.speakTimeoutMs(100, 0.7f) > SpeechMath.speakTimeoutMs(100, 1.5f))
    }

    @Test
    fun timeoutStaysWithinBounds() {
        assertEquals(2_000L, SpeechMath.speakTimeoutMs(0, 3f))
        assertEquals(90_000L, SpeechMath.speakTimeoutMs(100_000, 0.25f))
    }

    @Test
    fun effectiveRateMultipliesBaseAndClamps() {
        assertEquals(0.84f, SpeechMath.effectiveRate(0.7f, 1.2f), 1e-6f)
        assertEquals(SpeechMath.MAX_RATE, SpeechMath.effectiveRate(3f, 3f), 0f)
    }

    @Test
    fun recognizerErrorsMapToPlainResults() {
        assertEquals(ListenResult.NoSpeech, ListenMapping.fromError(SpeechRecognizer.ERROR_NO_MATCH))
        assertEquals(ListenResult.NoSpeech, ListenMapping.fromError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertTrue(ListenMapping.fromError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) is ListenResult.Unavailable)
        assertTrue(ListenMapping.fromError(SpeechRecognizer.ERROR_NETWORK) is ListenResult.Unavailable)
        val unknown = ListenMapping.fromError(999)
        assertTrue(unknown is ListenResult.Unavailable && unknown.reason.contains("999"))
    }
}
