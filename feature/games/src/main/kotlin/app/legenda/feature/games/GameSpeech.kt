package app.legenda.feature.games

import app.legenda.core.audio.Audio
import app.legenda.core.audio.Effect
import app.legenda.core.audio.Haptic
import app.legenda.core.audio.TtsStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Speaks through [Audio] for one game. [onEnd] says whether the line was really heard: it was
 * spoken with a voice available and was not cut off by a newer line, a pause or a stop.
 */
class GameSpeech(private val audio: Audio, private val scope: CoroutineScope) {

    private var job: Job? = null
    private var generation = 0

    val ttsStatus: TtsStatus get() = audio.ttsStatus.value

    fun say(text: String, rate: Float = 1f, static: Float = 0f, onEnd: (heard: Boolean) -> Unit) {
        job?.cancel()
        val token = ++generation
        job = scope.launch {
            audio.speak(text, rate, 0, static)
            val heard = token == generation && audio.ttsStatus.value == TtsStatus.READY
            if (token == generation) onEnd(heard)
        }
    }

    /** Stops the current line and makes sure it reports as not heard. */
    fun cancel() {
        generation++
        job?.cancel()
        job = null
        audio.stop()
    }

    fun refresh() = audio.refresh()

    fun effect(effect: Effect) = audio.effect(effect)

    fun haptic(haptic: Haptic) = audio.haptic(haptic)

    fun soundsOn(on: Boolean) {
        audio.soundsOn = on
    }

    fun hapticsOn(on: Boolean) {
        audio.hapticsOn = on
    }

    fun rate(rate: Float) {
        audio.baseRate = rate
    }

    fun installVoiceIntent() = audio.installVoiceIntent()
}
