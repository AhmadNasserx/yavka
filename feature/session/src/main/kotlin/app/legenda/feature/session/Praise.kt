package app.legenda.feature.session

import kotlin.random.Random

/** A short Russian praise with its translation. */
internal data class Praise(val ru: String, val en: String)

internal object Praises {
    val all: List<Praise> = listOf(
        Praise("То́чно.", "Exactly."),
        Praise("Пра́вильно.", "Correct."),
        Praise("Хорошо́.", "Good."),
        Praise("Отли́чно.", "Excellent."),
        Praise("Да, и́менно.", "Yes, that is it."),
        Praise("Ве́рно.", "Right."),
        Praise("Чи́сто.", "Clean."),
        Praise("Зо́рко.", "Sharp eyes."),
        Praise("Так и есть.", "Just so."),
    )

    /** A praise index other than [avoid], so the same line never comes twice in a row. */
    fun pick(random: Random, avoid: Int?): Int {
        val candidates = all.indices.filter { it != avoid }
        return candidates[random.nextInt(candidates.size)]
    }
}
