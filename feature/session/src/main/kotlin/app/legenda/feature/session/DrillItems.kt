package app.legenda.feature.session

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.RussianText
import app.legenda.core.engine.session.Exercise

/** The worked example shown once before a drill's first card: a red poster with cue, arrow and answer. */
@Composable
internal fun ModelCard(item: Exercise.DrillCard, onStart: () -> Unit) {
    val colors = Lg.colors
    Column(Modifier.fillMaxSize()) {
        Poster(
            ink = colors.red,
            pattern = PosterPattern.RAYS,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val on = LocalContentColor.current
                Text("Worked example", style = Lg.type.label, color = on)
                Spacer(Modifier.height(Lg.space.md))
                FitText(showRu(item.model.cue), Lg.type.russianHero, on, maxSp = MODEL_SP, minSp = MODEL_MIN_SP)
                Spacer(Modifier.height(Lg.space.md))
                LgIconView(icon = LgIcon.ARROW, contentDescription = null, tint = on, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(Lg.space.md))
                FitText(showRu(item.model.answer), Lg.type.russianHero, on, maxSp = MODEL_SP, minSp = MODEL_MIN_SP)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            Text(item.instruction, style = Lg.type.body, color = colors.ink)
            PressButton(text = "Start", onClick = onStart)
        }
    }
}

/**
 * One drill card. The time strip sits directly under the top bar: 12 dp, black, then gold, then red as the
 * time runs out. The instruction stays on screen. With a touch-exploration service on there is no limit.
 * A timeout is slow, not wrong: it shows the answer.
 */
@Composable
internal fun DrillItem(
    item: Exercise.DrillCard,
    ui: SessionUi,
    onChoose: (Int) -> Unit,
    onTimeout: () -> Unit,
    onTick: () -> Unit,
) {
    val answered = ui.outcome != null
    val touchExploration = touchExplorationOn()
    val remaining = remember(ui.presentation) { Animatable(1f) }
    LaunchedEffect(ui.presentation, answered) {
        if (answered || touchExploration) return@LaunchedEffect
        launch {
            if (item.limitMs > TICK_WINDOW_MS) {
                delay(item.limitMs - TICK_WINDOW_MS)
                repeat(TICKS) {
                    onTick()
                    delay(1_000L)
                }
            }
        }
        remaining.animateTo(0f, tween(durationMillis = item.limitMs.toInt(), easing = LinearEasing))
        onTimeout()
    }
    Column(Modifier.fillMaxSize()) {
        if (!touchExploration) {
            TimeStrip(fraction = remaining.value)
        }
        ItemFrame(
            instruction = item.instruction,
            modifier = Modifier.weight(1f),
            prompt = {
                if (touchExploration) {
                    Text("No time limit while TalkBack is on.", style = Lg.type.small, color = Lg.colors.inkMuted)
                }
                FitText(showRu(item.cue), Lg.type.russianHero, Lg.colors.ink, maxSp = CUE_SP, minSp = CUE_MIN_SP)
            },
            answer = { ChoiceList(item.choices, item.answer, ui.outcome, russian = true, onChoose = onChoose) },
        )
    }
}

/** The shrinking time line: 12 dp, full width, colour by how much time is left. */
@Composable
private fun TimeStrip(fraction: Float) {
    val colors = Lg.colors
    val left = fraction.coerceIn(0f, 1f)
    val tint = when {
        left > MUSTARD_BELOW -> colors.primary
        left > RED_BELOW -> colors.mustard
        else -> colors.red
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(STRIP_HEIGHT)
            .semantics { contentDescription = "Time left" },
    ) {
        drawRect(color = colors.line, size = size)
        drawRect(color = tint, size = size.copy(width = size.width * left))
    }
}

@Composable
private fun touchExplorationOn(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
}

private val STRIP_HEIGHT = 12.dp
private const val MUSTARD_BELOW = 0.5f
private const val RED_BELOW = 0.25f
private const val TICK_WINDOW_MS = 3_000L
private const val TICKS = 3
private const val CUE_SP = 48
private const val CUE_MIN_SP = 28
private const val MODEL_SP = 44
private const val MODEL_MIN_SP = 26
