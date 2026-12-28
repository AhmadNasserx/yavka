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
