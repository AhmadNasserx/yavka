package app.legenda.feature.games.cipher

import app.legenda.core.engine.model.Alphabet
import app.legenda.core.engine.model.Letter
import app.legenda.core.engine.model.LetterGroup
import app.legenda.core.engine.model.Pair2
import kotlin.random.Random

/**
 * Turns one letter group into the ordered steps of a guided session: a card for each letter of a
 * batch, quick tests on that batch and on a few earlier letters, then the decode words.
 */
object CipherPlan {
    const val MAX_DECODE = 8
    const val CHOICES = 4
    private const val REVIEWS_PER_BATCH = 3
    private const val MEANING_DISTRACTORS = 2

    fun build(alphabet: Alphabet, group: LetterGroup, random: Random = Random.Default): List<CipherItem> {
        val everyLetter = alphabet.groups.flatMap { it.letters }
        val byUpper = everyLetter.associateBy { it.upper }
        val letters = group.letters
        val meanings = alphabet.groups.flatMap { g -> g.decode.map { it.en } }
        val items = mutableListOf<CipherItem>()
        var start = 0
        batchSizes(letters.size).forEachIndexed { block, size ->
            val batch = letters.subList(start, start + size)
            val taught = letters.subList(0, start + size)
            val earlier = letters.subList(0, start)
            batch.forEach { items += LetterCard(it, block) }
            val tests = mutableListOf<Quiz>()
            batch.forEachIndexed { offset, letter ->
                val kind = QuizKind.entries[(start + offset) % QuizKind.entries.size]
                tests += quiz(kind, letter, taught, everyLetter, byUpper, block, random)
            }
            earlier.shuffled(random).take(REVIEWS_PER_BATCH).forEach { letter ->
                val kind = QuizKind.entries.random(random)
                tests += quiz(kind, letter, taught, everyLetter, byUpper, block, random)
            }
            items += tests.shuffled(random)
            start += size
        }
        val decodeBlock = batchSizes(letters.size).size
        group.decode.shuffled(random).take(MAX_DECODE).forEach { word ->
            items += decodeItem(word, group, meanings, decodeBlock, random)
        }
        return items
    }

    /** Batches of three, with 2 and 2 instead of 3 and 1, so every batch has two or three letters. */
    internal fun batchSizes(count: Int): List<Int> {
        val sizes = mutableListOf<Int>()
        var left = count
        while (left > 0) {
            val take = when {
                left == 4 -> 2
                left <= 3 -> left
                else -> 3
            }
            sizes += take
            left -= take
        }
        return sizes
    }

    private fun quiz(
        kind: QuizKind,
        target: Letter,
        taught: List<Letter>,
        everyLetter: List<Letter>,
        byUpper: Map<String, Letter>,
        block: Int,
        random: Random,
    ): Quiz = when {
        kind == QuizKind.LETTER_TO_SOUND -> soundQuiz(target, taught, everyLetter, block, random)
        kind == QuizKind.TELL_APART && target.confusable.isNotEmpty() -> {
            val look = target.confusable.mapNotNull { byUpper[it] }.filter { it.upper != target.upper }
            letterQuiz(QuizKind.TELL_APART, target, look, block, random)
        }
        else -> letterQuiz(QuizKind.SOUND_TO_LETTER, target, letterPool(target, taught, everyLetter, random), block, random)
    }

    private fun letterQuiz(kind: QuizKind, target: Letter, distractors: List<Letter>, block: Int, random: Random): Quiz {
        val options = (listOf(target) + distractors.take(CHOICES - 1))
            .distinctBy { it.upper }
            .shuffled(random)
        val choices = options.map { option ->
            Choice(
                text = "${option.upper} ${option.lower}",
                letter = option,
                note = if (option.upper == target.upper) "" else "${option.upper} is ${option.sound}. ${target.upper} is ${target.sound}.",
            )
        }
        return Quiz(kind, target, choices, options.indexOfFirst { it.upper == target.upper }, block)
    }

    private fun soundQuiz(target: Letter, taught: List<Letter>, everyLetter: List<Letter>, block: Int, random: Random): Quiz {
        val others = (taught.shuffled(random) + everyLetter.shuffled(random))
            .filter { it.upper != target.upper }
            .map { it.sound }
            .filter { it != target.sound }
            .distinct()
            .take(CHOICES - 1)
        val options = (listOf(target.sound) + others).shuffled(random)
        val choices = options.map { text ->
            Choice(text, null, if (text == target.sound) "" else "${target.upper} is ${target.sound}.")
        }
        return Quiz(QuizKind.LETTER_TO_SOUND, target, choices, options.indexOf(target.sound), block)
    }

    /** Letters already taught in this group come first, so the distractors are things the learner has seen. */
    private fun letterPool(target: Letter, taught: List<Letter>, everyLetter: List<Letter>, random: Random): List<Letter> {
        val near = taught.filter { it.upper != target.upper }.shuffled(random)
        val far = everyLetter
            .filter { it.upper != target.upper && near.none { n -> n.upper == it.upper } }
            .shuffled(random)
        return (near + far).take(CHOICES - 1)
    }

    private fun decodeItem(word: Pair2, group: LetterGroup, meanings: List<String>, block: Int, random: Random): DecodeItem {
        val own = group.decode.map { it.en }.filter { it != word.en }
        val others = (own.shuffled(random) + meanings.shuffled(random))
            .filter { !it.equals(word.en, ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .take(MEANING_DISTRACTORS)
        val options = (listOf(word.en) + others).shuffled(random)
        return DecodeItem(word, options, options.indexOf(word.en), block)
    }
}
