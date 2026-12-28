package app.legenda.core.engine.session

import app.legenda.core.engine.model.Word
import app.legenda.core.engine.text.Ru
import kotlin.math.abs
import kotlin.random.Random

internal enum class Language { ENGLISH, RUSSIAN }

/** Choice texts for one exercise and the index of the correct one. */
internal class Options(val choices: List<String>, val answer: Int)

/** Builds shuffled choices of up to four options, with distractors that cannot be confused with the target. */
internal class Choices(private val random: Random) {

    private class Info(val ruKey: String, val enKey: String, val parts: Set<String>, val length: Int)

    private val infoById = HashMap<String, Info>()

    fun forWord(target: Word, language: Language, candidates: List<Word>): Options? {
        val targetInfo = info(target)
        val targetKey = keyOf(targetInfo, language)
        val distractors = candidates
            .filter { it.id != target.id && compatible(targetInfo, info(it), targetKey, language) }
            .shuffled(random)
            .sortedWith(compareBy<Word>({ if (it.pos == target.pos) 0 else 1 }, { gap(targetInfo, info(it), language) }))
            .distinctBy { keyOf(info(it), language) }
            .take(MAX_DISTRACTORS)
        if (distractors.isEmpty()) return null
        return arrange(textOf(target, language), distractors.map { textOf(it, language) })
    }

    fun forTexts(target: String, distractors: List<String>): Options? {
        val targetKey = Ru.normalize(target)
        val picked = distractors
            .map { it.trim() }
            .filter { Ru.normalize(it).isNotEmpty() && Ru.normalize(it) != targetKey }
            .distinctBy { Ru.normalize(it) }
            .take(MAX_DISTRACTORS)
        if (picked.isEmpty()) return null
        return arrange(target, picked)
    }

    private fun arrange(target: String, distractors: List<String>): Options {
        val all = distractors + target
        val order = all.indices.shuffled(random)
        return Options(order.map { all[it] }, order.indexOf(all.lastIndex))
    }

    private fun info(word: Word): Info = infoById.getOrPut(word.id) {
        Info(
            ruKey = Ru.normalize(word.ru),
            enKey = word.en.trim().lowercase(),
            parts = meaningParts(word.en),
            length = Ru.strip(word.ru).length,
        )
    }

    private fun compatible(target: Info, other: Info, targetKey: String, language: Language): Boolean =
        keyOf(other, language) != targetKey &&
            other.ruKey != target.ruKey &&
            other.parts.none { it in target.parts }

    private fun gap(target: Info, other: Info, language: Language): Int =
        if (language == Language.RUSSIAN) abs(target.length - other.length) else 0

    private fun keyOf(info: Info, language: Language): String =
        if (language == Language.ENGLISH) info.enKey else info.ruKey

    private fun textOf(word: Word, language: Language): String =
        if (language == Language.ENGLISH) word.en else word.ru

    private companion object {
        const val MAX_DISTRACTORS = 3
    }
}

private val MEANING_NOTE = Regex("\\([^)]*\\)")

/** The separate senses of an English gloss: "to be (formal), exist" gives {be, exist}. */
internal fun meaningParts(english: String): Set<String> =
    english.replace(MEANING_NOTE, " ")
        .split(',', ';', '/')
        .map { it.trim().lowercase().removePrefix("to ").trim() }
        .filter { it.isNotEmpty() }
        .toSet()
