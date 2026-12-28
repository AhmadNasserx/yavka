package app.legenda.feature.session.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.Grade

/** How one answer went. SKIPPED is a speaking item passed over; it neither scores nor costs. */
enum class Outcome { RIGHT, CLOSE, WRONG, SKIPPED }

data class Answered(val exercise: Exercise, val outcome: Outcome, val fast: Boolean, val combo: Int, val comboMilestone: Boolean)

/**
 * One session's run through its exercises. Wrong items come back later in the same session until they are
 * answered right once (at most [MAX_RETURNS] times each). Only the first answer to an item counts towards
 * the score; teach cards are not scored. Pure, so the view model and the tests drive it the same way.
 */
class SessionRun(exercises: List<Exercise>) {
    private val queue = exercises.toMutableList()
    private val firstTry = LinkedHashMap<String, Outcome>()
    private val returns = HashMap<String, Int>()
    private val grades = LinkedHashMap<String, Grade>()

    var cursor: Int = 0
        private set
    var combo: Int = 0
        private set
    var bestCombo: Int = 0
        private set
    var fastAnswers: Int = 0
        private set
    var spoken: Int = 0
        private set
    var listened: Int = 0
        private set

    val current: Exercise? get() = queue.getOrNull(cursor)
    val size: Int get() = queue.size
    val done: Boolean get() = cursor >= queue.size

    /** Answers given so far, for the close confirmation: past three, leaving asks first. */
    val answeredCount: Int get() = firstTry.size

    /** Progress through the queue, which grows when wrong items come back. */
    val progress: Float get() = if (queue.isEmpty()) 1f else cursor.toFloat() / queue.size

    val correct: Int get() = firstTry.values.count { it == Outcome.RIGHT || it == Outcome.CLOSE }
    val total: Int get() = firstTry.values.count { it != Outcome.SKIPPED }

    /** The first-try grade of every word answered, for the FSRS cards. */
    val wordGrades: Map<String, Grade> get() = grades

    /** A teach card was read. It is not scored. */
    fun seen() {
        check(!done)
        cursor++
    }

    fun heard() {
        listened++
    }

    fun answer(outcome: Outcome, elapsedMs: Long): Answered {
        val exercise = checkNotNull(current) { "The session is over" }
        val good = outcome == Outcome.RIGHT || outcome == Outcome.CLOSE
        val fast = good && elapsedMs <= exercise.expectedMs
        val first = exercise.id !in firstTry
        if (first) {
            firstTry[exercise.id] = outcome
            if (fast) fastAnswers++
            exercise.wordId?.let { word ->
                if (outcome != Outcome.SKIPPED) grades[word] = gradeOf(outcome, fast)
            }
        }
        if (exercise is Exercise.Speak && outcome != Outcome.SKIPPED) spoken++
        var milestone = false
        when {
            good -> {
                combo++
                bestCombo = maxOf(bestCombo, combo)
                milestone = combo % COMBO_STEP == 0
            }
            outcome == Outcome.WRONG -> {
                combo = 0
                val back = returns.getOrDefault(exercise.id, 0)
                if (back < MAX_RETURNS) {
                    returns[exercise.id] = back + 1
                    val at = minOf(queue.size, cursor + 1 + RETURN_GAP)
                    queue.add(at, exercise)
                }
            }
            else -> Unit
        }
        cursor++
        return Answered(exercise, outcome, fast, combo, milestone)
    }

    fun result(kind: SessionKind, unitId: String?, step: UnitStep?, stage: Int?, durationMs: Long): SessionResult =
        SessionResult(
            kind = kind,
            source = sourceOf(kind, unitId, step, stage),
            unitId = unitId,
            step = step,
            correct = correct,
            total = total,
            fastAnswers = fastAnswers,
            bestCombo = bestCombo,
            spoken = spoken,
            listened = listened,
            durationMs = durationMs,
        )

    companion object {
        const val COMBO_STEP = 5
        const val MAX_RETURNS = 2
        const val RETURN_GAP = 3
        const val CONFIRM_AFTER = 3

        fun gradeOf(outcome: Outcome, fast: Boolean): Grade = when (outcome) {
            Outcome.RIGHT -> if (fast) Grade.EASY else Grade.GOOD
            Outcome.CLOSE -> Grade.HARD
            Outcome.WRONG, Outcome.SKIPPED -> Grade.AGAIN
        }

        /** Exams carry their stage so the repository can open the next one when they pass. */
        fun sourceOf(kind: SessionKind, unitId: String?, step: UnitStep?, stage: Int?): String = when {
            kind == SessionKind.EXAM -> "exam:${stage ?: 0}"
            unitId != null && step != null -> "${kind.name.lowercase()}:$unitId:${step.name.lowercase()}"
            else -> kind.name.lowercase()
        }

        /** Lesson part 0, 1 or 2 for the lesson steps; null for any other step. */
        fun lessonPart(step: UnitStep?): Int? = when (step) {
            UnitStep.LESSON_1 -> 0
            UnitStep.LESSON_2 -> 1
            UnitStep.LESSON_3 -> 2
            else -> null
        }
    }
}
