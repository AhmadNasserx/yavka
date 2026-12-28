package app.legenda.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceChooserTest {

    private fun voice(name: String, language: String = "ru", network: Boolean = false, features: Set<String> = emptySet()) =
        VoiceInfo(name, language, network, features)

    @Test
    fun keepsOnlyOfflineInstalledRussianVoicesSortedByName() {
        val voices = listOf(
            voice("ru-z"),
            voice("en-us", language = "en"),
            voice("ru-network", network = true),
            voice("ru-missing", features = setOf(VoiceChooser.NOT_INSTALLED)),
            voice("ru-b"),
            voice("ru-a"),
        )
        val chosen = VoiceChooser.russianOffline(voices) { it }
        assertEquals(listOf("ru-a", "ru-b", "ru-z"), chosen.map { it.name })
    }

    @Test
    fun pickWrapsIndexInBothDirections() {
        val list = listOf("a", "b", "c")
        assertEquals("a", VoiceChooser.pick(list, 0))
        assertEquals("c", VoiceChooser.pick(list, 2))
        assertEquals("a", VoiceChooser.pick(list, 3))
        assertEquals("c", VoiceChooser.pick(list, -1))
        assertNull(VoiceChooser.pick(emptyList<String>(), 0))
    }

    @Test
    fun singleVoiceGetsSlightlyDifferentPitchPerSpeaker() {
        assertEquals(0.92f, VoiceChooser.pitch(voiceCount = 1, index = 0), 0f)
        assertEquals(1.0f, VoiceChooser.pitch(voiceCount = 1, index = 1), 0f)
        assertEquals(1.08f, VoiceChooser.pitch(voiceCount = 1, index = 2), 0f)
        assertEquals(1.0f, VoiceChooser.pitch(voiceCount = 3, index = 0), 0f)
    }
}
