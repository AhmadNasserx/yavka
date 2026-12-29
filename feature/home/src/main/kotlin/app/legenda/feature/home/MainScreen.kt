package app.legenda.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.design.LocalShowPronunciation
import app.legenda.core.design.LocalShowStress
import app.legenda.core.design.Screen
import app.legenda.core.engine.nav.Navigate

const val TAB_ROUTE = 0
const val TAB_FIELD = 1
const val TAB_ARCHIVE = 2
const val TAB_FILE = 3

/**
 * The four tabs. Tab choice, the Route list position and the Field and File scroll positions
 * survive switching tabs and rotation. Auto-scroll to the current station happens once per visit.
 */
@Composable
fun MainScreen(initialTab: Int, navigate: Navigate) {
    val context = LocalContext.current.applicationContext
    val model: MainViewModel = viewModel { MainViewModel(AppGraph.get(context)) }
    val settings by model.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(TAB_ROUTE, TAB_FILE)) }
    var routeScrolled by rememberSaveable { mutableStateOf(false) }
    val routeList = rememberLazyListState()
    val archiveList = rememberLazyListState()
    val fieldScroll = rememberScrollState()
    val fileScroll = rememberScrollState()
    val current = settings

    Screen(
        title = null,
        onBack = null,
        bottomBar = {
            BottomBar(selected = tab, russian = current?.immersion == true, onSelect = { tab = it })
        },
    ) { padding ->
        CompositionLocalProvider(
            LocalShowStress provides (current?.stressMarks ?: true),
            LocalShowPronunciation provides (current?.pronunciation ?: true),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                when (tab) {
                    TAB_ROUTE -> RouteTab(
                        navigate = navigate,
                        listState = routeList,
                        scrolledToCurrent = routeScrolled,
                        onScrolledToCurrent = { routeScrolled = true },
                    )
                    TAB_FIELD -> FieldTab(navigate = navigate, scroll = fieldScroll)
                    TAB_ARCHIVE -> ArchiveTab(navigate = navigate, listState = archiveList)
                    else -> FileTab(navigate = navigate, scroll = fileScroll)
                }
            }
        }
    }
}
