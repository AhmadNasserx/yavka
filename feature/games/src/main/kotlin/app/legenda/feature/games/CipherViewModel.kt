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
import app.legenda.feature.games.cipher.CipherEngine
import app.legenda.feature.games.cipher.CipherItem
import app.legenda.feature.games.cipher.CipherPlan
import app.legenda.feature.games.cipher.CipherVerdict
import app.legenda.feature.games.cipher.DecodeItem
import app.legenda.feature.games.cipher.LetterCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class CipherPhase { LOADING, FAILED, INTRO, RUNNING, SAVING, SAVE_FAILED, DEBRIEF }

data class CipherUi(
    val phase: CipherPhase = CipherPhase.LOADING,
    val title: String = "",
    val strategy: String = "",
    val letters: List<String> = emptyList(),
    val item: CipherItem? = null,
    val finished: Int = 0,
    val size: Int = 0,
    val verdict: CipherVerdict? = null,
    val combo: Int = 0,
    val speaking: Boolean = false,
    val confirmLeave: Boolean = false,
    val ttsStatus: TtsStatus = TtsStatus.CHECKING,
    val error: String? = null,
    val result: SessionResult? = null,
    val reward: SessionReward? = null,
)

/**
 * Runs one cipher group from its intro to the debrief. The engine holds the order and the counts;
 * this class plays the audio, grades the result and saves it exactly once.
 */
class CipherViewModel(
    private val groupId: String,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {

    private val _ui = MutableStateFlow(CipherUi())
    val ui: StateFlow<CipherUi> = _ui.asStateFlow()

    private val speech = GameSpeech(audio, viewModelScope)
    private val clock = GameClock { graph.clock.nowMillis() }
    private val heard = mutableSetOf<String>()
    private var engine: CipherEngine? = null
    private var completed = false
    private var saving = false
    private var cipherSaved = false
    private var lastResult: SessionResult? = null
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
        load()
    }

    fun load() {
        _ui.update { CipherUi(phase = CipherPhase.LOADING, ttsStatus = it.ttsStatus) }
        viewModelScope.launch {
            try {
                val alphabet = graph.course.alphabet()
                val group = alphabet.groups.firstOrNull { it.id == groupId }
                if (group == null) {
                    _ui.update { it.copy(phase = CipherPhase.FAILED, error = "This letter group is not in the course.") }
                    return@launch
                }
                val items = withContext(Dispatchers.Default) { CipherPlan.build(alphabet, group, Random.Default) }
                engine = CipherEngine(items)
                _ui.update {
                    it.copy(
                        phase = CipherPhase.INTRO,
                        title = group.title,
                        strategy = group.strategy,
                        letters = group.letters.map { letter -> letter.upper },
                        size = items.size,
                        finished = 0,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(phase = CipherPhase.FAILED, error = "The letters did not load. Try again.") }
            }
        }
    }

    fun start() {
        val e = engine ?: return
        if (_ui.value.phase != CipherPhase.INTRO) return
        clock.resume()
        e.start(clock.elapsed())
        _ui.update { it.copy(phase = CipherPhase.RUNNING) }
        present()
    }

    fun choose(index: Int) {
        val e = engine ?: return
        if (_ui.value.phase != CipherPhase.RUNNING) return
        val item = e.current ?: return
        if (item is LetterCard) return
        val verdict = e.answer(index, clock.elapsed()) ?: return
        audio.effect(if (verdict.correct) Effect.CORRECT else Effect.WRONG)
        audio.haptic(if (verdict.correct) Haptic.SUCCESS else Haptic.ERROR)
        if (item is DecodeItem) say(item.word.ru, "decode:${item.word.ru}")
        publish()
    }

    /** Moves on from a card or after a verdict. Finishes the group after the last step. */
    fun next() {
        val e = engine ?: return
        if (_ui.value.phase != CipherPhase.RUNNING) return
        e.next(clock.elapsed())
        if (e.isDone) complete() else present()
    }

    fun playExample(ru: String) {
        say(ru, "example:$ru")
    }

    /** Returns true when the screen may close now. Asks first when answers or cards would be lost. */
    fun requestLeave(): Boolean {
        val e = engine
        val lost = e != null && !completed && (e.answered > 0 || e.finished > 0)
        _ui.update { it.copy(confirmLeave = lost) }
        return !lost
    }

    fun keepGoing() {
        _ui.update { it.copy(confirmLeave = false) }
    }

    fun retry() {
        if (_ui.value.phase != CipherPhase.SAVE_FAILED) return
        _ui.update { it.copy(phase = CipherPhase.SAVING, error = null) }
        save()
    }

    fun pause() {
        clock.pause()
        speech.cancel()
        _ui.update { it.copy(speaking = false) }
    }

    fun resume() {
        speech.refresh()
        if (_ui.value.phase == CipherPhase.RUNNING && !completed) clock.resume()
    }

    override fun onCleared() {
        speech.cancel()
    }

    private fun present() {
        val e = engine ?: return
        speech.cancel()
        _ui.update { it.copy(speaking = false) }
        publish()
        val item = e.current ?: return
        if (item is LetterCard) {
            item.letter.words.firstOrNull()?.let { say(it.ru, "card:${item.letter.id}") }
        }
    }

    private fun say(ru: String, key: String) {
        _ui.update { it.copy(speaking = true) }
        speech.say(ru) { wasHeard ->
            if (wasHeard) heard += key
            _ui.update { it.copy(speaking = false) }
        }
    }

    private fun publish() {
        val e = engine ?: return
        _ui.update {
            it.copy(
                item = e.current,
                finished = e.finished,
                size = e.size,
                verdict = e.lastVerdict,
                combo = e.combo,
            )
        }
    }

    private fun complete() {
        val e = engine ?: return
        if (completed) return
        completed = true
        clock.pause()
        lastResult = SessionResult(
            kind = null,
            source = "cipher:$groupId",
            unitId = null,
            step = null,
            correct = e.correct,
            total = e.answered,
            fastAnswers = e.fastAnswers,
            bestCombo = e.bestCombo,
            spoken = 0,
            listened = heard.size,
            durationMs = clock.elapsed(),
        )
        _ui.update { it.copy(phase = CipherPhase.SAVING, item = null, speaking = false) }
        save()
    }

    /** Writes the group and the session once. A failure keeps the result so that retry can write it again. */
    private fun save() {
        val result = lastResult ?: return
        if (saving) return
        saving = true
        // The app scope: leaving the screen while this runs must not lose the result.
        graph.appScope.launch {
            try {
                if (!cipherSaved) {
                    graph.progress.finishCipher(groupId)
                    cipherSaved = true
                }
                val reward = savedReward ?: graph.progress.finish(result).also { savedReward = it }
                _ui.update { it.copy(phase = CipherPhase.DEBRIEF, result = result, reward = reward) }
                audio.effect(Effect.FINISH)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(phase = CipherPhase.SAVE_FAILED, error = "The group did not save. Try again.") }
            } finally {
                saving = false
            }
        }
    }

    companion object {
        fun factory(application: Application, groupId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CipherViewModel(groupId, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
