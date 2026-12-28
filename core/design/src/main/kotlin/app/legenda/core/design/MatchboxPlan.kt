package app.legenda.core.design

internal const val MATCHBOX_UNIT_COUNT = 48
private const val MOTIF_STEP = 7
private const val MOTIF_COUNT = 16
private const val INK_PAIR_COUNT = 6
private const val PATTERN_COUNT = 4
private const val PATTERN_BLOCK = 6

/**
 * What a matchbox label shows, derived from the unit id alone. [place] is the unit's position in
 * the course (1..48), [motif] a [MatchboxMotif], [inkPair] an index into the ink pairs and
 * [pattern] a background pattern index.
 */
internal data class MatchboxLayout(val place: Int, val motif: MatchboxMotif, val inkPair: Int, val pattern: Int)

internal object MatchboxPlan {
    private val idPattern = Regex("""s(\d+)u(\d+)""")

    fun layoutOf(unitId: String): MatchboxLayout {
        val place = placeOf(unitId)
        return MatchboxLayout(
            place = place,
            motif = MatchboxMotif.entries[motifIndex(place)],
            inkPair = inkPairIndex(place),
            pattern = patternIndex(place),
        )
    }

    /**
     * Stages 1 to 4 hold 10 units and stage 5 holds 8, so the place is consecutive across stages.
     * Unknown ids fall back to a stable place derived from the id text.
     */
    fun placeOf(unitId: String): Int {
        val match = idPattern.matchEntire(unitId)
        if (match != null) {
            val (stage, order) = match.destructured
            val place = (stage.toInt() - 1) * 10 + order.toInt()
            if (place in 1..MATCHBOX_UNIT_COUNT) return place
        }
        return unitId.hashCode().mod(MATCHBOX_UNIT_COUNT) + 1
    }

    /** Consecutive places get motifs MOTIF_STEP apart, which is coprime with the motif count. */
    fun motifIndex(place: Int): Int = ((place - 1) * MOTIF_STEP).mod(MOTIF_COUNT)

    /**
     * Consecutive places cycle through all six pairs, so any ten neighbours in a stage show at
     * least six. Combined with the motif, (motif, pair) repeats only after 48 places.
     */
    fun inkPairIndex(place: Int): Int = (place - 1).mod(INK_PAIR_COUNT)

    /**
     * Steps by one, plus one extra every six places, so neighbours never share a pattern and the
     * pattern does not repeat in step with the ink pair.
     */
    fun patternIndex(place: Int): Int = ((place - 1) + (place - 1) / PATTERN_BLOCK).mod(PATTERN_COUNT)
}
