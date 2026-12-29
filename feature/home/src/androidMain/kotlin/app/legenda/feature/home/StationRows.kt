package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.MatchboxLabel
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Tone
import app.legenda.core.engine.model.UnitStep
import app.legenda.feature.home.logic.LineItem
import app.legenda.feature.home.logic.Stop
import app.legenda.feature.home.logic.StopState
import app.legenda.feature.home.logic.UnitStatus

/** A unit on the line. The current unit is one raised panel; the others are rows that open in place. */
@Composable
fun UnitStationRow(
    station: LineItem.UnitStation,
    color: Color,
    current: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onStep: (UnitStep) -> Unit,
    onBriefing: () -> Unit,
) {
    val dot = when (station.status) {
        UnitStatus.FINISHED -> Dot.FINISHED
        UnitStatus.CURRENT -> Dot.CURRENT
        UnitStatus.OPEN -> Dot.OPEN
        UnitStatus.LOCKED -> Dot.LOCKED
    }
    RailRow(color = color, dot = dot) {
        if (current && expanded) {
            CurrentPanel(station = station, color = color, onStep = onStep, onBriefing = onBriefing)
        } else {
            StationHead(station = station, onToggle = onToggle)
            if (expanded) {
                StationDetail(station = station, onStep = onStep, onBriefing = onBriefing)
            }
        }
    }
}

/** The current unit: a raised panel with a 4dp edge in the stage colour and its label large. */
@Composable
private fun CurrentPanel(
    station: LineItem.UnitStation,
    color: Color,
    onStep: (UnitStep) -> Unit,
    onBriefing: () -> Unit,
) {
    val colors = Lg.colors
    val unit = station.unit
    val next = station.stops.firstOrNull { it.state == StopState.CURRENT }?.step
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.raised, Lg.shape.medium),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(EDGE_HEIGHT).background(color))
        Column(
            modifier = Modifier.padding(Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                    Text(unit.title, style = Lg.type.heading, color = colors.ink)
                    RussianText(unit.titleRu, style = Lg.type.label, color = colors.inkMuted)
                    Text("Finish all six to earn it.", style = Lg.type.small, color = colors.inkMuted)
                }
                Spacer(Modifier.width(Lg.space.sm))
                MatchboxLabel(
                    unitId = unit.id,
                    title = unit.titleRu,
                    locked = station.status != UnitStatus.FINISHED,
                    modifier = Modifier.width(LARGE_LABEL),
                )
            }
            Text(unit.goal, style = Lg.type.body, color = colors.ink)
            StopGrid(stops = station.stops, onStep = onStep)
            next?.let { step ->
                PressButton(
                    text = "Continue: ${stepLabel(step)}",
                    onClick = { onStep(step) },
                    icon = LgIcon.PLAY,
                )
            }
            QuietButton(text = "Read the briefing", onClick = onBriefing, icon = LgIcon.BOOK)
        }
    }
}

/** A unit row: label, name and Russian name. Locked rows explain themselves only when opened. */
@Composable
private fun StationHead(station: LineItem.UnitStation, onToggle: () -> Unit) {
    val colors = Lg.colors
    val unit = station.unit
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MatchboxLabel(
            unitId = unit.id,
            title = unit.titleRu,
            locked = station.status != UnitStatus.FINISHED,
            modifier = Modifier.width(SMALL_LABEL),
        )
        Spacer(Modifier.width(Lg.space.md))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(unit.title, style = Lg.type.bodyStrong, color = colors.ink)
            RussianText(unit.titleRu, style = Lg.type.small, color = colors.inkMuted)
            if (station.status == UnitStatus.FINISHED) {
                Text("Finished", style = Lg.type.small, color = colors.good)
            }
        }
    }
}

@Composable
private fun StationDetail(station: LineItem.UnitStation, onStep: (UnitStep) -> Unit, onBriefing: () -> Unit) {
    val colors = Lg.colors
    val next = station.stops.firstOrNull { it.state == StopState.CURRENT }?.step
    Column(
        modifier = Modifier.padding(top = Lg.space.sm, bottom = Lg.space.sm),
        verticalArrangement = Arrangement.spacedBy(Lg.space.md),
    ) {
        if (station.status == UnitStatus.LOCKED) {
            Text(station.lockedReason.orEmpty(), style = Lg.type.body, color = colors.ink)
        } else {
            Text(station.unit.goal, style = Lg.type.body, color = colors.ink)
            StopGrid(stops = station.stops, onStep = onStep)
            next?.let { step ->
                val verb = if (station.status == UnitStatus.CURRENT) "Continue" else "Start"
                PressButton(text = "$verb: ${stepLabel(step)}", onClick = { onStep(step) }, icon = LgIcon.PLAY)
            }
            QuietButton(text = "Read the briefing", onClick = onBriefing, icon = LgIcon.BOOK)
        }
    }
}

/**
 * The six steps. Three by two when there is room; one column of rows at large font sizes. State is
 * shown by a face and a colour and described to assistive tech; a later step carries no word.
 */
@Composable
fun StopGrid(stops: List<Stop>, onStep: (UnitStep) -> Unit) {
    val large = LocalDensity.current.fontScale >= LARGE_FONT
    if (large) {
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
            stops.forEachIndexed { index, stop -> StopRow(stop = stop, number = index + 1, onStep = onStep) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            stops.chunked(GRID_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                    row.forEach { stop ->
                        StopCell(
                            stop = stop,
                            number = stops.indexOf(stop) + 1,
                            onStep = onStep,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StopCell(stop: Stop, number: Int, onStep: (UnitStep) -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val tile = stopTile(stop.state, number)
    val tappable = stop.state != StopState.LOCKED
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 72.dp)
            .then(if (tappable) Modifier.clickable(role = Role.Button) { onStep(stop.step) } else Modifier)
            .semantics { stateDescription = stateWord(stop.state) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tile.face, Lg.shape.small),
            contentAlignment = Alignment.Center,
        ) {
            tile.glyph(tile.tint)
        }
        Text(
            stepLabel(stop.step),
            style = Lg.type.small,
            color = if (stop.state == StopState.LOCKED) colors.inkMuted else colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StopRow(stop: Stop, number: Int, onStep: (UnitStep) -> Unit) {
    val colors = Lg.colors
    val tile = stopTile(stop.state, number)
    val tappable = stop.state != StopState.LOCKED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(if (tappable) Modifier.clickable(role = Role.Button) { onStep(stop.step) } else Modifier)
            .semantics { stateDescription = stateWord(stop.state) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(tile.face, Lg.shape.small),
            contentAlignment = Alignment.Center,
        ) {
            tile.glyph(tile.tint)
        }
        Spacer(Modifier.width(Lg.space.md))
        Text(
            stepLabel(stop.step),
            style = Lg.type.body,
            color = if (stop.state == StopState.LOCKED) colors.inkMuted else colors.ink,
        )
    }
}

private class StopTile(val face: Color, val tint: Color, val glyph: @Composable (Color) -> Unit)

@Composable
private fun stopTile(state: StopState, number: Int): StopTile {
    val colors = Lg.colors
    return when (state) {
        StopState.DONE -> StopTile(colors.good, colors.surface) { tint ->
            LgIconView(icon = LgIcon.CHECK, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        StopState.CURRENT -> StopTile(colors.mustard, colors.onMustard) { tint ->
            LgIconView(icon = LgIcon.ARROW, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        StopState.LOCKED -> StopTile(colors.line, colors.inkMuted) { tint ->
            Text("$number", style = Lg.type.bodyStrong, color = tint)
        }
    }
}

private fun stateWord(state: StopState): String = when (state) {
    StopState.DONE -> "Done"
    StopState.CURRENT -> "Next"
    StopState.LOCKED -> "Locked"
}

/** Cipher as station zero. Its only action is to start or continue a cipher group. */
@Composable
fun CipherStationRow(
    station: LineItem.CipherStation,
    expanded: Boolean,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = Lg.colors
    val progress = if (station.done == 0) {
        "Six short groups. Start here."
    } else {
        "${station.done} of ${station.total} groups done."
    }
    RailRow(color = colors.primary, dot = if (station.current) Dot.CURRENT else Dot.OPEN) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ROW_HEIGHT)
                .clickable(role = Role.Button, onClick = onToggle),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text("The alphabet", style = Lg.type.bodyStrong, color = colors.ink)
            RussianText("Алфави́т", style = Lg.type.small, color = colors.inkMuted)
            Text(progress, style = Lg.type.small, color = colors.inkMuted)
        }
        if (expanded) {
            Column(
                modifier = Modifier.padding(top = Lg.space.sm),
                verticalArrangement = Arrangement.spacedBy(Lg.space.md),
            ) {
                Text(
                    "Each group is a few letters, the sounds they make and a handful of words you can already read.",
                    style = Lg.type.body,
                    color = colors.ink,
                )
                PressButton(
                    text = if (station.done == 0) "Start with the alphabet" else "Continue the alphabet",
                    onClick = onStart,
                    icon = LgIcon.CIPHER,
                )
                if (station.current) {
                    QuietButton(text = "Not now", onClick = onSkip)
                }
            }
        }
    }
}

/** The crossing at the end of a stage. It can be taken early; passing opens the next stage. */
@Composable
fun ExamStationRow(
    station: LineItem.ExamStation,
    color: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    onExam: () -> Unit,
) {
    val colors = Lg.colors
    RailRow(color = color, dot = Dot.EXAM) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ROW_HEIGHT)
                .clickable(role = Role.Button, onClick = onToggle),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text("Pass the crossing", style = Lg.type.bodyStrong, color = colors.ink)
            Text("At the end of ${station.title}. You can take it any time.", style = Lg.type.small, color = colors.inkMuted)
        }
        if (expanded) {
            Column(
                modifier = Modifier.padding(top = Lg.space.sm),
                verticalArrangement = Arrangement.spacedBy(Lg.space.md),
            ) {
                Text(
                    "You do not need to finish the stage first. Pass with 80 percent or more to open the next stage.",
                    style = Lg.type.body,
                    color = colors.ink,
                )
                PressButton(text = "Pass the crossing", onClick = onExam, tone = Tone.MUSTARD, icon = LgIcon.SHIELD)
            }
        }
    }
}

private val EDGE_HEIGHT = 4.dp
private val ROW_HEIGHT = 88.dp
private val SMALL_LABEL = 60.dp
private val LARGE_LABEL = 110.dp
private const val LARGE_FONT = 1.5f
private const val GRID_COLUMNS = 3
