package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.RussianText
import app.legenda.core.design.StreakMatch
import app.legenda.core.design.WeekBars
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.feature.home.logic.PersonalCopy

/** The File tab: the cover, rank, streak, numbers, an honest level estimate, the hardest words and the entries. */
@Composable
fun FileTab(navigate: Navigate, scroll: androidx.compose.foundation.ScrollState) {
    val context = LocalContext.current.applicationContext
    val model: FileViewModel = viewModel { FileViewModel(AppGraph.get(context)) }
    val state by model.content.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
        verticalArrangement = Arrangement.spacedBy(Lg.space.md),
    ) {
        Text(
            "File",
            style = Lg.type.title,
            color = Lg.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        when (val loaded = state) {
            Load.Loading -> LoadingPlaceholder()
            is Load.Failed -> FailedNote(message = loaded.message, onRetry = model::retry)
            is Load.Ready -> FileBody(loaded.value, navigate)
        }
    }
}

@Composable
private fun FileBody(content: FileContent, navigate: Navigate) {
    val colors = Lg.colors
    val progress = content.progress
    val legend = content.settings.legend
    if (legend != null) {
        IdentityCard(
            first = legend.first,
            patronymic = legend.patronymic,
            surname = legend.surname,
            gender = legend.gender,
            townRu = legend.townRu,
            townEn = content.townEn.orEmpty(),
            jobRu = legend.jobRu,
            jobEn = content.jobEn.orEmpty(),
        )
    }
    val realName = content.settings.realName
    if (realName.isNotEmpty()) {
        Text(PersonalCopy.knownAs(realName), style = Lg.type.small, color = colors.inkMuted)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        Text("Rank", style = Lg.type.label, color = colors.inkMuted)
        Row {
            Text(content.rank.title, style = Lg.type.title, color = colors.ink, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(Lg.space.sm))
            RussianText(content.rank.titleRu, style = Lg.type.small, color = colors.inkMuted, modifier = Modifier.alignByBaseline())
        }
        ProgressStrip(progress = content.rankFraction, color = Lg.colors.mustard)
        val next = content.nextRank
        Text(
            if (next != null) "${next.minXp - progress.xp} XP to ${next.title}" else "Top rank reached",
            style = Lg.type.small,
            color = colors.inkMuted,
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Numeral(progress.learnedCount.toString(), "words known")
        Numeral(progress.matureCount.toString(), "words solid")
        Numeral(content.minutes.toString(), "minutes trained")
    }
    HomePanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StreakMatch(count = progress.streak.count, lit = progress.activeToday)
        }
        WeekBars(values = progress.week, goal = content.goalXp)
        Text(
            "Safe houses held: ${progress.streak.safeHouses} of 2.",
            style = Lg.type.bodyStrong,
            color = colors.ink,
        )
        Text(
            "A safe house keeps the match lit through one missed day. You earn one every seven days, and hold two at most.",
            style = Lg.type.small,
            color = colors.inkMuted,
        )
    }
    HomePanel {
        Text("Level", style = Lg.type.label, color = colors.inkMuted)
        Text(content.levelLine, style = Lg.type.heading, color = colors.ink)
        Text(
            "The course covers grammar to C1. Real C1 takes years of reading and talking with people.",
            style = Lg.type.small,
            color = colors.inkMuted,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        SectionHeading("Hardest five")
        if (content.hardest.isEmpty()) {
            Text("No hard words yet. Words you miss more than once collect here.", style = Lg.type.body, color = colors.inkMuted)
        } else {
            content.hardest.forEach { card ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        RussianText(card.word.ru, style = Lg.type.russian, color = colors.ink)
                        PronunciationText(ru = card.word.ru)
                    }
                    Spacer(Modifier.width(Lg.space.sm))
                    Text(card.word.en, style = Lg.type.small, color = colors.inkMuted)
                }
            }
        }
        PressButton(
            text = "Train these",
            onClick = { navigate(Route.Session(kind = SessionKind.QUICK)) },
            enabled = content.hardest.isNotEmpty(),
            icon = LgIcon.ARROW,
        )
    }
    EntryRow("Matchbox album") { navigate(Route.Album) }
    EntryRow("How agents learn") { navigate(Route.Methods) }
    EntryRow("Settings") { navigate(Route.Settings) }
}

/** A poster-size number with its name under it. */
@Composable
private fun Numeral(value: String, label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
        Text(value, style = Lg.type.poster, color = Lg.colors.ink)
        Text(label, style = Lg.type.small, color = Lg.colors.inkMuted)
    }
}

@Composable
private fun EntryRow(title: String, onOpen: () -> Unit) {
    HomePanel(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Lg.type.heading, color = Lg.colors.ink, modifier = Modifier.weight(1f))
            LgIconView(icon = LgIcon.ARROW, contentDescription = null, tint = Lg.colors.ink)
        }
    }
}
