package app.legenda.widget

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

internal object ReminderTiming {
    /** A reminder that was due less than this long ago, and not yet posted, still fires. */
    private const val OVERDUE_MILLIS = 3 * 60 * 60 * 1000L

    /**
     * The next moment the reminder should fire.
     *
     * A pending time that is still ahead, or overdue by less than [OVERDUE_MILLIS], is kept so that repeated
     * scheduling never pushes it further away. Otherwise the next reminder hour strictly after [nowMillis] is used.
     */
    fun nextFireMillis(nowMillis: Long, zone: ZoneId, hour: Int, pendingMillis: Long?): Long {
        if (pendingMillis != null &&
            pendingMillis > nowMillis - OVERDUE_MILLIS &&
            Instant.ofEpochMilli(pendingMillis).atZone(zone).hour == hour
        ) {
            return pendingMillis
        }
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var candidate = at(now.toLocalDate(), hour, zone)
        if (!candidate.isAfter(now)) {
            candidate = at(now.toLocalDate().plusDays(1), hour, zone)
        }
        return candidate.toInstant().toEpochMilli()
    }

    private fun at(date: LocalDate, hour: Int, zone: ZoneId): ZonedDateTime =
        ZonedDateTime.of(date, LocalTime.of(hour, 0), zone)
}

internal sealed interface ReminderMessage {
    data class Due(val count: Int) : ReminderMessage

    data class Line(val index: Int) : ReminderMessage

    /** [name] is empty when the learner gave none. [lessonWaits] is false for someone already active today. */
    data class Birthday(val name: String, val lessonWaits: Boolean) : ReminderMessage
}

internal object ReminderCopy {
    const val DUE_THRESHOLD = 5

    /**
     * A birthday takes the reminder first, even over due words and even for someone already active.
     * Due words take over at [DUE_THRESHOLD]; otherwise a line is picked by day so the copy varies.
     */
    fun choose(
        dueCount: Int,
        epochDay: Long,
        lineCount: Int,
        birthday: Boolean = false,
        name: String = "",
        active: Boolean = false,
    ): ReminderMessage = when {
        birthday -> ReminderMessage.Birthday(name = name, lessonWaits = !active)
        dueCount >= DUE_THRESHOLD -> ReminderMessage.Due(dueCount)
        else -> ReminderMessage.Line(Math.floorMod(epochDay, lineCount.toLong()).toInt())
    }
}
