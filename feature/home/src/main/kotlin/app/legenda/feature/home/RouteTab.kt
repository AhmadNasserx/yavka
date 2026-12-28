package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.data.ProgressState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.MatchboxLabel
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.StreakMatch
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.feature.home.logic.RouteLogic
import app.legenda.feature.home.logic.StationState

/** One row of the metro line: a stage header, the cipher, a station or a stage exam. */
private sealed interface LineRow {
    data class Header(val stage: Stage, val open: Boolean) : LineRow
    data object Cipher : LineRow
    data class Station(val unit: UnitSummary, val state: StationState) : LineRow
    data class Exam(val stage: Stage, val open: Boolean) : LineRow
}

/** Route: a poster header in the current stage colour, today's orders, fading words, then the metro line. */
@Composable
fun RouteTab(state: MainUi, navigate: Navigate, onRetry: () -> Unit) {
    val progress = state.progress
    when (val index = state.index) {
        Load.Loading -> LoadingPlaceholder(Modifier.padding(Lg.space.gutter))
        is Load.Failed -> FailedNote(index.message, onRetry)
        is Load.Ready<CourseIndex> -> if (progress == null) {
            LoadingPlaceholder(Modifier.padding(Lg.space.gutter))
        } else {
            RouteLine(index.value, progress, state, navigate)
        }
    }
}

@Composable
private fun RouteLine(index: CourseIndex, progress: ProgressState, state: MainUi, navigate: Navigate) {
    val rows = remember(index, progress) { lineRows(index, progress, state.cipherGroups) }
    val list = rememberLazyListState()
    var expanded by rememberSaveable { mutableStateOf(progress.currentUnitId) }
    val currentRow = rows.indexOfFirst { it is LineRow.Station && it.unit.id == progress.currentUnitId }
    LaunchedEffect(currentRow) {
        if (currentRow > 0) list.scrollToItem((currentRow + HEADER_ITEMS - 1).coerceAtLeast(0))
    }
    val goal = state.settings?.dailyGoalXp ?: DEFAULT_GOAL
    LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
        item { RouteHeader(progress, index, goal) }
        item { OrdersStrip(progress) }
        item {
            if (progress.dueCount > 0) {
                Panel(modifier = Modifier.padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
                    Text(
                        "${progress.dueCount} words are fading. A few minutes brings them back.",
                        style = Lg.type.bodyStrong,
                        color = Lg.colors.ink,
                    )
                    Spacer(Modifier.height(Lg.space.sm))
                    PressButton(text = "Review", onClick = { navigate(Route.Session(SessionKind.REVIEW)) }, tone = Tone.MUSTARD)
                }
            }
        }
        items(rows) { row ->
            when (row) {
                is LineRow.Header -> StageHeader(row.stage, row.open)
                LineRow.Cipher -> CipherStation(progress.cipherDone.size, state.cipherGroups) { navigate(Route.CipherHub) }
                is LineRow.Station -> StationRow(
                    unit = row.unit,
                    station = row.state,
                    done = progress.stepsDone[row.unit.id].orEmpty(),
                    expanded = expanded == row.unit.id,
                    onToggle = { expanded = if (expanded == row.unit.id) "" else row.unit.id },
                    navigate = navigate,
                )
                is LineRow.Exam -> ExamStation(row.stage, row.open) {
                    navigate(Route.Session(SessionKind.EXAM, stage = row.stage.number))
                }
            }
        }
        item { Spacer(Modifier.height(Lg.space.xxl)) }
    }
}

private const val HEADER_ITEMS = 3
private const val DEFAULT_GOAL = 40

private fun lineRows(index: CourseIndex, progress: ProgressState, cipherGroups: Int): List<LineRow> {
    val rows = mutableListOf<LineRow>()
    index.stages.forEachIndexed { i, stage ->
        val open = stage.number <= progress.unlockedStage
        rows += LineRow.Header(stage, open)
        if (i == 0 && progress.cipherDone.size < cipherGroups) rows += LineRow.Cipher
        stage.units.forEach { unit ->
            val done = progress.stepsDone[unit.id].orEmpty()
            rows += LineRow.Station(unit, RouteLogic.stationState(unit.id, unit.stage, progress.unlockedStage, progress.currentUnitId, done))
        }
        rows += LineRow.Exam(stage, open)
    }
    return rows
}

/** The poster at the top: Voron, the lit match with the streak, today's XP against the goal and the rank. */
@Composable
private fun RouteHeader(progress: ProgressState, index: CourseIndex, goal: Int) {
    val stage = index.stages.firstOrNull { s -> s.units.any { it.id == progress.currentUnitId } }?.number ?: 1
    Poster(ink = stageColor(stage, Lg.colors.isDark), modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS) {
        val on = LocalContentColor.current
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VoronMedallion(mood = voronMood(progress), size = 72.dp)
                Spacer(Modifier.width(Lg.space.lg))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StreakMatch(count = progress.streak.count, lit = progress.activeToday, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(Lg.space.xs))
                        Text(progress.streak.count.toString(), style = Lg.type.poster, color = on)
                    }
                    Text(progress.rank.title, style = Lg.type.heading, color = on)
                }
            }
            Spacer(Modifier.height(Lg.space.md))
            Text("${progress.todayXp} of $goal XP today", style = Lg.type.bodyStrong, color = on)
            Spacer(Modifier.height(Lg.space.xs))
            ProgressStrip(progress = progress.todayXp.toFloat() / goal.coerceAtLeast(1), color = Lg.colors.mustard)
        }
    }
}

private fun voronMood(progress: ProgressState): VoronMood = when {
    progress.activeToday -> VoronMood.GLAD
    progress.streak.count > 0 -> VoronMood.ALERT
    else -> VoronMood.IDLE
}

@Composable
private fun OrdersStrip(progress: ProgressState) {
    var open by rememberSaveable { mutableStateOf(false) }
    val done = progress.orders.count { it.done }
    Column(Modifier.padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = Lg.space.xs), verticalAlignment = Alignment.CenterVertically) {
            Text("Today's orders: $done of ${progress.orders.size} done", style = Lg.type.bodyStrong, color = Lg.colors.ink, modifier = Modifier.weight(1f))
            Text(if (open) "Hide" else "Show", style = Lg.type.label, color = Lg.colors.inkMuted)
        }
        if (open) {
            progress.orders.forEach { order ->
                Row(Modifier.fillMaxWidth().padding(vertical = Lg.space.xs), verticalAlignment = Alignment.CenterVertically) {
                    Text(order.title, style = Lg.type.body, color = Lg.colors.ink, modifier = Modifier.weight(1f))
                    ProgressStrip(
                        progress = order.progress.toFloat() / order.target.coerceAtLeast(1),
                        modifier = Modifier.width(72.dp),
                        color = if (order.done) Lg.colors.good else Lg.colors.mustard,
                    )
                    Spacer(Modifier.width(Lg.space.sm))
                    Text(if (order.done) "Done" else "${order.progress}/${order.target}", style = Lg.type.small, color = Lg.colors.inkMuted)
                }
            }
        }
    }
}

@Composable
private fun StageHeader(stage: Stage, open: Boolean) {
    val line = stageColor(stage.number, Lg.colors.isDark)
    Column(Modifier.fillMaxWidth().padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.xl, bottom = Lg.space.sm)) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(line, Lg.shape.small))
        Spacer(Modifier.height(Lg.space.sm))
        Text(
            "Stage ${stage.number}: ${stage.title}",
            style = Lg.type.title,
            color = if (open) Lg.colors.ink else Lg.colors.inkMuted,
            modifier = Modifier.semantics { heading() },
        )
        Text("${stage.cefr}, ILR ${stage.ilr}", style = Lg.type.label, color = Lg.colors.inkMuted)
    }
}

/** The line itself: a 6dp rail in the stage colour with a dot per station. */
@Composable
private fun Rail(color: Color, filled: Boolean) {
    Box(Modifier.width(28.dp).height(64.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.width(6.dp).fillMaxSize().background(color))
        Box(
            Modifier
                .size(18.dp)
                .background(color, CircleShape)
                .padding(4.dp)
                .background(if (filled) color else Lg.colors.surface, CircleShape),
        )
    }
}

@Composable
private fun CipherStation(done: Int, total: Int, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = Lg.space.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Rail(stageColor(1, Lg.colors.isDark), filled = false)
        Spacer(Modifier.width(Lg.space.md))
        Column(Modifier.weight(1f)) {
            Text("Station 0: the cipher", style = Lg.type.bodyStrong, color = Lg.colors.ink)
            Text("$done of $total letter groups cracked", style = Lg.type.small, color = Lg.colors.inkMuted)
        }
    }
}

@Composable
private fun StationRow(
    unit: UnitSummary,
    station: StationState,
    done: Set<UnitStep>,
    expanded: Boolean,
    onToggle: () -> Unit,
    navigate: Navigate,
) {
    val line = stageColor(unit.stage, Lg.colors.isDark)
    val locked = station == StationState.LOCKED
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !locked, onClick = onToggle)
                .padding(horizontal = Lg.space.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Rail(line, filled = station == StationState.DONE)
            Spacer(Modifier.width(Lg.space.md))
            Column(Modifier.weight(1f)) {
                Text(unit.title, style = Lg.type.bodyStrong, color = if (locked) Lg.colors.inkMuted else Lg.colors.ink)
                RussianText(text = unit.titleRu, style = Lg.type.label, color = Lg.colors.inkMuted)
            }
            MatchboxLabel(unitId = unit.id, locked = station != StationState.DONE, modifier = Modifier.width(36.dp).height(48.dp))
        }
        if (expanded && !locked) StationPanel(unit, done, navigate)
    }
}

/** The current or a finished station, expanded in place: goal, six stops and one Continue button. */
@Composable
private fun StationPanel(unit: UnitSummary, done: Set<UnitStep>, navigate: Navigate) {
    val next = RouteLogic.nextStep(done)
    Panel(modifier = Modifier.padding(start = Lg.space.gutter + 40.dp, end = Lg.space.gutter, top = Lg.space.xs, bottom = Lg.space.sm)) {
        Text(unit.goal, style = Lg.type.body, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
            UnitStep.entries.forEach { step ->
                val isDone = step in done
                val isNext = step == next
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .background(
                                when {
                                    isDone -> Lg.colors.good
                                    isNext -> Lg.colors.primaryEdge
                                    else -> Lg.colors.line
                                },
                                CircleShape,
                            ),
                    )
                    Text(stepLabel(step), style = Lg.type.small, color = if (isNext) Lg.colors.ink else Lg.colors.inkMuted, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(Lg.space.md))
        if (next != null) {
            PressButton(text = "Continue: ${stepLabel(next)}", onClick = { navigate(RouteLogic.routeFor(unit.id, next)) }, icon = LgIcon.PLAY)
        } else {
            PressButton(text = "Replay lesson 1", onClick = { navigate(RouteLogic.routeFor(unit.id, UnitStep.LESSON_1)) }, tone = Tone.PLAIN)
        }
        QuietButton(text = "Read the briefing", onClick = { navigate(Route.Briefing(unit.id)) }, icon = LgIcon.BOOK)
    }
}

@Composable
private fun ExamStation(stage: Stage, open: Boolean, onStart: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = open, onClick = onStart).padding(horizontal = Lg.space.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Rail(stageColor(stage.number, Lg.colors.isDark), filled = false)
        Spacer(Modifier.width(Lg.space.md))
        Column(Modifier.weight(1f)) {
            Text("Pass the crossing", style = Lg.type.bodyStrong, color = if (open) Lg.colors.ink else Lg.colors.inkMuted)
            Text("The stage ${stage.number} exam. Pass it early to jump ahead.", style = Lg.type.small, color = Lg.colors.inkMuted)
        }
    }
}
