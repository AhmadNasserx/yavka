package app.legenda.feature.games.logic

import app.legenda.core.engine.model.Alphabet
import app.legenda.core.engine.model.TrayPack
import kotlinx.serialization.json.Json
import java.io.File

/** Loads the shipped extras from the repository's content directory. */
object GameContentFiles {
    private val json = Json { ignoreUnknownKeys = true }
    private val content = File(System.getProperty("legenda.content") ?: "../../content").canonicalFile

    fun alphabet(): Alphabet = json.decodeFromString(content.resolve("extras/alphabet.json").readText(Charsets.UTF_8))

    fun trays(): TrayPack = json.decodeFromString(content.resolve("extras/tray.json").readText(Charsets.UTF_8))
}
