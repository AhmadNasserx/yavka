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
import app.legenda.core.data.LegendProfile
import app.legenda.core.engine.model.Island
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.text.SpeechScore
import app.legenda.core.engine.text.SpeechScorer
import app.legenda.feature.field.logic.ActiveTime
import app.legenda.feature.field.logic.FieldFinisher
import app.legenda.feature.field.logic.FieldResults
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.IslandPage
import app.legenda.feature.field.logic.IslandRehearsal
import app.legenda.feature.field.logic.IslandSlots
import app.legenda.feature.field.logic.RehearsalPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class IslandUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val island: Island? = null,
    val pack: LegendPack? = null,
    val profile: LegendProfile? = null,
    val choosing: Boolean = false,
    val rehearsal: IslandRehearsal? = null,
    val ru: List<String> = emptyList(),
    val en: List<String> = emptyList(),
    val voice: TtsStatus = TtsStatus.CHECKING,
    val voiceCount: Int = 0,
    val playing: Int? = null,
    val speakOn: Boolean = false,
    val listening: Boolean = false,
    val level: Float = 0f,
    val score: SpeechScore? = null,
    val speechNote: String? = null,
    val result: SessionResult? = null,
) {
    val voiceReady: Boolean get() = voice == TtsStatus.READY && voiceCount > 0
    val owned: Boolean get() = island != null && profile != null && IslandSlots.isOwned(island.id, profile.slots)
    val hasSlots: Boolean get() = island?.slots?.any { it.options.isNotEmpty() } == true
    val hasProgress: Boolean get() = (rehearsal?.answeredInRecall ?: 0) > 0 && rehearsal?.isDone == false
}

class IslandViewModel(
    private val islandId: String,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {
    private val mutable = MutableStateFlow(IslandUi())
    val ui: StateFlow<IslandUi> = mutable.asStateFlow()

    private val active = ActiveTime { graph.clock.nowMillis() }
    private val playback = FieldPlayback(viewModelScope, audio)
    private val finisher = FieldFinisher(graph.appScope) { graph.progress.finish(it) }
    val finish: StateFlow<FinishState> = finisher.state
    private var listenJob: Job? = null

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
        viewModelScope.launch {
            graph.settings.settings.collect { settings ->
                val state = mutable.value
                mutable.value = withProfile(state, settings.legend, settings.speaking && audio.canRecognize)
            }
        }
        viewModelScope.launch { load() }
    }

    fun reload() {
        mutable.value = mutable.value.copy(loading = true, failed = false)
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val pack = graph.course.legend()
            val island = pack.islands.firstOrNull { it.id == islandId } ?: throw IllegalStateException("Unknown island")
            val state = mutable.value
            val profile = graph.settings.settings.first().legend
            mutable.value = withProfile(
                state.copy(loading = false, island = island, pack = pack, rehearsal = IslandRehearsal(island.lines.size)),
                profile,
                state.speakOn,
            ).copy(choosing = island.slots.any { it.options.isNotEmpty() })
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(loading = false, failed = true)
        }
    }

    private fun withProfile(state: IslandUi, profile: LegendProfile?, speakOn: Boolean): IslandUi {
        val island = state.island
        val pack = state.pack
        if (island == null || pack == null || profile == null) {
            return state.copy(profile = profile, speakOn = speakOn)
        }
        return state.copy(
            profile = profile,
            speakOn = speakOn,
            ru = IslandPage.lines(island, profile, pack, english = false),
            en = IslandPage.lines(island, profile, pack, english = true),
        )
    }

    /** Saves a slot choice. Other slots are kept: the change is made inside update. */
    fun choose(slotKey: String, ru: String) {
        viewModelScope.launch {
            graph.settings.update { settings ->
                val profile = settings.legend ?: return@update settings
                settings.copy(legend = profile.copy(slots = IslandSlots.withChoice(profile.slots, islandId, slotKey, ru)))
            }
        }
    }

    fun toggleOwned() {
        val state = mutable.value
        val owned = !state.owned
        viewModelScope.launch {
            graph.settings.update { settings ->
                val profile = settings.legend ?: return@update settings
                settings.copy(legend = profile.copy(slots = IslandSlots.withOwned(profile.slots, islandId, owned)))
            }
        }
    }

    fun startReading() {
        mutable.value = mutable.value.copy(choosing = false)
    }

    /** Moves one step back within the rehearsal. False when there is no earlier step, so the screen can leave. */
    fun stepBack(): Boolean {
        val state = mutable.value
        val rehearsal = state.rehearsal ?: return false
        return when {
            rehearsal.phase == RehearsalPhase.FADE -> {
                mutable.value = state.copy(rehearsal = rehearsal.backToRead())
                true
            }
            rehearsal.phase == RehearsalPhase.READ && !state.choosing && state.hasSlots -> {
                mutable.value = state.copy(choosing = true)
                true
            }
            else -> false
        }
    }

    /** Plays one line. A line counts as heard once it has been played through. */
    fun playLine(index: Int) = playFrom(index, to = index)

    fun playAll() = playFrom(0, to = Int.MAX_VALUE)

    private fun playFrom(from: Int, to: Int) {
        val state = mutable.value
        if (!state.voiceReady || state.ru.isEmpty()) return
        val last = minOf(to, state.ru.lastIndex)
        playback.start { id ->
            try {
                for (index in from..last) {
                    mutable.value = mutable.value.copy(playing = index)
                    audio.speak(state.ru[index])
                    if (!playback.isCurrent(id)) return@start
                    val now = mutable.value
                    mutable.value = now.copy(rehearsal = now.rehearsal?.listenedTo(index))
                }
            } finally {
                if (playback.isCurrent(id)) mutable.value = mutable.value.copy(playing = null)
            }
        }
    }

    fun stopPlayback() {
        playback.stop()
        mutable.value = mutable.value.copy(playing = null)
    }

    fun startFade() = update { it.startFade() }

    fun nextFadePass() = update { it.nextFadePass() }

    fun togglePeek(line: Int) = update { it.togglePeek(line) }

    fun reveal() = update { it.reveal() }

    fun rateGotIt(gotIt: Boolean) {
        val state = mutable.value
        val rehearsal = state.rehearsal ?: return
        if (rehearsal.current == null || rehearsal.currentRecorded) return
        audio.haptic(if (gotIt) Haptic.SUCCESS else Haptic.LIGHT)
        audio.effect(if (gotIt) Effect.CORRECT else Effect.TAP)
        mutable.value = state.copy(rehearsal = rehearsal.rated(gotIt), score = null, speechNote = null)
    }

    fun advance() {
        val state = mutable.value
        val rehearsal = state.rehearsal ?: return
        val next = rehearsal.advance()
        if (next == rehearsal) return
        audio.effect(Effect.TAP)
        mutable.value = state.copy(rehearsal = next, score = null, speechNote = null)
    }

    /** Listens for the current recall line and scores it against the Russian. */
    fun speakLine() {
        val state = mutable.value
        val rehearsal = state.rehearsal ?: return
        val index = rehearsal.current ?: return
        val expected = state.ru.getOrNull(index) ?: return
        if (!state.speakOn || state.listening || rehearsal.currentRecorded) return
        mutable.value = state.copy(listening = true, level = 0f, speechNote = null, score = null)
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            val result = try {
                audio.listen(LISTEN_MS) { level -> mutable.value = mutable.value.copy(level = level) }
            } finally {
                mutable.value = mutable.value.copy(listening = false, level = 0f)
            }
            val now = mutable.value
            val live = now.rehearsal ?: return@launch
            when (result) {
                is ListenResult.Heard -> {
                    val score = SpeechScorer.score(result.text, expected)
                    mutable.value = now.copy(rehearsal = live.scored(score.percent), score = score)
                }
                ListenResult.NoSpeech -> mutable.value = now.copy(speechNote = "Nothing heard. Try again, or show the line.")
                is ListenResult.Unavailable -> mutable.value = now.copy(
                    speakOn = false,
                    speechNote = "Speech check is not available here. Show the line and rate yourself.",
                )
            }
        }
    }

    fun stopListening() {
        listenJob?.cancel()
    }

    /** Ends the rehearsal and pays it once. */
    fun finish() {
        val state = mutable.value
        val rehearsal = state.rehearsal ?: return
        if (!rehearsal.isDone || state.result != null) return
        active.pause()
        val result = FieldResults.island(
            islandId = islandId,
            managed = rehearsal.managed,
            lines = rehearsal.lineCount,
            spoken = rehearsal.spoken,
            listened = rehearsal.listened,
            durationMs = active.millis(),
        )
        mutable.value = state.copy(result = result)
        finisher.finish(result)
    }

    fun retrySave() = finisher.retry()

    fun stamp() = audio.effect(Effect.STAMP)

    fun tick() = audio.haptic(Haptic.LIGHT)

    private fun update(change: (IslandRehearsal) -> IslandRehearsal) {
        val state = mutable.value
        val rehearsal = state.rehearsal ?: return
        mutable.value = state.copy(rehearsal = change(rehearsal), score = null, speechNote = null)
    }

    fun pause() {
        active.pause()
        listenJob?.cancel()
        stopPlayback()
    }

    fun resume() = active.resume()

    override fun onCleared() {
        playback.stop()
        listenJob?.cancel()
    }

    companion object {
        private const val LISTEN_MS = 8_000L

        fun factory(islandId: String, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                IslandViewModel(islandId, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
