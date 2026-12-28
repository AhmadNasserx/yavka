package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState
import kotlin.random.Random

class SessionBuilder(private val random: Random = Random.Default) {

    /** 8 new words and 4 sentences; 18 to 22 items; teach in pairs, then recognition, recall and production. */
    fun lesson(unit: CourseUnit, part: Int, speaking: Boolean): List<Exercise> {
        require(part in 0 until LESSON_PARTS) { "Lesson part must be 0..2, was $part" }
        return LessonPlan(random).build(unit, part, speaking)
    }

    /** Harder formats as stability grows; interleaves units. */
    fun review(
        words: List<Word>,
        sentences: List<Sentence>,
        pool: List<Word>,
        stateOf: (String) -> MemoryState?,
        speaking: Boolean,
        limit: Int,
    ): List<Exercise> = ReviewPlan(random).build(words, sentences, pool, stateOf, speaking, limit)

    /** Both drills interleaved; the time limit shrinks from 9000 to 5000 ms. */
    fun drill(unit: CourseUnit): List<Exercise> = DrillPlan(random).build(unit)

    fun listening(words: List<Word>, sentences: List<Sentence>, pool: List<Word>, limit: Int): List<Exercise> =
        ListeningPlan(random).build(words, sentences, pool, limit)

    /** 24 items across the units, no teaching. */
    fun exam(units: List<CourseUnit>): List<Exercise> = ExamPlan(random).build(units)

    private companion object {
        const val LESSON_PARTS = 3
    }
}
