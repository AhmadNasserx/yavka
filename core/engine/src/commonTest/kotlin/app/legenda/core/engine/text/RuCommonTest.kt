package app.legenda.core.engine.text

import kotlin.test.Test
import kotlin.test.assertEquals

class RuCommonTest {

    @Test
    fun latinTransliteratesWordsAndIgnoresStress() {
        assertEquals("Alexei", Ru.latin("Алексей"))
        assertEquals("Alexei", Ru.latin("Алексе\u0301й"))
        assertEquals("Ivan Petrov", Ru.latin("Иван Петров"))
    }

    @Test
    fun normalizeRemovesStressLowercasesAndMapsYo() {
        assertEquals("привет", Ru.normalize("Приве\u0301т"))
        assertEquals("елка еж", Ru.normalize("Ёлка, ёж!"))
    }

    @Test
    fun normalizeDropsPunctuationAndExtraSpaces() {
        assertEquals("да нет", Ru.normalize("  Да ,,   нет.  "))
    }

    @Test
    fun tokensDropPunctuationAndKeepStress() {
        assertEquals(listOf("Приве\u0301т", "как", "дела\u0301"), Ru.tokens("Приве\u0301т, как дела\u0301?"))
    }

    @Test
    fun stripRemovesStressMarks() {
        assertEquals("привет", Ru.strip("приве\u0301т"))
    }

    @Test
    fun answerCheckerAcceptsExactAnswerIgnoringStressCaseAndPunctuation() {
        assertEquals(Verdict.EXACT, AnswerChecker.check("Привет!", "приве\u0301т."))
    }

    @Test
    fun answerCheckerRejectsWrongWord() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("кот", "машина"))
    }
}
