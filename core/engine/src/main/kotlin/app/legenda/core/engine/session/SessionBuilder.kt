package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState

class SessionBuilder(private val random: kotlin.random.Random = kotlin.random.Random.Default) {

    /** 8 new words and 4 sentences; 18 to 22 items; teach in pairs, then recognition, recall and production. */
    fun lesson(unit: CourseUnit, part: Int, speaking: Boolean): List<Exercise> = TODO()

    /** Harder formats as stability grows; interleaves units. */
    fun review(
        words: List<Word>,
        sentences: List<Sentence>,
        pool: List<Word>,
        stateOf: (String) -> MemoryState?,
        speaking: Boolean,
        limit: Int,
    ): List<Exercise> = TODO()

    /** Both drills interleaved; the time limit shrinks from 9000 to 5000 ms. */
    fun drill(unit: CourseUnit): List<Exercise> = TODO()

    fun listening(words: List<Word>, sentences: List<Sentence>, pool: List<Word>, limit: Int): List<Exercise> = TODO()

    /** 24 items across the units, no teaching. */
    fun exam(units: List<CourseUnit>): List<Exercise> = TODO()
}
