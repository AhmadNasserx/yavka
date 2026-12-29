package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import kotlinx.serialization.json.Json
import java.io.File

/** The real course units, read from the repository's content directory. */
internal object ContentUnits {
    val units: List<CourseUnit> by lazy {
        val json = Json { ignoreUnknownKeys = true }
        unitsDirectory().listFiles { file -> file.name.endsWith(".json") }.orEmpty()
            .sortedBy { it.name }
            .map { json.decodeFromString(CourseUnit.serializer(), it.readText(Charsets.UTF_8)) }
    }

    private fun unitsDirectory(): File {
        var dir: File? = File(System.getProperty("user.dir")).canonicalFile
        while (dir != null) {
            val candidate = File(dir, "content/units")
            if (candidate.isDirectory) return candidate
            dir = dir.parentFile
        }
        error("content/units not found above ${System.getProperty("user.dir")}")
    }
}
