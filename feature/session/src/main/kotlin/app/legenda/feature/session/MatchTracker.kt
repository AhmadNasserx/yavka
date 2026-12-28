package app.legenda.feature.session

/**
 * Taps of one Match attempt. Index i is the Russian tile and the English tile of the same pair.
 * A tap on a left and a right tile is judged once both are chosen: the same index is a match,
 * anything else is a mismatch that marks both words.
 */
internal class MatchTracker(val size: Int) {
    val matched = mutableSetOf<Int>()
    val mismatched = mutableSetOf<Int>()

    var selectedLeft: Int? = null
        private set

    var selectedRight: Int? = null
        private set

    /** The last wrong pair as (left, right), until the next tap. */
    var lastMismatch: Pair<Int, Int>? = null
        private set

    val complete: Boolean get() = matched.size == size

    val flawless: Boolean get() = mismatched.isEmpty()

    fun tapLeft(index: Int) {
        if (!isOpen(index)) return
        selectedLeft = index
        lastMismatch = null
        judge()
    }

    fun tapRight(index: Int) {
        if (!isOpen(index)) return
        selectedRight = index
        lastMismatch = null
        judge()
    }

    private fun isOpen(index: Int): Boolean = index in 0 until size && index !in matched

    private fun judge() {
        val left = selectedLeft ?: return
        val right = selectedRight ?: return
        selectedLeft = null
        selectedRight = null
        if (left == right) {
            matched += left
        } else {
            mismatched += left
            mismatched += right
            lastMismatch = left to right
        }
    }
}
