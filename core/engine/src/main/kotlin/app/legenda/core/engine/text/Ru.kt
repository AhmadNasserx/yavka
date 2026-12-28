package app.legenda.core.engine.text

object Ru {
    /** Removes stress marks (U+0301). */
    fun strip(s: String): String = TODO()

    /** Strips stress, lowercases, maps ё to е, drops punctuation and collapses spaces. */
    fun normalize(s: String): String = TODO()

    /** Words for tile building: punctuation removed, stress kept. */
    fun tokens(s: String): List<String> = TODO()
}
