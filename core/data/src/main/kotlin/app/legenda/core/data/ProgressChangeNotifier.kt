package app.legenda.core.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Calls [AppGraph.onProgressChanged] once, shortly after the last progress change. */
internal class ProgressChangeNotifier(
    private val scope: CoroutineScope,
    private val appContext: Context,
) {
    private var pending: Job? = null

    @Synchronized
    fun changed() {
        pending?.cancel()
        pending = scope.launch {
            delay(DEBOUNCE_MS)
            val hook = AppGraph.onProgressChanged ?: return@launch
            try {
                hook(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Widget refresh is best effort and must never fail the caller's progress write.
            }
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 500L
    }
}
