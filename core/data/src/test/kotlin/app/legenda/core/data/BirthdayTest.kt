package app.legenda.core.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdayTest {

    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun birthdayIsCelebratedOnTheDayAfterTheBirthDate() {
        assertTrue(Birthday.isToday(LocalDate.of(1998, 12, 29), today))
        assertFalse(Birthday.isToday(LocalDate.of(1998, 12, 28), today))
        assertFalse(Birthday.isToday(null, today))
    }

    @Test
    fun neverTrueOnOrBeforeTheBirthDate() {
        assertFalse(Birthday.isToday(today, today))
        assertFalse(Birthday.isToday(LocalDate.of(2026, 12, 30), today))
    }

    @Test
    fun leapDayIsCelebratedOnTwentyEighthOfFebruaryInOtherYears() {
        val birth = LocalDate.of(2000, 2, 29)
        assertTrue(Birthday.isToday(birth, LocalDate.of(2001, 2, 28)))
        assertTrue(Birthday.isToday(birth, LocalDate.of(2003, 2, 28)))
        assertFalse(Birthday.isToday(birth, LocalDate.of(2001, 3, 1)))
        assertFalse(Birthday.isToday(birth, LocalDate.of(2001, 2, 27)))
    }

    @Test
    fun leapDayIsCelebratedOnTheTwentyNinthInLeapYears() {
        val birth = LocalDate.of(2000, 2, 29)
        assertTrue(Birthday.isToday(birth, LocalDate.of(2004, 2, 29)))
        assertFalse(Birthday.isToday(birth, LocalDate.of(2004, 2, 28)))
    }

    @Test
    fun leapDayBornTodayIsNotCelebrated() {
        assertFalse(Birthday.isToday(LocalDate.of(2000, 2, 29), LocalDate.of(2000, 2, 29)))
        assertFalse(Birthday.isToday(LocalDate.of(2000, 2, 29), LocalDate.of(2000, 2, 28)))
    }

    @Test
    fun ageChangesOnTheBirthday() {
        val birth = LocalDate.of(1998, 12, 29)
        assertEquals(27, Birthday.age(birth, LocalDate.of(2026, 12, 28)))
        assertEquals(28, Birthday.age(birth, LocalDate.of(2026, 12, 29)))
        assertEquals(28, Birthday.age(birth, LocalDate.of(2026, 12, 30)))
    }

    @Test
    fun leapDayAgeCountsFromTheTwentyEighth() {
        val birth = LocalDate.of(2000, 2, 29)
        assertEquals(0, Birthday.age(birth, LocalDate.of(2001, 2, 27)))
        assertEquals(1, Birthday.age(birth, LocalDate.of(2001, 2, 28)))
        assertEquals(1, Birthday.age(birth, LocalDate.of(2001, 3, 1)))
        assertEquals(3, Birthday.age(birth, LocalDate.of(2004, 2, 28)))
        assertEquals(4, Birthday.age(birth, LocalDate.of(2004, 2, 29)))
    }

    @Test
    fun ageIsNeverNegative() {
        assertEquals(0, Birthday.age(LocalDate.of(2027, 1, 1), today))
    }

    @Test
    fun completeValidDateParses() {
        assertEquals(LocalDate.of(2000, 2, 29), Birthday.parse("29", "02", "2000", today))
        assertEquals(LocalDate.of(2000, 2, 5), Birthday.parse("5", "2", "2000", today))
    }

    @Test
    fun impossibleDatesDoNotParse() {
        assertEquals(BirthdayCheck.Impossible, Birthday.check("29", "02", "2023", today))
        assertEquals(BirthdayCheck.Impossible, Birthday.check("31", "04", "1990", today))
        assertEquals(BirthdayCheck.Impossible, Birthday.check("1", "13", "1990", today))
        assertEquals(BirthdayCheck.Impossible, Birthday.check("0", "1", "1990", today))
        assertNull(Birthday.parse("31", "04", "1990", today))
    }

    @Test
    fun futureDatesAreReportedAsFuture() {
        assertEquals(BirthdayCheck.Future, Birthday.check("30", "12", "2026", today))
        assertEquals(BirthdayCheck.Future, Birthday.check("1", "1", "2027", today))
        assertNull(Birthday.parse("30", "12", "2026", today))
        assertEquals(LocalDate.of(2026, 12, 29), Birthday.parse("29", "12", "2026", today))
    }

    @Test
    fun tooOldDatesAreImpossible() {
        assertEquals(BirthdayCheck.Impossible, Birthday.check("1", "1", "1800", today))
        assertEquals(BirthdayCheck.Valid(LocalDate.of(1910, 1, 1)), Birthday.check("1", "1", "1910", today))
    }

    @Test
    fun partialDatesAreNotDatesYet() {
        assertEquals(BirthdayCheck.Empty, Birthday.check("", "", "", today))
        assertEquals(BirthdayCheck.Partial, Birthday.check("29", "", "", today))
        assertEquals(BirthdayCheck.Partial, Birthday.check("29", "12", "199", today))
        assertEquals(BirthdayCheck.Partial, Birthday.check("", "12", "1998", today))
        assertNull(Birthday.parse("29", "12", "", today))
    }

    @Test
    fun nonDigitsAreImpossible() {
        assertEquals(BirthdayCheck.Impossible, Birthday.check("2a", "12", "1998", today))
        assertEquals(BirthdayCheck.Impossible, Birthday.check("-1", "12", "1998", today))
    }

    @Test
    fun cleanNameTrimsAndCollapsesSpaces() {
        assertEquals("Anna Maria", Birthday.cleanName("  Anna   \t Maria  "))
    }

    @Test
    fun cleanNameReadsLineBreaksAsSpaces() {
        assertEquals("Anna Maria", Birthday.cleanName("Anna\nMaria"))
        assertEquals("Anna Maria", Birthday.cleanName("Anna\r\n\r\nMaria"))
    }

    @Test
    fun cleanNameDropsControlCharacters() {
        assertEquals("ABC", Birthday.cleanName("A\u0007B\u0000C"))
    }

    @Test
    fun cleanNameKeepsAtMostTwentyFourCharacters() {
        val long = "a".repeat(30)
        assertEquals("a".repeat(24), Birthday.cleanName(long))
        assertEquals("a".repeat(24), Birthday.cleanName("a".repeat(24) + " more"))
    }

    @Test
    fun cleanNameNeverSplitsASurrogatePair() {
        val emoji = "\uD83D\uDE00"
        val cleaned = Birthday.cleanName(emoji.repeat(25))
        assertEquals(24, cleaned.codePointCount(0, cleaned.length))
        assertEquals(emoji.repeat(24), cleaned)
        val mixed = Birthday.cleanName("a".repeat(23) + emoji + "b")
        assertEquals("a".repeat(23) + emoji, mixed)
    }

    @Test
    fun cleanNameOfBlankIsEmpty() {
        assertEquals("", Birthday.cleanName("   \n\t "))
    }
}
