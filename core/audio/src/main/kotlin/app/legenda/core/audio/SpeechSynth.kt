package app.legenda.core.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Owns the platform [TextToSpeech] engine. Every engine call happens on the main thread;
 * each utterance is tied to its id so that its completion resumes exactly one waiting caller.
 */
internal class SpeechSynth(private val appContext: Context) {

    val status = MutableStateFlow(TtsStatus.CHECKING)

    @Volatile
    private var entries: List<Entry> = emptyList()

    val voiceCount: Int get() = entries.size

    private var engine: TextToSpeech? = null
    private var generation = 0
    private val lock = Any()
    private var current: Utterance? = null
    private val counter = AtomicInteger()

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit
        override fun onDone(utteranceId: String?) = finish(utteranceId)
        override fun onError(utteranceId: String?) = finish(utteranceId)
        override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId)
        override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
    }

    /** Main thread. Starts the engine if needed, or restarts it after a failure. */
    fun refresh() {
        val tts = engine
        when {
            tts == null || status.value == TtsStatus.UNAVAILABLE -> {
                tts?.shutdown()
                engine = null
                start()
            }
            status.value == TtsStatus.CHECKING -> Unit
            else -> describeVoices(tts)
        }
    }

    /** Waits up to a few seconds for the engine to settle. True only when a voice is ready. */
    suspend fun awaitReady(): Boolean {
        withContext(Dispatchers.Main.immediate) {
            if (generation == 0) refresh()
        }
        val settled = withTimeoutOrNull(READY_WAIT_MS) { status.first { it != TtsStatus.CHECKING } }
        if (settled == null && status.value == TtsStatus.CHECKING) status.value = TtsStatus.UNAVAILABLE
        return status.value == TtsStatus.READY
    }

    /**
     * Speaks [text] with the voice at [voice] and returns when the utterance has finished, was
     * stopped, failed, or ran past [timeoutMs]. A newer call supersedes this one, which then returns.
     */
    suspend fun say(text: String, rate: Float, voice: Int, timeoutMs: Long) {
        withContext(Dispatchers.Main.immediate) {
            val tts = engine ?: return@withContext
            val entry = VoiceChooser.pick(entries, voice) ?: return@withContext
            val native = entry.native
            if (native != null) tts.setVoice(native) else tts.setLanguage(RUSSIAN)
            tts.setSpeechRate(rate)
            tts.setPitch(VoiceChooser.pitch(entries.size, voice))

            val id = "legenda-${counter.incrementAndGet()}"
            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    val previous = synchronized(lock) {
                        val old = current
                        current = Utterance(id, continuation)
                        old
                    }
                    previous?.continuation?.resume(Unit, null)
                    continuation.invokeOnCancellation {
                        synchronized(lock) { if (current?.id == id) current = null }
                        tts.stop()
                    }
                    if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) finish(id)
                }
            }
        }
    }

    /** Main thread. Ends the waiting utterance, if any, and silences the engine. */
    fun stop() {
        val done = synchronized(lock) { current.also { current = null } }
        engine?.stop()
        done?.continuation?.resume(Unit, null)
    }

    private fun start() {
        val gen = ++generation
        status.value = TtsStatus.CHECKING
        engine = TextToSpeech(appContext) { code -> if (gen == generation) onInit(code) }
    }

    private fun onInit(code: Int) {
        val tts = engine ?: return
        if (code != TextToSpeech.SUCCESS) {
            tts.shutdown()
            engine = null
            status.value = TtsStatus.UNAVAILABLE
            return
        }
        tts.setOnUtteranceProgressListener(progress)
        tts.setAudioAttributes(AudioAttrs.speech)
        describeVoices(tts)
    }

    private fun describeVoices(tts: TextToSpeech) {
        val russian = (tts.voices ?: emptySet<Voice>()).filter { it.locale?.language == "ru" }
        val offline = VoiceChooser.russianOffline(russian) { it.toInfo() }
        entries = when {
            offline.isNotEmpty() -> offline.map { Entry(it.toInfo(), it) }
            russian.isEmpty() && tts.isLanguageAvailable(RUSSIAN) >= TextToSpeech.LANG_AVAILABLE ->
                listOf(Entry(VoiceInfo("default", "ru", false, emptySet()), null))
            else -> emptyList()
        }
        status.value = if (entries.isEmpty()) TtsStatus.MISSING_VOICE else TtsStatus.READY
    }

    private fun finish(id: String?) {
        val done = synchronized(lock) {
            current?.takeIf { it.id == id }?.also { current = null }
        } ?: return
        done.continuation.resume(Unit, null)
    }

    private fun Voice.toInfo(): VoiceInfo = VoiceInfo(
        name = name.orEmpty(),
        language = locale?.language.orEmpty(),
        networkRequired = isNetworkConnectionRequired,
        features = features?.toSet() ?: emptySet(),
    )

    private class Entry(val info: VoiceInfo, val native: Voice?)

    private class Utterance(val id: String, val continuation: CancellableContinuation<Unit>)

    private companion object {
        const val READY_WAIT_MS = 3_000L
        val RUSSIAN: Locale = Locale("ru", "RU")
    }
}
