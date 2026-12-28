package app.legenda.feature.games

import app.legenda.core.engine.model.Alphabet
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HubContentTest {

    private val alphabet: Alphabet = Json { ignoreUnknownKeys = true }
        .decodeFromString(Alphabet.serializer(), ContentFiles.read("extras/alphabet.json"))

    private val ids = alphabet.groups.map { it.id }

    @Test
    fun freshCipherRoomRecommendsTheFirstGroupAndCountsNoLetters() {
        val content = hubContent(alphabet, emptySet())
        assertEquals(0, content.lettersDone)
        assertEquals(33, content.lettersTotal)
        assertEquals(listOf(ids.first()), content.groups.filter { it.recommended }.map { it.id })
        assertEquals(false, content.groups.any { it.done })
    }

    @Test
    fun halfDoneRecommendsTheNextGroupAndCountsItsLetters() {
        val done = setOf(ids[0], ids[1])
        val content = hubContent(alphabet, done)
        assertEquals(5 + 7, content.lettersDone)
        assertEquals(listOf(ids[2]), content.groups.filter { it.recommended }.map { it.id })
        assertEquals(done, content.groups.filter { it.done }.map { it.id }.toSet())
    }

    @Test
    fun aGroupDoneOutOfOrderIsStillCountedAndNeverRecommended() {
        val done = setOf(ids[3])
        val content = hubContent(alphabet, done)
        assertEquals(5, content.lettersDone)
        assertEquals(listOf(ids[0]), content.groups.filter { it.recommended }.map { it.id })
        assertEquals(true, content.groups.first { it.id == ids[3] }.done)
    }

    @Test
    fun allDoneRecommendsNothing() {
        val content = hubContent(alphabet, ids.toSet())
        assertEquals(33, content.lettersDone)
        assertNull(content.groups.firstOrNull { it.recommended })
    }

    @Test
    fun groupRowsShowTheCapitalLettersOfTheGroup() {
        val content = hubContent(alphabet, emptySet())
        assertEquals(listOf("А", "К", "М", "О", "Т"), content.groups.first().letters)
    }
}
