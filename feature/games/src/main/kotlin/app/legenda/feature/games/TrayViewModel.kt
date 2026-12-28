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
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.TraySet
import app.legenda.core.engine.progress.SessionResult
import app.legenda.feature.games.logic.ActiveTime
import app.legenda.feature.games.logic.FinishState
import app.legenda.feature.games.logic.GameFinisher
import app.legenda.feature.games.logic.GameResults
import app.legenda.feature.games.logic.TrayGame
import app.legenda.feature.games.logic.TrayRound
import app.legenda.feature.games.logic.longestRun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class TrayStage { LOADING, FAILED, INTRO, LOOK, COVER, ASK, OVER }

data class TrayUi(
    val stage: TrayStage = TrayStage.LOADING,
    val best: Int = 0,
    val round: TrayRound? = null,
    val lives: Int = TrayGame.LIVES,
    val score: Int = 0,
    /** 1 when the look starts, 0 when the cloth comes down. */
    val lookLeft: Float = 1f,
    val chosen: Int? = null,
    val newBest: Boolean = false,
    val result: SessionResult? = null,
) {
    val answered: Boolean get() = chosen != null
    val right: Boolean get() = chosen != null && chosen == round?.answerIndex
}

class TrayViewModel(private val graph: AppGraph, private val audio: Audio) : ViewModel() {
    private val mutable = MutableStateFlow(TrayUi())
    val ui: StateFlow<TrayUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val finisher = GameFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state

    private var sets: List<TraySet> = emptyList()
    private var game: TrayGame? = null
    private var lookJob: Job? = null
    private val answers = mutableListOf<Boolean>()

    init {
        viewModelScope.launch { load() }
    }

    fun reload() {
        mutable.value = mutable.value.copy(stage = TrayStage.LOADING)
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            sets = graph.course.trays().sets.filter { it.items.size >= TrayGame.MIN_ITEMS }
            val best = graph.progress.state.first().trayBest
            mutable.value = mutable.value.copy(stage = if (sets.isEmpty()) TrayStage.FAILED else TrayStage.INTRO, best = best)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(stage = TrayStage.FAILED)
        }
    }

    fun start() {
        if (sets.isEmpty()) return
        val fresh = TrayGame(sets, Random.nextLong())
        game = fresh
        answers.clear()
        active.resume()
        mutable.value = mutable.value.copy(lives = fresh.lives, score = 0, newBest = false, result = null)
        look(fresh.round)
    }

    /** Shows the tray for the round's look time, then covers it and asks. */
    private fun look(round: TrayRound) {
        lookJob?.cancel()
        mutable.value = mutable.value.copy(stage = TrayStage.LOOK, round = round, lookLeft = 1f, chosen = null)
        lookJob = viewModelScope.launch {
            val steps = (round.showMs / STEP_MS).toInt().coerceAtLeast(1)
            for (i in 1..steps) {
                delay(STEP_MS)
                mutable.value = mutable.value.copy(lookLeft = 1f - i.toFloat() / steps)
            }
            cover()
        }
    }

    /** The learner may cover the tray early once they feel ready. */
    fun ready() {
        if (mutable.value.stage != TrayStage.LOOK) return
        lookJob?.cancel()
        viewModelScope.launch { cover() }
    }

    private suspend fun cover() {
        audio.effect(Effect.TAP)
        audio.haptic(Haptic.LIGHT)
        mutable.value = mutable.value.copy(stage = TrayStage.COVER, lookLeft = 0f)
        delay(COVER_MS)
        mutable.value = mutable.value.copy(stage = TrayStage.ASK)
    }

    fun choose(index: Int) {
        val current = game ?: return
        val state = mutable.value
        if (state.stage != TrayStage.ASK || state.answered) return
        val right = current.answer(index)
        answers += right
        if (right) {
            audio.effect(Effect.CORRECT)
            audio.haptic(Haptic.SUCCESS)
        } else {
            audio.effect(Effect.WRONG)
            audio.haptic(Haptic.ERROR)
        }
        mutable.value = state.copy(chosen = index, lives = current.lives, score = current.score)
    }

    fun next() {
        val current = game ?: return
        if (!mutable.value.answered) return
        if (current.over) end(current) else look(current.next())
    }

    private fun end(current: TrayGame) {
        lookJob?.cancel()
        active.pause()
        val result = GameResults.tray(
            right = current.score,
            rounds = answers.size,
            bestRun = longestRun(answers),
            durationMs = active.millis(),
        )
        mutable.value = mutable.value.copy(stage = TrayStage.OVER, result = result)
        viewModelScope.launch {
            val improved = try {
                graph.progress.submitScore(GameResults.TRAY, current.score)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
            mutable.value = mutable.value.copy(newBest = improved, best = maxOf(mutable.value.best, current.score))
        }
        finisher.finish(result)
    }

    fun retrySave() = finisher.retry()

    fun pause() = active.pause()

    fun resume() {
        val stage = mutable.value.stage
        if (stage != TrayStage.INTRO && stage != TrayStage.OVER && stage != TrayStage.LOADING) active.resume()
    }

    fun stamp() {
        audio.effect(Effect.STAMP)
        audio.haptic(Haptic.HEAVY)
    }

    fun tick() = audio.effect(Effect.TICK)

    companion object {
        private const val STEP_MS = 100L
        private const val COVER_MS = 900L

        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { TrayViewModel(AppGraph.get(application), Audio.get(application)) }
        }
    }
}
