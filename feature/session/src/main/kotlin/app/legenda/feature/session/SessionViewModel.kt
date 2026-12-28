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
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.text.SpeechScorer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Runs one session from its route: loads the items, feeds answers to [SessionEngine], plays audio and
 * saves the result once. It survives rotation; the screen only reads [ui] and calls the functions below.
 */
class SessionViewModel(
    private val route: Route.Session,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {

    private val _ui = MutableStateFlow(SessionUi(kind = route.kind))
    val ui: StateFlow<SessionUi> = _ui.asStateFlow()

    private val random = Random.Default
    private val grades = GradeWriter(graph.appScope, graph.progress)
    private val playback = SessionPlayback(audio, viewModelScope)
    private val stage = SessionStage(playback, _ui, grades, ::now)
    private val saver = SessionSaver(graph.progress, audio, graph.appScope, grades, ::onSaving, ::onSaved, ::onSaveFailed)
    private val engine: SessionEngine? get() = stage.engine
    private var plan: SessionPlan? = null
    private var completed = false
    private var activeMs = 0L
    private var activeSince: Long? = null
    private var comboJob: Job? = null
    private var flashJob: Job? = null

    init {
        _ui.update { it.copy(speakFallback = !audio.canRecognize) }
        viewModelScope.launch {
            audio.ttsStatus.collect { status -> _ui.update { it.copy(ttsStatus = status) } }
        }
        viewModelScope.launch {
            graph.settings.settings.collect { settings ->
                audio.soundsOn = settings.sounds
                audio.hapticsOn = settings.haptics
                audio.baseRate = settings.speechRate
            }
        }
        load()
    }

    fun load() {
        _ui.update { SessionUi(kind = route.kind, ttsStatus = it.ttsStatus, speakFallback = !audio.canRecognize) }
        viewModelScope.launch {
            try {
                val speaking = graph.settings.settings.first().speaking
                val loaded = SessionLoader(graph).load(route, speaking)
                plan = loaded
                if (loaded.items.isEmpty()) {
                    _ui.update { it.copy(phase = Phase.EMPTY, message = loaded.emptyMessage) }
                    return@launch
                }
                val started = SessionEngine(loaded.items, requeueWrong = route.kind != SessionKind.EXAM)
                stage.engine = started
                if (route.kind == SessionKind.EXAM) {
                    _ui.update { it.copy(phase = Phase.START, examStage = route.stage, examQuestions = loaded.items.size) }
                    return@launch
                }
                activeSince = now()
                started.start(now())
                _ui.update { it.copy(phase = Phase.RUNNING) }
                present()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(phase = Phase.FAILED, message = LOAD_FAILED_TEXT) }
            }
        }
    }

    /** The exam start card's Begin: the questions appear and the clock starts. */
    fun begin() {
        val e = engine ?: return
        if (_ui.value.phase != Phase.START) return
        activeSince = now()
        e.start(now())
        _ui.update { it.copy(phase = Phase.RUNNING) }
        present()
    }

    fun choose(index: Int) = decide { it.choose(index, now()) }

    fun typeLetter(letter: Char) {
        if (!typingOpen()) return
        playback.tap()
        _ui.update { if (it.typed.length < MAX_TYPED) it.copy(typed = it.typed + letter) else it }
    }

    fun typeSpace() {
        if (!typingOpen()) return
        _ui.update { if (it.typed.isNotEmpty() && it.typed.length < MAX_TYPED) it.copy(typed = it.typed + " ") else it }
    }

    fun deleteLetter() {
        if (typingOpen()) _ui.update { it.copy(typed = it.typed.dropLast(1)) }
    }

    /** Reveals one more correct letter. Marks the word as hinted, which grades a right answer as hard. */
    fun hint() {
        if (route.kind == SessionKind.EXAM) return
        val e = engine ?: return
        val item = e.current as? Exercise.TypeWord ?: return
        if (e.outcome != null) return
        e.markHinted()
        _ui.update { it.copy(typed = TypeHint.reveal(it.typed, item.word.ru)) }
    }

    fun checkTyped() = decide { it.typed(_ui.value.typed, now()) }

    fun placeTile(index: Int) {
        val item = _ui.value.item as? Exercise.Build ?: return
        if (index in _ui.value.placed || _ui.value.placed.size >= item.answer.size || _ui.value.outcome != null) return
        playback.tap()
        _ui.update { it.copy(placed = it.placed + index) }
    }

    fun returnTile(index: Int) {
        if (_ui.value.outcome != null) return
        playback.tap()
        _ui.update { it.copy(placed = it.placed - index) }
    }

    fun checkBuild() {
        val item = _ui.value.item as? Exercise.Build ?: return
        val tokens = _ui.value.placed.map { item.tiles[it] }
        decide { it.build(tokens, now()) }
    }

    fun tapLeft(index: Int) = tapMatch { it.matchLeft(index, now()) }

    fun tapRight(index: Int) = tapMatch { it.matchRight(index, now()) }

    fun gotIt() {
        engine?.gotIt(now())
        present()
    }

    /** Shows the next item once the verdict has been read. */
    fun next() {
        val e = engine ?: return
        if (e.outcome == null) return
        e.next(now())
        present()
    }

    fun startDrill() = stage.startDrill()

    fun timeout() = decide { it.timeout(now()) }

    fun listen() {
        val e = engine ?: return
        val item = e.current as? Exercise.Speak ?: return
        if (playback.isListening || e.outcome != null || _ui.value.speakOff) return
        playback.listen(
            maxMs = LISTEN_MS,
            onStart = { _ui.update { it.copy(listening = true, level = 0f, noSpeech = false, heard = null) } },
            onLevel = { level -> _ui.update { it.copy(level = level) } },
            onEnd = { _ui.update { it.copy(listening = false, level = 0f) } },
            onResult = { result -> speechResult(item, result) },
        )
    }

    fun stopListening() = playback.cancelListening()

    /** The learner said no to the microphone. Speaking is rated by the learner from here on. */
    fun microphoneDenied() = _ui.update { it.copy(speakFallback = true) }

    /** Speaking is off for the rest of the session, without penalty. */
    fun cantTalk() {
        val e = engine ?: return
        playback.cancelListening()
        e.cantTalk(now())
        _ui.update { it.copy(speakOff = true) }
        present()
    }

    /** Recognition is not available: the learner compares by ear and rates it, which is not graded. */
    fun rateSpeech() {
        engine?.skipCurrent(now())
        present()
    }

    fun play(text: String, slow: Boolean = false) = playback.replay(text, slow)

    fun requestClose(): Boolean {
        val e = engine
        val ask = e != null && !e.isDone && e.total > CONFIRM_AFTER
        _ui.update { it.copy(confirmClose = ask) }
        return !ask
    }

    fun dismissClose() = _ui.update { it.copy(confirmClose = false) }

    fun pause() {
        val since = activeSince ?: return
        activeMs += now() - since
        activeSince = null
        playback.interruptedByPause = playback.isAutoPlaying
        playback.stopAll()
    }

    /** Auto-play was cut short by pausing: the item is ready again once the learner is back. */
    fun resume() {
        if (activeSince == null && !completed && engine != null) activeSince = now()
        val e = engine ?: return
        if (playback.interruptedByPause && !completed) {
            playback.interruptedByPause = false
            e.ready(now(), audible = false)
        }
    }

    fun retrySave() = saver.retry()

    fun stamp() = playback.effect(Effect.STAMP)

    fun tick() = playback.effect(Effect.TICK)

    override fun onCleared() {
        playback.silence()
    }

    private fun speechResult(item: Exercise.Speak, result: ListenResult) {
        when (result) {
            is ListenResult.Heard -> heard(item, result.text)
            ListenResult.NoSpeech -> _ui.update { it.copy(noSpeech = true) }
            is ListenResult.Unavailable -> _ui.update { it.copy(speakFallback = true) }
        }
    }

    private fun heard(item: Exercise.Speak, text: String) {
        val e = engine ?: return
        if (e.current !== item || e.outcome != null) return
        val score = SpeechScorer.score(text, item.sentence.ru)
        _ui.update { it.copy(heard = score) }
        decide { it.spoke(score.percent, now()) }
    }

    private fun typingOpen(): Boolean = _ui.value.item is Exercise.TypeWord && _ui.value.outcome == null

    private fun decide(action: (SessionEngine) -> Outcome?) {
        val e = engine ?: return
        val before = e.combo
        val outcome = action(e)
        if (outcome == null) {
            publish()
            return
        }
        judged(e, outcome, before)
    }

    private fun tapMatch(action: (SessionEngine) -> Outcome?) {
        val e = engine ?: return
        val before = e.combo
        playback.tap()
        val outcome = action(e)
        if (outcome != null) {
            judged(e, outcome, before)
            return
        }
        e.currentMatch?.lastMismatch?.let { pair ->
            _ui.update { it.copy(matchFlash = pair) }
            flashJob?.cancel()
            flashJob = viewModelScope.launch {
                delay(MISMATCH_MS)
                _ui.update { it.copy(matchFlash = null) }
            }
        }
        publish()
    }

    private fun judged(e: SessionEngine, outcome: Outcome, comboBefore: Int) {
        e.current?.let { answerSpeech(it) }
        playback.effect(if (outcome.correct) Effect.CORRECT else Effect.WRONG)
        playback.haptic(if (outcome.correct) Haptic.SUCCESS else Haptic.ERROR)
        if (e.combo > comboBefore && e.combo in COMBO_MARKS) celebrate(e.combo)
        _ui.update { it.copy(praise = Praises.pick(random, it.praise)) }
        publish()
    }

    private fun present() = stage.present(::complete)

    private fun publish() = stage.publish()

    /** The right Russian answer, once, after the verdict. Build and cloze play the whole sentence. */
    private fun answerSpeech(item: Exercise) {
        val text = when (item) {
            is Exercise.TypeWord -> item.word.ru
            is Exercise.PickRussian -> item.word.ru
            is Exercise.Build -> item.sentence.ru
            is Exercise.Cloze -> item.sentence.ru
            is Exercise.DrillCard -> item.choices[item.answer]
            else -> null
        } ?: return
        playback.answerSpeech(text)
    }

    private fun celebrate(count: Int) {
        playback.effect(Effect.COMBO)
        _ui.update { it.copy(comboBanner = count) }
        comboJob?.cancel()
        comboJob = viewModelScope.launch {
            delay(COMBO_BANNER_MS)
            _ui.update { it.copy(comboBanner = null) }
        }
    }

    private fun complete() {
        if (completed) return
        completed = true
        val e = engine ?: return
        val p = plan ?: return
        val duration = durationMs()
        activeSince = null
        _ui.update { it.copy(examNextStage = p.nextStage) }
        saver.save(summarize(p, e, duration))
    }

    private fun onSaving() = _ui.update { it.copy(phase = Phase.SAVING, message = null) }

    private fun onSaved(result: SessionResult, reward: SessionReward) = _ui.update {
        it.copy(phase = Phase.DEBRIEF, result = result, reward = reward, examPassed = examPassed(result))
    }

    private fun onSaveFailed(@Suppress("UNUSED_PARAMETER") error: Throwable) =
        _ui.update { it.copy(phase = Phase.SAVE_FAILED, message = SAVE_FAILED_TEXT) }

    private fun durationMs(): Long = activeMs + (activeSince?.let { now() - it } ?: 0L)

    private fun now(): Long = graph.clock.nowMillis()

    companion object {
        private const val MAX_TYPED = 24
        private const val CONFIRM_AFTER = 3
        private const val LISTEN_MS = 8_000L
        private const val MISMATCH_MS = 700L
        private const val COMBO_BANNER_MS = 1_600L
        private val COMBO_MARKS = setOf(5, 10, 15)

        fun factory(route: Route.Session, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SessionViewModel(route, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}

/** Learners never see exception messages; these sentences are the only failure text a session shows. */
private const val LOAD_FAILED_TEXT = "This session did not open. Try again."
private const val SAVE_FAILED_TEXT = "This session did not save. Your answers are kept. Try again."
