package app.legenda.core.engine.text

object RuNumbers {
    private const val MAX = 9999
    private val UNITS = listOf("", "оди́н", "два", "три", "четы́ре", "пять", "шесть", "семь", "во́семь", "де́вять")
    private val TEENS = listOf(
        "де́сять", "оди́ннадцать", "двена́дцать", "трина́дцать", "четы́рнадцать",
        "пятна́дцать", "шестна́дцать", "семна́дцать", "восемна́дцать", "девятна́дцать",
    )
    private val TENS = listOf(
        "", "", "два́дцать", "три́дцать", "со́рок", "пятьдеся́т", "шестьдеся́т", "се́мьдесят",
        "во́семьдесят", "девяно́сто",
    )
    private val HUNDREDS = listOf(
        "", "сто", "две́сти", "три́ста", "четы́реста", "пятьсо́т", "шестьсо́т", "семьсо́т",
        "восемьсо́т", "девятьсо́т",
    )

    /** Stressed nominative cardinal for 0..9999, for example 25 -> двадцать пять. */
    fun words(n: Int): String {
        require(n in 0..MAX) { "Number out of range: $n" }
        if (n == 0) return "ноль"
        val parts = mutableListOf<String>()
        val thousands = n / 1000
        if (thousands > 0) parts += thousandsPhrase(thousands)
        val rest = n % 1000
        val hundreds = rest / 100
        val tail = rest % 100
        if (hundreds > 0) parts += HUNDREDS[hundreds]
        when {
            tail in 10..19 -> parts += TEENS[tail - 10]
            tail >= 20 -> {
                parts += TENS[tail / 10]
                if (tail % 10 > 0) parts += UNITS[tail % 10]
            }
            tail > 0 -> parts += UNITS[tail]
        }
        return parts.joinToString(" ")
    }

    private fun thousandsPhrase(thousands: Int): String = when (thousands) {
        1 -> "ты́сяча"
        2 -> "две ты́сячи"
        3 -> "три ты́сячи"
        4 -> "четы́ре ты́сячи"
        else -> "${UNITS[thousands]} ты́сяч"
    }
}
