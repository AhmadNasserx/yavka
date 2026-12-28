package app.legenda.feature.games

import android.app.Application
import android.graphics.Paint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.audio.Audio
import app.legenda.core.audio.Effect
import app.legenda.core.audio.Haptic
import app.legenda.core.audio.TtsStatus
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.TrayItem
import app.legenda.core.engine.model.TraySet
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.feature.games.tray.TrayGame
import app.legenda.feature.games.tray.TrayOutcome
import app.legenda.feature.games.tray.TrayQuestion
import app.legenda.feature.games.tray.TrayRound
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TrayPhase { LOADING, FAILED, START, MEMORISE, QUESTION, REVEAL, SAVING, SAVE_FAILED, RESULT }

data class TrayUi(
    val phase: TrayPhase = TrayPhase.LOADING,
    val ttsStatus: TtsStatus = TtsStatus.CHECKING,
    val best: Int = 0,
    val timed: Boolean = true,
    val round: TrayRound? = null,
    val questionIndex: Int = 0,
    val leftMs: Long = 0L,
    val chosen: Int? = null,
    val outcome: TrayOutcome? = null,
    val lives: Int = TrayGame.LIVES,
    val score: Int = 0,
    val answered: Int = 0,
    val correct: Int = 0,
    val roundNumber: Int = 0,
    val speaking: Boolean = false,
    val newBest: Boolean = false,
    val missed: List<TrayItem> = emptyList(),
    val reward: SessionReward? = null,
    val error: String? = null,
) {
    val question: TrayQuestion? get() = round?.questions?.getOrNull(questionIndex)
}

/**
 * Kim's game. The memorise timer runs only while the app is in front and never runs under
 * TalkBack; there the learner covers the tray with the Ready button.
 */
class TrayViewModel(
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {

    private val _ui = MutableStateFlow(TrayUi())
    val ui: StateFlow<TrayUi> = _ui.asStateFlow()

    private val speech = GameSpeech(audio, viewModelScope)
    private var clock = GameClock { graph.clock.nowMillis() }
    private var game: TrayGame? = null
    private var sets: List<TraySet> = emptyList()
    private val heardWords = mutableSetOf<String>()
    private var tickJob: Job? = null
    private var advanceJob: Job? = null
    private var shownAt = 0L
    private var touchMode = false
    private var finalScore = 0
    private var saving = false
    private var saved = false
    private var savedNewBest: Boolean? = null
    private var savedReward: SessionReward? = null

    init {
        viewModelScope.launch {
            audio.ttsStatus.collect { status -> _ui.update { it.copy(ttsStatus = status) } }
        }
        viewModelScope.launch {
            graph.settings.settings.collect { settings ->
                speech.soundsOn(settings.sounds)
                speech.hapticsOn(settings.haptics)
                speech.rate(settings.speechRate)
            }
        }
        viewModelScope.launch {
            graph.progress.state.map { it.trayBest }.distinctUntilChanged().collect { best ->
                _ui.update { it.copy(best = best) }
            }
        }
        load()
    }

    fun load() {
        _ui.update { TrayUi(phase = TrayPhase.LOADING, ttsStatus = it.ttsStatus, best = it.best) }
        viewModelScope.launch {
            try {
                val trays = graph.course.trays()
                val drawable = withContext(Dispatchers.Default) {
                    val paint = Paint()
                    trays.sets.map { set -> set.copy(items = set.items.filter { paint.hasGlyph(it.emoji) }) }
                }
                TrayGame(drawable)
                sets = drawable
                _ui.update { it.copy(phase = TrayPhase.START) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalArgumentException) {
                _ui.update { it.copy(phase = TrayPhase.FAILED, error = "This phone cannot draw enough of the tray items.") }
            } catch (error: Exception) {
                _ui.update { it.copy(phase = TrayPhase.FAILED, error = "The tray did not load. Try again.") }
            }
        }
    }

    fun start(touchExploration: Boolean) {
        val phase = _ui.value.phase
        if ((phase != TrayPhase.START && phase != TrayPhase.RESULT) || sets.isEmpty()) return
        game = TrayGame(sets)
        touchMode = touchExploration
        clock = GameClock { graph.clock.nowMillis() }
        clock.resume()
        saved = false
        savedNewBest = null
        savedReward = null
        heardWords.clear()
        _ui.update { TrayUi(ttsStatus = it.ttsStatus, best = it.best, timed = !touchExploration) }
        nextRound()
    }

    fun ready() {
        tickJob?.cancel()
        tickJob = null
        cover()
    }

    fun tapItem(item: TrayItem) {
        if (_ui.value.phase == TrayPhase.MEMORISE) speakWord(item.ru)
    }

    fun answer(index: Int) {
        val g = game ?: return
        val s = _ui.value
        if (s.phase != TrayPhase.QUESTION || s.outcome != null) return
        val question = s.question ?: return
        val outcome = g.answer(question, index, clock.elapsed() - shownAt, s.timed)
        audio.effect(if (outcome.correct) Effect.CORRECT else Effect.WRONG)
        audio.haptic(if (outcome.correct) Haptic.SUCCESS else Haptic.ERROR)
        _ui.update { it.copy(phase = TrayPhase.REVEAL, chosen = index, outcome = outcome) }
        speakWord(question.target.ru)
        publishGame()
        if (outcome.correct && !touchMode) scheduleAdvance()
    }

    /** Goes on to the next question, the next round, or the result when the last life is gone. */
    fun next() {
        val g = game ?: return
        val s = _ui.value
        if (s.phase != TrayPhase.REVEAL) return
        advanceJob?.cancel()
        if (g.isOver) {
            finish()
            return
        }
        val round = s.round ?: return
        val following = s.questionIndex + 1
        if (following < round.questions.size) {
            speech.cancel()
            shownAt = clock.elapsed()
            _ui.update {
                it.copy(phase = TrayPhase.QUESTION, questionIndex = following, chosen = null, outcome = null, speaking = false)
            }
        } else {
            nextRound()
        }
    }

    fun replayTarget() {
        val question = _ui.value.question ?: return
        if (_ui.value.phase == TrayPhase.REVEAL) speakWord(question.target.ru)
    }

    fun retry() {
        if (_ui.value.phase != TrayPhase.SAVE_FAILED) return
        _ui.update { it.copy(phase = TrayPhase.SAVING, error = null) }
        save()
    }

    fun pause() {
        clock.pause()
        tickJob?.cancel()
        tickJob = null
        advanceJob?.cancel()
        speech.cancel()
        _ui.update { it.copy(speaking = false) }
    }

    fun resume() {
        speech.refresh()
        val phase = _ui.value.phase
        if (phase == TrayPhase.MEMORISE || phase == TrayPhase.QUESTION || phase == TrayPhase.REVEAL) clock.resume()
        if (phase == TrayPhase.MEMORISE) startTicker()
        if (phase == TrayPhase.REVEAL && _ui.value.outcome?.correct == true && !touchMode) scheduleAdvance()
    }

    override fun onCleared() {
        speech.cancel()
        val g = game ?: return
        if (saved || saving || g.answered < 1) return
        val result = resultOf(g)
        val score = g.score
        graph.appScope.launch {
            try {
                if (savedNewBest == null) graph.progress.submitScore(GAME, score)
                if (savedReward == null) graph.progress.finish(result)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // The learner has left; there is no screen left to offer a retry on.
            }
        }
    }

    private fun nextRound() {
        val g = game ?: return
        advanceJob?.cancel()
        val round = g.nextRound()
        _ui.update {
            it.copy(
                phase = TrayPhase.MEMORISE,
                round = round,
                questionIndex = 0,
                leftMs = round.memoriseMs,
                chosen = null,
                outcome = null,
                speaking = false,
            )
        }
        publishGame()
        startTicker()
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = null
        if (!_ui.value.timed || _ui.value.phase != TrayPhase.MEMORISE) return
        tickJob = viewModelScope.launch {
            var left = _ui.value.leftMs
            while (left > 0) {
                delay(TICK_MS)
                left = (left - TICK_MS).coerceAtLeast(0)
                _ui.update { it.copy(leftMs = left) }
                if (left in 1..TICK_LAST_MS && left % 1_000L == 0L) audio.effect(Effect.TICK)
            }
            cover()
        }
    }

    /** The cloth comes over: the questions start. Called by the timer or by Ready. */
    private fun cover() {
        if (_ui.value.phase != TrayPhase.MEMORISE) return
        speech.cancel()
        shownAt = clock.elapsed()
        _ui.update { it.copy(phase = TrayPhase.QUESTION, questionIndex = 0, leftMs = 0L, speaking = false) }
    }

    private fun speakWord(ru: String) {
        _ui.update { it.copy(speaking = true) }
        speech.say(ru) { heard ->
            if (heard) heardWords += ru
            _ui.update { it.copy(speaking = false) }
        }
    }

    private fun scheduleAdvance() {
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            delay(RIGHT_PAUSE_MS)
            next()
        }
    }

    private fun finish() {
        val g = game ?: return
        if (saved || saving) return
        clock.pause()
        finalScore = g.score
        _ui.update { it.copy(phase = TrayPhase.SAVING, speaking = false) }
        save()
    }

    private fun save() {
        val g = game ?: return
        if (saving || saved) return
        saving = true
        val result = resultOf(g)
        // The app scope: leaving the screen while this runs must not lose the result.
        graph.appScope.launch {
            try {
                val newBest = savedNewBest ?: graph.progress.submitScore(GAME, finalScore).also { savedNewBest = it }
                val reward = savedReward ?: graph.progress.finish(result).also { savedReward = it }
                saved = true
                _ui.update {
                    it.copy(
                        phase = TrayPhase.RESULT,
                        score = finalScore,
                        newBest = newBest,
                        reward = reward,
                        missed = g.missed,
                        answered = g.answered,
                        correct = g.correct,
                    )
                }
                audio.effect(Effect.FINISH)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(phase = TrayPhase.SAVE_FAILED, error = "The game did not save. Try again.") }
            } finally {
                saving = false
            }
        }
    }

    private fun resultOf(g: TrayGame): SessionResult = SessionResult(
        kind = null,
        source = GAME,
        unitId = null,
        step = null,
        correct = g.correct,
        total = g.answered,
        fastAnswers = g.fastAnswers,
        bestCombo = g.bestCombo,
        spoken = 0,
        listened = heardWords.size,
        durationMs = clock.elapsed(),
    )

    private fun publishGame() {
        val g = game ?: return
        _ui.update {
            it.copy(
                lives = g.lives,
                score = g.score,
                answered = g.answered,
                correct = g.correct,
                roundNumber = g.round,
            )
        }
    }

    companion object {
        private const val GAME = "tray"
        private const val TICK_MS = 100L
        private const val TICK_LAST_MS = 3_000L
        private const val RIGHT_PAUSE_MS = 1_200L

        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TrayViewModel(AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
