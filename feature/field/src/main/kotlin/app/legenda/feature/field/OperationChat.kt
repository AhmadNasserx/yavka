package app.legenda.feature.field

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.model.Reply
import app.legenda.feature.field.logic.ChatEntry
import app.legenda.feature.field.logic.CoverState
import app.legenda.feature.field.logic.Quality

@Composable
internal fun CoverMeter(cover: Int, state: CoverState, modifier: Modifier = Modifier) {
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
    val ink = when (state) {
        CoverState.SOLID -> if (colors.isDark) colors.good else colors.goodEdge
        CoverState.THIN -> colors.ink
        CoverState.BLOWN -> if (colors.isDark) colors.red else colors.redEdge
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Cover: $word", style = Lg.type.bodyStrong, color = ink)
            Text("$cover of 100", style = Lg.type.small, color = colors.inkMuted)
        }
        Spacer(Modifier.height(Lg.space.xs))
        ProgressStrip(progress = cover / 100f, color = tone)
    }
}

@Composable
internal fun NpcBubble(name: String, ru: String, en: String?, onPlay: () -> Unit) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .background(colors.raised, Lg.shape.medium)
            .padding(Lg.space.md),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = Lg.type.label, color = colors.inkMuted)
            RussianText(ru, style = Lg.type.russian, color = colors.ink)
            PronunciationText(ru = ru)
            if (en != null) Text(en, style = Lg.type.body, color = colors.inkMuted)
        }
        SpeakerButton(onClick = onPlay, contentDescription = "Play $name")
    }
}

@Composable
internal fun LearnerBubble(entry: ChatEntry) {
    val colors = Lg.colors
    val quality = entry.quality
    val verdict = when (quality) {
        Quality.GOOD -> "Good, no cost"
        Quality.OK -> "Passable, minus 10"
        Quality.BAD -> "Risky, minus 30"
        null -> ""
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp)
            .background(colors.primarySoft, Lg.shape.medium)
            .padding(Lg.space.md),
        horizontalAlignment = Alignment.End,
    ) {
        RussianText(entry.ru, style = Lg.type.russian, color = colors.ink)
        Text(entry.en, style = Lg.type.body, color = colors.inkMuted)
        if (entry.feedback != null) {
            Spacer(Modifier.height(Lg.space.xs))
            Text(verdict, style = Lg.type.label, color = colors.ink)
            Text(entry.feedback, style = Lg.type.small, color = colors.ink)
        }
    }
}

/** The three replies for the current node, shown as Russian only until one is chosen. */
@Composable
internal fun ReplyChoices(replies: List<Reply>, onChoose: (Int) -> Unit) {
    Caption("Your reply")
    Spacer(Modifier.height(Lg.space.xs))
    replies.forEachIndexed { index, reply ->
        ChoiceCard(text = reply.ru, state = ChoiceState.IDLE, onClick = { onChoose(index) }, russian = true)
        Spacer(Modifier.height(Lg.space.sm))
    }
}

@Composable
internal fun LeanInRow(revealed: Boolean, onLean: () -> Unit) {
    if (revealed) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuietButton(text = "Lean in", onClick = onLean)
        Caption("Free, but counted in your debrief.")
    }
}
