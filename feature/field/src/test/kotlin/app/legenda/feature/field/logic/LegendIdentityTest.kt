package app.legenda.feature.field.logic

import app.legenda.core.data.LegendProfile
import app.legenda.core.engine.model.Job
import app.legenda.core.engine.model.LegendName
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.Town
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LegendIdentityTest {

    private val pack = LegendPack(
        names = listOf(
            LegendName("m", "Алексе́й", "Дми́триевич", "Соколо́в"),
            LegendName("m", "Андре́й", "Петро́вич", "Ряби́нин"),
            LegendName("f", "Юлия", "Серге́евна", "Ивано́ва"),
        ),
        towns = listOf(
            Town("Каза́нь", "в Каза́ни", "из Каза́ни", "Kazan"),
            Town("Екатеринбу́рг", "в Екатеринбу́рге", "из Екатеринбу́рга", "Yekaterinburg"),
        ),
        jobs = listOf(
            Job("перево́дчик", "translator", "перево́дчиком"),
            Job("врач", "doctor", "врачо́м"),
        ),
        islands = emptyList(),
    )

    private val profile = LegendProfile(
        first = "Алексе́й", patronymic = "Дми́триевич", surname = "Соколо́в", gender = "m",
        townRu = "Каза́нь", jobRu = "перево́дчик", slots = emptyMap(),
    )

    @Test
    fun aNewIdentityIsDrawnFromThePackAndHasNoSlots() {
        val created = LegendIdentity.create(pack, Random(1))
        assertTrue(pack.names.any { it.first == created.first && it.surname == created.surname })
        assertTrue(pack.towns.any { it.ru == created.townRu })
        assertTrue(pack.jobs.any { it.ru == created.jobRu })
        assertEquals(emptyMap<String, String>(), created.slots)
    }

    @Test
    fun nextNameStaysWithinTheSameGenderAndWraps() {
        val second = LegendIdentity.nextName(profile, pack)
        assertEquals("Андре́й", second.first)
        assertEquals("m", second.gender)
        assertEquals("Алексе́й", LegendIdentity.nextName(second, pack).first)
    }

    @Test
    fun changingGenderPicksAPersonOfThatGender() {
        val woman = LegendIdentity.withGender(profile, pack, LegendIdentity.FEMALE)
        assertEquals("f", woman.gender)
        assertEquals("Юлия", woman.first)
        assertEquals("Серге́евна", woman.patronymic)
    }

    @Test
    fun townAndJobCycle() {
        assertEquals("Екатеринбу́рг", LegendIdentity.nextTown(profile, pack).townRu)
        assertEquals("Каза́нь", LegendIdentity.nextTown(LegendIdentity.nextTown(profile, pack), pack).townRu)
        assertEquals("врач", LegendIdentity.nextJob(profile, pack).jobRu)
    }

    @Test
    fun russianValuesKeepCaseForms() {
        val ru = LegendIdentity.values(profile, pack, english = false)
        assertEquals("в Каза́ни", ru.townPrep)
        assertEquals("из Каза́ни", ru.townGen)
        assertEquals("перево́дчиком", ru.jobInstr)
        assertEquals("Алексе́й", ru.first)
    }

    @Test
    fun englishValuesUseTheWordAndATransliteratedName() {
        val en = LegendIdentity.values(profile, pack, english = true)
        assertEquals("Alexei", en.first)
        assertEquals("Sokolov", en.surname)
        assertEquals("Kazan", en.town)
        assertEquals("in Kazan", en.townPrep)
        assertEquals("from Kazan", en.townGen)
        assertEquals("translator", en.job)
        assertEquals("translator", en.jobInstr)
    }

    @Test
    fun anUnknownTownFallsBackToItsRussianName() {
        val odd = profile.copy(townRu = "Нигде")
        assertEquals("Нигде", LegendIdentity.values(odd, pack, english = true).town)
        assertNotEquals("Kazan", LegendIdentity.values(odd, pack, english = true).town)
    }
}
