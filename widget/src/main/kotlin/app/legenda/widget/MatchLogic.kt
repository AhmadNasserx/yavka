package app.legenda.widget

internal enum class VoronMood { ASLEEP, GLAD, ALERT, IDLE }

internal enum class MatchLine { DONE, FEW_MINUTES, EVENING }

internal object MatchLogic {
    private const val EVENING_HOUR = 18
    private const val NIGHT_START_HOUR = 23
    private const val NIGHT_END_HOUR = 6

    fun mood(hour: Int, activeToday: Boolean, streak: Int): VoronMood = when {
        activeToday -> VoronMood.GLAD
        hour >= NIGHT_START_HOUR || hour < NIGHT_END_HOUR -> VoronMood.ASLEEP
        hour >= EVENING_HOUR && streak > 0 -> VoronMood.ALERT
        else -> VoronMood.IDLE
    }

    fun line(hour: Int, activeToday: Boolean): MatchLine = when {
        activeToday -> MatchLine.DONE
        hour >= EVENING_HOUR -> MatchLine.EVENING
        else -> MatchLine.FEW_MINUTES
    }
}
