package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Island
import app.legenda.core.engine.model.Pair2
import app.legenda.core.engine.model.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandSlotsTest {

    private val island = Island(
        id = "i2",
        cefr = "A1",
        title = "Order",
        titleRu = "Заказ",
        whenToUse = "When the waiter comes.",
        lines = listOf(Pair2("Мне, {drink}.", "For me, {drink}.")),
        slots = listOf(
            Slot("drink", "Drink", listOf(Pair2("чай", "tea"), Pair2("ко́фе", "coffee"))),
            Slot("food", "Food", listOf(Pair2("пирог", "pie"))),
        ),
    )

    @Test
    fun aMissingOrStaleChoiceFallsBackToTheFirstOption() {
        assertEquals(Pair2("чай", "tea"), IslandSlots.chosen(island, emptyMap()).getValue("drink"))
        assertEquals(Pair2("чай", "tea"), IslandSlots.chosen(island, mapOf("i2.drink" to "вода")).getValue("drink"))
        assertEquals(Pair2("ко́фе", "coffee"), IslandSlots.chosen(island, mapOf("i2.drink" to "ко́фе")).getValue("drink"))
    }

    @Test
    fun textsAreRussianOrEnglish() {
        val saved = mapOf("i2.drink" to "ко́фе")
        assertEquals("ко́фе", IslandSlots.texts(island, saved, english = false).getValue("drink"))
        assertEquals("coffee", IslandSlots.texts(island, saved, english = true).getValue("drink"))
    }

    @Test
    fun choosingKeepsEverySlotAndOtherIslands() {
        val saved = mapOf("i2.food" to "пирог", "i9.drink" to "x")
        val updated = IslandSlots.withChoice(saved, "i2", "drink", "ко́фе")
        assertEquals(mapOf("i2.food" to "пирог", "i9.drink" to "x", "i2.drink" to "ко́фе"), updated)
    }

    @Test
    fun ownedIsAReservedKeyThatIsNeverASlot() {
        val owned = IslandSlots.withOwned(emptyMap(), "i2", owned = true)
        assertEquals(mapOf("i2.owned" to "yes"), owned)
        assertTrue(IslandSlots.isOwned("i2", owned))
        assertFalse(IslandSlots.isOwned("i3", owned))
        assertEquals(setOf("drink", "food"), IslandSlots.chosen(island, mapOf("i2.owned" to "yes")).keys)
        val keys = IslandSlots.texts(island, owned, english = false).keys
        assertFalse("owned" in keys)
        val back = IslandSlots.withOwned(owned, "i2", owned = false)
        assertEquals(emptyMap<String, String>(), back)
    }

    @Test
    fun takingOwnershipBackKeepsTheSlots() {
        val saved = mapOf("i2.drink" to "ко́фе", "i2.owned" to "yes")
        assertEquals(mapOf("i2.drink" to "ко́фе"), IslandSlots.withOwned(saved, "i2", owned = false))
    }
}
