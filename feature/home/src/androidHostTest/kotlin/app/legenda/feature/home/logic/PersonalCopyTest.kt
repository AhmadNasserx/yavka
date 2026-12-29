package app.legenda.feature.home.logic

import app.legenda.core.data.BirthdayCheck
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalCopyTest {

    private val today = LocalDate.of(2026, 12, 28)

    @Test
    fun birthdayLineGivesTheDateAndTheAge() {
        assertEquals("29 December. You are 27.", PersonalCopy.birthdayLine(LocalDate.of(1998, 12, 29), today))
    }

    @Test
    fun birthdayLineAddsTheWishOnTheDay() {
        val onTheDay = LocalDate.of(2026, 12, 29)
        assertEquals(
            "29 December. You are 28. Happy birthday.",
            PersonalCopy.birthdayLine(LocalDate.of(1998, 12, 29), onTheDay),
        )
    }

    @Test
    fun coverLineUsesTheName() {
        assertEquals(
            "Good to meet you, Anna. Now choose the cover you will answer to. Shuffle until one fits.",
            PersonalCopy.coverLine("Anna"),
        )
    }

    @Test
    fun knownAsNamesTheLearner() {
        assertEquals("Known to Voron as Anna.", PersonalCopy.knownAs("Anna"))
    }

    @Test
    fun onlyPartialImpossibleAndFutureBlockContinue() {
        assertTrue(PersonalCopy.blocksContinue(BirthdayCheck.Partial))
        assertTrue(PersonalCopy.blocksContinue(BirthdayCheck.Impossible))
        assertTrue(PersonalCopy.blocksContinue(BirthdayCheck.Future))
        assertFalse(PersonalCopy.blocksContinue(BirthdayCheck.Empty))
        assertFalse(PersonalCopy.blocksContinue(BirthdayCheck.Valid(today)))
    }

    @Test
    fun problemsSayWhatIsWrongInPlainWords() {
        assertEquals("That day has not come yet.", PersonalCopy.problem(BirthdayCheck.Future))
        assertEquals("That date does not exist.", PersonalCopy.problem(BirthdayCheck.Impossible))
        assertNull(PersonalCopy.problem(BirthdayCheck.Partial))
        assertNull(PersonalCopy.problem(BirthdayCheck.Empty))
        assertNull(PersonalCopy.problem(BirthdayCheck.Valid(today)))
    }

    @Test
    fun noLineHasAnExclamationMark() {
        val lines = listOf(
            PersonalCopy.birthdayLine(LocalDate.of(1998, 12, 29), LocalDate.of(2026, 12, 29)),
            PersonalCopy.coverLine("Anna"),
            PersonalCopy.knownAs("Anna"),
            PersonalCopy.NOT_YET,
            PersonalCopy.NOT_REAL,
        )
        assertTrue(lines.none { it.contains('!') })
    }
}
