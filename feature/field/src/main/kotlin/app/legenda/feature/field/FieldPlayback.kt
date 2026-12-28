package app.legenda.feature.field

import app.legenda.core.audio.Audio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * One playback at a time. Starting another stops the current one first, and a cancelled playback
 * does not go on to its next line.
 */
internal class FieldPlayback(private val scope: CoroutineScope, private val audio: Audio) {
    private var job: Job? = null
    private var token = 0L

    val active: Boolean get() = job?.isActive == true

    /** Runs [block] as the only playback. [block] receives a token that is still current while it runs. */
    fun start(block: suspend (token: Long) -> Unit) {
        job?.cancel()
        audio.stop()
        val id = ++token
        job = scope.launch { block(id) }
    }

    fun isCurrent(id: Long): Boolean = id == token

    fun stop() {
        job?.cancel()
        job = null
        token++
        audio.stop()
    }
}
