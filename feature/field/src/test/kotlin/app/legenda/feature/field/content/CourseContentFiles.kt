package app.legenda.feature.field.content

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.LegendPack
import kotlinx.serialization.json.Json
import java.io.File

/** Loads the shipped course files from the repository's content directory. */
object CourseContentFiles {
    private val json = Json { ignoreUnknownKeys = true }
    private val content = File("../../content").canonicalFile

    fun units(): List<CourseUnit> = content.resolve("units")
        .listFiles { file -> file.extension == "json" }
        .orEmpty()
        .sortedBy { it.name }
        .map { json.decodeFromString<CourseUnit>(it.readText(Charsets.UTF_8)) }

    fun legend(): LegendPack = json.decodeFromString(content.resolve("extras/legend.json").readText(Charsets.UTF_8))
}
