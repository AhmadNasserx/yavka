package app.legenda.widget

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderLogicTest {

    private val utc = ZoneId.of("UTC")
    private val london = ZoneId.of("Europe/London")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int, zone: ZoneId): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun firesLaterTheSameDayBeforeTheHour() {
        val now = millis(2026, 3, 10, 8, 0, utc)
        assertEquals(millis(2026, 3, 10, 19, 0, utc), ReminderTiming.nextFireMillis(now, utc, 19, null))
    }

    @Test
    fun firesTomorrowAfterTheHour() {
        val now = millis(2026, 3, 10, 19, 30, utc)
        assertEquals(millis(2026, 3, 11, 19, 0, utc), ReminderTiming.nextFireMillis(now, utc, 19, null))
    }

    @Test
    fun exactlyAtTheHourMovesToTomorrow() {
        val now = millis(2026, 3, 10, 19, 0, utc)
        assertEquals(millis(2026, 3, 11, 19, 0, utc), ReminderTiming.nextFireMillis(now, utc, 19, null))
    }

    @Test
    fun keepsAPendingTimeThatIsStillAhead() {
        val pending = millis(2026, 3, 10, 19, 0, utc)
        val now = millis(2026, 3, 10, 10, 0, utc)
        assertEquals(pending, ReminderTiming.nextFireMillis(now, utc, 19, pending))
    }

    @Test
    fun keepsAPendingTimeThatIsOverdueByAShortWhile() {
        val pending = millis(2026, 3, 10, 19, 0, utc)
        val now = millis(2026, 3, 10, 20, 0, utc)
        assertEquals(pending, ReminderTiming.nextFireMillis(now, utc, 19, pending))
    }

    @Test
    fun dropsAPendingTimeThatIsOverdueForLong() {
        val pending = millis(2026, 3, 10, 19, 0, utc)
        val now = millis(2026, 3, 10, 23, 30, utc)
        assertEquals(millis(2026, 3, 11, 19, 0, utc), ReminderTiming.nextFireMillis(now, utc, 19, pending))
    }

    @Test
    fun recomputesWhenTheHourChanged() {
        val pending = millis(2026, 3, 10, 19, 0, utc)
        val now = millis(2026, 3, 10, 10, 0, utc)
        assertEquals(millis(2026, 3, 10, 21, 0, utc), ReminderTiming.nextFireMillis(now, utc, 21, pending))
    }

    @Test
    fun repeatedSchedulingDoesNotMoveThePendingTime() {
        val first = ReminderTiming.nextFireMillis(millis(2026, 3, 10, 8, 0, utc), utc, 19, null)
        val second = ReminderTiming.nextFireMillis(millis(2026, 3, 10, 12, 0, utc), utc, 19, first)
        val third = ReminderTiming.nextFireMillis(millis(2026, 3, 10, 18, 59, utc), utc, 19, second)
        assertEquals(first, second)
        assertEquals(first, third)
    }

    @Test
    fun keepsTheLocalHourAcrossTheSpringClockChange() {
        val now = millis(2026, 3, 28, 20, 0, london)
        val next = ReminderTiming.nextFireMillis(now, london, 19, null)
        assertEquals(millis(2026, 3, 29, 19, 0, london), next)
        val elapsedHours = (next - now) / 3_600_000L
        assertEquals(22L, elapsedHours)
    }

    @Test
    fun dueWordsTakeOverFromFiveWords() {
        assertEquals(ReminderMessage.Due(5), ReminderCopy.choose(dueCount = 5, epochDay = 1, lineCount = 6))
        assertEquals(ReminderMessage.Due(14), ReminderCopy.choose(dueCount = 14, epochDay = 1, lineCount = 6))
    }

    @Test
    fun fewerDueWordsKeepALine() {
        assertEquals(ReminderMessage.Line(1), ReminderCopy.choose(dueCount = 4, epochDay = 1, lineCount = 6))
    }

    @Test
    fun linesVaryByDayAndStayInRange() {
        val indexes = (0L..11L).map { day ->
            (ReminderCopy.choose(dueCount = 0, epochDay = day, lineCount = 6) as ReminderMessage.Line).index
        }
        assertTrue(indexes.all { it in 0..5 })
        assertEquals(indexes.take(6), indexes.drop(6))
        assertEquals(6, indexes.take(6).toSet().size)
    }

    @Test
    fun negativeDaysStayInRange() {
        val line = ReminderCopy.choose(dueCount = 0, epochDay = -1, lineCount = 6) as ReminderMessage.Line
        assertEquals(5, line.index)
    }

    @Test
    fun birthdayTakesTheReminderOverDueWords() {
        val message = ReminderCopy.choose(dueCount = 9, epochDay = 1, lineCount = 6, birthday = true, name = "Anna")
        assertEquals(ReminderMessage.Birthday(name = "Anna", lessonWaits = true), message)
    }

    @Test
    fun activeUserOnTheBirthdayIsStillReminded() {
        val message = ReminderCopy.choose(
            dueCount = 0,
            epochDay = 1,
            lineCount = 6,
            birthday = true,
            name = "Anna",
            active = true,
        )
        assertEquals(ReminderMessage.Birthday(name = "Anna", lessonWaits = false), message)
    }

    @Test
    fun birthdayWithoutANameHasNoName() {
        val message = ReminderCopy.choose(dueCount = 0, epochDay = 1, lineCount = 6, birthday = true)
        assertEquals(ReminderMessage.Birthday(name = "", lessonWaits = true), message)
    }

    @Test
    fun activityDoesNotChangeTheOrdinaryChoice() {
        val message = ReminderCopy.choose(dueCount = 0, epochDay = 1, lineCount = 6, name = "Anna", active = true)
        assertEquals(ReminderMessage.Line(1), message)
    }
}
