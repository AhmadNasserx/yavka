package app.legenda.core.engine.text

/** TYPO: one edit in words of 5+ letters, never when the typo turns it into another inflected ending of up to 2 final letters. */
enum class Verdict { EXACT, TYPO, WRONG }
