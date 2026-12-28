package app.legenda.feature.session

import app.legenda.core.engine.text.Ru
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class TypedLengthTest {

    /** A word longer than the answer line can never be answered, and the lesson would not end. */
    @Test
    fun everySingleWordOfTheCourseFitsTheAnswerLine() {
        val index = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "content/index.json") }
            .first { it.isFile }
        val words = Regex("\"ru\"\\s*:\\s*\"([^\"]+)\"").findAll(index.readText())
            .map { Ru.strip(it.groupValues[1]) }
            .filter { ' ' !in it }
            .toList()
        assertTrue(words.size > 1000)
        assertTrue(words.filter { it.length > MAX_TYPED }.toString(), words.all { it.length <= MAX_TYPED })
        assertTrue(words.any { it.length > 24 })
    }
}
