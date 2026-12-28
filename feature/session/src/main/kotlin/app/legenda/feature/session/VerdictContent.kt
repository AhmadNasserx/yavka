package app.legenda.feature.session

import app.legenda.core.engine.session.Exercise

/** Words for the verdict sheet. The sheet draws them; the answer and play button come from the item. */
internal data class VerdictText(
    val title: String,
    val detail: String?,
    val answerRu: String? = null,
    val answerEn: String? = null,
    val playRu: String? = null,
    val pairs: List<Pair<String, String>> = emptyList(),
)

internal fun verdictText(item: Exercise, outcome: Outcome, praise: Int?): VerdictText {
    val line = praise?.let { Praises.all.getOrNull(it) } ?: Praises.all.first()
    return when {
        outcome.timedOut -> when (item) {
            is Exercise.DrillCard -> VerdictText("Too slow.", null, answerRu = item.choices[item.answer])
            else -> VerdictText("Too slow.", null)
        }
        outcome.correct -> correctText(item, outcome, line)
        else -> wrongText(item, outcome)
    }
}

private fun correctText(item: Exercise, outcome: Outcome, line: Praise): VerdictText = when {
    outcome.retried -> VerdictText("Better on the second try.", null)
    outcome.typo && item is Exercise.TypeWord ->
        VerdictText("Almost. Here is the spelling.", null, answerRu = item.word.ru, answerEn = item.word.en, playRu = item.word.ru)
    else -> VerdictText(line.ru, line.en)
}

private fun wrongText(item: Exercise, outcome: Outcome): VerdictText = when (item) {
    is Exercise.PickMeaning -> VerdictText(
        "Not quite.", item.word.hint,
        answerRu = item.word.ru, answerEn = item.word.en, playRu = item.word.ru,
    )
    is Exercise.PickRussian -> VerdictText(
        "Not quite.", item.word.hint,
        answerRu = item.word.ru, answerEn = item.word.en, playRu = item.word.ru,
    )
    is Exercise.ListenPick -> VerdictText(
        "Not quite.", item.word.hint,
        answerRu = item.word.ru, answerEn = item.word.en, playRu = item.word.ru,
    )
    is Exercise.TypeWord -> VerdictText(
        "Not quite.", item.word.hint,
        answerRu = item.word.ru, answerEn = item.word.en, playRu = item.word.ru,
    )
    is Exercise.Cloze -> VerdictText(
        "Not quite.", "The form that fits here is ${item.sentence.focus}.",
        answerRu = item.sentence.focus, answerEn = item.sentence.en, playRu = item.sentence.ru,
    )
    is Exercise.Build -> if (outcome.reordered) {
        VerdictText(
            "Right words, another order.", "Russian allows some shuffling. This is the neutral order.",
            answerRu = item.sentence.ru, answerEn = item.sentence.en, playRu = item.sentence.ru,
        )
    } else {
        VerdictText(
            "Not quite.", null,
            answerRu = item.sentence.ru, answerEn = item.sentence.en, playRu = item.sentence.ru,
        )
    }
    is Exercise.Speak -> VerdictText(
        "Not quite this time.", null,
        answerRu = item.sentence.ru, answerEn = item.sentence.en, playRu = item.sentence.ru,
    )
    is Exercise.Match -> VerdictText(
        "Some pairs were swapped.", null,
        pairs = item.pairs.map { it.ru to it.en },
    )
    is Exercise.DrillCard -> VerdictText("Not quite.", null, answerRu = item.choices[item.answer])
    is Exercise.Teach -> VerdictText("", null)
}
