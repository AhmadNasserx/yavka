package app.legenda.feature.games

import org.junit.Assert.assertEquals
import org.junit.Test

class GroupLettersTest {

    @Test
    fun fiveOrFewerLettersStayOnOneLine() {
        assertEquals(listOf("А Б В Г Д"), letterLines(listOf("А", "Б", "В", "Г", "Д")))
        assertEquals(listOf("А Б"), letterLines(listOf("А", "Б")))
    }

    @Test
    fun sixLettersSplitEvenly() {
        assertEquals(listOf("А Б В", "Г Д Е"), letterLines(listOf("А", "Б", "В", "Г", "Д", "Е")))
    }

    @Test
    fun sevenLettersSplitFourAndThree() {
        assertEquals(
            listOf("В Е Н Р", "С У Х"),
            letterLines(listOf("В", "Е", "Н", "Р", "С", "У", "Х")),
        )
    }

    @Test
    fun nineLettersSplitFiveAndFour() {
        assertEquals(
            listOf("А Б В Г Д", "Е Ж З И"),
            letterLines(listOf("А", "Б", "В", "Г", "Д", "Е", "Ж", "З", "И")),
        )
    }
}
