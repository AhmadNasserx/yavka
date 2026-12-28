package app.legenda.core.audio

/** Pure numeric rules for speech timing, rate and microphone level. */
internal object SpeechMath {
    const val MIN_RATE = 0.25f
    const val MAX_RATE = 3f

    fun effectiveRate(baseRate: Float, rate: Float): Float = (baseRate * rate).coerceIn(MIN_RATE, MAX_RATE)

    /** Generous upper bound for one utterance, so a silent engine cannot hang the caller. */
    fun speakTimeoutMs(length: Int, rate: Float): Long {
        val effective = rate.coerceIn(MIN_RATE, MAX_RATE)
        return ((2_500L + 160L * length) / effective).toLong().coerceIn(2_000L, 90_000L)
    }

    /** Maps a recogniser RMS value (about -2 dB silence to 10 dB loud speech) onto 0..1. */
    fun levelFromRms(rmsDb: Float): Float =
        if (rmsDb.isNaN()) 0f else ((rmsDb + 2f) / 12f).coerceIn(0f, 1f)
}
