package app.legenda.core.engine.text

data class WordHit(val word: String, val hit: Boolean)

data class SpeechScore(val percent: Int, val words: List<WordHit>)

object SpeechScorer {
    /** LCS alignment over normalized words; near matches (edit distance <= 1 for 4+ letters) count. */
    fun score(heard: String, expected: String): SpeechScore = TODO()
}
