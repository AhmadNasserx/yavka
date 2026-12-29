package app.legenda.core.data

import java.time.LocalDate
import java.time.ZoneId

/** Current time in epoch milliseconds. Tests supply their own. */
fun interface AppClock {
    fun nowMillis(): Long

    companion object {
        val System: AppClock = AppClock { java.lang.System.currentTimeMillis() }
    }
}

/** Local calendar day as an epoch day. Tests supply their own. */
fun interface AppDays {
    fun today(): Long

    companion object {
        val System: AppDays = AppDays { LocalDate.now(ZoneId.systemDefault()).toEpochDay() }
    }
}

/** The calendar day from [AppDays.today]. */
fun AppDays.localDate(): LocalDate = LocalDate.ofEpochDay(today())
