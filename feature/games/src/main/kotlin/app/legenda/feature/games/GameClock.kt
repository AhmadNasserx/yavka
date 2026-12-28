package app.legenda.feature.games

/**
 * Active time of one game. It stops while the app is paused, so time in the background never
 * makes an answer slow and never counts as practice time.
 */
class GameClock(private val now: () -> Long) {

    private var accumulated = 0L
    private var runningSince: Long? = null

    fun resume() {
        if (runningSince == null) runningSince = now()
    }

    fun pause() {
        val since = runningSince ?: return
        accumulated += now() - since
        runningSince = null
    }

    fun elapsed(): Long = accumulated + (runningSince?.let { now() - it } ?: 0L)
}
