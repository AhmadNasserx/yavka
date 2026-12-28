package app.legenda.feature.home.logic

import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState
import app.legenda.core.engine.text.Ru
import java.time.Instant
import java.time.ZoneId

enum class ArchiveFilter { ALL, FADING, SOLID, DIFFICULT }

object ArchiveRules {
    private const val DAYS_NEW = 2.0
    private const val DAYS_FORMING = 7.0
    private const val DAYS_SOLID = 21.0
    private const val DIFFICULT_LAPSES = 2
    private const val DIFFICULT_LEVEL = 7.0
    const val STRENGTH_STEPS = 4

    /** Strength 1 to 4 from the stability in days: new, forming, solid, mature. */
    fun strength(state: MemoryState): Int = when {
        state.stability < DAYS_NEW -> 1
        state.stability < DAYS_FORMING -> 2
        state.stability < DAYS_SOLID -> 3
        else -> 4
    }

    fun strengthName(level: Int): String = when (level) {
        1 -> "new"
        2 -> "forming"
        3 -> "solid"
        else -> "mature"
    }

    fun matches(filter: ArchiveFilter, state: MemoryState, nowMillis: Long): Boolean = when (filter) {
        ArchiveFilter.ALL -> true
        ArchiveFilter.FADING -> state.due <= nowMillis
        ArchiveFilter.SOLID -> strength(state) >= 3
        ArchiveFilter.DIFFICULT -> state.lapses >= DIFFICULT_LAPSES || state.difficulty >= DIFFICULT_LEVEL
    }

    /** Matches Russian without stress and with е for ё, and English in any case. */
    fun matchesQuery(query: String, word: Word): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        val russian = Ru.normalize(trimmed)
        if (russian.isNotEmpty() && Ru.normalize(word.ru).contains(russian)) return true
        return word.en.lowercase().contains(trimmed.lowercase())
    }

    /** Whole days from [nowMillis] to the due time, counted on the calendar of [zone]. */
    fun dayDelta(dueMillis: Long, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val due = Instant.ofEpochMilli(dueMillis).atZone(zone).toLocalDate().toEpochDay()
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toEpochDay()
        return due - now
    }

    /** The next review in plain words: today, tomorrow, in 5 days, in about 3 weeks. */
    fun nextReviewPhrase(deltaDays: Long): String = when {
        deltaDays <= 0 -> "today"
        deltaDays == 1L -> "tomorrow"
        deltaDays < 14 -> "in $deltaDays days"
        deltaDays < 60 -> "in about ${roundedDiv(deltaDays, 7)} weeks"
        else -> "in about ${roundedDiv(deltaDays, 30)} months"
    }

    private fun roundedDiv(value: Long, by: Long): Long = (value + by / 2) / by
}
