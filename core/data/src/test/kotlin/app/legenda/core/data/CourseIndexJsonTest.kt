package app.legenda.core.data

import app.legenda.core.engine.model.CourseIndex
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class CourseIndexJsonTest {

    @Test
    fun emptyIndexDecodes() {
        val index = Json.decodeFromString<CourseIndex>("""{"stages":[],"words":[]}""")
        assertEquals(0, index.stages.size)
        assertEquals(0, index.words.size)
    }
}
