package app.legenda.feature.home.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class RouteVoiceTest {
    private fun state(part: DayPart, active: Boolean, streak: Int = 0, day: Long = 100) =
        VoiceState(part = part, activeToday = active, streak = streak, epochDay = day)

    @Test
    fun moodFollowsActivityFirstThenTime() {
        assertEquals(VoiceMood.GLAD, RouteVoice.of(state(DayPart.NIGHT, active = true)).mood)
        assertEquals(VoiceMood.ASLEEP, RouteVoice.of(state(DayPart.NIGHT, active = false)).mood)
        assertEquals(VoiceMood.ALERT, RouteVoice.of(state(DayPart.EVENING, active = false)).mood)
        assertEquals(VoiceMood.IDLE, RouteVoice.of(state(DayPart.DAY, active = false)).mood)
    }

    @Test
    fun lineIsStableForTheSameDay() {
        val a = RouteVoice.of(state(DayPart.DAY, active = false, streak = 3, day = 77))
        val b = RouteVoice.of(state(DayPart.DAY, active = false, streak = 3, day = 77))
        assertEquals(a, b)
    }

    @Test
    fun lineNeverScoldsOrShouts() {
        for (day in 0L..30L) {
            for (part in DayPart.entries) {
                for (active in listOf(true, false)) {
                    for (streak in listOf(0, 1, 5)) {
                        val line = RouteVoice.of(state(part, active, streak, day)).line
                        assertFalse(line, line.contains('!'))
                        assertTrue(line.isNotBlank())
                    }
                }
            }
        }
    }

    @Test
    fun lostStreakSaysTheMatchWentOut() {
        val line = RouteVoice.of(state(DayPart.MORNING, active = false, streak = 0)).line
        assertTrue(line.startsWith("The match is out."))
    }

    @Test
    fun nameIsUsedInTheGreetingLines() {
        val named = { part: DayPart, active: Boolean, streak: Int -> VoiceState(part, active, streak, 100, name = "Anna") }
        assertEquals("Good morning, Anna. A short session keeps the match lit.", RouteVoice.of(named(DayPart.MORNING, false, 3)).line)
        assertEquals("Evening, Anna. Ten minutes and the day is covered.", RouteVoice.of(named(DayPart.EVENING, false, 3)).line)
        assertEquals("It is late, Anna. The lessons will keep until morning.", RouteVoice.of(named(DayPart.NIGHT, false, 3)).line)
        assertEquals("Today is covered, Anna. Anything more is extra.", RouteVoice.of(named(DayPart.DAY, true, 1)).line)
    }

    @Test
    fun noNameKeepsTheLinesAsTheyWere() {
        assertEquals("Good morning. A short session keeps the match lit.", RouteVoice.of(state(DayPart.MORNING, false, 3)).line)
        assertEquals("Today is covered. Anything more is extra.", RouteVoice.of(state(DayPart.DAY, true, 1)).line)
    }

    @Test
    fun nameDoesNotChangeTheLinesWithoutAGreeting() {
        val named = VoiceState(DayPart.DAY, activeToday = false, streak = 3, epochDay = 100, name = "Anna")
        assertEquals("A few minutes keeps the match lit.", RouteVoice.of(named).line)
        val lost = VoiceState(DayPart.NIGHT, activeToday = false, streak = 0, epochDay = 100, name = "Anna")
        assertEquals("The match is out. The lessons will keep until morning.", RouteVoice.of(lost).line)
    }

    @Test
    fun birthdayOverridesNightAndActivity() {
        val night = VoiceState(DayPart.NIGHT, activeToday = false, streak = 0, epochDay = 100, name = "Anna", birthday = true)
        assertEquals(RouteVoice(VoiceMood.GLAD, "Happy birthday, Anna. С днём рожде́ния."), RouteVoice.of(night))
        val active = VoiceState(DayPart.DAY, activeToday = true, streak = 5, epochDay = 100, birthday = true)
        assertEquals(RouteVoice(VoiceMood.GLAD, "Happy birthday. С днём рожде́ния."), RouteVoice.of(active))
    }

    @Test
    fun birthdayLineDoesNotChangeWithTheDay() {
        val lines = (0L..5L).map { day ->
            RouteVoice.of(VoiceState(DayPart.EVENING, false, 2, day, name = "Anna", birthday = true)).line
        }
        assertEquals(1, lines.toSet().size)
    }

    @Test
    fun dayPartFromClockHour() {
        assertEquals(DayPart.MORNING, DayPart.of(5))
        assertEquals(DayPart.DAY, DayPart.of(12))
        assertEquals(DayPart.EVENING, DayPart.of(22))
        assertEquals(DayPart.NIGHT, DayPart.of(23))
        assertEquals(DayPart.NIGHT, DayPart.of(4))
        val utc = ZoneId.of("UTC")
        assertEquals(DayPart.EVENING, DayPart.at(Instant.parse("2026-01-01T19:30:00Z").toEpochMilli(), utc))
    }
}
