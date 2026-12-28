package app.legenda.feature.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.RussianText
import app.legenda.core.design.LocalReduceMotion
import app.legenda.core.design.Tile
import app.legenda.core.engine.session.Exercise

private const val SENTENCE_SP = 34
private const val SENTENCE_MIN_SP = 22

/**
 * Tiles are placed into the answer line in order and taken back by tapping them there. Repeated words are
 * separate tiles, so each is tracked by its index in [Exercise.Build.tiles]. A dictation is heard, not read,
 * so its text stays hidden while a voice is available.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BuildItem(
    item: Exercise.Build,
    ui: SessionUi,
    onPlace: (Int) -> Unit,
    onReturn: (Int) -> Unit,
    onPlay: (String, Boolean) -> Unit,
) {
    val answered = ui.outcome != null
    val colors = Lg.colors
    val heard = item.audioOnly && ui.ttsStatus == TtsStatus.READY || ui.ttsStatus == TtsStatus.CHECKING
    ItemFrame(
        instruction = if (item.audioOnly) "Listen, then build what you hear." else "Build the sentence.",
        prompt = {
            when {
                item.audioOnly && heard -> BigSpeaker(onPlay = { onPlay(item.sentence.ru, false) })
                item.audioOnly -> FitText(showRu(item.sentence.ru), Lg.type.russianHero, colors.ink, maxSp = SENTENCE_SP, minSp = SENTENCE_MIN_SP, maxLines = 2)
                else -> EnglishPrompt(item.sentence.en)
            }
        },
        answer = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(colors.raised, Lg.shape.medium)
                    .border(1.5.dp, colors.line, Lg.shape.medium)
                    .padding(Lg.space.sm),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
                    verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
                ) {
                    ui.placed.forEach { index ->
                        PlacedTile(
                            text = showRu(item.tiles[index]),
                            onClick = { if (!answered) onReturn(index) },
                        )
                    }
                }
            }
            if (answered && item.audioOnly) {
                Text(item.sentence.en, style = Lg.type.body, color = colors.inkMuted)
            }
            if (answered) {
                RussianText(item.sentence.ru, style = Lg.type.russian, color = colors.ink)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
                verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
            ) {
                item.tiles.forEachIndexed { index, tile ->
                    val used = index in ui.placed
                    Tile(
                        text = showRu(tile),
                        onClick = { if (!used && !answered) onPlace(index) },
                        state = if (used) ChoiceState.DIMMED else ChoiceState.IDLE,
                    )
                }
            }
        },
    )
}

/** A tile that has just landed in the answer line: it settles in with a short fade and scale. */
@Composable
private fun PlacedTile(text: String, onClick: () -> Unit) {
    val landed = remember { MutableTransitionState(false) }
    LaunchedEffect(Unit) { landed.targetState = true }
    val enter = if (LocalReduceMotion.current) fadeIn() else fadeIn() + scaleIn(initialScale = 0.8f)
    AnimatedVisibility(visibleState = landed, enter = enter) {
        Tile(text = text, onClick = onClick, state = ChoiceState.SELECTED)
    }
}
