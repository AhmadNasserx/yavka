package app.legenda.core.audio

/** What the chooser needs to know about one installed text to speech voice. */
internal data class VoiceInfo(
    val name: String,
    val language: String,
    val networkRequired: Boolean,
    val features: Set<String>,
)

/** Picks Russian voices that work offline, in a stable order, and varies pitch when there is only one. */
internal object VoiceChooser {
    const val NOT_INSTALLED = "notInstalled"
    private val PITCHES = floatArrayOf(0.92f, 1.0f, 1.08f)

    /** Russian, not network-bound, not flagged as missing data; sorted by name. */
    fun <T> russianOffline(voices: Collection<T>, describe: (T) -> VoiceInfo): List<T> =
        voices
            .filter { voice ->
                val info = describe(voice)
                info.language.equals("ru", ignoreCase = true) &&
                    !info.networkRequired &&
                    NOT_INSTALLED !in info.features
            }
            .sortedBy { describe(it).name }

    /** Index into [voices]; the index wraps in both directions. Null when there are no voices. */
    fun <T> pick(voices: List<T>, index: Int): T? =
        if (voices.isEmpty()) null else voices[index.mod(voices.size)]

    /** With a single voice, each speaker index gets its own slight pitch so two speakers differ. */
    fun pitch(voiceCount: Int, index: Int): Float =
        if (voiceCount == 1) PITCHES[index.mod(PITCHES.size)] else 1f
}
