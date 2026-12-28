package app.legenda.core.data

import app.legenda.core.engine.model.Alphabet
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.MethodPack
import app.legenda.core.engine.model.SurvivalPack
import app.legenda.core.engine.model.TrayPack
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every shipped course file must decode with the model classes the repository uses. */
class ContentDecodeTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val content = File("../../content").canonicalFile

    private fun read(path: String): String = File(content, path).readText(Charsets.UTF_8)

    @Test
    fun everyUnitDecodes() {
        val units = content.resolve("units").listFiles { f -> f.extension == "json" }.orEmpty()
        assertTrue("no unit files found under ${content.path}", units.isNotEmpty())
        for (file in units) {
            val unit = json.decodeFromString<CourseUnit>(file.readText(Charsets.UTF_8))
            assertEquals(file.nameWithoutExtension, unit.id)
        }
    }

    @Test
    fun extrasDecode() {
        assertTrue(json.decodeFromString<Alphabet>(read("extras/alphabet.json")).groups.isNotEmpty())
        assertTrue(json.decodeFromString<LegendPack>(read("extras/legend.json")).islands.isNotEmpty())
        assertTrue(json.decodeFromString<TrayPack>(read("extras/tray.json")).sets.isNotEmpty())
        assertTrue(json.decodeFromString<SurvivalPack>(read("extras/survival.json")).phrases.isNotEmpty())
        assertTrue(json.decodeFromString<MethodPack>(read("extras/methods.json")).cards.isNotEmpty())
    }
}
