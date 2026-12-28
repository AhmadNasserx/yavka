package app.legenda.feature.field.content

import app.legenda.core.data.LegendProfile
import app.legenda.core.engine.model.Island
import app.legenda.feature.field.logic.IslandPage
import app.legenda.feature.field.logic.IslandSlots
import app.legenda.feature.field.logic.LegendIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandContentTest {

    private val pack = CourseContentFiles.legend()

    @Test
    fun fourteenIslandsFromA1ToC1() {
        assertEquals(14, pack.islands.size)
        assertEquals(listOf("A1", "A2", "B1", "B2", "C1"), pack.islands.map { it.cefr }.distinct())
    }

    @Test
    fun everyLineRendersCleanlyInBothLanguagesForBothGendersAndEverySlotOption() {
        for (island in pack.islands) {
            for (gender in listOf(LegendIdentity.MALE, LegendIdentity.FEMALE)) {
                val base = profile(gender)
                assertCleanPage(island, base, english = false)
                assertCleanPage(island, base, english = true)
                for (slot in island.slots) {
                    for (option in slot.options) {
                        val slots = island.slots.associate { s ->
                            IslandSlots.savedKey(island.id, s.key) to s.options.first().ru
                        } + (IslandSlots.savedKey(island.id, slot.key) to option.ru)
                        val profile = base.copy(slots = slots)
                        assertCleanPage(island, profile, english = false)
                        assertCleanPage(island, profile, english = true)
                    }
                }
            }
        }
    }

    @Test
    fun everyLinePlaceholderHasAValueForTheGivenLegend() {
        val placeholders = Regex("\\{([^{}]*)}")
        for (island in pack.islands) {
            for (line in island.lines) {
                for (text in listOf(line.ru, line.en)) {
                    placeholders.findAll(text).forEach { match ->
                        val key = match.groupValues[1]
                        val known = key.startsWith("g:") ||
                            key in setOf("first", "surname", "town", "townPrep", "townGen", "job", "jobInstr") ||
                            island.slots.any { it.key == key }
                        assertTrue("${island.id} unknown placeholder {$key} in '$text'", known)
                    }
                }
            }
        }
    }

    private fun assertCleanPage(island: Island, profile: LegendProfile, english: Boolean) {
        val lines = IslandPage.lines(island, profile, pack, english)
        assertEquals(island.lines.size, lines.size)
        for (line in lines) {
            val label = "${island.id} ${if (english) "en" else "ru"} '$line'"
            assertFalse("$label has braces", line.contains('{') || line.contains('}'))
            assertFalse("$label has a double space", line.contains("  "))
            assertTrue("$label is blank", line.isNotBlank())
            assertEquals("$label has outer spaces", line.trim(), line)
            assertFalse("$label has an empty slot", line.contains(" ,") || line.contains(" ."))
        }
    }

    private fun profile(gender: String): LegendProfile {
        val name = pack.names.first { it.gender == gender }
        val town = pack.towns.first()
        val job = pack.jobs.first()
        return LegendProfile(
            first = name.first,
            patronymic = name.patronymic,
            surname = name.surname,
            gender = gender,
            townRu = town.ru,
            jobRu = job.ru,
            slots = emptyMap(),
        )
    }
}
