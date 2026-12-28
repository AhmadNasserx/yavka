package app.legenda.feature.games

import java.io.File

/** The repository's extras content, read from the same directory the app ships from. */
internal object ContentFiles {
    private val content: File = File("../../content").canonicalFile

    fun read(path: String): String = File(content, path).readText(Charsets.UTF_8)
}
