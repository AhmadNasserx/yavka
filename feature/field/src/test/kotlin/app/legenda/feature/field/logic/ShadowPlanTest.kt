package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.UnitStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowPlanTest {

    private fun sentence(i: Int) = Sentence("s$i", "Мама $i", "Mum $i", "Мама", listOf("a", "b", "c"))

    @Test
    fun aRunTakesEightDistinctPhrasesFromThePool() {
        val pool = (1..12).map { sentence(it) }
        val phrases = ShadowPlan.phrases(pool, seed = 7L)
        assertEquals(ShadowPlan.PHRASES_PER_RUN, phrases.size)
        assertEquals(phrases.size, phrases.map { it.id }.toSet().size)
        assertTrue(phrases.all { it in pool })
    }

    @Test
    fun theSameSeedGivesTheSameRunAndSmallPoolsGiveWhatTheyHave() {
        val pool = (1..12).map { sentence(it) }
        assertEquals(ShadowPlan.phrases(pool, 3L), ShadowPlan.phrases(pool, 3L))
        assertEquals(3, ShadowPlan.phrases(pool.take(3), 1L).size)
    }

    @Test
    fun learnedUnitsAreThoseWithAnyLessonDone() {
        val done = mapOf(
            "s1u01" to setOf(UnitStep.LESSON_1),
            "s1u02" to setOf(UnitStep.DRILL),
            "s1u03" to setOf(UnitStep.LESSON_3, UnitStep.DRILL),
        )
        assertEquals(listOf("s1u01", "s1u03"), ShadowPlan.learnedUnits(done))
        assertEquals(emptyList<String>(), ShadowPlan.learnedUnits(mapOf("s1u02" to setOf(UnitStep.DRILL))))
    }

    @Test
    fun wordWeightIsVowelsPlusAConstant() {
        assertEquals(listOf(3, 3), ShadowPlan.wordWeights("ма́ма са́мо"))
        assertEquals(listOf(1), ShadowPlan.wordWeights("в"))
        assertEquals(listOf(2), ShadowPlan.wordWeights("стол"))
        assertEquals(listOf(2), ShadowPlan.wordWeights("ёж"))
    }

    @Test
    fun theHighlightMovesThroughEveryWordInOrder() {
        val weights = ShadowPlan.wordWeights("ма́ма чита́ет в саду́")
        val total = 1000L
        var last = -1
        var visited = mutableSetOf<Int>()
        for (ms in 0..total step 5) {
            val index = ShadowPlan.wordAt(weights, total, ms)
            assertTrue("index went backwards at $ms", index >= last)
            last = index
            visited += index
        }
        assertEquals(weights.indices.toSet(), visited)
        assertEquals(0, ShadowPlan.wordAt(weights, total, 0))
        assertEquals(weights.lastIndex, ShadowPlan.wordAt(weights, total, total))
        assertEquals(weights.lastIndex, ShadowPlan.wordAt(weights, total, total * 3))
    }

    @Test
    fun aLongerWordGetsALongerShareOfTheTime() {
        val weights = ShadowPlan.wordWeights("а кошка")
        assertEquals(listOf(2, 3), weights)
        assertEquals(0, ShadowPlan.wordAt(weights, 1000, 100))
        assertEquals(1, ShadowPlan.wordAt(weights, 1000, 900))
    }

    @Test
    fun emptyWeightsHaveNoHighlight() {
        assertEquals(-1, ShadowPlan.wordAt(emptyList(), 1000, 10))
    }

    @Test
    fun theFirstMeasuredPlaybackIsScaledByRate() {
        assertEquals(1000L, ShadowPlan.durationAt(1000L, measuredRate = 1f, rate = 1f, ru = "мама"))
        assertEquals(2000L, ShadowPlan.durationAt(1000L, measuredRate = 1f, rate = 0.5f, ru = "мама"))
        assertEquals(ShadowPlan.durationAt(null, 1f, 0.85f, "мама"), ShadowPlan.durationAt(0L, 1f, 0.85f, "мама"))
    }
}
