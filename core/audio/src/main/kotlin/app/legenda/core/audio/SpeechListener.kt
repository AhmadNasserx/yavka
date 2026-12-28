package app.legenda.core.audio

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One-shot Russian recognition. The recogniser is created, used and destroyed on the main thread.
 * The on-device recogniser is used on API 33+ only when it reports Russian as installed.
 */
internal class SpeechListener(private val appContext: Context) {

    fun canRecognize(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    suspend fun listen(maxMs: Long, onLevel: (Float) -> Unit): ListenResult {
        if (!canRecognize()) {
            return ListenResult.Unavailable("Speech recognition is not available on this device.")
        }
        if (appContext.checkSelfPermission(RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return ListenResult.Unavailable("Microphone permission is not granted.")
        }
        return withContext(Dispatchers.Main) {
            val recognizer = createRecognizer()
            try {
                recognize(recognizer, maxMs.coerceAtLeast(MIN_LISTEN_MS), onLevel)
            } finally {
                recognizer.cancel()
                recognizer.destroy()
            }
        }
    }

    private suspend fun createRecognizer(): SpeechRecognizer {
        if (Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)) {
            val onDevice = SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            var usable = false
            try {
                usable = russianInstalled(onDevice)
            } finally {
                if (!usable) onDevice.destroy()
            }
            if (usable) return onDevice
        }
        return SpeechRecognizer.createSpeechRecognizer(appContext)
    }

    private suspend fun russianInstalled(recognizer: SpeechRecognizer): Boolean =
        withTimeoutOrNull(SUPPORT_CHECK_MS) {
            suspendCancellableCoroutine<Boolean> { continuation ->
                recognizer.checkRecognitionSupport(
                    recognitionIntent(),
                    appContext.mainExecutor,
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(support: RecognitionSupport) {
                            val installed = support.installedOnDeviceLanguages.any { it.startsWith("ru", ignoreCase = true) }
                            continuation.resume(installed, null)
                        }

                        override fun onError(error: Int) {
                            continuation.resume(false, null)
                        }
                    },
                )
            }
        } ?: false

    private suspend fun recognize(recognizer: SpeechRecognizer, maxMs: Long, onLevel: (Float) -> Unit): ListenResult {
        var partial = ""
        val outcome = withTimeoutOrNull(maxMs) {
            suspendCancellableCoroutine<ListenResult> { continuation ->
                fun finish(result: ListenResult) {
                    if (continuation.isActive) continuation.resume(result, null)
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        onLevel(SpeechMath.levelFromRms(rmsdB))
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val text = firstResult(partialResults)
                        if (text.isNotBlank()) partial = text
                    }

                    override fun onResults(results: Bundle?) {
                        val text = firstResult(results)
                        finish(if (text.isBlank()) ListenResult.NoSpeech else ListenResult.Heard(text))
                    }

                    // Words heard before a late error are still a valid answer.
                    override fun onError(error: Int) {
                        finish(if (partial.isNotBlank()) ListenResult.Heard(partial) else ListenMapping.fromError(error))
                    }
                })
                recognizer.startListening(recognitionIntent())
            }
        }
        return outcome
            ?: partial.takeIf { it.isNotBlank() }?.let { ListenResult.Heard(it) }
            ?: ListenResult.NoSpeech
    }

    private fun recognitionIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, RUSSIAN_TAG)
        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)

    private fun firstResult(bundle: Bundle?): String =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    private companion object {
        const val RECORD_AUDIO = "android.permission.RECORD_AUDIO"
        const val RUSSIAN_TAG = "ru-RU"
        const val MIN_LISTEN_MS = 1_000L
        const val SUPPORT_CHECK_MS = 2_000L
    }
}
