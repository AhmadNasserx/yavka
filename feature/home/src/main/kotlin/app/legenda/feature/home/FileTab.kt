package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.data.ProgressState
import app.legenda.core.design.LabelValue
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.StreakMatch
import app.legenda.core.design.Tone
import app.legenda.core.design.WeekBars
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.feature.home.logic.RouteLogic

/** File: the cover identity on a red block, then rank, streak, the numbers that matter and the way to settings. */
@Composable
fun FileTab(state: MainUi, navigate: Navigate) {
    val progress = state.progress
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        IdentityPoster(state)
        if (progress == null) {
            LoadingPlaceholder(Modifier.padding(Lg.space.gutter))
            return@Column
        }
        Column(Modifier.padding(Lg.space.gutter), verticalArrangement = Arrangement.spacedBy(Lg.space.md)) {
            RankPanel(progress)
            StreakPanel(progress, state.settings?.dailyGoalXp ?: DEFAULT_GOAL)
            NumbersPanel(progress, state)
            if (progress.hardest.isNotEmpty()) {
                Panel {
                    Text("Hardest words", style = Lg.type.heading, color = Lg.colors.ink)
                    Spacer(Modifier.height(Lg.space.xs))
                    progress.hardest.forEach { card ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RussianText(text = card.word.ru, style = Lg.type.bodyStrong, modifier = Modifier.weight(1f))
                            Text(card.word.en, style = Lg.type.small, color = Lg.colors.inkMuted)
                        }
                    }
                    Spacer(Modifier.height(Lg.space.sm))
                    PressButton(text = "Train these", onClick = { navigate(Route.Session(SessionKind.REVIEW)) }, tone = Tone.PLAIN)
                }
            }
            Panel {
                QuietButton(text = "Matchbox album", onClick = { navigate(Route.Album) }, icon = LgIcon.STAR)
                QuietButton(text = "How agents learn", onClick = { navigate(Route.Methods) }, icon = LgIcon.BOOK)
                QuietButton(text = "Settings", onClick = { navigate(Route.Settings) }, icon = LgIcon.GEAR)
            }
        }
    }
}

private const val DEFAULT_GOAL = 40

@Composable
private fun IdentityPoster(state: MainUi) {
    val legend = state.settings?.legend
    Poster(ink = Lg.colors.red, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.STRIPES) {
        val on = LocalContentColor.current
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
        ) {
            Text("Your cover", style = Lg.type.label, color = on)
            if (legend == null) {
                Text("No legend yet", style = Lg.type.poster, color = on)
                Text("Choose a cover identity in Legend, in the Field.", style = Lg.type.bodyStrong, color = on)
            } else {
                RussianText(
                    text = "${legend.first} ${legend.patronymic} ${legend.surname}",
                    style = Lg.type.title.copy(fontFamily = Lg.type.russian.fontFamily),
                    color = on,
                )
                RussianText(text = "${legend.jobRu}, ${legend.townRu}", style = Lg.type.russian, color = on)
            }
        }
    }
}

@Composable
private fun RankPanel(progress: ProgressState) {
    Panel {
        Text("Rank", style = Lg.type.label, color = Lg.colors.inkMuted)
        Text(progress.rank.title, style = Lg.type.title, color = Lg.colors.ink)
        RussianText(text = progress.rank.titleRu, style = Lg.type.label, color = Lg.colors.inkMuted)
        val next = progress.nextRank
        if (next != null) {
            val span = (next.minXp - progress.rank.minXp).coerceAtLeast(1)
            Spacer(Modifier.height(Lg.space.sm))
            ProgressStrip(progress = (progress.xp - progress.rank.minXp).toFloat() / span, color = Lg.colors.mustard)
            Text("${next.minXp - progress.xp} XP to ${next.title}", style = Lg.type.small, color = Lg.colors.inkMuted)
        }
    }
}

@Composable
private fun StreakPanel(progress: ProgressState, goal: Int) {
    val streak = progress.streak
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StreakMatch(count = streak.count, lit = progress.activeToday, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(Lg.space.sm))
            Text(
                if (streak.count == 0) "The match went out. Light another one." else "${streak.count} days lit",
                style = Lg.type.heading,
                color = Lg.colors.ink,
            )
        }
        Spacer(Modifier.height(Lg.space.sm))
        WeekBars(values = progress.week, goal = goal, modifier = Modifier.fillMaxWidth().height(96.dp))
        Spacer(Modifier.height(Lg.space.sm))
        Text(
            "Safe houses: ${streak.safeHouses} of 2. A safe house keeps the match lit on a day you miss.",
            style = Lg.type.small,
            color = Lg.colors.inkMuted,
        )
        Text("Longest: ${streak.best} days", style = Lg.type.small, color = Lg.colors.inkMuted)
    }
}

@Composable
private fun NumbersPanel(progress: ProgressState, state: MainUi) {
    val index = (state.index as? Load.Ready<CourseIndex>)?.value
    val stage = index?.stages?.firstOrNull { s -> s.units.any { it.id == progress.currentUnitId } }
    Panel {
        Text("Numbers that matter", style = Lg.type.heading, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.xs))
        LabelValue("Words known", progress.learnedCount.toString())
        LabelValue("Words solid", progress.matureCount.toString())
        LabelValue("Minutes trained", progress.minutesTotal.toString())
        if (stage != null) {
            Spacer(Modifier.height(Lg.space.sm))
            Text(RouteLogic.levelLine(stage.cefr, stage.ilr), style = Lg.type.bodyStrong, color = Lg.colors.ink)
            Text(
                "The course covers grammar up to C1, but real C1 takes years of reading and talking with people.",
                style = Lg.type.small,
                color = Lg.colors.inkMuted,
            )
        }
    }
}
