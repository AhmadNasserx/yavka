package app.legenda.core.engine.text

data class LegendValues(
    val first: String,
    val patronymic: String,
    val surname: String,
    val gender: String,
    val town: String,
    val townPrep: String,
    val townGen: String,
    val job: String,
    val jobInstr: String,
)

object IslandText {
    private const val MASCULINE = "m"
    private const val GENDER_PREFIX = "g:"
    private const val SENTENCE_END = ".!?…"
    // Every brace is escaped: Android's ICU regex engine rejects a bare "}" that the desktop JVM accepts.
    private val PLACEHOLDER = Regex("\\{([^\\{\\}]*)\\}")

    /**
     * Fills the built-in legend slots, the island slots and {g:masculine|feminine} in one line.
     * A value that starts a sentence is capitalised. Unknown placeholders are removed.
     */
    fun render(line: String, legend: LegendValues, slots: Map<String, String>): String {
        val out = StringBuilder()
        var last = 0
        for (match in PLACEHOLDER.findAll(line)) {
            out.append(line, last, match.range.first)
            val value = resolve(match.groupValues[1], legend, slots)
            out.append(if (startsSentence(out)) capitalise(value) else value)
            last = match.range.last + 1
        }
        out.append(line, last, line.length)
        return out.toString()
    }

    private fun resolve(key: String, legend: LegendValues, slots: Map<String, String>): String {
        if (key.startsWith(GENDER_PREFIX)) {
            val forms = key.removePrefix(GENDER_PREFIX).split('|')
            return if (legend.gender == MASCULINE) forms.first() else forms.getOrElse(1) { forms.first() }
        }
        return when (key) {
            "first" -> legend.first
            "patronymic" -> legend.patronymic
            "surname" -> legend.surname
            "town" -> legend.town
            "townPrep" -> legend.townPrep
            "townGen" -> legend.townGen
            "job" -> legend.job
            "jobInstr" -> legend.jobInstr
            else -> slots[key].orEmpty()
        }
    }

    private fun startsSentence(out: CharSequence): Boolean {
        val text = out.toString().trimEnd()
        return text.isEmpty() || text.last() in SENTENCE_END
    }

    private fun capitalise(value: String): String = value.replaceFirstChar { it.uppercaseChar() }
}
