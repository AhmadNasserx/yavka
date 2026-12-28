package app.legenda.feature.session

import app.legenda.core.audio.Audio
import app.legenda.core.audio.Effect
import app.legenda.core.audio.Haptic
import app.legenda.core.audio.ListenResult
import app.legenda.core.audio.TtsStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Speech for one session: auto-play of an item, replays, and listening for a spoken attempt. */
internal class SessionPlayback(private val audio: Audio, private val scope: CoroutineScope) {
    private var playJob: Job? = null
    private var listenJob: Job? = null
    private var answerJob: Job? = null

    /** Auto-play was running when the screen paused, so the item must be marked ready on resume. */
    var interruptedByPause = false

    val isAutoPlaying: Boolean get() = playJob?.isActive == true

    val isListening: Boolean get() = listenJob?.isActive == true

    fun replay(text: String, slow: Boolean) {
        scope.launch { audio.speak(text, rate = if (slow) SLOW_RATE else 1f) }
    }

    /** Plays [text] as the item appears. [onDone] gets whether a Russian voice was actually audible. */
    fun autoPlay(text: String, onDone: (audible: Boolean) -> Unit) {
        playJob = scope.launch {
            audio.speak(text)
            onDone(audio.ttsStatus.value == TtsStatus.READY)
        }
    }

    /** Plays the right answer once after a verdict. Not an audio item: it never counts as listened. */
    fun answerSpeech(text: String) {
        answerJob?.cancel()
        answerJob = scope.launch { audio.speak(text) }
    }

    fun stopAll() {
        audio.stop()
        playJob?.cancel()
        listenJob?.cancel()
        answerJob?.cancel()
    }

    fun cancelListening() {
        listenJob?.cancel()
    }

    fun listen(
        maxMs: Long,
        onStart: () -> Unit,
        onLevel: (Float) -> Unit,
        onEnd: () -> Unit,
        onResult: (ListenResult) -> Unit,
    ) {
        listenJob = scope.launch {
            onStart()
            val result = try {
                audio.listen(maxMs, onLevel)
            } finally {
                onEnd()
            }
            onResult(result)
        }
    }

    fun tap() = audio.effect(Effect.TAP)

    fun effect(effect: Effect) = audio.effect(effect)

    fun haptic(haptic: Haptic) = audio.haptic(haptic)

    fun silence() = audio.stop()

    private companion object {
        const val SLOW_RATE = 0.7f
    }
}
