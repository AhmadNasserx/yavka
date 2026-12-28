package app.legenda.core.engine.progress

import kotlin.math.max
import kotlin.math.min

object Streaks {
    private const val MAX_SAFE_HOUSES = 2
    private const val MILESTONE_DAYS = 7

    /**
     * Records activity today. Missed days are settled first (see [current]), so applying this to a
     * state that [current] already settled gives the same result as applying it to the stored state.
     */
    fun onActivity(s: StreakState, today: Long): StreakState {
        val last = s.lastDay
        if (last != null && last >= today) return s
        val settled = settle(s, today)
        if (settled.lastDay != today - 1) {
            return settled.copy(count = 1, best = max(s.best, 1), lastDay = today, coveredDays = emptySet())
        }
        val count = settled.count + 1
        return settled.copy(
            count = count,
            best = max(settled.best, count),
            lastDay = today,
            safeHouses = grant(settled.safeHouses, milestones(settled.count, count)),
            coveredDays = settled.coveredDays.keepFrom(today - count + 1),
        )
    }

    /** The streak as of [today] without activity. Only days before today are settled; today may still be open. */
    fun current(s: StreakState, today: Long): StreakState = settle(s, today)

    private fun settle(s: StreakState, today: Long): StreakState {
        val last = s.lastDay ?: return s
        if (last >= today - 1) return s
        val missed = (today - last - 1).toInt()
        if (s.safeHouses < missed) return s.copy(count = 0, coveredDays = emptySet())
        val count = s.count + missed
        return StreakState(
            count = count,
            best = max(s.best, count),
            lastDay = today - 1,
            safeHouses = grant(s.safeHouses - missed, milestones(s.count, count)),
            coveredDays = (s.coveredDays + (last + 1 until today)).keepFrom(today - count),
        )
    }

    private fun milestones(from: Int, to: Int): Int = to / MILESTONE_DAYS - from / MILESTONE_DAYS

    private fun grant(houses: Int, earned: Int): Int = min(MAX_SAFE_HOUSES, houses + earned)

    private fun Set<Long>.keepFrom(firstDay: Long): Set<Long> = filter { it >= firstDay }.toSet()
}
