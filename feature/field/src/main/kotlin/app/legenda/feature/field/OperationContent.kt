package app.legenda.feature.field

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.StampMark
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import app.legenda.core.engine.model.Operation
import app.legenda.feature.field.logic.CoverState
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.OperationGame
import app.legenda.feature.field.logic.SceneEnd

data class OperationActions(
    val onGoIn: () -> Unit = {},
    val onLean: () -> Unit = {},
    val onChoose: (Int) -> Unit = {},
    val onPlayNpc: (String) -> Unit = {},
    val onFinishScene: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onLeave: () -> Unit = {},
    val onRetrySave: () -> Unit = {},
)

/** The brief as a red mission poster, or the scene on calm paper with the cover bar above it. */
@Composable
fun OperationBody(
    operation: Operation,
    game: OperationGame,
    briefing: Boolean,
    actions: OperationActions,
    modifier: Modifier = Modifier,
) {
    if (briefing) {
        Poster(ink = Lg.colors.red, modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Lg.space.gutter, vertical = Lg.space.xl),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(operation.setting, style = Lg.type.small, color = LocalContentColor.current)
                Spacer(Modifier.height(Lg.space.md))
                Text(operation.title, style = Lg.type.poster, color = LocalContentColor.current)
                Spacer(Modifier.height(Lg.space.lg))
                Text(operation.brief, style = Lg.type.heading, color = LocalContentColor.current)
                Spacer(Modifier.height(Lg.space.xl))
                Text("Who you meet", style = Lg.type.small, color = LocalContentColor.current)
                Text(operation.npc.name, style = Lg.type.title, color = LocalContentColor.current)
                Text(operation.npc.role, style = Lg.type.body, color = LocalContentColor.current)
            }
        }
        return
    }
    val scroll = rememberScrollState()
    LaunchedEffect(game.chat.size, game.end) { scroll.animateScrollTo(Int.MAX_VALUE) }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(scroll)) {
        CoverBar(cover = game.cover, state = game.state)
        Column(modifier = Modifier.padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
            ChatLog(operation, game, actions)
            Spacer(Modifier.height(Lg.space.md))
            when (game.end) {
                SceneEnd.BLOWN -> BlownPoster(actions)
                SceneEnd.CLEAN -> EndPoster(clean = true)
                SceneEnd.THIN -> EndPoster(clean = false)
                null -> Unit
            }
        }
    }
}

/** The one action for each stage, pinned at the bottom: "Go in", the three replies, or the end actions. */
@Composable
fun OperationBottom(
    game: OperationGame,
    briefing: Boolean,
    finish: FinishState,
    actions: OperationActions,
) {
    PinnedBar {
        when {
            briefing -> PressButton(text = "Go in", onClick = actions.onGoIn, icon = LgIcon.ARROW)
            game.end == null -> if (game.node != null) {
                Column {
                    Caption("Your reply")
                    Spacer(Modifier.height(Lg.space.xs))
                    game.shownReplies().forEachIndexed { index, reply ->
                        ChoiceCard(
                            text = reply.ru,
                            state = ChoiceState.IDLE,
                            onClick = { actions.onChoose(index) },
                            russian = true,
                        )
                        Spacer(Modifier.height(Lg.space.sm))
                    }
                }
            }
            game.end == SceneEnd.BLOWN -> Column {
                PressButton(text = "Try again", onClick = actions.onTryAgain, icon = LgIcon.ARROW)
                QuietButton(text = "Leave", onClick = actions.onLeave)
            }
            else -> when (finish) {
                FinishState.Idle -> PressButton(text = "Finish", onClick = actions.onFinishScene, icon = LgIcon.CHECK)
                FinishState.Saving -> QuietButton(text = "Saving this scene", onClick = {})
                is FinishState.Done -> Unit
                is FinishState.Failed -> PressButton(text = "Try saving again", onClick = actions.onRetrySave, tone = Tone.PLAIN)
            }
        }
    }
}

@Composable
private fun CoverBar(cover: Int, state: CoverState) {
    val colors = Lg.colors
    val tone = when (state) {
        CoverState.SOLID -> colors.good
        CoverState.THIN -> colors.mustard
        CoverState.BLOWN -> colors.red
    }
    val word = when (state) {
        CoverState.SOLID -> "Solid"
        CoverState.THIN -> "Thin"
        CoverState.BLOWN -> "Blown"
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Cover: $word", style = Lg.type.label, color = colors.ink, modifier = Modifier.weight(1f))
            Text("$cover of 100", style = Lg.type.small, color = colors.inkMuted)
        }
        ProgressStrip(progress = cover / 100f, color = tone)
    }
}

@Composable
private fun ChatLog(operation: Operation, game: OperationGame, actions: OperationActions) {
    val npcName = operation.npc.name
    game.chat.forEachIndexed { index, entry ->
        if (entry.npc) {
            val node = entry.nodeId
            val revealed = node != null && node in game.revealed
            NpcBubble(name = npcName, ru = entry.ru, en = entry.en.takeIf { revealed }, onPlay = { actions.onPlayNpc(entry.ru) })
            if (game.end == null && node == game.nodeId && !revealed) {
                LeanInRow(revealed = false, onLean = actions.onLean)
            }
        } else {
            LearnerBubble(entry)
        }
        if (index < game.chat.lastIndex) Spacer(Modifier.height(Lg.space.sm))
    }
}

@Composable
private fun EndPoster(clean: Boolean) {
    Spacer(Modifier.height(Lg.space.md))
    Poster(ink = if (clean) Lg.colors.primary else Lg.colors.mustard, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Lg.space.lg)) {
            StampMark(
                text = if (clean) "Clean exit" else "Got out",
                color = if (clean) Lg.colors.mustard else LocalContentColor.current,
            )
            Spacer(Modifier.height(Lg.space.md))
            Text(
                if (clean) {
                    "Nobody asked a second question. The cover held the whole way."
                } else {
                    "The cover is thin. It held, but one more careless reply would have blown it."
                },
                style = Lg.type.body,
                color = LocalContentColor.current,
            )
        }
    }
}

@Composable
private fun BlownPoster(actions: OperationActions) {
    Spacer(Modifier.height(Lg.space.md))
    Poster(ink = Lg.colors.red, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Lg.space.lg)) {
            StampMark(text = "Blown", color = LocalContentColor.current)
            Spacer(Modifier.height(Lg.space.md))
            VoronSays(mood = VoronMood.IDLE) {
                Text(
                    "The cover is gone. Trying again starts the scene from the start and counts nothing. Leaving keeps your replies as practice, without a unit step.",
                    style = Lg.type.body,
                    color = Lg.colors.ink,
                )
            }
        }
    }
}
