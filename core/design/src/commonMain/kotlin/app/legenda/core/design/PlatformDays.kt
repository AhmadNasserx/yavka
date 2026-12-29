package app.legenda.core.design

internal data class DayName(val full: String, val letter: String)

/** Names of the last [count] days, oldest first: the full weekday name and its one-letter label. */
internal expect fun lastDayNames(count: Int): List<DayName>
