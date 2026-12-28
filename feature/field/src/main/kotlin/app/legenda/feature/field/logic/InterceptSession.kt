package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Line
import app.legenda.core.engine.model.Question

data class InterceptAnswer(val chosen: Int, val correct: Boolean)

/**
 * The questions of one intercept. Each question locks on its first tap; the learner moves on with [next].
 */
data class InterceptSession(
    val questions: List<Question>,
    val answers: List<InterceptAnswer?> = List(questions.size) { null },
    val cursor: Int = 0,
) {
    val total: Int get() = questions.size
    val isDone: Boolean get() = cursor >= questions.size
    val current: Question? get() = questions.getOrNull(cursor)
    val currentAnswer: InterceptAnswer? get() = answers.getOrNull(cursor)
    val correct: Int get() = answers.count { it?.correct == true }
    val bestCombo: Int get() = longestRun(answers.map { it?.correct == true })

    fun answer(choice: Int): InterceptSession {
        val question = current ?: return this
        if (currentAnswer != null || choice !in question.choices.indices) return this
        val updated = answers.toMutableList()
        updated[cursor] = InterceptAnswer(chosen = choice, correct = choice == question.answer)
        return copy(answers = updated)
    }

    fun next(): InterceptSession = if (currentAnswer == null || isDone) this else copy(cursor = cursor + 1)
}

/** Static under each replay: 0.45 first, then 0.3, 0.15, and none from the fourth replay on. */
object RadioStatic {
    private val LEVELS = floatArrayOf(0.45f, 0.3f, 0.15f)

    fun level(replay: Int): Float = LEVELS.getOrElse(replay.coerceAtLeast(0)) { 0f }
}

data class VoiceAssignment(val voice: Int, val rate: Float)

object Speakers {
    private const val SECOND_RATE = 0.88f

    fun names(lines: List<Line>): List<String> = lines.map { it.speaker }.distinct()

    /**
     * Stable mapping: the first speaker to appear gets voice 0, the second voice 1. With a single voice,
     * the second speaker is a little faster, so the two still sound different.
     */
    fun assign(speakers: List<String>, voiceCount: Int): Map<String, VoiceAssignment> =
        speakers.distinct().mapIndexed { index, speaker ->
            val rate = if (voiceCount <= 1 && index % 2 == 1) SECOND_RATE else 1f
            speaker to VoiceAssignment(voice = index % voiceCount.coerceAtLeast(1), rate = rate)
        }.toMap()
}
