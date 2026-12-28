package app.legenda.feature.home.logic

/** Where the learner starts: the stage that opens and whether the cipher counts as done. */
data class StartLevel(val label: String, val detail: String, val stage: Int, val cipherDone: Boolean)

/** A daily pace with its XP goal and an honest line about what it means. */
data class Pace(val minutes: Int, val xp: Int, val line: String)

object OnboardingPlan {
    const val STEPS = 6

    val levels = listOf(
        StartLevel("From zero", "Start with the alphabet.", stage = 1, cipherDone = false),
        StartLevel("I can read Cyrillic", "Skip the cipher, start at stage 1.", stage = 1, cipherDone = true),
        StartLevel("I get by", "Open stage 2. A stage exam can open more.", stage = 2, cipherDone = true),
        StartLevel("I am comfortable", "Open stage 3. A stage exam can open more.", stage = 3, cipherDone = true),
    )

    val paces = listOf(
        Pace(5, 20, "5 minutes a day: the whole course in about two years."),
        Pace(10, 40, "10 minutes a day: the whole course in about a year."),
        Pace(15, 70, "15 minutes a day: the whole course in about eight months."),
        Pace(25, 110, "25 minutes a day: the whole course in about five months."),
    )

    /** Every stage up to [stage] is unlocked; the store keeps the highest. */
    fun unlockedStage(level: StartLevel): Int = level.stage

    /** Done goes to the cipher only for a learner from zero. */
    fun startsWithCipher(level: StartLevel): Boolean = !level.cipherDone

    fun hourLabel(hour: Int): String = "%02d:00".format(hour.coerceIn(0, 23))
}
