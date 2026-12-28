package app.legenda.core.audio

import android.speech.SpeechRecognizer

/** Turns recogniser error codes into results the screens can show. */
internal object ListenMapping {
    fun fromError(code: Int): ListenResult = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ListenResult.NoSpeech

        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            ListenResult.Unavailable("Microphone permission is not granted.")

        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            ListenResult.Unavailable("The speech recognizer is busy. Try again in a moment.")

        SpeechRecognizer.ERROR_AUDIO ->
            ListenResult.Unavailable("The microphone could not record. Check that nothing else is using it.")

        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        SpeechRecognizer.ERROR_SERVER,
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED,
        SpeechRecognizer.ERROR_TOO_MANY_REQUESTS ->
            ListenResult.Unavailable("The speech service needs a connection. Install the Russian offline pack or try again online.")

        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            ListenResult.Unavailable("Russian speech recognition is not installed on this device.")

        else -> ListenResult.Unavailable("Speech recognition stopped with error $code.")
    }
}
