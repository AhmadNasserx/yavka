package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState
import app.legenda.core.engine.text.Ru
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SessionPropertyTest {

    private val units = ContentUnits.units
    private val seeds = listOf(1, 7, 42)
    private val allWords = units.flatMap { it.words }

    @Test
    fun allFortyEightUnitsLoad() {
        assertEquals(48, units.size)
        assertEquals(48, units.map { it.id }.distinct().size)
    }

    @Test
    fun everyLessonPartHoldsItsInvariants() {
        val problems = mutableListOf<String>()
        for (seed in seeds) for (speaking in listOf(false, true)) for (unit in units) for (part in 0..2) {
            val list = SessionBuilder(Random(seed)).lesson(unit, part, speaking)
            val where = "${unit.id} part $part speaking=$speaking seed $seed"
            lessonProblems(unit, part, speaking, list).forEach { problems += "$where: $it" }
        }
        assertNoProblems(problems)
    }

    @Test
    fun drillCardsCountDownAndOfferTheAnswer() {
        val problems = mutableListOf<String>()
        for (seed in seeds) for (unit in units) {
            val cards = SessionBuilder(Random(seed)).drill(unit).filterIsInstance<Exercise.DrillCard>()
            val where = "${unit.id} seed $seed"
            if (cards.size != CARD_COUNT) problems += "$where: ${cards.size} cards"
            if (cards.first().limitMs != 9_000L) problems += "$where: first limit ${cards.first().limitMs}"
            if (cards.last().limitMs != 5_000L) problems += "$where: last limit ${cards.last().limitMs}"
            cards.zipWithNext().forEach { (a, b) ->
                if (b.limitMs > a.limitMs) problems += "$where: limit rises"
            }
            val answers = unit.drills.flatMap { it.items.map { item -> item.answer } }.toSet()
            val cues = unit.drills.flatMap { it.items.map { item -> item.cue } }.toSet()
            cards.forEach { card ->
                if (card.choices[card.answer] !in answers) problems += "$where: card ${card.id} answer not in drill"
                if (card.cue !in cues) problems += "$where: card ${card.id} cue not in drill"
                if (card.choices.size !in 2..4) problems += "$where: card ${card.id} has ${card.choices.size} choices"
                if (card.choices.map { Ru.normalize(it) }.toSet().size != card.choices.size) {
                    problems += "$where: card ${card.id} repeats a choice"
                }
            }
            problems += duplicateIds(cards)
            if (unit.drills.size == 2 && cards.size >= 2) {
                if (cards[0].cue != unit.drills[0].items[0].cue || cards[1].cue != unit.drills[1].items[0].cue) {
                    problems += "$where: drills not alternating"
                }
            }
        }
        assertNoProblems(problems)
    }

    @Test
    fun listeningIsAudioFirstAndStaysWithinTheLimit() {
        val problems = mutableListOf<String>()
        for (seed in seeds) for (unit in units) for (limit in listOf(6, 40)) {
            val list = SessionBuilder(Random(seed))
                .listening(unit.words, unit.sentences, allWords, limit)
            val where = "${unit.id} seed $seed limit $limit"
            if (list.size > limit) problems += "$where: ${list.size} items"
            if (limit == 40 && list.size != unit.words.size + unit.sentences.size) {
                problems += "$where: ${list.size} items, expected all"
            }
            list.forEach { ex ->
                when (ex) {
                    is Exercise.ListenPick -> checkOptions(ex.word, Language.RUSSIAN, ex.choices, ex.answer, allWords, where, problems)
                    is Exercise.Build -> if (!ex.audioOnly) problems += "$where: non-dictation build"
                    else -> problems += "$where: ${ex::class.simpleName} is not audio-first"
                }
            }
            problems += duplicateIds(list).map { "$where: $it" }
        }
        assertNoProblems(problems)
    }

    @Test
    fun reviewFormatsFollowStabilityAndRespectTheLimit() {
        val problems = mutableListOf<String>()
        for (seed in seeds) for (speaking in listOf(false, true)) for (limit in listOf(1, 12, 40)) {
            val rnd = Random(seed * 31 + limit)
            val words = allWords.shuffled(rnd).take(30)
            val sentences = units.flatMap { it.sentences }.shuffled(rnd).take(60)
            val states = words.associate { it.id to randomState(rnd) }
            val list = SessionBuilder(Random(seed)).review(words, sentences, allWords, { states[it] }, speaking, limit)
            val where = "seed $seed speaking=$speaking limit $limit"
            if (list.size > limit) problems += "$where: ${list.size} items over limit"
            if (list.isEmpty()) problems += "$where: empty for ${words.size} words"
            problems += duplicateIds(list).map { "$where: $it" }
            list.forEach { ex -> reviewItemProblems(ex, states, sentences, where, problems) }
            if (list.map { unitOf(it) }.distinct().size >= 2) {
                if (unitOf(list[0]) == unitOf(list[1])) problems += "$where: first two items share a unit"
            }
        }
        assertNoProblems(problems)
    }

    @Test
    fun examHasTwentyFourItemsAcrossTheStageWithoutTeachingOrSpeaking() {
        val problems = mutableListOf<String>()
        for (seed in seeds) for (stage in units.map { it.stage }.distinct()) {
            val stageUnits = units.filter { it.stage == stage }
            val list = SessionBuilder(Random(seed)).exam(stageUnits)
            val where = "stage $stage seed $seed"
            if (list.size != EXAM_ITEMS) problems += "$where: ${list.size} items"
            val reached = list.map { unitOf(it) }.toSet()
            if (reached.size < minOf(stageUnits.size, EXAM_ITEMS)) problems += "$where: only ${reached.size} units used"
            val stageWords = stageUnits.flatMap { it.words }
            list.forEach { ex ->
                when (ex) {
                    is Exercise.Teach -> problems += "$where: teaches in exam"
                    is Exercise.Speak -> problems += "$where: speaks in exam"
                    is Exercise.DrillCard -> problems += "$where: drill in exam"
                    is Exercise.PickMeaning -> checkOptions(ex.word, Language.ENGLISH, ex.choices, ex.answer, stageWords, where, problems)
                    is Exercise.PickRussian -> checkOptions(ex.word, Language.RUSSIAN, ex.choices, ex.answer, stageWords, where, problems)
                    is Exercise.ListenPick -> checkOptions(ex.word, Language.RUSSIAN, ex.choices, ex.answer, stageWords, where, problems)
                    is Exercise.Cloze -> checkCloze(ex.sentence, ex.before, ex.choices, ex.answer, ex.after, where, problems)
                    is Exercise.Build -> checkBuild(ex.sentence, ex.tiles, ex.answer, where, problems)
                    else -> Unit
                }
            }
            problems += duplicateIds(list).map { "$where: $it" }
        }
        assertNoProblems(problems)
    }

    @Test
    fun examNeverRepeatsAWordOrSentenceWithinOneExam() {
        val problems = mutableListOf<String>()
        for (seed in seeds) for (stage in units.map { it.stage }.distinct()) {
            val list = SessionBuilder(Random(seed)).exam(units.filter { it.stage == stage })
            val wordIds = list.filter { it is Exercise.PickMeaning || it is Exercise.PickRussian ||
                it is Exercise.ListenPick || it is Exercise.TypeWord }.map { it.wordId }
            val sentenceIds = list.mapNotNull { (it as? Exercise.Cloze)?.sentence?.id ?: (it as? Exercise.Build)?.sentence?.id }
            if (wordIds.toSet().size != wordIds.size) problems += "stage $stage seed $seed repeats a word"
            if (sentenceIds.toSet().size != sentenceIds.size) problems += "stage $stage seed $seed repeats a sentence"
        }
        assertNoProblems(problems)
    }

    @Test
    fun twoExamSeedsDrawDifferentWords() {
        val stageOne = units.filter { it.stage == 1 }
        val first = SessionBuilder(Random(1)).exam(stageOne).mapNotNull { it.wordId }.toSet()
        val second = SessionBuilder(Random(2)).exam(stageOne).mapNotNull { it.wordId }.toSet()
        assertTrue("seeds share every word", first != second)
        assertTrue("seeds share most words", first.intersect(second).size < first.size / 2)
    }

    @Test
    fun everyBuilderIsDeterministicForASeed() {
        for (unit in units.take(12)) {
            assertEquals(
                SessionBuilder(Random(11)).lesson(unit, 1, speaking = true),
                SessionBuilder(Random(11)).lesson(unit, 1, speaking = true),
            )
            assertEquals(
                SessionBuilder(Random(11)).drill(unit),
                SessionBuilder(Random(11)).drill(unit),
            )
        }
        assertEquals(
            SessionBuilder(Random(3)).exam(units.take(10)),
            SessionBuilder(Random(3)).exam(units.take(10)),
        )
    }

    @Test
    fun lessonsVaryWithTheSeed() {
        val differing = units.count { unit ->
            SessionBuilder(Random(1)).lesson(unit, 0, speaking = false) !=
                SessionBuilder(Random(2)).lesson(unit, 0, speaking = false)
        }
        assertTrue("only $differing lessons vary", differing >= units.size / 2)
    }

    private fun lessonProblems(unit: CourseUnit, part: Int, speaking: Boolean, list: List<Exercise>): List<String> {
        val problems = mutableListOf<String>()
        val expected = if (speaking) 22 else 21
        if (list.size !in 18..22) problems += "has ${list.size} items, outside 18..22"
        if (list.size != expected) problems += "has ${list.size} items, expected $expected"
        problems += duplicateIds(list)

        val partWords = unit.words.drop(8 * part).take(8)
        val teachAt = list.withIndex()
            .mapNotNull { (index, ex) -> (ex as? Exercise.Teach)?.let { it.word.id to index } }
            .toMap()
        if (teachAt.keys != partWords.map { it.id }.toSet()) problems += "teaches ${teachAt.keys}, not the part words"
        if (list.count { it is Exercise.Teach } != 8) problems += "${list.count { it is Exercise.Teach }} teach items"

        val tested = mutableSetOf<String>()
        list.forEachIndexed { index, ex ->
            if (ex.expectedMs !in 1_000L..60_000L) problems += "${ex.id} expectedMs ${ex.expectedMs}"
            when (ex) {
                is Exercise.Teach -> {
                    val example = ex.example
                    if (example != null && !Sentences.stemMatches(example, ex.word)) problems += "${ex.id} example misses stem"
                }
                is Exercise.PickMeaning -> wordTest(ex.word, ex.id, index, teachAt, tested, problems).also {
                    checkOptions(ex.word, Language.ENGLISH, ex.choices, ex.answer, unit.words, ex.id, problems)
                }
                is Exercise.PickRussian -> wordTest(ex.word, ex.id, index, teachAt, tested, problems).also {
                    checkOptions(ex.word, Language.RUSSIAN, ex.choices, ex.answer, unit.words, ex.id, problems)
                }
                is Exercise.ListenPick -> wordTest(ex.word, ex.id, index, teachAt, tested, problems).also {
                    checkOptions(ex.word, Language.RUSSIAN, ex.choices, ex.answer, unit.words, ex.id, problems)
                }
                is Exercise.TypeWord -> {
                    wordTest(ex.word, ex.id, index, teachAt, tested, problems)
                    if (!Items(Random(0)).isTypeable(ex.word)) problems += "${ex.id} types an over-long phrase"
                }
                is Exercise.Match -> {
                    if (ex.pairs.size != 5) problems += "${ex.id} has ${ex.pairs.size} pairs"
                    if (ex.pairs.map { Ru.normalize(it.ru) }.toSet().size != ex.pairs.size) problems += "${ex.id} repeats a Russian word"
                    if (ex.pairs.any { pair -> partWords.none { it.id == pair.id } }) problems += "${ex.id} pairs outside the part"
                }
                is Exercise.Cloze -> checkCloze(ex.sentence, ex.before, ex.choices, ex.answer, ex.after, ex.id, problems)
                is Exercise.Build -> checkBuild(ex.sentence, ex.tiles, ex.answer, ex.id, problems)
                is Exercise.Speak -> if (!speaking) problems += "${ex.id} speaks when speaking is off"
                is Exercise.DrillCard -> problems += "${ex.id} drill card in a lesson"
            }
            if (ex is Exercise.Cloze || ex is Exercise.Build || ex is Exercise.Speak) {
                val sentence = when (ex) {
                    is Exercise.Cloze -> ex.sentence
                    is Exercise.Build -> ex.sentence
                    is Exercise.Speak -> ex.sentence
                    else -> null
                }
                val wordId = ex.wordId
                if (sentence != null && wordId != null) {
                    val word = unit.words.firstOrNull { it.id == wordId }
                    if (word == null || !Sentences.containsWord(sentence, word)) problems += "${ex.id} wordId not in sentence"
                }
            }
        }

        if (list.count { it is Exercise.Match } != 1) problems += "match count is not one"
        val sentenceItems = list.count { it is Exercise.Cloze || it is Exercise.Build }
        if (sentenceItems != 4) problems += "$sentenceItems sentence items, expected 4"
        if (list.count { it is Exercise.Build && it.audioOnly } != 1) problems += "dictation count is not one"
        val wordTests = list.count { it is Exercise.PickMeaning || it is Exercise.PickRussian || it is Exercise.ListenPick || it is Exercise.TypeWord }
        if (wordTests != 8) problems += "$wordTests word tests, expected 8"
        return problems
    }

    private fun wordTest(
        word: Word,
        id: String,
        index: Int,
        teachAt: Map<String, Int>,
        tested: MutableSet<String>,
        problems: MutableList<String>,
    ) {
        val taught = teachAt[word.id]
        when {
            taught == null || taught >= index -> problems += "$id tested before it is taught"
            index - taught < 2 -> problems += "$id tested right after teaching"
        }
        if (!tested.add(word.id)) problems += "$id tests ${word.id} twice"
    }

    private fun reviewItemProblems(
        ex: Exercise,
        states: Map<String, MemoryState?>,
        sentences: List<Sentence>,
        where: String,
        problems: MutableList<String>,
    ) {
        val wordId = ex.wordId ?: return
        val stability = states[wordId]?.stability
        val weak = stability == null || stability < 2.0
        val strong = stability != null && stability >= 12.0
        when (ex) {
            is Exercise.PickMeaning -> if (!weak) problems += "$where: ${ex.id} meaning test for stability $stability"
            is Exercise.ListenPick -> if (stability == null || !(stability >= 2.0 && stability < 12.0)) {
                problems += "$where: ${ex.id} listening test for stability $stability"
            }
            is Exercise.PickRussian -> if (weak || (strong && Items(Random(0)).isTypeable(allWords.first { it.id == wordId }))) {
                problems += "$where: ${ex.id} wrong tier for stability $stability"
            }
            is Exercise.TypeWord -> if (!strong) problems += "$where: ${ex.id} typing for stability $stability"
            is Exercise.Cloze, is Exercise.Build, is Exercise.Speak -> if (!strong) problems += "$where: ${ex.id} sentence for weak word"
            is Exercise.Teach -> Unit
            else -> problems += "$where: ${ex.id} unexpected ${ex::class.simpleName}"
        }
        if (ex is Exercise.PickMeaning || ex is Exercise.PickRussian || ex is Exercise.ListenPick) {
            val word = allWords.firstOrNull { it.id == wordId } ?: return
            val language = if (ex is Exercise.PickMeaning) Language.ENGLISH else Language.RUSSIAN
            val choices = when (ex) {
                is Exercise.PickMeaning -> ex.choices
                is Exercise.PickRussian -> ex.choices
                is Exercise.ListenPick -> ex.choices
                else -> emptyList()
            }
            val answer = when (ex) {
                is Exercise.PickMeaning -> ex.answer
                is Exercise.PickRussian -> ex.answer
                is Exercise.ListenPick -> ex.answer
                else -> 0
            }
            checkOptions(word, language, choices, answer, allWords, ex.id, problems)
        }
        if (ex is Exercise.Cloze || ex is Exercise.Build || ex is Exercise.Speak) {
            val word = allWords.firstOrNull { it.id == wordId } ?: return
            if (sentences.none { Sentences.containsWord(it, word) }) problems += "$where: ${ex.id} has no sentence with $wordId"
        }
    }

    private fun checkOptions(
        target: Word,
        language: Language,
        choices: List<String>,
        answer: Int,
        lookup: List<Word>,
        label: String,
        problems: MutableList<String>,
    ) {
        val correct = if (language == Language.ENGLISH) target.en else target.ru
        if (choices.size !in 2..4) problems += "$label has ${choices.size} choices"
        if (answer !in choices.indices) {
            problems += "$label answer index $answer out of range"
            return
        }
        if (choices[answer] != correct) problems += "$label answer text is ${choices[answer]}"
        val keys = choices.map { if (language == Language.ENGLISH) it.lowercase() else Ru.normalize(it) }
        if (keys.toSet().size != choices.size) problems += "$label repeats a choice"
        choices.forEachIndexed { index, text ->
            if (index == answer) return@forEachIndexed
            val other = lookup.firstOrNull { (if (language == Language.ENGLISH) it.en else it.ru) == text } ?: return@forEachIndexed
            if (meaningParts(other.en).intersect(meaningParts(target.en)).isNotEmpty()) {
                problems += "$label distractor '$text' overlaps the meaning of ${target.ru}"
            }
            if (Ru.normalize(other.ru) == Ru.normalize(target.ru)) problems += "$label distractor repeats ${target.ru}"
        }
    }

    private fun checkCloze(
        sentence: Sentence,
        before: String,
        choices: List<String>,
        answer: Int,
        after: String,
        label: String,
        problems: MutableList<String>,
    ) {
        if (before + choices.getOrElse(answer) { "" } + after != sentence.ru) problems += "$label does not rebuild ${sentence.id}"
        if (choices.getOrElse(answer) { "" }.let { Ru.normalize(it) } != Ru.normalize(sentence.focus)) {
            problems += "$label answer is not the focus of ${sentence.id}"
        }
        if (choices.size !in 2..4) problems += "$label has ${choices.size} cloze choices"
        if (choices.map { Ru.normalize(it) }.toSet().size != choices.size) problems += "$label repeats a cloze choice"
        if (before.isNotEmpty() && isWordChar(before.last())) problems += "$label splits a word"
        if (after.isNotEmpty() && isWordChar(after.first())) problems += "$label splits a word"
    }

    private fun checkBuild(
        sentence: Sentence,
        tiles: List<String>,
        answer: List<String>,
        label: String,
        problems: MutableList<String>,
    ) {
        if (answer != Ru.tokens(sentence.ru)) problems += "$label answer is not the sentence"
        val remaining = tiles.toMutableList()
        answer.forEach { token -> if (!remaining.remove(token)) problems += "$label lacks tile $token" }
        val answerKeys = answer.map { Ru.normalize(it) }.toSet()
        remaining.forEach { extra ->
            if (Ru.normalize(extra) in answerKeys) problems += "$label distractor $extra equals an answer token"
        }
        val usable = sentence.distractors.flatMap { Ru.tokens(it) }
            .map { Ru.normalize(it) }
            .filter { it.isNotEmpty() && it !in answerKeys }
            .distinct()
            .size
        if (remaining.size != minOf(3, usable)) {
            problems += "$label has ${remaining.size} distractor tiles, expected ${minOf(3, usable)}"
        }
        if (answer.size >= 2 && answer.toSet().size == answer.size && tiles.filter { it in answer } == answer) {
            problems += "$label tiles are already in order"
        }
    }

    private fun unitOf(ex: Exercise): String = when (ex) {
        is Exercise.Cloze -> ex.sentence.id.take(5)
        is Exercise.Build -> ex.sentence.id.take(5)
        is Exercise.Speak -> ex.sentence.id.take(5)
        else -> ex.wordId?.take(5).orEmpty()
    }

    private fun duplicateIds(list: List<Exercise>): List<String> =
        list.groupBy { it.id }.filter { it.value.size > 1 }.keys.map { "duplicate id $it" }

    private fun randomState(rnd: Random): MemoryState? = when (rnd.nextInt(4)) {
        0 -> null
        1 -> MemoryState(0.5, 5.0, 2, 1, 0L, 0L)
        2 -> MemoryState(5.0, 5.0, 3, 0, 0L, 0L)
        else -> MemoryState(30.0, 4.0, 6, 0, 0L, 0L)
    }

    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '\u0301' || c == '-' || c == '\''

    private fun assertNoProblems(problems: List<String>) {
        assertTrue(
            "${problems.size} problems:\n" + problems.take(MAX_REPORTED).joinToString("\n"),
            problems.isEmpty(),
        )
    }

    private companion object {
        const val CARD_COUNT = 12
        const val EXAM_ITEMS = 24
        const val MAX_REPORTED = 60
    }
}
