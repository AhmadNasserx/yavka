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
import app.legenda.feature.games.logic.ActiveTime
import app.legenda.feature.games.logic.FinishState
import app.legenda.feature.games.logic.GameFinisher
import app.legenda.feature.games.logic.GameResults
import app.legenda.feature.games.logic.StationGame
import app.legenda.feature.games.logic.StationVerdict
import app.legenda.feature.games.logic.longestRun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class StationStage { INTRO, PLAYING, OVER }

data class StationUi(
    val stage: StationStage = StationStage.INTRO,
    val best: Int = 0,
    val voice: TtsStatus = TtsStatus.CHECKING,
    val level: Int = 0,
    val lives: Int = StationGame.LIVES,
    val score: Int = 0,
    val typed: String = "",
    val playing: Boolean = false,
    val verdict: StationVerdict? = null,
    val newBest: Boolean = false,
    val result: SessionResult? = null,
) {
    val voiceReady: Boolean get() = voice == TtsStatus.READY
    val levelName: String get() = StationGame.LEVELS[level].name
    val canType: Boolean get() = stage == StationStage.PLAYING && verdict == null
    val canCheck: Boolean get() = canType && typed.isNotEmpty()
}

class StationViewModel(private val graph: AppGraph, private val audio: Audio) : ViewModel() {
    private val mutable = MutableStateFlow(StationUi())
    val ui: StateFlow<StationUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val finisher = GameFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state

    private var game: StationGame? = null
    private var playJob: Job? = null
    private val answers = mutableListOf<Boolean>()

    init {
        viewModelScope.launch { audio.ttsStatus.collect { status -> mutable.value = mutable.value.copy(voice = status) } }
        viewModelScope.launch {
            try {
                val best = graph.progress.state.first().stationBest
                mutable.value = mutable.value.copy(best = best)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun start() {
        val fresh = StationGame(Random.nextLong())
        game = fresh
        answers.clear()
        active.resume()
        mutable.value = mutable.value.copy(
            stage = StationStage.PLAYING,
            level = fresh.level,
            lives = fresh.lives,
            score = 0,
            typed = "",
            verdict = null,
            newBest = false,
            result = null,
        )
        play()
    }

    /** Reads the current transmission through the static of its level. */
    fun play() {
        val current = game ?: return
        if (!mutable.value.voiceReady) return
        val band = current.levelInfo
        val words = current.current.spoken
        playJob?.cancel()
        audio.stop()
        playJob = viewModelScope.launch {
            mutable.value = mutable.value.copy(playing = true)
            try {
                audio.effect(Effect.STATIC_BURST)
                audio.speak(words, rate = band.rate, static = band.static)
            } finally {
                mutable.value = mutable.value.copy(playing = false)
            }
        }
    }

    fun type(digit: Char) {
        val state = mutable.value
        if (!state.canType || !digit.isDigit() || state.typed.length >= StationGame.MAX_DIGITS) return
        audio.effect(Effect.TAP)
        mutable.value = state.copy(typed = state.typed + digit)
    }

    fun erase() {
        val state = mutable.value
        if (!state.canType || state.typed.isEmpty()) return
        mutable.value = state.copy(typed = state.typed.dropLast(1))
    }

    fun check() {
        val current = game ?: return
        val state = mutable.value
        if (!state.canCheck) return
        val verdict = current.answer(state.typed)
        answers += verdict.correct
        if (verdict.correct) {
            audio.effect(if (verdict.levelUp) Effect.COMBO else Effect.CORRECT)
            audio.haptic(Haptic.SUCCESS)
        } else {
            audio.effect(Effect.WRONG)
            audio.haptic(Haptic.ERROR)
        }
        mutable.value = state.copy(verdict = verdict, score = current.score, lives = current.lives, level = current.level)
    }

    /** After a verdict: the next transmission, or the end of the run when no lives are left. */
    fun next() {
        val current = game ?: return
        if (mutable.value.verdict == null) return
        if (current.over) {
            end(current)
            return
        }
        current.next()
        mutable.value = mutable.value.copy(typed = "", verdict = null, level = current.level)
        play()
    }

    private fun end(current: StationGame) {
        playJob?.cancel()
        audio.stop()
        active.pause()
        val result = GameResults.station(
            right = current.score,
            heard = answers.size,
            bestRun = longestRun(answers),
            durationMs = active.millis(),
        )
        mutable.value = mutable.value.copy(stage = StationStage.OVER, result = result)
        viewModelScope.launch {
            val improved = try {
                graph.progress.submitScore(GameResults.STATION, current.score)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
            if (improved) audio.effect(Effect.STAMP)
            mutable.value = mutable.value.copy(newBest = improved, best = maxOf(mutable.value.best, current.score))
        }
        finisher.finish(result)
    }

    fun retrySave() = finisher.retry()

    fun pause() {
        active.pause()
        playJob?.cancel()
        audio.stop()
    }

    fun resume() {
        if (mutable.value.stage == StationStage.PLAYING) active.resume()
    }

    fun stamp() {
        audio.effect(Effect.STAMP)
        audio.haptic(Haptic.HEAVY)
    }

    fun tick() = audio.effect(Effect.TICK)

    override fun onCleared() {
        audio.stop()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { StationViewModel(AppGraph.get(application), Audio.get(application)) }
        }
    }
}
