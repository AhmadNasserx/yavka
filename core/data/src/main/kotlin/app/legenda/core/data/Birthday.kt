package app.legenda.core.data

import java.time.DateTimeException
import java.time.LocalDate
import java.time.Year

/** What the three date fields say. Only [Valid] carries a date. */
sealed interface BirthdayCheck {
    data object Empty : BirthdayCheck
    data object Partial : BirthdayCheck
    data object Impossible : BirthdayCheck
    data object Future : BirthdayCheck
    data class Valid(val date: LocalDate) : BirthdayCheck
}

object Birthday {
    private const val MAX_AGE = 120
    private const val NAME_CHARS = 24
    private const val YEAR_DIGITS = 4

    /** True on the day the birthday is celebrated, never on or before the birth date itself. */
    fun isToday(birthday: LocalDate?, today: LocalDate): Boolean =
        birthday != null && today.isAfter(birthday) && today == celebration(birthday, today.year)

    /** Birthdays reached by [today]. A 29 February birthday counts from 28 February in other years. */
    fun age(birthday: LocalDate, today: LocalDate): Int {
        val passed = if (today.isBefore(celebration(birthday, today.year))) 1 else 0
        return (today.year - birthday.year - passed).coerceAtLeast(0)
    }

    fun check(day: String, month: String, year: String, today: LocalDate): BirthdayCheck {
        if (day.isEmpty() && month.isEmpty() && year.isEmpty()) return BirthdayCheck.Empty
        if (day.isEmpty() || month.isEmpty() || year.length != YEAR_DIGITS) return BirthdayCheck.Partial
        val d = digits(day)
        val m = digits(month)
        val y = digits(year)
        if (d == null || m == null || y == null) return BirthdayCheck.Impossible
        val date = try {
            LocalDate.of(y, m, d)
        } catch (_: DateTimeException) {
            return BirthdayCheck.Impossible
        }
        return when {
            date.isAfter(today) -> BirthdayCheck.Future
            age(date, today) > MAX_AGE -> BirthdayCheck.Impossible
            else -> BirthdayCheck.Valid(date)
        }
    }

    /** The date when [check] is [BirthdayCheck.Valid], otherwise null. */
    fun parse(day: String, month: String, year: String, today: LocalDate): LocalDate? =
        (check(day, month, year, today) as? BirthdayCheck.Valid)?.date

    /**
     * A name as the app keeps it: trimmed, inner spaces collapsed, line breaks read as spaces, control
     * characters dropped, and at most 24 characters. The cut never splits a surrogate pair.
     */
    fun cleanName(raw: String): String {
        val plain = buildString {
            raw.forEach { c ->
                when {
                    c == '\n' || c == '\r' || c == '\t' || c == '\u2028' || c == '\u2029' -> append(' ')
                    Character.getType(c) == Character.CONTROL.toInt() -> Unit
                    else -> append(c)
                }
            }
        }
        val collapsed = plain.replace(Regex("\\s+"), " ").trim()
        if (collapsed.codePointCount(0, collapsed.length) <= NAME_CHARS) return collapsed
        return collapsed.substring(0, collapsed.offsetByCodePoints(0, NAME_CHARS)).trim()
    }

    private fun celebration(birthday: LocalDate, year: Int): LocalDate =
        if (birthday.monthValue == 2 && birthday.dayOfMonth == 29 && !Year.isLeap(year.toLong())) {
            LocalDate.of(year, 2, 28)
        } else {
            LocalDate.of(year, birthday.monthValue, birthday.dayOfMonth)
        }

    private fun digits(text: String): Int? =
        text.takeIf { it.isNotEmpty() && it.all { c -> c in '0'..'9' } }?.toIntOrNull()
}
