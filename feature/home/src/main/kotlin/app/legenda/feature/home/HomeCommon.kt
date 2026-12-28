package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.QuietButton
import app.legenda.core.engine.model.UnitStep

/** What a screen shows while its data loads and when it failed. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<out T>(val value: T) : Load<T>
    data class Failed(val message: String) : Load<Nothing>
}

/** A readable message for a failure, never a stack trace. */
fun readableError(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "Something did not load. Try again."

fun stepLabel(step: UnitStep): String = when (step) {
    UnitStep.LESSON_1 -> "Lesson 1"
    UnitStep.LESSON_2 -> "Lesson 2"
    UnitStep.LESSON_3 -> "Lesson 3"
    UnitStep.DRILL -> "Drill"
    UnitStep.INTERCEPT -> "Intercept"
    UnitStep.OPERATION -> "Operation"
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
