package app.legenda.feature.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.VerdictSheet
import app.legenda.feature.games.station.NumberKind
import app.legenda.feature.games.station.StationGame
import app.legenda.feature.games.station.StationNumbers

/**
 * One round: a blue poster with the radio and the number in very large type, the keypad on paper
 * below. After the answer the paper holds the reveal and Continue.
 */
@Composable
fun StationPlay(
    ui: StationUi,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onSend: () -> Unit,
    onReplay: () -> Unit,
    onContinue: () -> Unit,
) {
    val round = ui.round ?: return
    val playing = ui.phase == StationPhase.PLAYING
    Column(modifier = Modifier.fillMaxSize()) {
        Poster(
            ink = stationInk(Lg.colors.isDark),
            pattern = PosterPattern.RAYS,
            rayCentre = Offset(0.2f, 0.9f),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LivesMarks(lives = ui.lives, total = StationGame.LIVES)
                    Spacer(Modifier.weight(1f))
                    Text("Score ${ui.score}", style = Lg.type.bodyStrong)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StationRadio(Modifier.size(width = 112.dp, height = 80.dp))
                    Spacer(Modifier.width(Lg.space.md))
                    Text(
                        "Level ${round.level}. ${StationNumbers.levelName(round.level)}",
                        style = Lg.type.label,
                    )
                }
                if (playing) {
                    TypedNumber(typed = ui.typed, kind = round.kind)
                } else {
                    Text(round.shown, style = Lg.type.poster.copy(fontSize = 56.sp, lineHeight = 58.sp))
                    RussianText(round.words, style = Lg.type.russian, color = LocalContentColor.current)
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            if (playing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (ui.speaking) "Listen. Static on the line." else "Type the number you heard.",
                        style = Lg.type.heading,
                        color = Lg.colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    QuietButton(text = "Again", onClick = onReplay)
                }
                Text(
                    if (ui.replays == 0) "One replay is free." else "Each further replay costs half this round's points.",
                    style = Lg.type.small,
                    color = Lg.colors.inkMuted,
                )
                StationKeypad(
                    enabled = true,
                    sendEnabled = ui.typed.isNotEmpty(),
                    onDigit = onDigit,
                    onDelete = onDelete,
                    onSend = onSend,
                )
            } else {
                val outcome = ui.outcome
                if (outcome != null) {
                    VerdictSheet(
                        visible = true,
                        correct = outcome.correct,
                        title = if (outcome.correct) "Right." else "Not this one.",
                        detail = if (outcome.correct) "+${outcome.award} points." else "You typed ${ui.typed}.",
                        onContinue = onContinue,
                        modifier = Modifier.fillMaxWidth(),
                        extra = {
                            if (ui.lives == 0) {
                                Text("Three misses end the game.", style = Lg.type.label, color = Lg.colors.inkMuted)
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Very large while the number is short; a phone number with its spaces needs smaller type to fit the width. */
private fun typedSize(length: Int): Int = when {
    length <= 3 -> 96
    length <= 4 -> 80
    else -> 56
}

@Composable
private fun TypedNumber(typed: String, kind: NumberKind) {
    val shown = if (kind == NumberKind.PHONE) typed.chunked(2).joinToString(" ") else typed
    Text(
        text = shown.ifEmpty { "-" },
        style = Lg.type.poster.copy(fontSize = typedSize(shown.length).sp, lineHeight = (typedSize(shown.length) + 2).sp),
        modifier = Modifier.semantics {
            contentDescription = if (typed.isEmpty()) "Nothing typed yet" else "Typed $shown"
            liveRegion = LiveRegionMode.Polite
        },
    )
}
