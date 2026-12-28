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
import app.legenda.core.engine.model.LetterGroup
import app.legenda.core.engine.progress.SessionResult
import app.legenda.feature.games.logic.ActiveTime
import app.legenda.feature.games.logic.CipherQuestion
import app.legenda.feature.games.logic.CipherQuiz
import app.legenda.feature.games.logic.FinishState
import app.legenda.feature.games.logic.GameFinisher
import app.legenda.feature.games.logic.GameResults
import app.legenda.feature.games.logic.longestRun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CipherStage { LOADING, FAILED, INTRO, CARDS, QUIZ, DONE }

data class CipherUi(
    val stage: CipherStage = CipherStage.LOADING,
    val group: LetterGroup? = null,
    val card: Int = 0,
    val queue: List<CipherQuestion> = emptyList(),
    val cursor: Int = 0,
    val chosen: Int? = null,
    val right: Int = 0,
    val playing: Boolean = false,
    val voice: TtsStatus = TtsStatus.CHECKING,
    val result: SessionResult? = null,
) {
    val question: CipherQuestion? get() = queue.getOrNull(cursor)
    val answered: Boolean get() = chosen != null
    val lastCard: Boolean get() = group != null && card >= group.letters.lastIndex
}

class CipherViewModel(
    private val groupId: String,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {
    private val mutable = MutableStateFlow(CipherUi())
    val ui: StateFlow<CipherUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val finisher = GameFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state

    private var playJob: Job? = null
    private val answers = mutableListOf<Boolean>()
    private val requeued = mutableSetOf<CipherQuestion>()
    private var listened = 0

    init {
        active.resume()
        viewModelScope.launch { audio.ttsStatus.collect { status -> mutable.value = mutable.value.copy(voice = status) } }
        reload()
    }

    fun reload() {
        mutable.value = mutable.value.copy(stage = CipherStage.LOADING)
        viewModelScope.launch {
            try {
                val alphabet = graph.course.alphabet()
                val group = alphabet.groups.first { it.id == groupId }
                val all = alphabet.groups.flatMap { it.letters }
                mutable.value = mutable.value.copy(
                    stage = CipherStage.INTRO,
                    group = group,
                    queue = CipherQuiz.questions(group, all, Random.nextLong()),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(stage = CipherStage.FAILED)
            }
        }
    }

    fun begin() {
        mutable.value = mutable.value.copy(stage = CipherStage.CARDS, card = 0)
    }

    fun nextCard() {
        val state = mutable.value
        if (state.stage != CipherStage.CARDS) return
        stopPlaying()
        mutable.value = if (state.lastCard) state.copy(stage = CipherStage.QUIZ, cursor = 0, chosen = null) else state.copy(card = state.card + 1)
    }

    fun previousCard() {
        val state = mutable.value
        if (state.stage == CipherStage.CARDS && state.card > 0) mutable.value = state.copy(card = state.card - 1)
    }

    /** Reads a Russian word or letter name aloud, slowly. */
    fun say(text: String) {
        if (text.isBlank() || mutable.value.voice != TtsStatus.READY) return
        playJob?.cancel()
        audio.stop()
        listened++
        playJob = viewModelScope.launch {
            mutable.value = mutable.value.copy(playing = true)
            try {
                audio.speak(text, rate = SLOW)
            } finally {
                mutable.value = mutable.value.copy(playing = false)
            }
        }
    }

    fun choose(index: Int) {
        val state = mutable.value
        val question = state.question ?: return
        if (state.stage != CipherStage.QUIZ || state.answered) return
        val right = index == question.answer
        answers += right
        var queue = state.queue
        if (right) {
            audio.effect(Effect.CORRECT)
            audio.haptic(Haptic.SUCCESS)
        } else {
            audio.effect(Effect.WRONG)
            audio.haptic(Haptic.ERROR)
            if (requeued.add(question)) queue = queue + question
        }
        mutable.value = state.copy(chosen = index, right = state.right + if (right) 1 else 0, queue = queue)
    }

    fun nextQuestion() {
        val state = mutable.value
        if (!state.answered) return
        if (state.cursor + 1 < state.queue.size) {
            mutable.value = state.copy(cursor = state.cursor + 1, chosen = null)
        } else {
            done(state)
        }
    }

    private fun done(state: CipherUi) {
        stopPlaying()
        active.pause()
        val result = GameResults.cipher(
            groupId = groupId,
            right = state.right,
            total = answers.size,
            bestRun = longestRun(answers),
            listened = listened,
            durationMs = active.millis(),
        )
        mutable.value = state.copy(stage = CipherStage.DONE, result = result)
        graph.appScope.launch {
            try {
                graph.progress.finishCipher(groupId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Unit
            }
        }
        finisher.finish(result)
    }

    private fun stopPlaying() {
        playJob?.cancel()
        audio.stop()
    }

    fun retrySave() = finisher.retry()

    fun pause() {
        active.pause()
        stopPlaying()
    }

    fun resume() {
        if (mutable.value.stage != CipherStage.DONE) active.resume()
    }

    fun stamp() {
        audio.effect(Effect.STAMP)
        audio.haptic(Haptic.HEAVY)
    }

    fun tick() = audio.effect(Effect.TICK)

    companion object {
        private const val SLOW = 0.8f

        fun factory(groupId: String, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { CipherViewModel(groupId, AppGraph.get(application), Audio.get(application)) }
        }
    }
}
