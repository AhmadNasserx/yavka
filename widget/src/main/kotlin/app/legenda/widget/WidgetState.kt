package app.legenda.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.glance.LocalContext
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/** What a widget can show: the app is not set up yet, reading failed, or the snapshot is ready. */
internal sealed interface WidgetState {
    data object NotOnboarded : WidgetState

    data object Unavailable : WidgetState

    data class Ready(
        val settings: AppSettings,
        val progress: ProgressState,
        val index: CourseIndex,
        val hour: Int,
    ) : WidgetState
}

private const val MINUTE_MILLIS = 60_000L

/** The first snapshot, read before composition so the widget never starts from a loading state. */
internal suspend fun loadWidgetState(context: Context): WidgetState = try {
    val graph = AppGraph.get(context)
    val settings = graph.settings.settings.first()
    if (!settings.onboarded) {
        WidgetState.NotOnboarded
    } else {
        val progress = graph.progress.state.first()
        val index = graph.course.index()
        WidgetState.Ready(settings, progress, index, localHour(graph))
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    WidgetState.Unavailable
}

/**
 * Settings, progress and the local hour, followed while the widget is on screen. Any failure turns into
 * [WidgetState.Unavailable] rather than an error inside composition.
 */
internal fun liveWidgetStates(context: Context): Flow<WidgetState> = flow {
    val graph = AppGraph.get(context)
    val index = graph.course.index()
    emitAll(
        combine(graph.settings.settings, graph.progress.state, hourTicks(graph)) { settings, progress, hour ->
            if (settings.onboarded) {
                WidgetState.Ready(settings, progress, index, hour)
            } else {
                WidgetState.NotOnboarded
            }
        },
    )
}.catch { emit(WidgetState.Unavailable) }

/** The local hour, emitted again each time it changes. Checked every minute so 18:00, 23:00 and 06:00 are seen. */
private fun hourTicks(graph: AppGraph): Flow<Int> = flow {
    while (true) {
        emit(localHour(graph))
        delay(MINUTE_MILLIS - graph.clock.nowMillis() % MINUTE_MILLIS)
    }
}.distinctUntilChanged()

private fun localHour(graph: AppGraph): Int =
    Instant.ofEpochMilli(graph.clock.nowMillis()).atZone(ZoneId.systemDefault()).hour

/** The live state for a widget's composition, starting from [initial]. */
@Composable
internal fun rememberWidgetState(initial: WidgetState): WidgetState {
    val context = LocalContext.current
    val flow = remember(context) { liveWidgetStates(context) }
    return flow.collectAsState(initial = initial).value
}
