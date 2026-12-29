package app.legenda.feature.home.logic

import java.time.Instant
import java.time.ZoneId

enum class DayPart {
    MORNING, DAY, EVENING, NIGHT;

    companion object {
        fun of(hour: Int): DayPart = when (hour) {
            in 5..11 -> MORNING
            in 12..17 -> DAY
            in 18..22 -> EVENING
            else -> NIGHT
        }

        fun at(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): DayPart =
            of(Instant.ofEpochMilli(epochMillis).atZone(zone).hour)
    }
}

enum class VoiceMood { IDLE, GLAD, ALERT, ASLEEP }

/** [name] is empty when none was given. [birthday] is true on the learner's birthday. */
data class VoiceState(
    val part: DayPart,
    val activeToday: Boolean,
    val streak: Int,
    val epochDay: Long,
    val name: String = "",
    val birthday: Boolean = false,
)

data class RouteVoice(val mood: VoiceMood, val line: String) {
    companion object {
        /**
         * Voron's mood and one short line. Both depend only on the time of day, today's activity,
         * the streak, the day, the name and the birthday, so they stay put while the screen recomposes.
         * Never scolds.
         */
        fun of(state: VoiceState): RouteVoice = RouteVoice(mood(state), line(state))

        private fun mood(state: VoiceState): VoiceMood = when {
            state.birthday -> VoiceMood.GLAD
            state.activeToday -> VoiceMood.GLAD
            state.part == DayPart.NIGHT -> VoiceMood.ASLEEP
            state.part == DayPart.EVENING -> VoiceMood.ALERT
            else -> VoiceMood.IDLE
        }

        private fun line(state: VoiceState): String {
            if (state.birthday) return birthdayLine(state.name)
            val who = if (state.name.isEmpty()) "" else ", ${state.name}"
            val options = when {
                state.activeToday && state.streak >= 2 -> listOf(
                    "${state.streak} days lit. Today is covered.",
                    "Still burning. Today is covered.",
                )
                state.activeToday -> listOf("Today is covered$who. Anything more is extra.")
                state.streak == 0 -> when (state.part) {
                    DayPart.MORNING, DayPart.DAY -> listOf(
                        "The match is out. Light another one when you have a few minutes.",
                    )
                    DayPart.EVENING -> listOf("The match is out. Ten minutes tonight will light it.")
                    DayPart.NIGHT -> listOf("The match is out. The lessons will keep until morning.")
                }
                else -> when (state.part) {
                    DayPart.MORNING -> listOf("Good morning$who. A short session keeps the match lit.")
                    DayPart.DAY -> listOf("A few minutes keeps the match lit.")
                    DayPart.EVENING -> listOf("Evening$who. Ten minutes and the day is covered.")
                    DayPart.NIGHT -> listOf("It is late$who. The lessons will keep until morning.")
                }
            }
            return options[Math.floorMod(state.epochDay, options.size.toLong()).toInt()]
        }

        private fun birthdayLine(name: String): String =
            if (name.isEmpty()) {
                "Happy birthday. С днём рожде́ния."
            } else {
                "Happy birthday, $name. С днём рожде́ния."
            }
    }
}
