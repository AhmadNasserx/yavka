package app.legenda.core.design

/** True when [text] has at least one Cyrillic letter. Kept apart from the fonts so plain unit tests can call it. */
internal fun hasCyrillic(text: String): Boolean = text.any { it in '\u0400'..'\u04FF' }
