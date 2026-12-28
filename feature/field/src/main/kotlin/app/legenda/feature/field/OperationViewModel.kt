package app.legenda.feature.field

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
import app.legenda.core.engine.model.Operation
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.text.Ru
import app.legenda.feature.field.logic.ActiveTime
import app.legenda.feature.field.logic.FieldFinisher
import app.legenda.feature.field.logic.FieldResults
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.OperationGame
import app.legenda.feature.field.logic.Quality
import app.legenda.feature.field.logic.SceneEnd
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class OperationUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val operation: Operation? = null,
    val titleRu: String = "",
    val briefing: Boolean = true,
    val game: OperationGame? = null,
    val voice: TtsStatus = TtsStatus.CHECKING,
    val voiceCount: Int = 0,
    val result: SessionResult? = null,
    val leaving: Boolean = false,
)

class OperationViewModel(
    private val unitId: String,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {
    private val mutable = MutableStateFlow(OperationUi())
    val ui: StateFlow<OperationUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val playback = FieldPlayback(viewModelScope, audio)
    private val finisher = FieldFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state

    init {
        active.resume()
        viewModelScope.launch {
            audio.ttsStatus.collect { status ->
                mutable.value = mutable.value.copy(voice = status, voiceCount = audio.voiceCount)
            }
        }
        viewModelScope.launch {
            finisher.state.filterIsInstance<FinishState.Done>().first()
            audio.effect(Effect.FINISH)
        }
        viewModelScope.launch { load() }
    }

    fun reload() {
        mutable.value = mutable.value.copy(loading = true, failed = false)
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val unit = graph.course.unit(unitId)
            mutable.value = mutable.value.copy(
                loading = false,
                operation = unit.operation,
                titleRu = Ru.strip(unit.titleRu),
                game = OperationGame.start(unitId, unit.operation),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(loading = false, failed = true)
        }
    }

    /** Leaves the brief and speaks the first line of the scene. */
    fun goIn() {
        val state = mutable.value
        mutable.value = state.copy(briefing = false)
        state.game?.node?.let { speak(it.ru) }
    }

    fun lean() {
        val state = mutable.value
        val game = state.game ?: return
        val updated = game.leanIn()
        if (updated === game) return
        audio.effect(Effect.TAP)
        mutable.value = state.copy(game = updated)
    }

    fun choose(shownIndex: Int) {
        val state = mutable.value
        val game = state.game ?: return
        if (!game.isRunning) return
        val reply = game.shownReplies().getOrNull(shownIndex) ?: return
        val updated = game.choose(shownIndex)
        when (Quality.of(reply.quality)) {
            Quality.GOOD -> {
                audio.effect(Effect.CORRECT)
                audio.haptic(Haptic.LIGHT)
            }
            Quality.OK -> audio.effect(Effect.TAP)
            Quality.BAD -> {
                audio.effect(Effect.WRONG)
                audio.haptic(Haptic.ERROR)
            }
        }
        mutable.value = state.copy(game = updated)
        val next = updated.node
        if (next != null && next.id != game.nodeId) speak(next.ru)
        if (updated.end == SceneEnd.BLOWN) audio.haptic(Haptic.HEAVY)
    }

    /** Plays any line of the chat again. */
    fun playNpc(ru: String) {
        speak(ru)
    }

    /** Ends a scene that finished at the cover: the full result, with the step, is paid once. */
    fun finishScene() {
        val state = mutable.value
        val game = state.game ?: return
        if (game.end != SceneEnd.CLEAN && game.end != SceneEnd.THIN) return
        if (state.result != null) return
        active.pause()
        val result = FieldResults.operation(
            unitId = unitId,
            step = UnitStep.OPERATION,
            good = game.good,
            replies = game.replies,
            bestCombo = game.bestCombo,
            durationMs = active.millis(),
        )
        mutable.value = state.copy(result = result)
        finisher.finish(result)
    }

    /** A blown scene restarts with nothing recorded. */
    fun tryAgain() {
        val state = mutable.value
        val operation = state.operation ?: return
        playback.stop()
        val fresh = OperationGame.start(unitId, operation)
        mutable.value = state.copy(game = fresh)
        fresh.node?.let { speak(it.ru) }
    }

    /**
     * Leaves the scene. A finished scene is saved in full, as its debrief shows. A scene left midway or blown
     * with replies is kept as practice: saved without a step, so XP and the streak count and the unit does not
     * pass. [onExit] runs when nothing is left to save.
     */
    fun leave(onExit: () -> Unit) {
        val state = mutable.value
        val game = state.game
        when {
            game == null || game.replies == 0 -> onExit()
            game.end == SceneEnd.CLEAN || game.end == SceneEnd.THIN -> finishScene()
            state.result != null -> onExit()
            else -> {
                active.pause()
                val practice = FieldResults.operation(
                    unitId = unitId,
                    step = null,
                    good = game.good,
                    replies = game.replies,
                    bestCombo = game.bestCombo,
                    durationMs = active.millis(),
                )
                mutable.value = state.copy(result = practice, leaving = true)
                finisher.finish(practice)
            }
        }
    }

    fun retrySave() = finisher.retry()

    fun stamp() = audio.effect(Effect.STAMP)

    fun tick() = audio.haptic(Haptic.LIGHT)

    fun pause() {
        active.pause()
        playback.stop()
    }

    fun resume() = active.resume()

    private fun speak(ru: String) {
        if (mutable.value.voice != TtsStatus.READY) return
        playback.start { _ -> audio.speak(ru) }
    }

    override fun onCleared() {
        playback.stop()
    }

    companion object {
        fun factory(unitId: String, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                OperationViewModel(unitId, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
