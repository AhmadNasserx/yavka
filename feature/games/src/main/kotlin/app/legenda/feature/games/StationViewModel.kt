package app.legenda.feature.games

import android.app.Application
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
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.feature.games.station.StationGame
import app.legenda.feature.games.station.StationOutcome
import app.legenda.feature.games.station.StationRound
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.legenda.feature.games.station.StationNumbers

enum class StationPhase { START, PLAYING, REVEALED, SAVING, SAVE_FAILED, RESULT }

data class StationUi(
    val phase: StationPhase = StationPhase.START,
    val ttsStatus: TtsStatus = TtsStatus.CHECKING,
    val best: Int = 0,
    val round: StationRound? = null,
    val typed: String = "",
    val speaking: Boolean = false,
    val replays: Int = 0,
    val outcome: StationOutcome? = null,
    val lives: Int = StationGame.LIVES,
    val score: Int = 0,
    val answered: Int = 0,
    val level: Int = 1,
    val highestLevel: Int = 1,
    val newBest: Boolean = false,
    val missed: List<StationRound> = emptyList(),
    val reward: SessionReward? = null,
    val error: String? = null,
)

/** The numbers station: one round at a time, one attempt per round, saved once when the game ends. */
class StationViewModel(
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {

    private val _ui = MutableStateFlow(StationUi())
    val ui: StateFlow<StationUi> = _ui.asStateFlow()

    private val speech = GameSpeech(audio, viewModelScope)
    private var clock = GameClock { graph.clock.nowMillis() }
    private var game: StationGame? = null
    private var readAt = 0L
    private var roundHeard = false
    private var replayOnResume = false
    private var advanceJob: Job? = null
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
            graph.progress.state.map { it.stationBest }.distinctUntilChanged().collect { best ->
                _ui.update { it.copy(best = best) }
            }
        }
    }

    fun start() {
        if (_ui.value.ttsStatus != TtsStatus.READY) return
        val phase = _ui.value.phase
        if (phase != StationPhase.START && phase != StationPhase.RESULT) return
        game = StationGame()
        clock = GameClock { graph.clock.nowMillis() }
        saved = false
        savedNewBest = null
        savedReward = null
        clock.resume()
        _ui.update {
            StationUi(ttsStatus = it.ttsStatus, best = it.best)
        }
        nextRound()
    }

    fun digit(digit: Char) {
        val s = _ui.value
        if (s.phase != StationPhase.PLAYING || s.typed.length >= StationNumbers.MAX_DIGITS) return
        audio.effect(Effect.TAP)
        audio.haptic(Haptic.LIGHT)
        _ui.update { it.copy(typed = it.typed + digit) }
    }

    fun backspace() {
        if (_ui.value.phase == StationPhase.PLAYING) _ui.update { it.copy(typed = it.typed.dropLast(1)) }
    }

    fun replay() {
        val g = game ?: return
        if (_ui.value.phase != StationPhase.PLAYING) return
        g.replay()
        publishGame()
        playRound()
    }

    fun send() {
        val g = game ?: return
        val typed = _ui.value.typed
        if (_ui.value.phase != StationPhase.PLAYING || typed.isEmpty()) return
        speech.cancel()
        val quick = clock.elapsed() - readAt <= StationGame.QUICK_LIMIT_MS
        val outcome = g.submit(typed, roundHeard, quick) ?: return
        audio.effect(if (outcome.correct) Effect.CORRECT else Effect.WRONG)
        audio.haptic(if (outcome.correct) Haptic.SUCCESS else Haptic.ERROR)
        _ui.update { it.copy(phase = StationPhase.REVEALED, outcome = outcome, speaking = false) }
        publishGame()
        if (outcome.correct) scheduleAdvance()
    }

    /** Goes on to the next round, or ends the game when the last life is gone. */
    fun advance() {
        val g = game ?: return
        if (_ui.value.phase != StationPhase.REVEALED) return
        advanceJob?.cancel()
        if (g.isOver) finish() else nextRound()
    }

    fun retry() {
        if (_ui.value.phase != StationPhase.SAVE_FAILED) return
        _ui.update { it.copy(phase = StationPhase.SAVING, error = null) }
        save()
    }

    fun pause() {
        clock.pause()
        advanceJob?.cancel()
        speech.cancel()
        replayOnResume = _ui.value.phase == StationPhase.PLAYING && !roundHeard
        _ui.update { it.copy(speaking = false) }
    }

    fun resume() {
        speech.refresh()
        val phase = _ui.value.phase
        if (phase == StationPhase.PLAYING || phase == StationPhase.REVEALED) clock.resume()
        if (phase == StationPhase.PLAYING && replayOnResume) {
            replayOnResume = false
            playRound()
        }
        if (phase == StationPhase.REVEALED && _ui.value.outcome?.correct == true) scheduleAdvance()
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
        roundHeard = false
        readAt = clock.elapsed()
        _ui.update { it.copy(phase = StationPhase.PLAYING, round = round, typed = "", outcome = null) }
        publishGame()
        speech.effect(Effect.STATIC_BURST)
        playRound()
    }

    private fun playRound() {
        val round = _ui.value.round ?: return
        _ui.update { it.copy(speaking = true) }
        speech.say(round.spoken, round.rate, round.static) { heard ->
            if (heard) roundHeard = true
            readAt = clock.elapsed()
            _ui.update { it.copy(speaking = false) }
        }
    }

    private fun scheduleAdvance() {
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            delay(RIGHT_PAUSE_MS)
            advance()
        }
    }

    private fun finish() {
        val g = game ?: return
        if (saved || saving) return
        clock.pause()
        finalScore = g.score
        _ui.update { it.copy(phase = StationPhase.SAVING, round = null, speaking = false) }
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
                        phase = StationPhase.RESULT,
                        score = finalScore,
                        newBest = newBest,
                        reward = reward,
                        missed = g.missed.toList(),
                        highestLevel = g.highestLevel,
                        answered = g.answered,
                    )
                }
                audio.effect(Effect.FINISH)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(phase = StationPhase.SAVE_FAILED, error = "The game did not save. Try again.") }
            } finally {
                saving = false
            }
        }
    }

    private fun resultOf(g: StationGame): SessionResult = SessionResult(
        kind = null,
        source = GAME,
        unitId = null,
        step = null,
        correct = g.rightRounds,
        total = g.answered,
        fastAnswers = g.quickRounds,
        bestCombo = g.bestCombo,
        spoken = 0,
        listened = g.heard,
        durationMs = clock.elapsed(),
    )

    private fun publishGame() {
        val g = game ?: return
        _ui.update {
            it.copy(
                lives = g.lives,
                score = g.score,
                answered = g.answered,
                level = g.level,
                highestLevel = g.highestLevel,
                replays = g.replays,
            )
        }
    }

    companion object {
        private const val GAME = "station"
        private const val RIGHT_PAUSE_MS = 1_500L

        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StationViewModel(AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
