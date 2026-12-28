package app.legenda.feature.session

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.audio.Audio
import app.legenda.core.audio.Effect
import app.legenda.core.audio.Haptic
import app.legenda.core.audio.ListenResult
import app.legenda.core.audio.TtsStatus
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.srs.MemoryState
import app.legenda.core.engine.session.SessionBuilder
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.text.AnswerChecker
import app.legenda.core.engine.text.SpeechScore
import app.legenda.core.engine.text.SpeechScorer
import app.legenda.core.engine.text.Verdict
import app.legenda.feature.session.logic.Outcome
import app.legenda.feature.session.logic.SessionRun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class SessionStage { LOADING, EMPTY, FAILED, RUN, SAVING, SAVE_FAILED, DONE }

/** The verdict on the current exercise, shown in the sheet. */
data class SessionVerdict(
    val outcome: Outcome,
    val title: String,
    val detail: String?,
    /** Russian to play from the sheet, if any. */
    val play: String?,
)

data class SessionUi(
    val stage: SessionStage = SessionStage.LOADING,
    val exercise: Exercise? = null,
    /** Bumps for every exercise shown, also when a returning item repeats, so screens reset their input. */
    val turn: Int = 0,
    val progress: Float = 0f,
    val combo: Int = 0,
    val comboShown: Int? = null,
    val verdict: SessionVerdict? = null,
    val chosen: Int? = null,
    val typed: String = "",
    val built: List<Int> = emptyList(),
    val speakOn: Boolean = true,
    val canRecognize: Boolean = false,
    val listening: Boolean = false,
    val level: Float = 0f,
    val score: SpeechScore? = null,
    val playing: Boolean = false,
    val voice: TtsStatus = TtsStatus.CHECKING,
    val confirmLeave: Boolean = false,
    val result: SessionResult? = null,
    val reward: SessionReward? = null,
    val labelTitle: String? = null,
)

class SessionViewModel(
    private val route: Route.Session,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {
    private val mutable = MutableStateFlow(SessionUi())
    val ui: StateFlow<SessionUi> = mutable.asStateFlow()

    private var run: SessionRun? = null
    private var shownAt = 0L
    private var activeMs = 0L
    private var activeSince: Long? = null
    private var playJob: Job? = null
    private var listenJob: Job? = null
    private var unitTitleRu: String? = null

    init {
        viewModelScope.launch { audio.ttsStatus.collect { status -> mutable.value = mutable.value.copy(voice = status) } }
        load()
    }

    fun load() {
        mutable.value = mutable.value.copy(stage = SessionStage.LOADING)
        viewModelScope.launch {
            try {
                val speaking = graph.settings.settings.first().speaking
                val exercises = build(speaking)
                if (exercises.isEmpty()) {
                    mutable.value = mutable.value.copy(stage = SessionStage.EMPTY)
                    return@launch
                }
                run = SessionRun(exercises)
                resume()
                mutable.value = mutable.value.copy(speakOn = speaking, canRecognize = audio.canRecognize)
                show()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(stage = SessionStage.FAILED)
            }
        }
    }

    private suspend fun build(speaking: Boolean): List<Exercise> {
        val builder = SessionBuilder(Random(Random.nextLong()))
        val index = graph.course.index()
        return when (route.kind) {
            SessionKind.LESSON -> {
                val unit = unitOf(route.unitId)
                builder.lesson(unit, SessionRun.lessonPart(route.step) ?: 0, speaking)
            }
            SessionKind.DRILL -> builder.drill(unitOf(route.unitId))
            SessionKind.REVIEW, SessionKind.QUICK -> {
                val limit = if (route.kind == SessionKind.QUICK) QUICK_LIMIT else REVIEW_LIMIT
                val due = graph.progress.due(limit)
                val states: Map<String, MemoryState> = due.associate { it.word.id to it.state }
                val words = due.map { it.word }
                builder.review(words, sentencesOf(words.map { it.unitId }), index.words, { states[it] }, speaking, limit)
            }
            SessionKind.LISTENING -> {
                val words = graph.progress.learned().map { it.word }.shuffled().take(LISTEN_LIMIT)
                builder.listening(words, sentencesOf(words.map { it.unitId }), index.words, LISTEN_LIMIT)
            }
            SessionKind.EXAM -> {
                val stage = index.stages.first { it.number == (route.stage ?: 1) }
                builder.exam(stage.units.map { graph.course.unit(it.id) })
            }
        }
    }

    private suspend fun unitOf(id: String?): CourseUnit {
        val unit = graph.course.unit(requireNotNull(id) { "This session needs a unit" })
        unitTitleRu = unit.titleRu
        return unit
    }

    private suspend fun sentencesOf(unitIds: List<String>) =
        unitIds.distinct().flatMap { graph.course.unit(it).sentences }

    private fun show() {
        val current = run ?: return
        val exercise = current.current
        if (exercise == null) {
            end()
            return
        }
        if (exercise is Exercise.Speak && !mutable.value.speakOn) {
            current.answer(Outcome.SKIPPED, 0)
            show()
            return
        }
        shownAt = now()
        mutable.value = mutable.value.copy(
            stage = SessionStage.RUN,
            exercise = exercise,
            turn = mutable.value.turn + 1,
            progress = current.progress,
            verdict = null,
            chosen = null,
            typed = "",
            built = emptyList(),
            score = null,
            level = 0f,
        )
        when (exercise) {
            is Exercise.Teach -> play(exercise.word.ru)
            is Exercise.PickMeaning -> play(exercise.word.ru)
            is Exercise.ListenPick -> play(exercise.word.ru)
            is Exercise.Build -> if (exercise.audioOnly) play(exercise.sentence.ru)
            is Exercise.Speak -> play(exercise.sentence.ru)
            else -> Unit
        }
    }

    /** Plays Russian; [slow] is the slow button beside every play. */
    fun play(text: String, slow: Boolean = false) {
        if (text.isBlank() || mutable.value.voice != TtsStatus.READY) return
        listenJob?.cancel()
        playJob?.cancel()
        audio.stop()
        run?.heard()
        playJob = viewModelScope.launch {
            mutable.value = mutable.value.copy(playing = true)
            try {
                audio.speak(text, rate = if (slow) SLOW_RATE else 1f)
            } finally {
                mutable.value = mutable.value.copy(playing = false)
            }
        }
    }

    fun gotIt() {
        val current = run ?: return
        if (current.current !is Exercise.Teach) return
        current.seen()
        show()
    }

    fun choose(index: Int) {
        val state = mutable.value
        if (state.verdict != null) return
        val exercise = state.exercise ?: return
        val (answer, choices) = when (exercise) {
            is Exercise.PickMeaning -> exercise.answer to exercise.choices
            is Exercise.PickRussian -> exercise.answer to exercise.choices
            is Exercise.ListenPick -> exercise.answer to exercise.choices
            is Exercise.Cloze -> exercise.answer to exercise.choices
            is Exercise.DrillCard -> exercise.answer to exercise.choices
            else -> return
        }
        mutable.value = state.copy(chosen = index)
        val right = index == answer
        finishItem(if (right) Outcome.RIGHT else Outcome.WRONG, rightAnswer = choices[answer], play = playOf(exercise))
    }

    /** A drill card ran out of time: it shows the answer and counts as slow, nothing more. */
    fun timedOut() {
        val exercise = mutable.value.exercise as? Exercise.DrillCard ?: return
        if (mutable.value.verdict != null) return
        finishItem(Outcome.CLOSE, rightAnswer = exercise.choices[exercise.answer], play = null, timeOut = true)
    }

    fun type(ch: Char) {
        val state = mutable.value
        if (state.verdict == null && state.typed.length < MAX_TYPED) mutable.value = state.copy(typed = state.typed + ch)
    }

    fun backspace() {
        val state = mutable.value
        if (state.verdict == null) mutable.value = state.copy(typed = state.typed.dropLast(1))
    }

    fun place(tile: Int) {
        val state = mutable.value
        if (state.verdict == null && tile !in state.built) mutable.value = state.copy(built = state.built + tile)
    }

    fun unplace(position: Int) {
        val state = mutable.value
        if (state.verdict == null && position in state.built.indices) {
            mutable.value = state.copy(built = state.built.filterIndexed { i, _ -> i != position })
        }
    }

    /** The check button of Type and Build. */
    fun check() {
        val state = mutable.value
        if (state.verdict != null) return
        when (val exercise = state.exercise) {
            is Exercise.TypeWord -> {
                if (state.typed.isBlank()) return
                val outcome = when (AnswerChecker.check(state.typed, exercise.word.ru)) {
                    Verdict.EXACT -> Outcome.RIGHT
                    Verdict.TYPO -> Outcome.CLOSE
                    Verdict.WRONG -> Outcome.WRONG
                }
                finishItem(outcome, rightAnswer = exercise.word.ru, play = exercise.word.ru)
            }
            is Exercise.Build -> {
                if (state.built.isEmpty()) return
                val given = state.built.map { exercise.tiles[it] }
                val right = given == exercise.answer
                finishItem(if (right) Outcome.RIGHT else Outcome.WRONG, rightAnswer = exercise.sentence.ru, play = exercise.sentence.ru)
            }
            else -> Unit
        }
    }

    /** Match reports once every pair is found, with the number of wrong taps on the way. */
    fun matched(mistakes: Int) {
        val exercise = mutable.value.exercise as? Exercise.Match ?: return
        if (mutable.value.verdict != null) return
        val outcome = when {
            mistakes == 0 -> Outcome.RIGHT
            mistakes <= 1 -> Outcome.CLOSE
            else -> Outcome.WRONG
        }
        val answer = exercise.pairs.joinToString(", ") { "${it.ru} = ${it.en}" }
        finishItem(outcome, rightAnswer = answer, play = null)
    }

    fun speak() {
        val exercise = mutable.value.exercise as? Exercise.Speak ?: return
        if (mutable.value.verdict != null || mutable.value.listening) return
        playJob?.cancel()
        audio.stop()
        listenJob = viewModelScope.launch {
            mutable.value = mutable.value.copy(listening = true, level = 0f)
            val heard = try {
                audio.listen(LISTEN_MS) { level -> mutable.value = mutable.value.copy(level = level) }
            } finally {
                mutable.value = mutable.value.copy(listening = false, level = 0f)
            }
            when (heard) {
                is ListenResult.Heard -> {
                    val score = SpeechScorer.score(heard.text, exercise.sentence.ru)
                    mutable.value = mutable.value.copy(score = score)
                    val outcome = when {
                        score.percent >= SPEAK_RIGHT -> Outcome.RIGHT
                        score.percent >= SPEAK_CLOSE -> Outcome.CLOSE
                        else -> Outcome.WRONG
                    }
                    finishItem(outcome, rightAnswer = exercise.sentence.ru, play = exercise.sentence.ru)
                }
                ListenResult.NoSpeech -> mutable.value = mutable.value.copy(score = null)
                is ListenResult.Unavailable -> mutable.value = mutable.value.copy(canRecognize = false)
            }
        }
    }

    /** Without recognition the learner compares by ear and rates themselves. */
    fun selfRate(said: Boolean) {
        val exercise = mutable.value.exercise as? Exercise.Speak ?: return
        if (mutable.value.verdict != null) return
        finishItem(if (said) Outcome.RIGHT else Outcome.WRONG, rightAnswer = exercise.sentence.ru, play = exercise.sentence.ru)
    }

    /** Can't talk now: this and every later speaking item of the session is skipped. */
    fun skipSpeaking() {
        val current = run ?: return
        if (current.current !is Exercise.Speak) return
        listenJob?.cancel()
        mutable.value = mutable.value.copy(speakOn = false)
        current.answer(Outcome.SKIPPED, 0)
        show()
    }

    private fun finishItem(outcome: Outcome, rightAnswer: String, play: String?, timeOut: Boolean = false) {
        val current = run ?: return
        val answered = current.answer(outcome, now() - shownAt)
        val good = outcome == Outcome.RIGHT || outcome == Outcome.CLOSE
        when {
            answered.comboMilestone -> audio.effect(Effect.COMBO)
            good -> audio.effect(Effect.CORRECT)
            else -> audio.effect(Effect.WRONG)
        }
        audio.haptic(if (good) Haptic.SUCCESS else Haptic.ERROR)
        val verdict = when {
            timeOut -> SessionVerdict(outcome, "Time is up", "The answer was $rightAnswer.", play)
            outcome == Outcome.RIGHT -> SessionVerdict(outcome, praise(answered.combo), null, play)
            outcome == Outcome.CLOSE -> SessionVerdict(outcome, "Nearly. Почти́.", "Exactly: $rightAnswer", play)
            else -> SessionVerdict(outcome, "Not this time", "The right answer: $rightAnswer. It comes back later.", play)
        }
        mutable.value = mutable.value.copy(
            verdict = verdict,
            combo = answered.combo,
            comboShown = if (answered.comboMilestone) answered.combo else mutable.value.comboShown,
        )
    }

    fun next() {
        if (mutable.value.verdict == null) return
        show()
    }

    fun askLeave(onExit: () -> Unit) {
        val answered = run?.answeredCount ?: 0
        if (answered > SessionRun.CONFIRM_AFTER && mutable.value.stage == SessionStage.RUN) {
            mutable.value = mutable.value.copy(confirmLeave = true)
        } else {
            onExit()
        }
    }

    fun stayInSession() {
        mutable.value = mutable.value.copy(confirmLeave = false)
    }

    private fun end() {
        val current = run ?: return
        pause()
        val result = current.result(route.kind, route.unitId, route.step, route.stage, activeMs)
        mutable.value = mutable.value.copy(stage = SessionStage.SAVING, result = result, exercise = null, verdict = null)
        save(current, result)
    }

    private fun save(current: SessionRun, result: SessionResult) {
        graph.appScope.launch {
            try {
                current.wordGrades.forEach { (word, grade) -> graph.progress.recordAnswer(word, grade) }
                val reward = graph.progress.finish(result)
                audio.effect(Effect.FINISH)
                mutable.value = mutable.value.copy(
                    stage = SessionStage.DONE,
                    reward = reward,
                    labelTitle = if (reward.labelUnlocked != null) unitTitleRu else null,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(stage = SessionStage.SAVE_FAILED)
            }
        }
    }

    fun retrySave() {
        val current = run ?: return
        val result = mutable.value.result ?: return
        if (mutable.value.stage != SessionStage.SAVE_FAILED) return
        mutable.value = mutable.value.copy(stage = SessionStage.SAVING)
        save(current, result)
    }

    fun pause() {
        activeSince?.let { activeMs += now() - it }
        activeSince = null
        playJob?.cancel()
        listenJob?.cancel()
        audio.stop()
    }

    fun resume() {
        if (activeSince == null && mutable.value.stage != SessionStage.DONE) activeSince = now()
    }

    fun stamp() {
        audio.effect(Effect.STAMP)
        audio.haptic(Haptic.HEAVY)
    }

    fun tick() = audio.effect(Effect.TICK)

    override fun onCleared() {
        audio.stop()
    }

    private fun now(): Long = graph.clock.nowMillis()

    private fun playOf(exercise: Exercise): String? = when (exercise) {
        is Exercise.PickMeaning -> exercise.word.ru
        is Exercise.PickRussian -> exercise.word.ru
        is Exercise.ListenPick -> exercise.word.ru
        is Exercise.Cloze -> exercise.sentence.ru
        else -> null
    }

    companion object {
        private const val SLOW_RATE = 0.7f
        private const val REVIEW_LIMIT = 20
        private const val QUICK_LIMIT = 8
        private const val LISTEN_LIMIT = 16
        private const val LISTEN_MS = 8_000L
        private const val MAX_TYPED = 40
        private const val SPEAK_RIGHT = 70
        private const val SPEAK_CLOSE = 40

        private val PRAISE = listOf(
            "То́чно. Exactly.",
            "Ве́рно. Right.",
            "Отли́чно. Excellent.",
            "Так держа́ть. Keep it up.",
            "Хорошо́. Good.",
        )

        fun praise(combo: Int): String = PRAISE[combo.mod(PRAISE.size)]

        fun factory(route: Route.Session, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { SessionViewModel(route, AppGraph.get(application), Audio.get(application)) }
        }
    }
}
