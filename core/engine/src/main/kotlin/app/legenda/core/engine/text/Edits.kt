package app.legenda.core.engine.text

import kotlin.math.abs

internal object Edits {

    /** True when [a] and [b] are equal or differ by one insertion, deletion or substitution. */
    fun withinOneEdit(a: String, b: String): Boolean {
        if (a == b) return true
        if (abs(a.length - b.length) > 1) return false
        val longer = if (a.length >= b.length) a else b
        val shorter = if (a.length >= b.length) b else a
        var p = 0
        while (p < shorter.length && longer[p] == shorter[p]) p++
        return if (longer.length == shorter.length) {
            longer.substring(p + 1) == shorter.substring(p + 1)
        } else {
            longer.substring(p + 1) == shorter.substring(p)
        }
    }

    /** True when [a] and [b] differ by exactly one insertion, deletion, substitution or adjacent transposition. */
    fun isSingleEdit(a: String, b: String): Boolean {
        if (withinOneEdit(a, b)) return true
        if (a.length != b.length) return false
        val p = a.indices.firstOrNull { a[it] != b[it] } ?: return false
        return p + 1 < a.length &&
            a[p] == b[p + 1] &&
            a[p + 1] == b[p] &&
            a.substring(p + 2) == b.substring(p + 2)
    }
}
