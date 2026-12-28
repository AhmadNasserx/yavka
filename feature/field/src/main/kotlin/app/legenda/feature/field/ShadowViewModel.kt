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
import app.legenda.core.audio.ListenResult
import app.legenda.core.audio.TtsStatus
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.text.SpeechScore
import app.legenda.core.engine.text.SpeechScorer
import app.legenda.feature.field.logic.ActiveTime
import app.legenda.feature.field.logic.FieldFinisher
import app.legenda.feature.field.logic.FieldResults
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.ShadowPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

class ShadowViewModel(
    private val requestedUnitId: String?,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {
    private val mutable = MutableStateFlow(ShadowUi())
    val ui: StateFlow<ShadowUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val playback = FieldPlayback(viewModelScope, audio)
    private val finisher = FieldFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state

    private var listenJob: Job? = null
    private var measuredMs: Long? = null
    private var measuredRate = ShadowUi.DEFAULT_RATE
    private var learned: List<UnitSummary> = emptyList()

    init {
        active.resume()
        viewModelScope.launch {
            audio.ttsStatus.collect { mutable.value = mutable.value.copy(voice = it) }
        }
        viewModelScope.launch {
            finisher.state.filterIsInstance<FinishState.Done>().first()
            audio.effect(Effect.FINISH)
        }
        viewModelScope.launch { begin() }
    }

    fun reload() {
        mutable.value = mutable.value.copy(stage = ShadowStage.LOADING)
        viewModelScope.launch { begin() }
    }

    private suspend fun begin() {
        try {
            val speakingOn = graph.settings.settings.first().speaking
            val speakOn = speakingOn && audio.canRecognize
            mutable.value = mutable.value.copy(speakOn = speakOn)
            val units = graph.course.index().stages.flatMap { it.units }
            val learnedIds = ShadowPlan.learnedUnits(graph.progress.state.first().stepsDone).toSet()
            learned = units.filter { it.id in learnedIds }
            if (requestedUnitId != null) {
                val title = units.firstOrNull { it.id == requestedUnitId }?.title.orEmpty()
                startRun(requestedUnitId, graph.course.unit(requestedUnitId).sentences, title)
            } else if (learned.isEmpty()) {
                mutable.value = mutable.value.copy(stage = ShadowStage.EMPTY)
            } else {
                mutable.value = mutable.value.copy(stage = ShadowStage.CHOOSE, options = ShadowOption.forUnits(learned))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(stage = ShadowStage.FAILED)
        }
    }

    /** Picks a single unit, or every learned unit when [option] is the learned-sentences choice. */
    fun choose(option: ShadowOption) {
        viewModelScope.launch {
            try {
                val pool = if (option.unitId != null) {
                    graph.course.unit(option.unitId).sentences
                } else {
                    learned.flatMap { graph.course.unit(it.id).sentences }
                }
                startRun(option.unitId, pool, option.title)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(stage = ShadowStage.FAILED)
            }
        }
    }

    private fun startRun(unitId: String?, pool: List<Sentence>, title: String) {
        val phrases = ShadowPlan.phrases(pool, Random.nextLong())
        if (phrases.isEmpty()) {
            mutable.value = mutable.value.copy(stage = ShadowStage.EMPTY)
            return
        }
        measuredMs = null
        mutable.value = mutable.value.copy(
            stage = ShadowStage.RUN,
            unitId = unitId,
            runTitle = title,
            phrases = phrases,
            index = 0,
            beat = Beat.LISTENING,
            alongDone = false,
            highlight = -1,
            score = null,
            micNote = null,
        )
        listen()
    }

    /** Plays the phrase once. The first playback is measured, and it marks the phrase heard. */
    fun listen() {
        val state = mutable.value
        val sentence = state.current ?: return
        if (state.beat == Beat.LISTENING && playback.active) return
        if (!state.voiceReady) {
            mutable.value = state.copy(beat = Beat.READY)
            return
        }
        val index = state.index
        mutable.value = state.copy(beat = Beat.LISTENING, alongDone = false, highlight = -1, score = null)
        playback.start { id ->
            val started = System.nanoTime()
            audio.speak(sentence.ru, rate = state.rate)
            val elapsed = (System.nanoTime() - started) / NANOS_PER_MS
            if (playback.isCurrent(id)) {
                if (measuredMs == null) {
                    measuredMs = elapsed
                    measuredRate = state.rate
                }
                val now = mutable.value
                mutable.value = now.copy(beat = Beat.READY, heard = now.heard + index)
            }
        }
    }

    /** Plays the phrase again with the word highlight moving at the estimated pace. */
    fun speakAlong() {
        val state = mutable.value
        val sentence = state.current ?: return
        if (!state.voiceReady || state.beat == Beat.ALONG) return
        val index = state.index
        val rate = state.rate
        val weights = ShadowPlan.wordWeights(sentence.ru)
        val total = ShadowPlan.durationAt(measuredMs, measuredRate, rate, sentence.ru)
        mutable.value = state.copy(beat = Beat.ALONG, alongDone = false, highlight = 0, score = null, micNote = null)
        audio.effect(Effect.TAP)
        playback.start { id ->
            coroutineScope {
                val started = System.nanoTime()
                val ticker = launch {
                    while (true) {
                        val elapsed = (System.nanoTime() - started) / NANOS_PER_MS
                        if (playback.isCurrent(id)) {
                            mutable.value = mutable.value.copy(highlight = ShadowPlan.wordAt(weights, total, elapsed))
                        }
                        delay(HIGHLIGHT_STEP_MS)
                    }
                }
                try {
                    audio.speak(sentence.ru, rate = rate)
                } finally {
                    ticker.cancel()
                }
            }
            if (playback.isCurrent(id)) {
                val now = mutable.value
                mutable.value = now.copy(beat = Beat.READY, alongDone = now.index == index, highlight = -1)
            }
        }
    }

    /** The learner says they spoke along with the highlight. This counts as spoken. */
    fun spokeAlong() {
        val state = mutable.value
        if (!state.alongDone) return
        mutable.value = state.copy(spoken = state.spoken + state.index)
    }

    /** Listens for the phrase said alone. The caller has already asked for the microphone. */
    fun sayAlone() {
        val state = mutable.value
        val sentence = state.current ?: return
        if (!state.canSayAlone) return
        playback.stop()
        mutable.value = state.copy(beat = Beat.LISTENING_ALONE, level = 0f, micNote = null, highlight = -1)
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            val result = try {
                audio.listen(LISTEN_MS) { level -> mutable.value = mutable.value.copy(level = level) }
            } finally {
                mutable.value = mutable.value.copy(level = 0f)
            }
            val now = mutable.value
            if (now.current != sentence) return@launch
            when (result) {
                is ListenResult.Heard -> {
                    val score = SpeechScorer.score(result.text, sentence.ru)
                    mutable.value = now.copy(beat = Beat.SCORED, score = score, spoken = now.spoken + now.index)
                }
                ListenResult.NoSpeech -> mutable.value = now.copy(
                    beat = Beat.READY,
                    micNote = "Nothing heard. Try again when you are ready.",
                )
                is ListenResult.Unavailable -> mutable.value = now.copy(
                    beat = Beat.READY,
                    speakOn = false,
                    micNote = "Speech check is not available here. Compare by ear instead.",
                )
            }
        }
    }

    /** Stops playback or listening, and moves the phrase to ready. */
    fun stop() {
        playback.stop()
        listenJob?.cancel()
        listenJob = null
        val state = mutable.value
        val beat = if (state.beat == Beat.SCORED) Beat.SCORED else Beat.READY
        mutable.value = state.copy(beat = beat, highlight = -1, level = 0f)
    }

    fun setRate(rate: Float) {
        mutable.value = mutable.value.copy(rate = rate)
    }

    /** Next phrase, or the end of the run after the last one. */
    fun next() {
        val state = mutable.value
        if (state.current == null) return
        stop()
        audio.effect(Effect.TAP)
        val done = state.done + 1
        if (state.index + 1 >= state.phrases.size) {
            mutable.value = state.copy(done = done, beat = Beat.READY)
            endRun()
            return
        }
        mutable.value = state.copy(
            done = done,
            index = state.index + 1,
            beat = Beat.READY,
            alongDone = false,
            highlight = -1,
            level = 0f,
            score = null,
            micNote = null,
        )
        measuredMs = null
        listen()
    }

    fun again() {
        stop()
        listen()
    }

    private fun endRun() {
        val state = mutable.value
        active.pause()
        val result = FieldResults.shadow(
            unitId = state.unitId,
            phrases = state.done,
            spoken = state.spoken.size,
            listened = state.heard.size,
            durationMs = active.millis(),
        )
        mutable.value = state.copy(stage = ShadowStage.DONE, result = result)
        finisher.finish(result)
    }

    /** Leaving with phrases done keeps them as practice. Otherwise there is nothing to save. */
    fun leave(onExit: () -> Unit) {
        val state = mutable.value
        if (state.stage != ShadowStage.RUN || state.done == 0) {
            onExit()
            return
        }
        active.pause()
        val practice = FieldResults.shadow(
            unitId = state.unitId,
            phrases = state.done,
            spoken = state.spoken.size,
            listened = state.heard.size,
            durationMs = active.millis(),
        )
        mutable.value = state.copy(result = practice, leaving = true)
        finisher.finish(practice)
    }

    fun retrySave() = finisher.retry()

    fun stamp() = audio.effect(Effect.STAMP)

    fun tick() = audio.haptic(Haptic.LIGHT)

    fun pause() {
        active.pause()
        stop()
    }

    fun resume() = active.resume()

    override fun onCleared() {
        playback.stop()
        listenJob?.cancel()
    }

    companion object {
        private const val LISTEN_MS = 8_000L
        private const val HIGHLIGHT_STEP_MS = 60L
        private const val NANOS_PER_MS = 1_000_000L

        fun factory(unitId: String?, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ShadowViewModel(unitId, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
