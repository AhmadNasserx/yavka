package app.legenda.core.data

import android.content.Context
import app.legenda.core.engine.model.Alphabet
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.MethodPack
import app.legenda.core.engine.model.SurvivalPack
import app.legenda.core.engine.model.TrayPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.FileNotFoundException

/** Reads the course files packaged in the assets. Each file is parsed once and kept in memory. */
class AssetCourseRepository(context: Context) : CourseRepository {
    private val assets = context.applicationContext.assets
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val cache = HashMap<String, Any>()

    override suspend fun index(): CourseIndex = load("index.json")

    override suspend fun unit(id: String): CourseUnit = load("units/$id.json")

    override suspend fun alphabet(): Alphabet = load("extras/alphabet.json")

    override suspend fun legend(): LegendPack = load("extras/legend.json")

    override suspend fun trays(): TrayPack = load("extras/tray.json")

    override suspend fun survival(): SurvivalPack = load("extras/survival.json")

    override suspend fun methods(): MethodPack = load("extras/methods.json")

    @Suppress("UNCHECKED_CAST")
    private suspend inline fun <reified T : Any> load(path: String): T = mutex.withLock {
        val cached = cache[path]
        if (cached != null) {
            cached as T
        } else {
            val parsed = withContext(Dispatchers.IO) { json.decodeFromString<T>(readAsset(path)) }
            cache[path] = parsed
            parsed
        }
    }

    private fun readAsset(path: String): String = try {
        assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (e: FileNotFoundException) {
        throw IllegalStateException(
            "Course file \"$path\" is missing from the app assets. " +
                "Check that content/ is an assets source of :core:data and that index.json is built by tools/build_index.py.",
            e,
        )
    }
}
