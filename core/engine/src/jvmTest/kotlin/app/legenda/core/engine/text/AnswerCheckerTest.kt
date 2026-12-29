package app.legenda.core.engine.text

import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerCheckerTest {

    @Test
    fun exactIgnoresStressCaseYoAndPunctuation() {
        assertEquals(Verdict.EXACT, AnswerChecker.check("привет", "приве\u0301т"))
        assertEquals(Verdict.EXACT, AnswerChecker.check("Привет!", "приве\u0301т."))
        assertEquals(Verdict.EXACT, AnswerChecker.check("елка", "ёлка"))
        assertEquals(Verdict.EXACT, AnswerChecker.check("  как   дела ", "Как дела?"))
    }

    @Test
    fun blankAnswerIsNeverATypo() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("", "библиотека"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("   ", "библиотека"))
    }

    @Test
    fun oneSubstitutionInLongWordIsTypo() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("мошина", "машина"))
    }

    @Test
    fun oneDeletionInLongWordIsTypo() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("машна", "машина"))
    }

    @Test
    fun oneInsertionInLongWordIsTypo() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("маушина", "машина"))
    }

    @Test
    fun adjacentTranspositionIsTypo() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("сетсра", "сестра"))
    }

    @Test
    fun typoInOneWordOfPhraseIsTypo() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("красивая мошина", "красивая машина"))
    }

    @Test
    fun typoAtStartOfWordIsTypo() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("толов", "столов"))
    }

    @Test
    fun inflectionSlipInLastTwoLettersIsWrong() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("книгу", "книга"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("столе", "столы"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("двери", "дверь"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("книгаа", "книга"))
    }

    @Test
    fun transpositionInLastTwoLettersIsWrong() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("столво", "столов"))
    }

    @Test
    fun typoInShortWordIsWrong() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("дон", "дом"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("кит", "кот"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("кни", "книг"))
    }

    @Test
    fun twoEditsAreWrong() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("мошино", "машина"))
    }

    @Test
    fun wordCountMustMatch() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("мама мыла", "мама"))
        assertEquals(Verdict.WRONG, AnswerChecker.check("мама", "мама мыла"))
    }

    @Test
    fun twoMistypedWordsAreWrong() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("красевая мошина", "красивая машина"))
    }

    @Test
    fun differentWordIsWrong() {
        assertEquals(Verdict.WRONG, AnswerChecker.check("библиотека", "школа"))
    }
}
