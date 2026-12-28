package app.legenda.feature.games.cipher

import app.legenda.core.engine.model.Alphabet
import app.legenda.feature.games.ContentFiles
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CipherPlanTest {

    private val alphabet: Alphabet = Json { ignoreUnknownKeys = true }
        .decodeFromString(Alphabet.serializer(), ContentFiles.read("extras/alphabet.json"))

    @Test
    fun contentCoversThirtyThreeLettersInSixGroups() {
        assertEquals(6, alphabet.groups.size)
        assertEquals(33, alphabet.groups.sumOf { it.letters.size })
    }

    @Test
    fun everyGroupBuildsAValidPlan() {
        alphabet.groups.forEach { group ->
            val items = CipherPlan.build(alphabet, group, Random(group.id.hashCode()))
            val cards = items.filterIsInstance<LetterCard>()
            assertEquals("${group.id} cards in order", group.letters.map { it.id }, cards.map { it.letter.id })

            items.filterIsInstance<Quiz>().forEach { quiz ->
                assertTrue("${group.id} choices", quiz.choices.size in 2..CipherPlan.CHOICES)
                assertEquals("${group.id} unique choices", quiz.choices.size, quiz.choices.map { it.text }.distinct().size)
                assertTrue("${group.id} answer index", quiz.answer in quiz.choices.indices)
                val right = quiz.choices[quiz.answer]
                when (quiz.kind) {
                    QuizKind.LETTER_TO_SOUND -> assertEquals(quiz.target.sound, right.text)
                    QuizKind.SOUND_TO_LETTER, QuizKind.TELL_APART ->
                        assertEquals(quiz.target.upper, right.letter?.upper)
                }
                quiz.choices.forEachIndexed { index, choice ->
                    if (index == quiz.answer) assertEquals("right answer has no note", "", choice.note)
                    else assertTrue("wrong answer explains itself", choice.note.isNotEmpty())
                }
            }

            val decode = items.filterIsInstance<DecodeItem>()
            assertTrue("${group.id} decode words", decode.size in 1..CipherPlan.MAX_DECODE)
            assertTrue(decode.all { item -> group.decode.any { it.ru == item.word.ru } })
            decode.forEach { item ->
                assertEquals("three meanings", 3, item.choices.size)
                assertEquals("meanings differ", 3, item.choices.map { it.lowercase() }.distinct().size)
                assertEquals(item.word.en, item.choices[item.answer])
            }
        }
    }

    @Test
    fun everyTaughtLetterHasATestInItsBatch() {
        alphabet.groups.forEach { group ->
            val items = CipherPlan.build(alphabet, group, Random(7))
            items.filterIsInstance<LetterCard>().forEach { card ->
                val tested = items.filterIsInstance<Quiz>().any { it.target.id == card.letter.id && it.block == card.block }
                assertTrue("${group.id} ${card.letter.upper} is tested in its batch", tested)
            }
        }
    }

    @Test
    fun batchesRunInOrderSoEachCardComesBeforeTheNextBatch() {
        alphabet.groups.forEach { group ->
            val items = CipherPlan.build(alphabet, group, Random(3))
            val blocks = items.filter { it !is DecodeItem }.map { it.block }
            assertEquals("blocks never go back", blocks.sorted(), blocks)
        }
    }

    @Test
    fun batchesHoldTwoOrThreeLetters() {
        for (count in 2..33) {
            val sizes = CipherPlan.batchSizes(count)
            assertEquals(count, sizes.sum())
            assertTrue("batches of $count letters: $sizes", sizes.all { it in 2..3 })
        }
        assertEquals(listOf(3, 2), CipherPlan.batchSizes(5))
        assertEquals(listOf(3, 2, 2), CipherPlan.batchSizes(7))
        assertEquals(listOf(3, 3, 3), CipherPlan.batchSizes(9))
    }

    @Test
    fun tellApartChoicesAreTheLetterAndItsConfusables() {
        val everyone = alphabet.groups.flatMap { it.letters }.associateBy { it.upper }
        alphabet.groups.forEach { group ->
            CipherPlan.build(alphabet, group, Random(11)).filterIsInstance<Quiz>()
                .filter { it.kind == QuizKind.TELL_APART }
                .forEach { quiz ->
                    val allowed = setOf(quiz.target.upper) + quiz.target.confusable
                    val shown = quiz.choices.mapNotNull { it.letter?.upper }
                    assertTrue("only look-alikes of ${quiz.target.upper}", shown.all { it in allowed })
                    assertTrue("every confusable exists", quiz.target.confusable.all { everyone.containsKey(it) })
                }
        }
    }

    @Test
    fun decodeWordsComeFromTheGroupAndAreAtMostEight() {
        alphabet.groups.forEach { group ->
            val items = CipherPlan.build(alphabet, group, Random(5))
            val words = items.filterIsInstance<DecodeItem>().map { it.word.ru }
            assertEquals("no repeats", words.size, words.distinct().size)
            assertTrue(words.size <= 8)
            assertTrue(words.all { ru -> group.decode.any { it.ru == ru } })
        }
    }

    @Test
    fun sameSeedGivesSamePlan() {
        val group = alphabet.groups.first()
        val a = CipherPlan.build(alphabet, group, Random(42))
        val b = CipherPlan.build(alphabet, group, Random(42))
        assertEquals(a, b)
    }

    @Test
    fun signQuizzesUseWhatTheSignDoesNotItsName() {
        val group = alphabet.groups.last()
        val items = CipherPlan.build(alphabet, group, Random(9))
        val quizzes = items.filterIsInstance<Quiz>().filter { it.target.upper == "Ь" || it.target.upper == "Ъ" }
        assertTrue(quizzes.isNotEmpty())
        quizzes.filter { it.kind == QuizKind.LETTER_TO_SOUND }.forEach { quiz ->
            assertTrue(quiz.choices.all { it.letter == null })
        }
        quizzes.filter { it.kind == QuizKind.SOUND_TO_LETTER }.forEach { quiz ->
            assertTrue(quiz.target.sound.startsWith("no sound"))
        }
    }
}
