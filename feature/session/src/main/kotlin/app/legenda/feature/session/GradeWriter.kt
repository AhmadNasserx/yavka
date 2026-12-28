package app.legenda.feature.session

import app.legenda.core.data.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Writes memory grades in the app scope, so leaving the screen cannot drop them. Each write runs
 * non-cancellable; [flush] waits for every write queued so far, and a save calls it before it finishes.
 */
internal class GradeWriter(private val scope: CoroutineScope, private val progress: ProgressRepository) {
    private val pending = ConcurrentLinkedQueue<Job>()

    fun write(records: List<Record>) {
        records.forEach { record ->
            pending += scope.launch {
                withContext(NonCancellable) {
                    try {
                        progress.recordAnswer(record.wordId, record.grade)
                    } catch (error: Exception) {
                        // One grade that fails to write must not stop the others; the card is simply not updated.
                    }
                }
            }
        }
    }

    suspend fun flush() {
        val jobs = mutableListOf<Job>()
        while (true) jobs += pending.poll() ?: break
        jobs.joinAll()
    }
}
