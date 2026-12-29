package app.legenda.core.audio

/**
 * Chooses which text to speech engine the voice data install intent should open.
 * The app speaks through Google's engine, so the install has to go there too.
 */
internal object InstallerChooser {
    const val GOOGLE = "com.google.android.tts"

    /** Samsung's engine refuses third-party apps, so it is never a target. */
    const val SAMSUNG = "com.samsung.SMT"

    /**
     * The package to target, or null to leave the intent untargeted.
     * [chosen] is the user's default engine; [handlers] are the packages that answer the intent.
     */
    fun pick(chosen: String?, handlers: List<String>): String? {
        val usable = handlers.filter { it != SAMSUNG }.distinct()
        val userChoice = chosen?.trim()?.takeIf { it.isNotEmpty() && it != SAMSUNG }
        return when {
            userChoice != null && userChoice in usable -> userChoice
            GOOGLE in usable -> GOOGLE
            usable.size == 1 -> usable.single()
            else -> null
        }
    }
}
