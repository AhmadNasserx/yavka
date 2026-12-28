package app.legenda.feature.home.logic

import app.legenda.core.engine.model.LegendName
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.Job
import app.legenda.core.engine.model.Town
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class IdentityTest {
    private val pack = LegendPack(
        names = listOf(
            LegendName("m", "Алексе́й", "Дми́триевич", "Соколо́в"),
            LegendName("f", "Ю́лия", "Серге́евна", "Соколо́ва"),
            LegendName("m", "Оле́г", "Ива́нович", "Волко́в"),
            LegendName("f", "Мари́я", "Петро́вна", "Волко́ва"),
        ),
        towns = listOf(Town("Каза́нь", "в Каза́ни", "из Каза́ни", "Kazan"), Town("Тверь", "в Тве́ри", "из Твери́", "Tver")),
        jobs = listOf(Job("перево́дчик", "translator", "перево́дчиком")),
        islands = emptyList(),
    )

    @Test
    fun shuffleKeepsTheGender() {
        val random = Random(7)
        repeat(50) {
            val deal = Identities.shuffle(pack, "f", null, random)
            assertEquals("f", pack.names[deal.nameIndex].gender)
        }
    }

    @Test
    fun shuffleDoesNotRepeatTheSameName() {
        val random = Random(3)
        val first = Identities.shuffle(pack, "m", null, random)
        repeat(30) {
            val next = Identities.shuffle(pack, "m", first, random)
            assertNotEquals(first.nameIndex, next.nameIndex)
        }
    }

    @Test
    fun switchingGenderKeepsTownAndJob() {
        val random = Random(11)
        val start = IdentityDeal(nameIndex = 0, townIndex = 1, jobIndex = 0)
        val switched = Identities.switchGender(pack, "f", start, random)
        assertEquals("f", pack.names[switched.nameIndex].gender)
        assertEquals(1, switched.townIndex)
        assertEquals(0, switched.jobIndex)
        assertTrue(Identities.namesFor(pack, "f").contains(switched.nameIndex))
    }
}
