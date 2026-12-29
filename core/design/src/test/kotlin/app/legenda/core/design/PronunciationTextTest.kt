package app.legenda.core.design

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationTextTest {

    @Test
    fun cyrillicIsFoundInWordsWithOrWithoutStressMarks() {
        assertTrue(hasCyrillic("спаси\u0301бо"))
        assertTrue(hasCyrillic("Ёж"))
        assertTrue(hasCyrillic("hello мир"))
    }

    @Test
    fun textWithoutCyrillicHasNoPronunciation() {
        assertFalse(hasCyrillic(""))
        assertFalse(hasCyrillic("   "))
        assertFalse(hasCyrillic("hello, world"))
        assertFalse(hasCyrillic("\u0301"))
    }
}
