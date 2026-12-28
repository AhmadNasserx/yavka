package app.legenda.feature.session

import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.srs.Grade

/** How one presentation of an exercise was judged. [correct] is what the verdict shows. */
data class Outcome(
    val correct: Boolean,
    val typo: Boolean = false,
    val timedOut: Boolean = false,
    val chosen: Int? = null,
    /** A speaking item passed only on its retry. */
    val retried: Boolean = false,
    /** A sentence build with the right words in another order. */
    val reordered: Boolean = false,
)

/** The memory grade for one word, written once per word item on its first attempt. */
internal data class Record(val wordId: String, val grade: Grade)

/** One exercise in the queue and what has happened to it so far. */
internal class Slot(val index: Int, val exercise: Exercise) {
    var presentedAt = 0L
    var readyAt: Long? = null
    var graded = false
    var recorded = false
    var listenCounted = false
    var spokenCounted = false
    var hinted = false
    var audible = false
    var speakAttempts = 0
    var firstSpeakPassed = false
    var requeue = false
    var match: MatchTracker? = null
}

internal fun answerIndexOf(exercise: Exercise): Int? = when (exercise) {
    is Exercise.PickMeaning -> exercise.answer
    is Exercise.PickRussian -> exercise.answer
    is Exercise.ListenPick -> exercise.answer
    is Exercise.Cloze -> exercise.answer
    is Exercise.DrillCard -> exercise.answer
    else -> null
}

internal fun isAudioItem(exercise: Exercise): Boolean = when (exercise) {
    is Exercise.ListenPick -> true
    is Exercise.Build -> exercise.audioOnly
    else -> false
}
