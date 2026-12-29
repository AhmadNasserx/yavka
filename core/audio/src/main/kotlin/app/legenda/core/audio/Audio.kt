package app.legenda.core.audio

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import app.legenda.core.engine.text.Ru
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

class Audio private constructor(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val speech = SpeechSynth(appContext)
    private val effects = EffectPlayer()
    private val haptics = HapticPlayer(appContext)
    private val listener = SpeechListener(appContext)
    private val activeSpeech = AtomicInteger()

    @Volatile
    private var focus: AudioFocusRequest? = null

    @Volatile
    private var radio: RadioStatic? = null

    /** Checking, ready, missing voice or unavailable. */
    val ttsStatus: StateFlow<TtsStatus> get() = speech.status

    /** Respected by [effect]. */
    var soundsOn: Boolean = true

    /** Respected by [haptic]. */
    var hapticsOn: Boolean = true

    /** The user's speech rate. The rate passed to [speak] multiplies it. */
    var baseRate: Float = 1f

    /** Number of available Russian voices. */
    val voiceCount: Int get() = speech.voiceCount

    val canRecognize: Boolean get() = listener.canRecognize()

    init {
        refresh()
    }

    /** Re-reads the installed voices. Call when the app returns to the foreground. */
    fun refresh() = onMain { speech.refresh() }

    /**
     * Strips stress marks, suspends until finished and cancels the previous utterance.
     * [voice] indexes the available Russian voices and wraps; [static] is 0..1 radio noise under the voice.
     * Returns at once when no voice exists.
     */
    suspend fun speak(text: String, rate: Float = 1f, voice: Int = 0, static: Float = 0f) {
        val clean = Ru.strip(text).trim()
        if (clean.isEmpty() || !speech.awaitReady() || speech.voiceCount == 0) return

        val effective = SpeechMath.effectiveRate(baseRate, rate)
        val noise = if (static > 0f) startRadio(static) else null
        if (activeSpeech.incrementAndGet() == 1) focus = requestFocus()
        try {
            speech.say(clean, effective, voice, SpeechMath.speakTimeoutMs(clean.length, effective))
        } finally {
            noise?.let {
                it.fadeOut()
                if (radio === it) radio = null
            }
            if (activeSpeech.decrementAndGet() == 0) {
                focus?.let { audioManager.abandonAudioFocusRequest(it) }
                focus = null
            }
        }
    }

    fun stop() = onMain {
        speech.stop()
        radio?.fadeOut()
        radio = null
    }

    /** Opens the engine's voice data install, aimed at the engine the app speaks through. */
    fun installVoiceIntent(): Intent {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val handlers = appContext.packageManager
            .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
        val chosen = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.TTS_DEFAULT_SYNTH)
        InstallerChooser.pick(chosen, handlers)?.let { intent.setPackage(it) }
        return intent
    }

    /** Synthesised PCM, no audio files. Silent when [soundsOn] is false or the ringer is in silent mode. */
    fun effect(e: Effect) {
        if (!soundsOn || audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        effects.play(e)
    }

    fun haptic(h: Haptic) {
        if (hapticsOn) haptics.play(h)
    }

    /** ru-RU SpeechRecognizer, prefers offline. Returns [ListenResult.Unavailable] instead of failing. */
    suspend fun listen(maxMs: Long = 8000, onLevel: (Float) -> Unit = {}): ListenResult =
        listener.listen(maxMs, onLevel)

    private fun startRadio(volume: Float): RadioStatic {
        radio?.fadeOut()
        return RadioStatic(volume, Random.nextInt()).also {
            it.start()
            radio = it
        }
    }

    private fun requestFocus(): AudioFocusRequest? {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(AudioAttrs.speech)
            .build()
        return request.takeIf { audioManager.requestAudioFocus(it) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED }
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post { block() }
    }

    companion object {
        @Volatile
        private var instance: Audio? = null

        fun get(context: Context): Audio = instance ?: synchronized(this) {
            instance ?: Audio(context.applicationContext).also { instance = it }
        }
    }
}
