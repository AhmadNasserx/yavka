package app.legenda.core.engine.session

import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SessionBuilderTest {

    private fun word(id: String, ru: String, en: String, pos: String = "noun") = Word(id, ru, en, pos)

    private val you = word("s1u01w01", "ты", "you (one person, informal)", pos = "pron")
    private val youFormal = word("s1u01w02", "вы", "you (formal or plural)", pos = "pron")
    private val house = word("s1u01w03", "дом", "house, home", pos = "noun")
    private val school = word("s1u01w04", "шко́ла", "school", pos = "noun")
    private val table = word("s1u01w05", "стол", "table", pos = "noun")
    private val read = word("s1u01w06", "чита́ть", "to read", pos = "verb")
    private val write = word("s1u01w07", "писа́ть", "to write", pos = "verb")
    private val home = word("s1u01w08", "домо́й", "home (direction)", pos = "adv")

    @Test
    fun distractorsNeverShareAMeaningWithTheTarget() {
        val options = Choices(Random(3)).forWord(youFormal, Language.ENGLISH, listOf(you, youFormal, house, table, school))
        assertTrue(options != null)
        assertEquals(setOf(youFormal.en, house.en, table.en, school.en), options!!.choices.toSet())
        assertEquals(youFormal.en, options.choices[options.answer])
    }

    @Test
    fun meaningPartsIgnoreParenthesesAndLeadingTo() {
        assertEquals(setOf("hello", "good day"), meaningParts("hello (formal or to a group), good day"))
        assertEquals(setOf("be", "exist"), meaningParts("to be; exist"))
        assertEquals(setOf("you"), meaningParts("you (formal or plural)"))
    }

    @Test
    fun russianDistractorsPreferTheSamePartOfSpeechAndSimilarLength() {
        val options = Choices(Random(5)).forWord(read, Language.RUSSIAN, listOf(write, house, home, table, school, you))
        assertTrue(options != null)
        assertEquals("чита́ть", options!!.choices[options.answer])
        assertTrue("писа́ть" in options.choices)
    }

    @Test
    fun tinyPoolsGiveFewerChoicesAndNoneWhenNothingFits() {
        val two = Choices(Random(1)).forWord(house, Language.ENGLISH, listOf(table))
        assertEquals(2, two?.choices?.size)
        assertNull(Choices(Random(1)).forWord(house, Language.ENGLISH, listOf(house)))
        assertNull(Choices(Random(1)).forWord(house, Language.ENGLISH, emptyList()))
    }

    @Test
    fun choicesAreShuffledWithTheAnswerAtItsIndex() {
        val positions = (0 until 40).map { seed ->
            val options = Choices(Random(seed)).forWord(house, Language.ENGLISH, listOf(table, school, read, write))
            options!!.answer
        }.toSet()
        assertEquals(setOf(0, 1, 2, 3), positions)
    }

    private val sentence = Sentence(
        id = "s1u01s01",
        ru = "Меня́ зову́т А́нна.",
        en = "My name is Anna.",
        focus = "Меня́",
        distractors = listOf("Я", "Мне", "Мной"),
    )

    @Test
    fun clozeSplitsAtTheFocusKeepingPunctuation() {
        val exercise = Items(Random(2)).cloze("c", sentence, wordId = null)
        assertTrue(exercise != null)
        assertEquals("", exercise!!.before)
        assertEquals(" зову́т А́нна.", exercise.after)
        assertEquals("Меня́", exercise.choices[exercise.answer])
        assertEquals(4, exercise.choices.size)
    }

    @Test
    fun clozeMatchesWholeTokensOnly() {
        val s = Sentence("x", "Приве́тствие, друг. Приве́т!", "Greeting.", "Приве́т", listOf("Приве́тик", "Привет", "Пока́"))
        val range = Sentences.focusRange(s)
        assertEquals("Приве́т".length, range!!.last - range.first + 1)
        assertEquals(s.ru.lastIndexOf("Приве́т"), range.first)
    }

    @Test
    fun clozeFallsBackWhenTheFocusIsAbsent() {
        val s = sentence.copy(focus = "Нет")
        assertNull(Items(Random(2)).cloze("c", s, null))
        assertTrue(Items(Random(2)).build("b", s, null, audioOnly = false) != null)
    }

    @Test
    fun buildTilesHoldTheAnswerPlusDistractorsInAScrambledOrder() {
        val tiles = Sentences.tiles(sentence, Random(9))
        assertTrue(tiles != null)
        assertEquals(listOf("Меня́", "зову́т", "А́нна"), tiles!!.answer)
        assertEquals(6, tiles.tiles.size)
        assertTrue(tiles.tiles.containsAll(tiles.answer))
        assertNotEquals(tiles.answer, tiles.tiles.filter { it in tiles.answer })
    }

    @Test
    fun buildNeverPutsTheAnswerInOrderWhenTwoOrMoreTokens() {
        val short = Sentence("s", "Да, нет.", "Yes, no.", "Да", listOf("ну", "Ой", "Ага"))
        for (seed in 0 until 60) {
            val tiles = Sentences.tiles(short, Random(seed))!!
            val inOrder = tiles.tiles.filter { it in tiles.answer }
            assertNotEquals("seed $seed", tiles.answer, inOrder)
        }
    }

    @Test
    fun buildDropsDistractorsThatEqualAnAnswerToken() {
        val s = Sentence("s", "Я здесь.", "I am here.", "я", listOf("Я", "Здесь", "Там"))
        val tiles = Sentences.tiles(s, Random(4))!!
        assertEquals(listOf("Я", "здесь"), tiles.answer)
        assertEquals(3, tiles.tiles.size)
        assertTrue("Там" in tiles.tiles)
    }

    @Test
    fun buildTilesTakeSingleWordsFromPhrasesAfterSingleWordDistractors() {
        val phrased = Sentence("s", "Я здесь.", "I am here.", "я", listOf("Несмотря на", "Вопреки", "при условии"))
        val tiles = Sentences.tiles(phrased, Random(4))!!
        assertEquals(listOf("Я", "здесь"), tiles.answer)
        assertEquals(setOf("Вопреки", "Несмотря", "на"), tiles.tiles.filter { it !in tiles.answer }.toSet())
        assertEquals(3, tiles.tiles.size - tiles.answer.size)
    }

    @Test
    fun phraseTypingRespectsTheLengthLimit() {
        val items = Items(Random(1))
        assertTrue(items.isTypeable(word("p1", "до свида́ния", "goodbye", pos = "phrase")))
        assertTrue(!items.isTypeable(word("p2", "как тебя́ зову́т? вот", "what is your name", pos = "phrase")))
        assertTrue(items.isTypeable(word("p3", "как тебя́ зову́т?", "what is your name", pos = "phrase")))
    }

    @Test
    fun teachExampleFindsInflectedForms() {
        val school = word("s1u01w12", "шко́ла", "school")
        val inSchool = Sentence("s1u01s11", "Я в шко́ле.", "I am at school.", "в", emptyList())
        assertTrue(Sentences.stemMatches(inSchool, school))
        val name = word("s1u01w13", "меня́ зову́т", "my name is", pos = "phrase")
        assertTrue(Sentences.stemMatches(sentence, name))
        val other = Sentence("s1u01s12", "Его́ зову́т Макси́м.", "His name is Maxim.", "Его́", emptyList())
        assertTrue(!Sentences.stemMatches(other, name))
        assertTrue(!Sentences.stemMatches(inSchool, house))
    }

    @Test
    fun sentenceWordIsTheFocusWhenItIsAWord() {
        val pronoun = word("s1u01w10", "меня́", "me", pos = "pron")
        val name = word("s1u01w11", "зову́т", "call", pos = "verb")
        assertEquals(pronoun, Sentences.wordFor(sentence, listOf(name, pronoun)))
        assertNull(Sentences.wordFor(sentence, listOf(house)))
    }

    @Test
    fun interleaveByUnitAlternatesUnits() {
        val mixed = listOf("a" to 1, "a" to 2, "a" to 3, "b" to 4)
        assertEquals(listOf(1, 4, 2, 3), interleaveByUnit(mixed))
    }

    @Test(expected = IllegalArgumentException::class)
    fun lessonRejectsAnOutOfRangePart() {
        SessionBuilder(Random(1)).lesson(ContentUnits.units.first(), 3, speaking = false)
    }

    @Test
    fun reviewWithNoWordsIsEmpty() {
        val builder = SessionBuilder(Random(1))
        assertEquals(emptyList<Exercise>(), builder.review(emptyList(), emptyList(), emptyList(), { null }, false, 10))
        assertEquals(emptyList<Exercise>(), builder.listening(emptyList(), emptyList(), emptyList(), 0))
    }
}
