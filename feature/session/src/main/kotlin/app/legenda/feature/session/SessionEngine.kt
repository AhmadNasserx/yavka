package app.legenda.feature.session

import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.srs.Fsrs
import app.legenda.core.engine.srs.Grade
import app.legenda.core.engine.text.AnswerChecker
import app.legenda.core.engine.text.Verdict
import kotlin.math.max

/**
 * The rules of one session, free of Android. Every call that involves time takes [now] in milliseconds.
 *
 * Scoring: a graded item is the first verdict it gets. Only that verdict counts for totals, correct
 * answers, the combo and fast answers. Each word is recorded once, on its first attempt. A wrong
 * item comes back about four items later, or at the end, until it is answered right once, unless
 * [requeueWrong] is false (exams).
 */
internal class SessionEngine(items: List<Exercise>, private val requeueWrong: Boolean) {
    private val queue = ArrayDeque(items.mapIndexed { index, exercise -> Slot(index, exercise) })
    private val initialCount = items.size
    private val records = mutableListOf<Record>()
    private var skipped = 0
    private var resolved = 0
    private var highWater = 0f
    private var presentationCount = 0

    var outcome: Outcome? = null
        private set

    /** Items graded by their first verdict. Teach cards and skipped speaking items never count. */
    var total = 0
        private set

    var correct = 0
        private set

    var fastAnswers = 0
        private set

    var combo = 0
        private set

    var bestCombo = 0
        private set

    var spoken = 0
        private set

    var listened = 0
        private set

    var speakDisabled = false
        private set

    /** Share of items resolved, never going down. */
    var progress = 0f
        private set

    /** Changes each time a different item becomes current. */
    val presentation: Int get() = presentationCount

    val current: Exercise? get() = queue.firstOrNull()?.exercise

    val isDone: Boolean get() = queue.isEmpty()

    val currentMatch: MatchTracker? get() = queue.firstOrNull()?.match

    val speakAttempts: Int get() = queue.firstOrNull()?.speakAttempts ?: 0

    val speakRetryOpen: Boolean get() = speakAttempts == 1 && outcome == null

    fun start(now: Long) = present(now)

    /** The learner can see and hear the item. Latency is measured from here. */
    fun ready(now: Long, audible: Boolean) {
        val slot = queue.firstOrNull() ?: return
        if (slot.readyAt == null) slot.readyAt = now
        slot.audible = audible
    }

    fun markHinted() {
        queue.firstOrNull()?.hinted = true
    }

    /** Teach cards: the learner has seen the word. Nothing is graded. */
    fun gotIt(now: Long) {
        if (current !is Exercise.Teach) return
        queue.removeFirst()
        resolved++
        present(now)
    }

    /** A choice made on a multiple choice item. Returns null when the item is already answered. */
    fun choose(index: Int, now: Long): Outcome? {
        val slot = open() ?: return null
        val answer = answerIndexOf(slot.exercise) ?: return null
        val pass = index == answer
        return decide(slot, firstTry = pass, passed = pass, now = now, chosen = index)
    }

    fun typed(text: String, now: Long): Outcome? {
        val slot = open() ?: return null
        val item = slot.exercise as? Exercise.TypeWord ?: return null
        return when (AnswerChecker.check(text, item.word.ru)) {
            Verdict.EXACT -> decide(slot, firstTry = true, passed = true, now = now)
            Verdict.TYPO -> decide(slot, firstTry = true, passed = true, now = now, typo = true)
            Verdict.WRONG -> decide(slot, firstTry = false, passed = false, now = now)
        }
    }

    /** Dictation and sentence building: [tokens] are the tiles placed, in order. */
    fun build(tokens: List<String>, now: Long): Outcome? {
        val slot = open() ?: return null
        val item = slot.exercise as? Exercise.Build ?: return null
        val pass = tokens == item.answer
        val reordered = !pass && tokens.sorted() == item.answer.sorted()
        return decide(slot, firstTry = pass, passed = pass, now = now, reordered = reordered)
    }

    fun matchLeft(index: Int, now: Long): Outcome? = matchTap(now) { it.tapLeft(index) }

    fun matchRight(index: Int, now: Long): Outcome? = matchTap(now) { it.tapRight(index) }

    /** A drill card ran out of time. Slow, not wrong: it is not repeated and writes no memory grade. */
    fun timeout(now: Long): Outcome? {
        val slot = open() ?: return null
        if (slot.exercise !is Exercise.DrillCard) return null
        return decide(slot, firstTry = false, passed = false, now = now, timedOut = true)
    }

    /**
     * A recognised speaking attempt with the share of words heard. The first attempt that passes is
     * the verdict. A failed first attempt is recorded as AGAIN and allows one retry, which returns null.
     */
    fun spoke(percent: Int, now: Long): Outcome? {
        val slot = open() ?: return null
        if (slot.exercise !is Exercise.Speak) return null
        if (!slot.spokenCounted) {
            slot.spokenCounted = true
            spoken++
        }
        val pass = percent >= SPEAK_PASS_PERCENT
        if (slot.speakAttempts == 0) {
            slot.speakAttempts = 1
            slot.firstSpeakPassed = pass
            if (pass) return decide(slot, firstTry = true, passed = true, now = now)
            recordOnce(slot, Grade.AGAIN)
            return null
        }
        slot.speakAttempts = 2
        return decide(slot, firstTry = slot.firstSpeakPassed, passed = pass, now = now)
    }

    /** Leaves the current item out of the session: speaking that is off, or rated by the learner. */
    fun skipCurrent(now: Long) {
        if (queue.isEmpty()) return
        queue.removeFirst()
        skipped++
        present(now)
    }

    /** Speaking is off for the rest of the session. Later speaking items are left out as they come up. */
    fun cantTalk(now: Long) {
        speakDisabled = true
        if (current is Exercise.Speak && outcome == null) skipCurrent(now)
    }

    /** Moves past the verdict shown for the current item, re-queuing it when it was wrong. */
    fun next(now: Long) {
        val slot = queue.removeFirstOrNull() ?: return
        if (slot.requeue) {
            slot.requeue = false
            queue.add(minOf(REQUEUE_GAP, queue.size), slot)
        } else {
            resolved++
        }
        present(now)
    }

    fun drainRecords(): List<Record> {
        val out = records.toList()
        records.clear()
        return out
    }

    private fun open(): Slot? = queue.firstOrNull()?.takeIf { outcome == null }

    private fun matchTap(now: Long, tap: (MatchTracker) -> Unit): Outcome? {
        val slot = open() ?: return null
        val tracker = slot.match ?: return null
        tap(tracker)
        if (!tracker.complete) return null
        if (!slot.recorded) {
            slot.recorded = true
            val pairs = (slot.exercise as Exercise.Match).pairs
            records += pairs.mapIndexed { index, word ->
                Record(word.id, if (index in tracker.mismatched) Grade.AGAIN else Grade.GOOD)
            }
        }
        return decide(slot, firstTry = tracker.flawless, passed = tracker.flawless, now = now)
    }

    private fun decide(
        slot: Slot,
        firstTry: Boolean,
        passed: Boolean,
        now: Long,
        typo: Boolean = false,
        timedOut: Boolean = false,
        chosen: Int? = null,
        reordered: Boolean = false,
    ): Outcome {
        val latency = max(0L, now - (slot.readyAt ?: slot.presentedAt))
        recordOnce(slot, gradeOf(slot, firstTry, latency, typo))
        if (!slot.graded) {
            slot.graded = true
            total++
            if (firstTry) {
                correct++
                combo++
                bestCombo = max(bestCombo, combo)
                if (gradeOf(slot, firstTry, latency, typo) == Grade.EASY) fastAnswers++
            } else {
                combo = 0
            }
            if (isAudioItem(slot.exercise) && slot.audible && !slot.listenCounted) {
                slot.listenCounted = true
                listened++
            }
        }
        val result = Outcome(
            correct = passed,
            typo = typo,
            timedOut = timedOut,
            chosen = chosen,
            retried = !firstTry && passed,
            reordered = reordered,
        )
        outcome = result
        slot.requeue = requeueWrong && !passed && !timedOut
        return result
    }

    private fun gradeOf(slot: Slot, firstTry: Boolean, latency: Long, typo: Boolean): Grade {
        if (typo) return Grade.HARD
        return Fsrs.grade(firstTry, latency, slot.exercise.expectedMs, slot.hinted)
    }

    private fun recordOnce(slot: Slot, grade: Grade) {
        if (slot.recorded) return
        slot.recorded = true
        slot.exercise.wordId?.let { records += Record(it, grade) }
    }

    private fun present(now: Long) {
        while (speakDisabled && current is Exercise.Speak) {
            queue.removeFirst()
            skipped++
        }
        queue.firstOrNull()?.let { slot ->
            slot.presentedAt = now
            slot.readyAt = null
            slot.match = (slot.exercise as? Exercise.Match)?.let { MatchTracker(it.pairs.size) }
        }
        outcome = null
        presentationCount++
        val denominator = max(1, initialCount - skipped)
        highWater = max(highWater, minOf(1f, resolved.toFloat() / denominator))
        progress = highWater
    }

    private companion object {
        const val REQUEUE_GAP = 4
        const val SPEAK_PASS_PERCENT = 80
    }
}
