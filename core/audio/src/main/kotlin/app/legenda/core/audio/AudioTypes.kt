package app.legenda.core.audio

enum class TtsStatus { CHECKING, READY, MISSING_VOICE, UNAVAILABLE }

enum class Effect { TAP, CORRECT, WRONG, COMBO, STAMP, FINISH, STATIC_BURST, TICK }

enum class Haptic { LIGHT, SUCCESS, ERROR, HEAVY }

sealed interface ListenResult {
    data class Heard(val text: String) : ListenResult
    data object NoSpeech : ListenResult
    data class Unavailable(val reason: String) : ListenResult
}
