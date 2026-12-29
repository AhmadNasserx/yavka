package app.legenda.core.design

import java.time.LocalDate
import java.time.format.TextStyle as DayNameStyle
import java.util.Locale

internal actual fun lastDayNames(count: Int): List<DayName> {
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    return (0 until count).map { index ->
        val day = today.minusDays((count - 1 - index).toLong())
        DayName(
            full = day.dayOfWeek.getDisplayName(DayNameStyle.FULL, locale),
            letter = day.dayOfWeek.getDisplayName(DayNameStyle.SHORT, locale).take(1).uppercase(locale),
        )
    }
}
