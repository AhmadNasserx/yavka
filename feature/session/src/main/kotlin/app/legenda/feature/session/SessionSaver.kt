package app.legenda.feature.session

import app.legenda.core.audio.Audio
import app.legenda.core.audio.Effect
import app.legenda.core.data.ProgressRepository
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hands a finished session to the progress rules, once, in the app scope. Queued grades are written
 * first, so the result is never saved ahead of the answers it summarises. A failure keeps the result for a retry.
 */
internal class SessionSaver(
    private val progress: ProgressRepository,
    private val audio: Audio,
    private val scope: CoroutineScope,
    private val grades: GradeWriter,
    private val onSaving: () -> Unit,
    private val onSaved: (SessionResult, SessionReward) -> Unit,
    private val onFailed: (Throwable) -> Unit,
) {
    @Volatile
    private var saving = false
    private var last: SessionResult? = null

    fun save(result: SessionResult) {
        if (saving) return
        saving = true
        last = result
        onSaving()
        scope.launch {
            withContext(NonCancellable) {
                try {
                    grades.flush()
                    val reward = progress.finish(result)
                    onSaved(result, reward)
                    audio.effect(Effect.FINISH)
                } catch (error: Exception) {
                    onFailed(error)
                } finally {
                    saving = false
                }
            }
        }
    }

    fun retry() {
        last?.let { save(it) }
    }
}
