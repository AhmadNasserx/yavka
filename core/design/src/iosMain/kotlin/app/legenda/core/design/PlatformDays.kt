package app.legenda.core.design

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSinceNow

internal actual fun lastDayNames(count: Int): List<DayName> {
    val formatter = NSDateFormatter()
    formatter.locale = NSLocale.currentLocale
    return (0 until count).map { index ->
        val date = NSDate.dateWithTimeIntervalSinceNow(-86400.0 * (count - 1 - index))
        formatter.dateFormat = "EEEE"
        val full = formatter.stringFromDate(date)
        formatter.dateFormat = "EEE"
        val short = formatter.stringFromDate(date)
        DayName(full = full, letter = short.take(1).uppercase())
    }
}
