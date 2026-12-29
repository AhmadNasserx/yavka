package app.legenda.feature.field

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.Tone
import app.legenda.core.engine.model.Island
import app.legenda.feature.field.logic.FadeMask
import app.legenda.feature.field.logic.IslandSlots

/** Step 1 body: one choice per slot, saved as it is made. Options show their English under the Russian. */
@Composable
fun ChooseBody(island: Island, saved: Map<String, String>, onChoose: (String, String) -> Unit, modifier: Modifier = Modifier) {
    val chosen = IslandSlots.chosen(island, saved)
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        FieldHeading("Make it yours")
        Caption("These choices change the lines. Your choices are kept for next time.")
        Spacer(Modifier.height(Lg.space.md))
        island.slots.filter { it.options.isNotEmpty() && it.key != IslandSlots.OWNED }.forEach { slot ->
            PanelTitle(slot.label)
            slot.options.forEach { option ->
                ChoiceCard(
                    text = option.ru,
                    state = if (chosen[slot.key] == option) ChoiceState.SELECTED else ChoiceState.IDLE,
                    onClick = { onChoose(slot.key, option.ru) },
                    supporting = option.en,
                    russian = true,
                )
                Spacer(Modifier.height(Lg.space.sm))
            }
            Spacer(Modifier.height(Lg.space.md))
        }
    }
}

@Composable
fun ChooseBottom(onNext: () -> Unit) {
    PinnedBar {
        PressButton(text = "Read the island", onClick = onNext, icon = LgIcon.BOOK)
    }
}

/** Step 2 body: every line with its translation. The line that is playing is highlighted. */
@Composable
fun ReadBody(
    ru: List<String>,
    en: List<String>,
    playing: Int?,
    voiceReady: Boolean,
    onPlay: (Int) -> Unit,
    onPlayAll: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        FieldHeading("Read it through")
        Caption("Listen to a line, or the whole island. Read the English if you need it.")
        Spacer(Modifier.height(Lg.space.md))
        if (voiceReady) {
            if (playing == null) {
                QuietButton(text = "Play all", onClick = onPlayAll, icon = LgIcon.PLAY)
            } else {
                QuietButton(text = "Stop", onClick = onStop, icon = LgIcon.CLOSE)
            }
            Spacer(Modifier.height(Lg.space.sm))
        }
        ru.forEachIndexed { index, line ->
            LineRow(index, line, en.getOrElse(index) { "" }, current = playing == index, voiceReady = voiceReady, onPlay = onPlay)
            Spacer(Modifier.height(Lg.space.sm))
        }
    }
}

@Composable
fun ReadBottom(onFade: () -> Unit) {
    PinnedBar {
        PressButton(text = "Fade the words", onClick = onFade, icon = LgIcon.EYE)
    }
}

@Composable
private fun LineRow(index: Int, ru: String, en: String, current: Boolean, voiceReady: Boolean, onPlay: (Int) -> Unit) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (current) colors.primarySoft else colors.surface, Lg.shape.medium)
            .padding(Lg.space.md),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            RussianText(ru, style = Lg.type.russian, color = colors.ink)
            PronunciationText(ru = ru)
            Text(en, style = Lg.type.body, color = colors.inkMuted)
        }
        if (voiceReady) {
            SpeakerButton(onClick = { onPlay(index) }, playing = current, contentDescription = "Play line ${index + 1}")
        }
    }
}

/**
 * Step 3 body: three passes, each hiding more of the Russian. Hidden words are printed as bars of the same
 * width as the word, so the line keeps its shape. Tapping a line shows it whole while it stays open.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FadeBody(
    islandId: String,
    ru: List<String>,
    en: List<String>,
    pass: Int,
    peeked: Set<Int>,
    onPeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        FieldHeading("Pass $pass of ${FadeMask.PASSES}")
        Caption(
            when (pass) {
                1 -> "Some words are gone. Say the line in your head, then tap a line to check it."
                2 -> "More words are gone. Tap a line only when you are stuck."
                else -> "Only the first letters are left. Say the whole line before you tap."
            },
        )
        Spacer(Modifier.height(Lg.space.md))
        ru.forEachIndexed { index, line ->
            Panel(onClick = { onPeek(index) }) {
                val ink = Lg.colors.ink
                FlowRow(horizontalArrangement = Arrangement.Start) {
                    val pieces = if (index in peeked) {
                        listOf(FadeMask.Piece(line, FadeMask.Kind.PLAIN))
                    } else {
                        FadeMask.pieces(line, pass, FadeMask.seed(islandId, index))
                    }
                    pieceGroups(pieces).forEach { group ->
                        Row { group.forEach { piece -> FadePiece(piece, ink) } }
                    }
                }
                // Only a line shown whole gets its pronunciation: a faded line would give its hidden words away.
                if (index in peeked) PronunciationText(ru = line)
                Spacer(Modifier.height(Lg.space.xs))
                Caption(en.getOrElse(index) { "" })
            }
            Spacer(Modifier.height(Lg.space.sm))
        }
    }
}

@Composable
fun FadeBottom(pass: Int, onNext: () -> Unit) {
    PinnedBar {
        PressButton(
            text = if (pass >= FadeMask.PASSES) "From memory" else "Next pass",
            onClick = onNext,
            icon = if (pass >= FadeMask.PASSES) LgIcon.MASK else LgIcon.ARROW,
        )
    }
}

/** Keeps each word together with the punctuation and space after it, so a full stop never wraps alone. */
private fun pieceGroups(pieces: List<FadeMask.Piece>): List<List<FadeMask.Piece>> {
    val groups = mutableListOf<MutableList<FadeMask.Piece>>()
    pieces.forEach { piece ->
        val startsWord = piece.kind != FadeMask.Kind.PLAIN || piece.text.first().isLetter()
        if (groups.isEmpty() || startsWord) groups += mutableListOf(piece) else groups.last() += piece
    }
    return groups
}

private val FadeTextStyleSize = 26.sp

@Composable
private fun FadePiece(piece: FadeMask.Piece, ink: Color) {
    val style = Lg.type.russian.copy(fontSize = FadeTextStyleSize, lineHeight = 36.sp)
    val bar = ink.copy(alpha = 0.9f)
    val shape = Lg.shape.small
    when (piece.kind) {
        FadeMask.Kind.PLAIN -> RussianText(piece.text, style = style, color = ink)
        FadeMask.Kind.HIDDEN -> Text(
            text = piece.text,
            style = style,
            color = Color.Transparent,
            modifier = Modifier.background(bar, shape),
        )
        FadeMask.Kind.INITIAL -> Row {
            RussianText(piece.text.take(1), style = style, color = ink)
            Text(
                text = piece.text.drop(1),
                style = style,
                color = Color.Transparent,
                modifier = Modifier.background(bar, shape),
            )
        }
    }
}
