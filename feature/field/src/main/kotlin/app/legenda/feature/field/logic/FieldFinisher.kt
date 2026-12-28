package app.legenda.feature.field.logic

import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface FinishState {
    data object Idle : FinishState
    data object Saving : FinishState
    data class Done(val reward: SessionReward) : FinishState
    data class Failed(val message: String) : FinishState
}

/**
 * Saves one finished session at most once. The save runs in [scope], which outlives the screen, so leaving
 * or rotating while it runs neither cancels it nor pays it twice. A failed save can be retried.
 */
class FieldFinisher(
    private val scope: CoroutineScope,
    private val save: suspend (SessionResult) -> SessionReward,
) {
    private val mutable = MutableStateFlow<FinishState>(FinishState.Idle)
    val state: StateFlow<FinishState> = mutable.asStateFlow()
    private var pending: SessionResult? = null

    fun finish(result: SessionResult) {
        when (mutable.value) {
            FinishState.Saving, is FinishState.Done -> return
            else -> {
                pending = result
                submit(result)
            }
        }
    }

    fun retry() {
        if (mutable.value is FinishState.Failed) pending?.let { submit(it) }
    }

    private fun submit(result: SessionResult) {
        mutable.value = FinishState.Saving
        scope.launch {
            mutable.value = try {
                FinishState.Done(save(result))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                FinishState.Failed(SAVE_FAILED)
            }
        }
    }

    internal companion object {
        const val SAVE_FAILED = "This session did not save. Try again."
    }
}
