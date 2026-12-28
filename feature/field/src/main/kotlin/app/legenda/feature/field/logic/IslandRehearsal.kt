package app.legenda.feature.field.logic

enum class RehearsalPhase { READ, FADE, RECALL, DONE }

/** The learner's result for one line from memory. */
data class Recalled(val managed: Boolean, val spoken: Boolean)

/**
 * One rehearsal of an island: read, fade in three passes, then recall each line. A line counts as managed when
 * the speech check reaches [PASS_PERCENT], or when the learner rates it "Got it" without a speech check.
 */
data class IslandRehearsal(
    val lineCount: Int,
    val phase: RehearsalPhase = RehearsalPhase.READ,
    val fadePass: Int = 1,
    val heard: Set<Int> = emptySet(),
    val peeked: Set<Int> = emptySet(),
    val cursor: Int = 0,
    val recalled: List<Recalled?> = List(lineCount) { null },
    val revealed: Boolean = false,
) {
    val isDone: Boolean get() = phase == RehearsalPhase.DONE
    val managed: Int get() = recalled.count { it?.managed == true }
    val spoken: Int get() = recalled.count { it?.spoken == true }
    val listened: Int get() = heard.size
    val current: Int? get() = cursor.takeIf { phase == RehearsalPhase.RECALL && it < lineCount }
    val currentRecorded: Boolean get() = recalled.getOrNull(cursor) != null
    val answeredInRecall: Int get() = recalled.count { it != null }

    fun listenedTo(line: Int): IslandRehearsal = if (line in 0 until lineCount) copy(heard = heard + line) else this

    fun startFade(): IslandRehearsal =
        if (phase != RehearsalPhase.READ) this else copy(phase = RehearsalPhase.FADE, fadePass = 1, peeked = emptySet())

    fun nextFadePass(): IslandRehearsal = when {
        phase != RehearsalPhase.FADE -> this
        fadePass < FadeMask.PASSES -> copy(fadePass = fadePass + 1, peeked = emptySet())
        else -> copy(phase = RehearsalPhase.RECALL, cursor = 0, peeked = emptySet(), revealed = false)
    }

    fun backToRead(): IslandRehearsal = if (phase != RehearsalPhase.FADE) this else copy(phase = RehearsalPhase.READ, peeked = emptySet())

    fun togglePeek(line: Int): IslandRehearsal =
        if (phase != RehearsalPhase.FADE) this
        else copy(peeked = if (line in peeked) peeked - line else peeked + line)

    /** Shows the Russian line of the current recall item, for learners who cannot run the speech check. */
    fun reveal(): IslandRehearsal = if (current == null) this else copy(revealed = true)

    fun scored(percent: Int): IslandRehearsal =
        record(Recalled(managed = percent >= PASS_PERCENT, spoken = true))

    fun rated(gotIt: Boolean): IslandRehearsal = record(Recalled(managed = gotIt, spoken = false))

    fun advance(): IslandRehearsal {
        if (current == null || !currentRecorded) return this
        val next = cursor + 1
        return if (next >= lineCount) {
            copy(phase = RehearsalPhase.DONE, cursor = lineCount, revealed = false)
        } else {
            copy(cursor = next, revealed = false)
        }
    }

    private fun record(result: Recalled): IslandRehearsal {
        val index = current ?: return this
        if (currentRecorded) return this
        val updated = recalled.toMutableList()
        updated[index] = result
        return copy(recalled = updated)
    }

    companion object {
        const val PASS_PERCENT = 70
    }
}
