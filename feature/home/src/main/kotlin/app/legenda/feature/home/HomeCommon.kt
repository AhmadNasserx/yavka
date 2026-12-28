package app.legenda.feature.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.Panel
import app.legenda.core.design.QuietButton
import app.legenda.core.engine.model.UnitStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** What a screen shows while its data loads and when it failed. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<out T>(val value: T) : Load<T>
    data class Failed(val message: String) : Load<Nothing>
}

/** A readable message for a failure, never a stack trace. */
fun readableError(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "Something did not load. Try again."

/** Loads reference data (course index, alphabet, ...) once, and again on [retry] after a failure. */
class ReferenceLoader<T>(private val scope: CoroutineScope, private val load: suspend () -> T) {
    val state = MutableStateFlow<Load<T>>(Load.Loading)

    init {
        retry()
    }

    fun retry() {
        state.value = Load.Loading
        scope.launch {
            state.value = try {
                Load.Ready(load())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Load.Failed(readableError(e))
            }
        }
    }
}

fun stepLabel(step: UnitStep): String = when (step) {
    UnitStep.LESSON_1 -> "Lesson 1"
    UnitStep.LESSON_2 -> "Lesson 2"
    UnitStep.LESSON_3 -> "Lesson 3"
    UnitStep.DRILL -> "Drill"
    UnitStep.INTERCEPT -> "Intercept"
    UnitStep.OPERATION -> "Operation"
}

/** Opens a web address in a browser. Returns false when no app can open it, so callers can show the address instead. */
fun openLink(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

/** A calm block of the panel colour while data arrives. No spinner. */
@Composable
fun LoadingPlaceholder(modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(colors.surface, Lg.shape.medium)
            .semantics { contentDescription = "Loading" },
    )
}

/** A readable failure with an optional retry. */
@Composable
fun FailedNote(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(message, style = Lg.type.body, color = colors.ink)
        if (onRetry != null) {
            QuietButton(text = "Try again", onClick = onRetry)
        }
    }
}

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Lg.type.heading,
        color = Lg.colors.ink,
        modifier = modifier.semantics { heading() },
    )
}

/** A flat panel in a tint, for the reviews and warnings. Same corners as [app.legenda.core.design.Panel]. */
@Composable
fun TintedPanel(
    tint: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tint, Lg.shape.medium)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        content = content,
    )
}

/** A surface panel whose rows are spaced evenly. Use it for every card of the home screens. */
@Composable
fun HomePanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Panel(modifier = modifier, onClick = onClick, padding = padding) {
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm), content = content)
    }
}
