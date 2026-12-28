package app.legenda.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchboxPlanTest {

    private val courseUnits: List<String> =
        (1..4).flatMap { stage -> (1..10).map { order -> unitId(stage, order) } } +
            (1..8).map { order -> unitId(5, order) }

    private val layouts: List<MatchboxLayout> = courseUnits.map { MatchboxPlan.layoutOf(it) }

    @Test
    fun places_run_from_one_to_forty_eight_across_stages() {
        assertEquals(48, courseUnits.size)
        assertEquals((1..48).toList(), courseUnits.map { MatchboxPlan.placeOf(it) })
    }

    @Test
    fun neighbouring_units_never_share_a_motif() {
        for (index in 0 until layouts.lastIndex) {
            assertNotEquals("places ${index + 1} and ${index + 2}", layouts[index].motif, layouts[index + 1].motif)
        }
    }

    @Test
    fun neighbouring_units_never_share_an_ink_pair() {
        for (index in 0 until layouts.lastIndex) {
            assertNotEquals("places ${index + 1} and ${index + 2}", layouts[index].inkPair, layouts[index + 1].inkPair)
        }
    }

    @Test
    fun neighbouring_units_never_share_a_pattern() {
        for (index in 0 until layouts.lastIndex) {
            assertNotEquals("places ${index + 1} and ${index + 2}", layouts[index].pattern, layouts[index + 1].pattern)
        }
    }

    @Test
    fun no_two_units_share_a_motif_and_ink_pair() {
        val combinations = layouts.map { it.motif to it.inkPair }
        assertEquals(combinations.size, combinations.toSet().size)
    }

    @Test
    fun every_stage_shows_at_least_four_ink_pairs() {
        val stages = courseUnits.chunked(10)
        for (stage in stages) {
            val pairs = stage.map { MatchboxPlan.layoutOf(it).inkPair }.toSet()
            assertTrue("stage ${stage.first()} shows ${pairs.size} pairs", pairs.size >= 4)
        }
    }

    @Test
    fun all_six_ink_pairs_and_all_four_patterns_are_used() {
        assertEquals((0 until 6).toSet(), layouts.map { it.inkPair }.toSet())
        assertEquals((0 until 4).toSet(), layouts.map { it.pattern }.toSet())
    }

    @Test
    fun every_motif_is_used_three_times() {
        for (motif in MatchboxMotif.entries) {
            assertEquals(motif.name, 3, layouts.count { it.motif == motif })
        }
    }

    @Test
    fun layout_indices_stay_in_range() {
        for (layout in layouts) {
            assertTrue(layout.inkPair in 0 until 6)
            assertTrue(layout.pattern in 0 until 4)
        }
    }

    @Test
    fun unknown_ids_get_a_stable_place_in_the_course() {
        val first = MatchboxPlan.layoutOf("not-a-unit")
        assertEquals(first, MatchboxPlan.layoutOf("not-a-unit"))
        assertTrue(first.place in 1..48)
        assertTrue(MatchboxPlan.placeOf("s5u09") in 1..48)
    }

    private fun unitId(stage: Int, order: Int): String = "s${stage}u${order.toString().padStart(2, '0')}"
}
