package app.legenda.core.engine.text

/**
 * How Russian text sounds in English letters, for an English reader who does not know Cyrillic.
 * Syllables are joined by "-", the stressed syllable is in capitals and one-syllable words stay
 * lower case. Text without Cyrillic letters passes through unchanged.
 */
object Pronunciation {

    private const val STRESS = '\u0301'
    private const val JOIN = "-"
    private const val VOWELS = "аеёиоуыэюя"
    private const val SIGNS = "ъь"
    private const val IOTATED = "еёюяи"
    private const val HUSHING = "жшц"
    private const val SOFT_HUSHING = "чщ"
    private const val VOICED = "бвгджз"
    private const val VOICELESS = "пфктсшхцчщ"
    private const val VOICING = "тксшп"
    private const val VOICED_TARGET = "бгдзж"
    private const val STOP_OR_FRICATIVE = "бпдтгквфжшзсх"
    private const val LIQUID = "рл"
    private const val PREPOSITIONS = "вкс"

    /** Clitic prepositions and particles: the vowel is unstressed even when the word stands alone. */
    private val CLITICS = setOf("о", "об", "от", "по", "до", "под", "со", "во", "ко", "про")

    /** Declinable words with a hard е inside the stem; the stem may take a noun ending. */
    private val HARD_E_STEMS = listOf(
        "интернет", "отел", "компьютер", "бизнес", "менеджер", "сейф", "бассейн", "тезис", "тест",
        "темп", "теннис", "свитер", "модел",
    )

    /** Endings a declinable stem may take, so that тесто and температура stay soft. */
    private val NOUN_ENDINGS = setOf(
        "", "ь", "а", "я", "у", "ю", "е", "ы", "и", "ом", "ем", "ов", "ей", "ам", "ям", "ами", "ями", "ах", "ях",
    )

    /** Indeclinable words: every е is hard. */
    private val HARD_E_WHOLE = setOf("купе", "шоссе", "резюме", "пюре")

    /** Words that start with these have a hard е only within the prefix. */
    private val HARD_E_PREFIXES = listOf("кафе", "кофе")

    /** -ого/-его words that keep g instead of v, and the interjection ого. */
    private val NOT_GENITIVE_V = setOf("много", "немного", "дорого", "строго", "ого")

    /** Words with v for г that do not end in -ого/-его. */
    private val GENITIVE_V = setOf("сегодня", "сегодняшний")

    /** Words where ч is spoken sh. */
    private val CH_AS_SH = setOf(
        "что", "чтобы", "ничто", "конечно", "скучно", "нарочно", "яичница",
    )

    private enum class Kind { VOWEL, CONSONANT, PART, SIGN }

    /** One sound. [letter] is the source letter, used by the voicing rules. */
    private class Phone(val kind: Kind, var letter: Char, var sound: String) {
        var stressed = false
        var fixed = false
        var tie = false
        var diphthong = false
    }

    private class Token(val text: String, val russian: Boolean)

    /** Converts a word, phrase or sentence. */
    fun of(ru: String): String {
        val tokens = tokenize(ru)
        val out = StringBuilder()
        tokens.forEachIndexed { index, token ->
            out.append(if (token.russian) word(token.text, following(tokens, index)) else token.text)
        }
        return out.toString()
    }

    private fun isRussian(c: Char): Boolean = c in 'а'..'я' || c == 'ё' || c in 'А'..'Я' || c == 'Ё'

    /** Splits text into Russian words (a hyphen between two Russian parts stays inside) and everything else. */
    private fun tokenize(ru: String): List<Token> {
        val tokens = ArrayList<Token>()
        val other = StringBuilder()
        var i = 0
        while (i < ru.length) {
            if (!isRussian(ru[i])) {
                other.append(ru[i])
                i++
                continue
            }
            if (other.isNotEmpty()) {
                tokens += Token(other.toString(), false)
                other.clear()
            }
            val start = i
            while (i < ru.length) {
                val c = ru[i]
                val joinsParts = c == '-' && i > start && i + 1 < ru.length && isRussian(ru[i + 1])
                if (isRussian(c) || c == STRESS || joinsParts) i++ else break
            }
            tokens += Token(ru.substring(start, i), true)
        }
        if (other.isNotEmpty()) tokens += Token(other.toString(), false)
        return tokens
    }

    /** The first letter of the next Russian word, when only spaces separate it. */
    private fun following(tokens: List<Token>, index: Int): Char? {
        for (j in index + 1 until tokens.size) {
            val token = tokens[j]
            if (token.russian) return token.text[0].lowercaseChar()
            if (token.text.isNotBlank()) return null
        }
        return null
    }

    private fun word(raw: String, following: Char?): String {
        val text = StringBuilder()
        var mark = -1
        for (c in raw) {
            if (c == STRESS) {
                if (text.isNotEmpty()) mark = text.length - 1
            } else {
                text.append(c.lowercaseChar())
            }
        }
        val s = text.toString()
        if (s.isEmpty()) return ""
        if (s.length == 1 && s[0] in PREPOSITIONS) return preposition(s[0], following)

        val vowelCount = s.count { it in VOWELS }
        val stress = when {
            mark >= 0 -> mark
            s.contains('ё') -> s.indexOf('ё')
            vowelCount == 1 && s !in CLITICS -> s.indexOfFirst { it in VOWELS }
            else -> -1
        }
        val phones = phones(s, stress)
        return syllables(merge(phones))
    }

    /** Letters to sounds, with silent letters and the context rules applied. */
    private fun phones(s: String, stress: Int): List<Phone> {
        val n = s.length
        val hardEnd = hardEndOf(s)
        val tsa = s.endsWith("тся") || s.endsWith("ться")
        val genitive = (s.endsWith("ого") || s.endsWith("его")) && s !in NOT_GENITIVE_V || s in GENITIVE_V
        val silent = BooleanArray(n)
        val override = arrayOfNulls<String>(n)
        val fixed = BooleanArray(n)
        val tie = BooleanArray(n)

        for (i in 0 until n) {
            val c = s[i]
            val prev = s.getOrNull(i - 1)
            val next = s.getOrNull(i + 1)
            when {
                c == 'в' && s.startsWith("ств", i + 1) -> silent[i] = true
                c == 'л' && next == 'н' && s.getOrNull(i + 2) == 'ц' -> silent[i] = true
                c == 'д' && ((prev == 'р' && next == 'ц') || (prev == 'з' && next == 'н')) -> silent[i] = true
                c == 'т' && prev == 'с' && (next == 'н' || next == 'л') -> silent[i] = true
                (c == 'с' || c == 'з') && next == 'ч' -> {
                    override[i] = "shch"
                    fixed[i] = true
                    silent[i + 1] = true
                }
                c == 'с' && (next == 'щ' || next == 'ш') -> silent[i] = true
                c == 'г' && next == 'к' -> {
                    override[i] = "kh"
                    fixed[i] = true
                }
                c == 'г' && genitive -> {
                    override[i] = "v"
                    fixed[i] = true
                }
                c == 'ч' && s in CH_AS_SH -> override[i] = "sh"
                c == 'й' && (prev == 'а' || prev == 'я' || prev == 'и' || (prev == 'о' && i - 1 != stress)) ->
                    silent[i] = true
            }
        }
        // луйста: the у and й are not spoken (пожа́луйста)
        val luy = s.indexOf("луйста")
        if (luy >= 0) {
            silent[luy + 1] = true
            silent[luy + 2] = true
        }
        // тся and ться: the т joins the с in one onset
        if (tsa) tie[if (s[n - 3] == 'т') n - 3 else n - 4] = true

        val phones = ArrayList<Phone>()
        for (i in 0 until n) {
            if (silent[i]) continue
            val c = s[i]
            val next = s.getOrNull(i + 1)
            when {
                c == '-' -> phones += Phone(Kind.PART, c, "")
                c in SIGNS -> if (next != null && next in IOTATED) phones += Phone(Kind.SIGN, c, "")
                c in VOWELS -> {
                    val phone = Phone(Kind.VOWEL, c, vowel(s, i, i == stress, i < hardEnd, tsa))
                    phone.stressed = i == stress
                    phone.diphthong = s.getOrNull(i + 1) == 'й' &&
                        (c == 'а' || c == 'я' || (c == 'о' && i != stress))
                    phones += phone
                }
                else -> {
                    val phone = Phone(Kind.CONSONANT, c, override[i] ?: consonant(c))
                    phone.fixed = fixed[i]
                    phone.tie = tie[i]
                    phones += phone
                }
            }
        }
        return phones
    }

    /** How many letters from the start of the word keep a hard е. */
    private fun hardEndOf(s: String): Int {
        for (stem in HARD_E_STEMS) {
            if (s.startsWith(stem) && s.substring(stem.length) in NOUN_ENDINGS) return stem.length
        }
        if (s in HARD_E_WHOLE) return s.length
        for (prefix in HARD_E_PREFIXES) {
            if (s.startsWith(prefix)) return prefix.length
        }
        return 0
    }

    private fun vowel(s: String, i: Int, stressed: Boolean, hard: Boolean, tsa: Boolean): String {
        val prev = s.getOrNull(i - 1)
        val afterHushing = prev != null && prev in HUSHING
        val afterSoftHushing = prev != null && prev in SOFT_HUSHING
        val hushed = afterHushing || afterSoftHushing
        val afterSign = prev != null && prev in SIGNS
        return when (s[i]) {
            'а' -> if (s.getOrNull(i + 1) == 'й') "ai" else "a"
            'о' -> when {
                stressed -> "o"
                s.getOrNull(i + 1) == 'й' -> "ai"
                else -> "a"
            }
            'у' -> "oo"
            'ы' -> "i"
            'э' -> "e"
            'и' -> when {
                s.getOrNull(i + 1) == 'й' -> "ee"
                afterHushing -> "i"
                afterSign -> "yee"
                else -> "ee"
            }
            'е' -> if (hard || hushed) "e" else "ye"
            'ё' -> if (hushed) "o" else "yo"
            'ю' -> if (hushed) "oo" else "yoo"
            'я' -> when {
                hushed || (tsa && i == s.length - 1) -> "a"
                s.getOrNull(i + 1) == 'й' -> "yai"
                else -> "ya"
            }
            else -> ""
        }
    }

    private fun consonant(c: Char): String = when (c) {
        'б' -> "b"
        'в' -> "v"
        'г' -> "g"
        'д' -> "d"
        'ж' -> "zh"
        'з' -> "z"
        'й' -> "y"
        'к' -> "k"
        'л' -> "l"
        'м' -> "m"
        'н' -> "n"
        'п' -> "p"
        'р' -> "r"
        'с' -> "s"
        'т' -> "t"
        'ф' -> "f"
        'х' -> "kh"
        'ц' -> "ts"
        'ч' -> "ch"
        'ш' -> "sh"
        'щ' -> "shch"
        else -> ""
    }

    private fun devoicedLetter(c: Char): Char? = when (c) {
        'б' -> 'п'
        'в' -> 'ф'
        'г' -> 'к'
        'д' -> 'т'
        'ж' -> 'ш'
        'з' -> 'с'
        else -> null
    }

    private fun voicedLetter(c: Char): Char? = when (c) {
        'т' -> 'д'
        'к' -> 'г'
        'с' -> 'з'
        'п' -> 'б'
        'ш' -> 'ж'
        else -> null
    }

    /** Changes the letter and its sound together, for example з -> с before т. */
    private fun become(p: Phone, letter: Char) {
        p.letter = letter
        p.sound = consonant(letter)
    }

    /**
     * Final devoicing first, then voicing between neighbouring consonants (right to left, so a
     * change carries to the letters before it), then double consonants written once.
     */
    private fun merge(phones: List<Phone>): List<Phone> {
        for (k in phones.indices) {
            val p = phones[k]
            val final = k == phones.lastIndex || phones[k + 1].kind == Kind.PART
            if (p.kind == Kind.CONSONANT && !p.fixed && final) devoicedLetter(p.letter)?.let { become(p, it) }
        }
        for (k in phones.size - 2 downTo 0) {
            val a = phones[k]
            val b = phones[k + 1]
            if (a.kind != Kind.CONSONANT || b.kind != Kind.CONSONANT || a.fixed) continue
            if (a.letter in VOICED && b.letter in VOICELESS) {
                devoicedLetter(a.letter)?.let { become(a, it) }
            } else if (a.letter in VOICING && b.letter in VOICED_TARGET) {
                voicedLetter(a.letter)?.let { become(a, it) }
            }
        }
        val merged = ArrayList<Phone>()
        for (p in phones) {
            val last = merged.lastOrNull()
            val repeated = p.kind == Kind.CONSONANT && last != null && last.kind == Kind.CONSONANT &&
                p.sound.isNotEmpty() && last.sound == p.sound
            if (!repeated) merged += p
        }
        return merged
    }

    /** One syllable per vowel. Consonants between vowels are split by [split]. */
    private fun syllables(phones: List<Phone>): String {
        val vowels = phones.indices.filter { phones[it].kind == Kind.VOWEL }
        if (vowels.isEmpty()) return phones.filter { it.kind == Kind.CONSONANT }.joinToString("") { it.sound }
        val m = vowels.size
        val onsets = List(m) { mutableListOf<Phone>() }
        val codas = List(m) { mutableListOf<Phone>() }
        phones.subList(0, vowels[0]).filter { it.kind == Kind.CONSONANT }.forEach { onsets[0] += it }
        phones.subList(vowels[m - 1] + 1, phones.size)
            .filter { it.kind == Kind.CONSONANT }
            .forEach { codas[m - 1] += it }
        for (k in 0 until m - 1) {
            val run = phones.subList(vowels[k] + 1, vowels[k + 1])
            val endsWord = k == m - 2 && vowels[m - 1] == phones.lastIndex &&
                phones[vowels[m - 1]].letter == 'а'
            val (coda, onset) = split(run, endsWord)
            codas[k] += coda
            onsets[k + 1] += onset
        }
        return (0 until m).joinToString(JOIN) { k ->
            val vowel = phones[vowels[k]]
            val coda = codas[k].joinToString("") { it.sound }
            // ai reads as "ay" in fail, so before a consonant in the same syllable it becomes ahy
            val nucleus = if (vowel.diphthong && coda.isNotEmpty()) vowel.sound.replace("ai", "ahy") else vowel.sound
            val text = onsets[k].joinToString("") { it.sound } + nucleus + coda
            if (vowel.stressed && m > 1) text.uppercase() else text
        }
    }

    /**
     * Splits the consonants between two vowels into coda and onset. The last consonant goes to the
     * next syllable, except a stop or fricative plus р or л, a tied т and a word-final -ста, which
     * stay together.
     */
    private fun split(run: List<Phone>, endsWord: Boolean): Pair<List<Phone>, List<Phone>> {
        val gap = run.indexOfLast { it.kind != Kind.CONSONANT }
        if (gap >= 0) {
            val before = run.subList(0, gap).filter { it.kind == Kind.CONSONANT }
            val after = run.subList(gap + 1, run.size).filter { it.kind == Kind.CONSONANT }
            return before to after
        }
        val n = run.size
        if (n == 0) return emptyList<Phone>() to emptyList()
        if (n == 1) return emptyList<Phone>() to run
        val a = run[n - 2]
        val b = run[n - 1]
        val together = a.tie ||
            (endsWord && a.letter == 'с' && b.letter == 'т') ||
            (a.letter in STOP_OR_FRICATIVE && b.letter in LIQUID)
        return if (together) run.subList(0, n - 2) to run.subList(n - 2, n)
        else run.subList(0, n - 1) to run.subList(n - 1, n)
    }

    /** в, к and с take the first sound of the next word. */
    private fun preposition(c: Char, next: Char?): String = when (c) {
        'в' -> if (next != null && next in VOICELESS) "f" else "v"
        'к' -> if (next != null && next in VOICED_TARGET) "g" else "k"
        else -> when (next) {
            'ж' -> "zh"
            'б', 'г', 'д', 'з' -> "z"
            'ч', 'щ' -> "sh"
            else -> "s"
        }
    }
}
