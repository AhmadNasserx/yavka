package app.legenda.core.engine.session

import app.legenda.core.engine.model.DrillModel
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.text.Ru
import kotlin.random.Random

internal object Timing {
    const val TEACH_MS = 6_000L
    const val CHOICE_MS = 4_000L
    const val TYPE_MS = 7_000L
    const val CLOZE_MS = 5_000L
    const val MATCH_MS = 25_000L
    const val LISTEN_MS = 4_000L
    const val TYPE_PHRASE_LIMIT = 16

    fun build(answerTokens: Int): Long = 3_000L + 1_500L * answerTokens

    fun speak(tokens: Int): Long = 5_000L + 1_000L * tokens
}

/** Makes single exercises; each returns null when the content cannot support it. */
internal class Items(private val random: Random) {
    private val choices = Choices(random)

    fun teach(id: String, word: Word, example: Sentence?): Exercise.Teach =
        Exercise.Teach(id = id, wordId = word.id, expectedMs = Timing.TEACH_MS, word = word, example = example)

    fun meaning(id: String, word: Word, candidates: List<Word>): Exercise.PickMeaning? =
        choices.forWord(word, Language.ENGLISH, candidates)?.let {
            Exercise.PickMeaning(id, word.id, Timing.CHOICE_MS, word, it.choices, it.answer)
        }

    fun russian(id: String, word: Word, candidates: List<Word>): Exercise.PickRussian? =
        choices.forWord(word, Language.RUSSIAN, candidates)?.let {
            Exercise.PickRussian(id, word.id, Timing.CHOICE_MS, word, it.choices, it.answer)
        }

    fun listen(id: String, word: Word, candidates: List<Word>): Exercise.ListenPick? =
        choices.forWord(word, Language.RUSSIAN, candidates)?.let {
            Exercise.ListenPick(id, word.id, Timing.LISTEN_MS, word, it.choices, it.answer)
        }

    fun typed(id: String, word: Word): Exercise.TypeWord? =
        if (isTypeable(word)) Exercise.TypeWord(id, word.id, Timing.TYPE_MS, word) else null

    fun match(id: String, words: List<Word>): Exercise.Match =
        Exercise.Match(id = id, wordId = null, expectedMs = Timing.MATCH_MS, pairs = words)

    fun cloze(id: String, sentence: Sentence, wordId: String?): Exercise.Cloze? {
        val range = Sentences.focusRange(sentence) ?: return null
        val options = choices.forTexts(sentence.ru.substring(range), sentence.distractors) ?: return null
        return Exercise.Cloze(
            id = id,
            wordId = wordId,
            expectedMs = Timing.CLOZE_MS,
            sentence = sentence,
            before = sentence.ru.substring(0, range.first),
            after = sentence.ru.substring(range.last + 1),
            choices = options.choices,
            answer = options.answer,
        )
    }

    fun build(id: String, sentence: Sentence, wordId: String?, audioOnly: Boolean): Exercise.Build? {
        val tiles = Sentences.tiles(sentence, random) ?: return null
        return Exercise.Build(
            id = id,
            wordId = wordId,
            expectedMs = Timing.build(tiles.answer.size),
            sentence = sentence,
            tiles = tiles.tiles,
            answer = tiles.answer,
            audioOnly = audioOnly,
        )
    }

    fun speak(id: String, sentence: Sentence, wordId: String?): Exercise.Speak =
        Exercise.Speak(
            id = id,
            wordId = wordId,
            expectedMs = Timing.speak(Sentences.tokens(sentence.ru).size),
            sentence = sentence,
        )

    fun drillCard(
        id: String,
        instruction: String,
        model: DrillModel,
        cue: String,
        options: Options,
        limitMs: Long,
    ): Exercise.DrillCard = Exercise.DrillCard(
        id = id,
        wordId = null,
        expectedMs = limitMs / 2,
        instruction = instruction,
        model = model,
        cue = cue,
        choices = options.choices,
        answer = options.answer,
        limitMs = limitMs,
    )

    fun isTypeable(word: Word): Boolean {
        val phraseLike = word.pos == "phrase" || word.ru.contains(' ')
        return !phraseLike || Ru.strip(word.ru).length <= Timing.TYPE_PHRASE_LIMIT
    }
}

/** Groups by unit and deals one item per unit in turn, so neighbours come from different units where possible. */
internal fun <T> interleaveByUnit(items: List<Pair<String, T>>): List<T> {
    val groups = items.groupBy({ it.first }, { it.second }).values.toList()
    val rounds = groups.maxOfOrNull { it.size } ?: 0
    return (0 until rounds).flatMap { round -> groups.mapNotNull { it.getOrNull(round) } }
}

internal fun <T> alternate(first: List<T>, second: List<T>): List<T> {
    val rounds = maxOf(first.size, second.size)
    return (0 until rounds).flatMap { listOfNotNull(first.getOrNull(it), second.getOrNull(it)) }
}
