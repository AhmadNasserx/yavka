package app.legenda.core.engine.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RuNumbersTest {

    @Test
    fun smallNumbers() {
        assertEquals("ноль", RuNumbers.words(0))
        assertEquals("оди\u0301н", RuNumbers.words(1))
        assertEquals("два", RuNumbers.words(2))
        assertEquals("три", RuNumbers.words(3))
        assertEquals("четы\u0301ре", RuNumbers.words(4))
        assertEquals("пять", RuNumbers.words(5))
        assertEquals("во\u0301семь", RuNumbers.words(8))
        assertEquals("де\u0301вять", RuNumbers.words(9))
    }

    @Test
    fun teensAndTens() {
        assertEquals("де\u0301сять", RuNumbers.words(10))
        assertEquals("оди\u0301ннадцать", RuNumbers.words(11))
        assertEquals("четы\u0301рнадцать", RuNumbers.words(14))
        assertEquals("девятна\u0301дцать", RuNumbers.words(19))
        assertEquals("два\u0301дцать пять", RuNumbers.words(25))
        assertEquals("со\u0301рок", RuNumbers.words(40))
        assertEquals("пятьдеся\u0301т", RuNumbers.words(50))
        assertEquals("се\u0301мьдесят", RuNumbers.words(70))
        assertEquals("во\u0301семьдесят", RuNumbers.words(80))
        assertEquals("девяно\u0301сто", RuNumbers.words(90))
        assertEquals("девяно\u0301сто де\u0301вять", RuNumbers.words(99))
    }

    @Test
    fun hundreds() {
        assertEquals("сто", RuNumbers.words(100))
        assertEquals("две\u0301сти", RuNumbers.words(200))
        assertEquals("три\u0301ста", RuNumbers.words(300))
        assertEquals("четы\u0301реста", RuNumbers.words(400))
        assertEquals("пятьсо\u0301т", RuNumbers.words(500))
        assertEquals("восемьсо\u0301т", RuNumbers.words(800))
        assertEquals("сто два\u0301дцать три", RuNumbers.words(123))
    }

    @Test
    fun thousandsAreFeminine() {
        assertEquals("ты\u0301сяча", RuNumbers.words(1000))
        assertEquals("ты\u0301сяча две\u0301сти три\u0301дцать четы\u0301ре", RuNumbers.words(1234))
        assertEquals("две ты\u0301сячи", RuNumbers.words(2000))
        assertEquals("три ты\u0301сячи", RuNumbers.words(3000))
        assertEquals("четы\u0301ре ты\u0301сячи", RuNumbers.words(4000))
        assertEquals("пять ты\u0301сяч", RuNumbers.words(5000))
        assertEquals("де\u0301вять ты\u0301сяч девятьсо\u0301т девяно\u0301сто де\u0301вять", RuNumbers.words(9999))
    }

    @Test
    fun outOfRangeIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { RuNumbers.words(-1) }
        assertThrows(IllegalArgumentException::class.java) { RuNumbers.words(10000) }
    }

    @Test
    fun everyNumberIsStressedOncePerMultiVowelWord() {
        val vowels = "аеиоуыэюя"
        for (n in 0..9999) {
            val text = RuNumbers.words(n)
            assertTrue("blank for $n", text.isNotBlank())
            assertEquals("spacing for $n", text.trim(), text)
            assertFalse("double space for $n", text.contains("  "))
            for (word in text.split(' ')) {
                val vowelCount = word.count { it in vowels || it == 'ё' }
                val stressCount = word.count { it == '\u0301' }
                val expected = when {
                    word.contains('ё') -> 0
                    vowelCount >= 2 -> 1
                    else -> 0
                }
                assertEquals("stress in '$word' for $n", expected, stressCount)
            }
        }
    }
}
