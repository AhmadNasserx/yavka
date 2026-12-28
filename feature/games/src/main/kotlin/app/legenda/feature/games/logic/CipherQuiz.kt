package app.legenda.feature.games.logic

import app.legenda.core.engine.model.Letter
import app.legenda.core.engine.model.LetterGroup
import kotlin.random.Random

enum class CipherAsk {
    /** Hear a sound, pick the letter. */
    SOUND_TO_LETTER,

    /** See a letter, pick how it sounds. */
    LETTER_TO_SOUND,

    /** See a letter, pick it among letters that look like it. */
    TELL_APART,

    /** Read a real word, pick its meaning. */
    DECODE,
}

/**
 * One question of a cipher group. [prompt] is what is shown, [speak] what the voice reads (empty for
 * none), [options] the answers and [answer] the index of the right one.
 */
data class CipherQuestion(
    val ask: CipherAsk,
    val prompt: String,
    val speak: String,
    val options: List<String>,
    val answer: Int,
    /** Options are Russian letters or words and are set in the Russian type. */
    val russianOptions: Boolean,
)

/** Builds the quick tests of a letter group from the alphabet content. Deterministic for a seed. */
object CipherQuiz {
    const val OPTIONS = 4
    const val DECODE_COUNT = 5

    /** [all] is every letter of the alphabet, the pool for wrong options. */
    fun questions(group: LetterGroup, all: List<Letter>, seed: Long): List<CipherQuestion> {
        val random = Random(seed)
        val pool = all.ifEmpty { group.letters }
        val letters = group.letters.shuffled(random)
        val sounds = letters.map { soundToLetter(it, pool, random) }
        val readings = letters.map { letterToSound(it, pool, random) }
        val apart = letters.filter { it.confusable.isNotEmpty() }.map { tellApart(it, pool, random) }
        val decode = group.decode.shuffled(random).take(DECODE_COUNT).map { pair ->
            val others = (group.decode - pair).map { it.en }.distinct().shuffled(random).take(OPTIONS - 1)
            options(CipherAsk.DECODE, pair.ru, pair.ru, pair.en, others, random, russian = false)
        }
        return interleave(sounds, readings, apart) + decode
    }

    private fun soundToLetter(letter: Letter, pool: List<Letter>, random: Random): CipherQuestion {
        val others = (pool - letter).shuffled(random).take(OPTIONS - 1).map { it.lower }
        return options(CipherAsk.SOUND_TO_LETTER, letter.sound, letter.words.firstOrNull()?.ru.orEmpty(), letter.lower, others, random, russian = true)
    }

    private fun letterToSound(letter: Letter, pool: List<Letter>, random: Random): CipherQuestion {
        val others = (pool - letter).map { it.translit }.filter { it != letter.translit }.distinct().shuffled(random).take(OPTIONS - 1)
        return options(CipherAsk.LETTER_TO_SOUND, "${letter.upper} ${letter.lower}", "", letter.translit, others, random, russian = false)
    }

    private fun tellApart(letter: Letter, pool: List<Letter>, random: Random): CipherQuestion {
        val lookalikes = letter.confusable.filter { it != letter.upper }
        val fill = (pool - letter).map { it.upper }.filter { it !in lookalikes }.shuffled(random)
        val others = (lookalikes + fill).distinct().take(OPTIONS - 1)
        val example = letter.words.firstOrNull()?.ru.orEmpty()
        return options(CipherAsk.TELL_APART, letter.sound, example, letter.upper, others, random, russian = true)
    }

    private fun options(
        ask: CipherAsk,
        prompt: String,
        speak: String,
        right: String,
        others: List<String>,
        random: Random,
        russian: Boolean,
    ): CipherQuestion {
        val all = (others.filter { it != right }.distinct().take(OPTIONS - 1) + right).shuffled(random)
        return CipherQuestion(ask, prompt, speak, all, all.indexOf(right), russian)
    }

    private fun <T> interleave(vararg lists: List<T>): List<T> {
        val out = mutableListOf<T>()
        val longest = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until longest) lists.forEach { list -> list.getOrNull(i)?.let(out::add) }
        return out
    }
}
