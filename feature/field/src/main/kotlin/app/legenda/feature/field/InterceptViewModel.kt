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
import app.legenda.core.engine.model.Intercept
import app.legenda.core.engine.model.Line
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.text.Ru
import app.legenda.feature.field.logic.ActiveTime
import app.legenda.feature.field.logic.FieldFinisher
import app.legenda.feature.field.logic.FieldResults
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.InterceptSession
import app.legenda.feature.field.logic.RadioStatic
import app.legenda.feature.field.logic.Speakers
import app.legenda.feature.field.logic.VoiceAssignment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class InterceptUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val intercept: Intercept? = null,
    val titleRu: String = "",
    val session: InterceptSession? = null,
    val voice: TtsStatus = TtsStatus.CHECKING,
    val voiceCount: Int = 0,
    val playing: Boolean = false,
    val playingLine: Int? = null,
    val playedOnce: Boolean = false,
    val replays: Int = 0,
    val heard: Boolean = false,
    val transcriptFirst: Boolean = false,
    val translations: Boolean = false,
    val result: SessionResult? = null,
) {
    val voiceReady: Boolean get() = voice == TtsStatus.READY && voiceCount > 0
    val done: Boolean get() = session?.isDone == true
    val canAnswer: Boolean get() = !playing && (playedOnce || transcriptFirst)
    val hasProgress: Boolean get() = (session?.answers?.count { it != null } ?: 0) > 0 && !done
}

class InterceptViewModel(
    private val unitId: String,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {
    private val mutable = MutableStateFlow(InterceptUi())
    val ui: StateFlow<InterceptUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val playback = FieldPlayback(viewModelScope, audio)
    private val finisher = FieldFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state

    private var lines: List<Line> = emptyList()
    private var speakers: List<String> = emptyList()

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
            val intercept = unit.intercept
            lines = intercept.lines
            speakers = Speakers.names(lines)
            mutable.value = mutable.value.copy(
                loading = false,
                intercept = intercept,
                titleRu = Ru.strip(unit.titleRu),
                session = InterceptSession(intercept.questions),
                voiceCount = audio.voiceCount,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(loading = false, failed = true)
        }
    }

    fun listen() {
        val state = mutable.value
        if (!state.voiceReady || state.playing || lines.isEmpty()) return
        val level = RadioStatic.level(state.replays)
        mutable.value = state.copy(playedOnce = true, replays = state.replays + 1, playing = true, playingLine = null)
        audio.effect(Effect.STATIC_BURST)
        audio.haptic(Haptic.LIGHT)
        playback.start { id -> playAll(id, level) }
    }

    /** Plays the whole exchange. [heard] is set only when every line got through without a stop. */
    private suspend fun playAll(id: Long, level: Float) {
        val plan = Speakers.assign(speakers, audio.voiceCount)
        var complete = false
        try {
            for ((index, line) in lines.withIndex()) {
                markLine(id, index)
                val assignment = plan[line.speaker] ?: VoiceAssignment(voice = 0, rate = 1f)
                audio.speak(line.ru, rate = assignment.rate, voice = assignment.voice, static = level)
                if (!playback.isCurrent(id)) return
                delay(LINE_GAP_MS)
            }
            complete = true
        } finally {
            if (playback.isCurrent(id)) {
                val state = mutable.value
                mutable.value = state.copy(playing = false, playingLine = null, heard = state.heard || complete)
            }
        }
    }

    fun playLine(index: Int) {
        val state = mutable.value
        val line = lines.getOrNull(index) ?: return
        if (!state.voiceReady) return
        val plan = Speakers.assign(speakers, audio.voiceCount)[line.speaker] ?: VoiceAssignment(0, 1f)
        playback.start { id ->
            markLine(id, index)
            try {
                audio.speak(line.ru, rate = plan.rate, voice = plan.voice)
            } finally {
                if (playback.isCurrent(id)) mutable.value = mutable.value.copy(playing = false, playingLine = null)
            }
        }
    }

    private fun markLine(id: Long, index: Int) {
        if (playback.isCurrent(id)) mutable.value = mutable.value.copy(playingLine = index, playing = true)
    }

    fun stopPlayback() {
        playback.stop()
        mutable.value = mutable.value.copy(playing = false, playingLine = null)
    }

    fun workFromTranscript() {
        mutable.value = mutable.value.copy(transcriptFirst = true)
    }

    fun setTranslations(shown: Boolean) {
        mutable.value = mutable.value.copy(translations = shown)
    }

    fun answer(choice: Int) {
        val state = mutable.value
        val session = state.session ?: return
        if (!state.canAnswer || session.currentAnswer != null) return
        val updated = session.answer(choice)
        val correct = updated.currentAnswer?.correct == true
        audio.effect(if (correct) Effect.CORRECT else Effect.WRONG)
        audio.haptic(if (correct) Haptic.SUCCESS else Haptic.ERROR)
        mutable.value = state.copy(session = updated)
    }

    fun nextQuestion() {
        val state = mutable.value
        val session = state.session ?: return
        if (session.currentAnswer == null) return
        audio.effect(Effect.TAP)
        mutable.value = state.copy(session = session.next())
    }

    fun finish() {
        val state = mutable.value
        val session = state.session ?: return
        if (!session.isDone || state.result != null) return
        active.pause()
        val result = FieldResults.intercept(
            unitId = unitId,
            correct = session.correct,
            total = session.total,
            bestCombo = session.bestCombo,
            listened = if (state.heard) session.total else 0,
            durationMs = active.millis(),
        )
        mutable.value = state.copy(result = result)
        finisher.finish(result)
    }

    fun retrySave() = finisher.retry()

    fun stamp() = audio.effect(Effect.STAMP)

    fun tick() = audio.haptic(Haptic.LIGHT)

    fun pause() {
        active.pause()
        stopPlayback()
    }

    fun resume() = active.resume()

    override fun onCleared() {
        playback.stop()
    }

    companion object {
        private const val LINE_GAP_MS = 350L

        fun factory(unitId: String, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                InterceptViewModel(unitId, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
