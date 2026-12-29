package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.Audio
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.LocalShowStress
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.StreakMatch
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.core.engine.progress.DailyOrder
import app.legenda.core.engine.text.Ru
import app.legenda.feature.home.logic.Format
import app.legenda.feature.home.logic.VoiceMood
import kotlinx.coroutines.launch

fun VoiceMood.toVoron(): VoronMood = when (this) {
    VoiceMood.IDLE -> VoronMood.IDLE
    VoiceMood.GLAD -> VoronMood.GLAD
    VoiceMood.ALERT -> VoronMood.ALERT
    VoiceMood.ASLEEP -> VoronMood.ASLEEP
}

/**
 * The top of the route: a poster in the current stage's colour with the streak and rank, Voron on a
 * medallion, his line and XP today. It scrolls away, and the slim bar takes over.
 */
@Composable
fun RouteHeaderPoster(header: RouteHeader, accentStage: Int) {
    val colors = Lg.colors
    val fraction = if (header.goalXp > 0) header.xpToday.toFloat() / header.goalXp else 0f
    Poster(
        ink = stageInk(accentStage),
        modifier = Modifier.fillMaxWidth(),
        pattern = PosterPattern.RAYS,
        rayCentre = Offset(0.5f, 0.35f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .background(colors.surface, Lg.shape.medium)
                        .padding(horizontal = Lg.space.md, vertical = Lg.space.xs),
                ) {
                    StreakMatch(count = header.streak, lit = header.lit)
                }
                Spacer(Modifier.weight(1f))
                Text(header.rankTitle, style = Lg.type.heading)
            }
            VoronMedallion(mood = header.voice.mood.toVoron(), size = 120.dp)
            val line = header.voice.line
            Text(
                if (LocalShowStress.current) line else Ru.strip(line),
                style = Lg.type.heading,
                textAlign = TextAlign.Center,
            )
            Row {
                Text("${header.xpToday}", style = Lg.type.poster, modifier = Modifier.alignByBaseline())
                Spacer(Modifier.width(Lg.space.sm))
                Text("of ${header.goalXp} XP today", style = Lg.type.label, modifier = Modifier.alignByBaseline())
            }
            val on = LocalContentColor.current
            ProgressStrip(progress = fraction, color = if (on.luminance() < 0.5f) on else colors.mustard)
        }
    }
}

/** The pinned bar while the route scrolls: streak with count, XP strip, and rank. */
@Composable
fun RouteSlimBar(header: RouteHeader, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val fraction = if (header.goalXp > 0) header.xpToday.toFloat() / header.goalXp else 0f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StreakMatch(count = header.streak, lit = header.lit)
        Spacer(Modifier.width(Lg.space.md))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
            ProgressStrip(progress = fraction, color = colors.mustard)
            Text("${header.xpToday} of ${header.goalXp} XP", style = Lg.type.small, color = colors.inkMuted)
        }
        Spacer(Modifier.width(Lg.space.md))
        Text(header.rankTitle, style = Lg.type.label, color = colors.ink)
    }
}

/** Today's orders. Collapsed it shows only the count, expanded each order with its progress. */
@Composable
fun OrdersStrip(orders: List<DailyOrder>, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val done = orders.count { it.done }
    HomePanel(
        modifier = modifier.semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
        onClick = onToggle,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Today's orders", style = Lg.type.heading, color = colors.ink, modifier = Modifier.weight(1f))
            Text("$done of ${orders.size} done", style = Lg.type.label, color = colors.inkMuted)
            Spacer(Modifier.width(Lg.space.sm))
            LgIconView(
                icon = LgIcon.ARROW,
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.rotate(if (open) 90f else 0f),
            )
        }
        if (open) {
            orders.forEach { order -> OrderRow(order) }
        }
    }
}

@Composable
private fun OrderRow(order: DailyOrder) {
    val colors = Lg.colors
    val shown = minOf(order.progress, order.target)
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.xs), modifier = Modifier.padding(top = Lg.space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(order.title, style = Lg.type.body, color = colors.ink, modifier = Modifier.weight(1f))
            Text("$shown of ${order.target}", style = Lg.type.label, color = colors.inkMuted)
        }
        ProgressStrip(
            progress = if (order.target > 0) shown.toFloat() / order.target else 1f,
            color = if (order.done) colors.mustard else colors.primary,
        )
        Text(
            text = if (order.done) "Done. +${order.reward} XP." else "Worth ${order.reward} XP when done.",
            style = Lg.type.small,
            color = colors.inkMuted,
        )
    }
}

private const val BIRTHDAY_RU = "С днём рожде́ния"

/** Mustard block on the learner's birthday: the Russian greeting, spoken on request, and the age. */
@Composable
fun BirthdayPanel(age: Int, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val context = LocalContext.current.applicationContext
    val audio = Audio.get(context)
    val scope = rememberCoroutineScope()
    TintedPanel(tint = colors.mustardSoft, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RussianText(BIRTHDAY_RU, modifier = Modifier.weight(1f))
            SpeakerButton(onClick = { scope.launch { audio.speak(BIRTHDAY_RU) } })
        }
        Text("It means happy birthday. You are $age today.", style = Lg.type.body, color = colors.ink)
        VoiceMissingNotice()
    }
}

/** Mustard block: words about to fade, with an honest time to clear them. */
@Composable
fun ReviewsPanel(fading: Int, onReview: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    TintedPanel(tint = colors.mustardSoft, modifier = modifier) {
        Text(Format.fadingLine(fading), style = Lg.type.heading, color = colors.ink)
        PressButton(text = "Review", onClick = onReview, tone = Tone.MUSTARD, icon = LgIcon.STAR)
    }
}
