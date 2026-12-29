package app.legenda.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.feature.home.logic.LineItem
import app.legenda.feature.home.logic.routeFor

/** A current station from this one on (counted in stations, not rows) scrolls into view on arrival. */
private const val SCROLL_TO_CURRENT_FROM_STATION = 2

/** Room left above that station so the slim bar does not cover it. */
private val SLIM_BAR_CLEARANCE = 72.dp

/** The Route tab: the poster header (a slim bar once it has scrolled away), orders, reviews, and the metro line. */
@Composable
fun RouteTab(
    navigate: Navigate,
    listState: LazyListState,
    scrolledToCurrent: Boolean,
    onScrolledToCurrent: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val model: RouteViewModel = viewModel { RouteViewModel(AppGraph.get(context)) }
    val state by model.content.collectAsStateWithLifecycle()
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var ordersOpen by rememberSaveable { mutableStateOf(true) }

    when (val loaded = state) {
        Load.Loading -> LoadingPlaceholder(modifier = Modifier.padding(Lg.space.gutter))
        is Load.Failed -> FailedNote(
            message = loaded.message,
            onRetry = model::retry,
            modifier = Modifier.padding(horizontal = Lg.space.gutter),
        )
        is Load.Ready -> Box(modifier = Modifier.fillMaxSize()) {
            val pastHeader by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
            RouteList(
                content = loaded.value,
                listState = listState,
                shownKey = expandedKey ?: loaded.value.line.currentKey,
                onToggleKey = { key ->
                    val shown = expandedKey ?: loaded.value.line.currentKey
                    expandedKey = if (shown == key) "" else key
                },
                ordersOpen = ordersOpen,
                onToggleOrders = { ordersOpen = !ordersOpen },
                navigate = navigate,
                onSkipCipher = model::skipCipher,
                scrolledToCurrent = scrolledToCurrent,
                onScrolledToCurrent = onScrolledToCurrent,
            )
            if (pastHeader) RouteSlimBar(header = loaded.value.header, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun RouteList(
    content: RouteContent,
    listState: LazyListState,
    shownKey: String?,
    onToggleKey: (String) -> Unit,
    ordersOpen: Boolean,
    onToggleOrders: () -> Unit,
    navigate: Navigate,
    onSkipCipher: () -> Unit,
    scrolledToCurrent: Boolean,
    onScrolledToCurrent: () -> Unit,
) {
    val gutter = Lg.space.gutter
    val dark = Lg.colors.isDark
    val leading = (if (content.fading > 0) 3 else 2) + if (content.birthdayAge != null) 1 else 0
    val lineIndex = content.line.currentKey?.let { key -> content.line.items.indexOfFirst { it.key == key } } ?: -1
    val stationsBefore = if (lineIndex > 0) content.line.items.take(lineIndex).count { it is LineItem.UnitStation } else 0
    val barHeight = with(LocalDensity.current) { SLIM_BAR_CLEARANCE.roundToPx() }
    LaunchedEffect(lineIndex) {
        if (!scrolledToCurrent && stationsBefore >= SCROLL_TO_CURRENT_FROM_STATION) {
            listState.animateScrollToItem(lineIndex + leading, scrollOffset = -barHeight)
        }
        onScrolledToCurrent()
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "header") {
            RouteHeaderPoster(header = content.header, accentStage = content.accentStage)
        }
        val birthdayAge = content.birthdayAge
        if (birthdayAge != null) {
            item(key = "birthday") {
                BirthdayPanel(
                    age = birthdayAge,
                    modifier = Modifier.padding(start = gutter, end = gutter, top = Lg.space.lg),
                )
            }
        }
        item(key = "orders") {
            OrdersStrip(
                orders = content.orders,
                open = ordersOpen,
                onToggle = onToggleOrders,
                modifier = Modifier.padding(start = gutter, end = gutter, top = Lg.space.lg),
            )
        }
        if (content.fading > 0) {
            item(key = "reviews") {
                ReviewsPanel(
                    fading = content.fading,
                    onReview = { navigate(Route.Session(kind = SessionKind.REVIEW)) },
                    modifier = Modifier.padding(start = gutter, end = gutter, top = Lg.space.md),
                )
            }
        }
        items(items = content.line.items, key = { it.key }) { item ->
            val expanded = shownKey == item.key
            when (item) {
                is LineItem.StageHeader -> StageBand(
                    stage = item.stage,
                    locked = item.locked,
                    opensAfter = item.opensAfter,
                    modifier = Modifier.padding(top = if (item.stage.number > 1) Lg.space.lg else 0.dp),
                )
                is LineItem.CipherStation -> CipherStationRow(
                    station = item,
                    expanded = expanded,
                    onToggle = { onToggleKey(item.key) },
                    onStart = {
                        val group = content.cipherGroups.firstOrNull { it !in content.cipherDone }
                            ?: content.cipherGroups.firstOrNull()
                        group?.let { navigate(Route.Cipher(groupId = it)) }
                    },
                    onSkip = onSkipCipher,
                )
                is LineItem.UnitStation -> UnitStationRow(
                    station = item,
                    color = stageColor(item.stageNumber, dark),
                    current = item.key == content.line.currentKey,
                    expanded = expanded,
                    onToggle = { onToggleKey(item.key) },
                    onStep = { step: UnitStep -> navigate(routeFor(item.unit.id, step)) },
                    onBriefing = { navigate(Route.Briefing(unitId = item.unit.id)) },
                )
                is LineItem.ExamStation -> ExamStationRow(
                    station = item,
                    color = stageColor(item.stage, dark),
                    expanded = expanded,
                    onToggle = { onToggleKey(item.key) },
                    onExam = { navigate(Route.Session(kind = SessionKind.EXAM, stage = item.stage)) },
                )
            }
        }
    }
}
