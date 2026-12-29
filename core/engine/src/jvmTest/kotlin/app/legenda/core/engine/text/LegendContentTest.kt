package app.legenda.core.engine.text

import app.legenda.core.engine.model.LegendPack
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegendContentTest {

    private val pack: LegendPack = Json { ignoreUnknownKeys = true }.decodeFromString(
        File(contentDirectory(), "extras/legend.json").readText(),
    )

    @Test
    fun everyIslandLineRendersInBothLanguagesWithoutBraces() {
        val name = pack.names.first()
        val town = pack.towns.first()
        val job = pack.jobs.first()
        val ru = LegendValues(
            first = name.first,
            patronymic = name.patronymic,
            surname = name.surname,
            gender = name.gender,
            town = town.ru,
            townPrep = town.prep,
            townGen = town.gen,
            job = job.ru,
            jobInstr = job.instr,
        )
        val en = LegendValues(
            first = Ru.latin(name.first),
            patronymic = Ru.latin(name.patronymic),
            surname = Ru.latin(name.surname),
            gender = name.gender,
            town = town.en,
            townPrep = "in ${town.en}",
            townGen = "from ${town.en}",
            job = job.en,
            jobInstr = job.en,
        )
        for (island in pack.islands) {
            val ruSlots = island.slots.associate { it.key to it.options.first().ru }
            val enSlots = island.slots.associate { it.key to it.options.first().en }
            for (line in island.lines) {
                assertRendered(island.id, IslandText.render(line.ru, ru, ruSlots))
                assertRendered(island.id, IslandText.render(line.en, en, enSlots))
            }
        }
    }

    @Test
    fun everyNameAndSurnameTransliteratesToLatinLetters() {
        val latinOnly = Regex("[A-Za-z]+")
        for (name in pack.names) {
            for (part in listOf(name.first, name.patronymic, name.surname)) {
                val latin = Ru.latin(part)
                assertTrue("no latin output for '$part'", latinOnly.matches(latin))
            }
        }
    }

    private fun assertRendered(islandId: String, text: String) {
        assertTrue("blank line in $islandId", text.isNotBlank())
        assertFalse("braces left in $islandId: $text", text.contains('{') || text.contains('}'))
    }

    private fun contentDirectory(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null && !File(dir, "content/extras").isDirectory) dir = dir.parentFile
        return File(checkNotNull(dir), "content")
    }
}
