package app.legenda.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.feature.home.logic.FieldFacts
import app.legenda.feature.home.logic.FieldPanel
import app.legenda.feature.home.logic.FieldPlan

private const val SIDE_BY_SIDE_MIN_WIDTH_DP = 340
private const val LARGE_FONT = 1.5f

/** The Field tab: each game is a poster in its own colour. The recommended one is the tallest. */
@Composable
fun FieldTab(navigate: Navigate, scroll: androidx.compose.foundation.ScrollState) {
    val context = LocalContext.current.applicationContext
    val model: FieldViewModel = viewModel { FieldViewModel(AppGraph.get(context)) }
    val state by model.content.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(bottom = Lg.space.xl),
    ) {
        Text(
            "Practice",
            style = Lg.type.title,
            color = Lg.colors.ink,
            modifier = Modifier
                .padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = Lg.space.md)
                .semantics { heading() },
        )
        when (val loaded = state) {
            Load.Loading -> LoadingPlaceholder(modifier = Modifier.padding(horizontal = Lg.space.gutter))
            is Load.Failed -> FailedNote(
                message = loaded.message,
                onRetry = model::retry,
                modifier = Modifier.padding(horizontal = Lg.space.gutter),
            )
            is Load.Ready -> BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter)) {
                val sideBySide = maxWidth >= SIDE_BY_SIDE_MIN_WIDTH_DP.dp &&
                    LocalDensity.current.fontScale < LARGE_FONT
                FieldBoard(content = loaded.value, navigate = navigate, sideBySide = sideBySide)
            }
        }
    }
}

@Composable
private fun FieldBoard(content: FieldContent, navigate: Navigate, sideBySide: Boolean) {
    val facts = content.facts
    val recommended = content.recommendation.panel
    val rest = FieldPanel.entries.filter { it != recommended }
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.md)) {
        FieldPoster(
            panel = recommended,
            facts = facts,
            best = bestFor(recommended, content),
            reason = content.recommendation.reason,
            compact = false,
            height = TALL,
            artSize = ART_TALL,
            navigate = navigate,
            pattern = PosterPattern.RAYS,
        )
        if (sideBySide) {
            rest.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Lg.space.md),
                ) {
                    pair.forEach { panel ->
                        FieldPoster(
                            panel = panel,
                            facts = facts,
                            best = bestFor(panel, content),
                            reason = null,
                            compact = true,
                            height = PAIR,
                            artSize = ART_PAIR,
                            navigate = navigate,
                            pattern = PosterPattern.DOTS,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            rest.forEachIndexed { index, panel ->
                FieldPoster(
                    panel = panel,
                    facts = facts,
                    best = bestFor(panel, content),
                    reason = null,
                    compact = false,
                    height = MEDIUM,
                    artSize = ART_MEDIUM,
                    navigate = navigate,
                    pattern = if (index % 2 == 0) PosterPattern.STRIPES else PosterPattern.DOTS,
                )
            }
        }
    }
}

private fun bestFor(panel: FieldPanel, content: FieldContent): Int? = when (panel) {
    FieldPanel.NUMBERS -> content.stationBest
    FieldPanel.TRAY -> content.trayBest
    else -> null
}

/**
 * One game as a poster. The illustration sits top right and the text sits below it, at the bottom
 * of the tile when there is room. A tile is at least [height] tall and grows for longer text, so the
 * text never runs over the illustration. A closed game is the same poster toned down, with one line
 * saying what opens it.
 */
@Composable
private fun FieldPoster(
    panel: FieldPanel,
    facts: FieldFacts,
    best: Int?,
    reason: String?,
    compact: Boolean,
    height: Dp,
    artSize: Dp,
    navigate: Navigate,
    pattern: PosterPattern,
    modifier: Modifier = Modifier,
) {
    val closed = FieldPlan.closedReason(panel, facts)
    val route = panel.route(facts)
    val open = closed == null && route != null
    val ink = panelInk(panel)
    val line = closed ?: reason ?: panel.blurb()
    Poster(
        ink = ink,
        modifier = modifier
            .fillMaxWidth()
            .clip(Lg.shape.medium)
            .alpha(if (open) 1f else CLOSED_ALPHA)
            .then(
                if (open && route != null) {
                    Modifier.clickable(role = Role.Button) { navigate(route) }
                } else {
                    Modifier
                },
            ),
        pattern = pattern,
        rayCentre = androidx.compose.ui.geometry.Offset(0.8f, 0.1f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = height)
                .padding(Lg.space.lg),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            FieldArt(
                panel = panel,
                modifier = Modifier
                    .align(Alignment.End)
                    .size(artSize),
            )
            Column(modifier = Modifier.padding(top = Lg.space.sm)) {
                if (compact) {
                    Text(panel.title(), style = Lg.type.heading)
                    if (!open) Text(line, style = Lg.type.small)
                } else {
                    Text(panel.title(), style = Lg.type.title)
                    Text(line, style = Lg.type.small)
                }
                BestLine(best = best, open = open, compact = compact)
            }
        }
    }
}

@Composable
private fun BestLine(best: Int?, open: Boolean, compact: Boolean) {
    if (best == null || !open) return
    if (best > 0 && compact) {
        Text("Best score $best", style = Lg.type.label)
    } else if (best > 0) {
        Row {
            Text("$best", style = Lg.type.poster, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(Lg.space.sm))
            Text("best score", style = Lg.type.label, modifier = Modifier.alignByBaseline())
        }
    } else {
        Text("No score yet.", style = Lg.type.label)
    }
}

@Composable
private fun panelInk(panel: FieldPanel): androidx.compose.ui.graphics.Color = when (panel) {
    FieldPanel.NUMBERS -> stageColor(4, Lg.colors.isDark)
    FieldPanel.TRAY -> Lg.colors.mustard
    FieldPanel.SHADOW -> Lg.colors.primary
    FieldPanel.DRILLS -> Lg.colors.red
    FieldPanel.LISTENING -> stageColor(5, Lg.colors.isDark)
    FieldPanel.LEGEND -> Lg.colors.primary
    FieldPanel.CIPHER -> Lg.colors.red
}

fun FieldPanel.title(): String = when (this) {
    FieldPanel.NUMBERS -> "Numbers station"
    FieldPanel.TRAY -> "Kim's tray"
    FieldPanel.SHADOW -> "Shadowing"
    FieldPanel.DRILLS -> "Fast drills"
    FieldPanel.LISTENING -> "Listening post"
    FieldPanel.LEGEND -> "Legend"
    FieldPanel.CIPHER -> "Cipher room"
}

private fun FieldPanel.blurb(): String = when (this) {
    FieldPanel.NUMBERS -> "A voice reads numbers through static. Type them before the static wins."
    FieldPanel.TRAY -> "Objects for a few seconds, then a cloth. Say what has gone."
    FieldPanel.SHADOW -> "Speak along with a sentence you know, one word at a time."
    FieldPanel.DRILLS -> "Short timed drills inside sentences, for a unit whose drill is done."
    FieldPanel.LISTENING -> "Audio only. Hear the words you know and pick them out."
    FieldPanel.LEGEND -> "Your cover identity, and the islands of monologue you learn by heart."
    FieldPanel.CIPHER -> "The alphabet one group at a time, then short words to decode."
}

/** Where each panel leads. Null when there is nothing to open yet. */
private fun FieldPanel.route(facts: FieldFacts): Route? = when (this) {
    FieldPanel.NUMBERS -> Route.Station
    FieldPanel.TRAY -> Route.Tray
    FieldPanel.SHADOW -> Route.Shadow()
    FieldPanel.DRILLS -> facts.drillUnitId?.let {
        Route.Session(kind = SessionKind.DRILL, unitId = it, step = UnitStep.DRILL)
    }
    FieldPanel.LISTENING -> Route.Session(kind = SessionKind.LISTENING)
    FieldPanel.LEGEND -> Route.Legend
    FieldPanel.CIPHER -> Route.CipherHub
}

private val TALL = 300.dp
private val MEDIUM = 168.dp
private val PAIR = 204.dp
private val ART_TALL = 172.dp
private val ART_MEDIUM = 76.dp
private val ART_PAIR = 100.dp
private const val CLOSED_ALPHA = 0.55f
