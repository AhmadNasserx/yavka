package app.legenda.feature.home.logic

import app.legenda.core.engine.model.Pair2

/** The onboarding screens in order. Index 0 is the intro poster; the others carry the progress strip. */
object OnboardingSteps {
    const val COUNT = 7
    const val INTRO = 0
    const val YOU = 1
    const val DECODE = 2
    const val COVER = 3
    const val PLACEMENT = 4
    const val PACE = 5
    const val REMINDER = 6
}

/** Where the learner starts. Stage 1 is open from the beginning; the others are unlocked on finish. */
enum class Placement(val stage: Int, val cipherGroupsDone: Boolean) {
    FROM_ZERO(stage = 1, cipherGroupsDone = false),
    READ_CYRILLIC(stage = 1, cipherGroupsDone = true),
    GET_BY(stage = 2, cipherGroupsDone = false),
    COMFORTABLE(stage = 3, cipherGroupsDone = false),
}

/** What finishing onboarding records in progress. [unlockStage] is null when stage 1 needs no write. */
data class PlacementWrite(val unlockStage: Int?, val cipherGroups: List<String>)

object OnboardingPlan {
    fun placementWrite(placement: Placement, cipherGroupIds: List<String>): PlacementWrite = PlacementWrite(
        unlockStage = placement.stage.takeIf { it > 1 },
        cipherGroups = if (placement.cipherGroupsDone) cipherGroupIds else emptyList(),
    )
}

/** The daily pace. [xp] is the matching AppSettings daily goal. */
enum class Pace(val minutes: Int, val xp: Int, val courseSpan: String) {
    FIVE(5, 20, "about two years"),
    TEN(10, 40, "about a year"),
    FIFTEEN(15, 70, "about eight months"),
    TWENTY_FIVE(25, 110, "about five months");

    /** The honest line for this pace, for example "10 minutes a day: the whole course in about a year." */
    fun line(): String = "$minutes minutes a day: the whole course in $courseSpan."

    /** The honest part of the line on its own, for rows that show the minutes as a numeral. */
    fun courseLine(): String = "The whole course in $courseSpan."

    companion object {
        val DEFAULT = TEN

        fun ofXp(xp: Int): Pace = entries.firstOrNull { it.xp == xp } ?: DEFAULT
    }
}

data class DecodeQuestion(val ru: String, val choices: List<String>, val answer: Int)

/** Three words the learner can already read, each with two meanings that are not the answer. */
object DecodeQuiz {
    private val PICKS = listOf(0, 5, 3)

    fun questions(decode: List<Pair2>): List<DecodeQuestion> = PICKS.mapIndexedNotNull { round, index ->
        val word = decode.getOrNull(index) ?: return@mapIndexedNotNull null
        val wrong = listOf(
            decode[(index + 1) % decode.size].en,
            decode[(index + 2) % decode.size].en,
        )
        val answer = round % 3
        DecodeQuestion(word.ru, wrong.toMutableList().apply { add(answer, word.en) }, answer)
    }
}
