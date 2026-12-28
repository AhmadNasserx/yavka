package app.legenda.feature.home

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.engine.nav.Navigate

private data class Tab(val en: String, val ru: String, val icon: LgIcon)

private val TABS = listOf(
    Tab("Route", "Маршрут", LgIcon.ROUTE),
    Tab("Field", "Поле", LgIcon.FIELD),
    Tab("Archive", "Архив", LgIcon.ARCHIVE),
    Tab("File", "Дело", LgIcon.FILE),
)

/** Main: Route, Field, Archive and File under a flat bottom bar. */
@Composable
fun MainScreen(initialTab: Int, navigate: Navigate) {
    val application = LocalContext.current.applicationContext as Application
    val vm: MainViewModel = viewModel(key = "main", factory = MainViewModel.factory(application))
    val state by vm.ui.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(TABS.indices)) }
    val immersion = state.settings?.immersion == true

    Column(Modifier.fillMaxSize().background(Lg.colors.wall)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> RouteTab(state, navigate, onRetry = vm::reload)
                1 -> FieldTab(state, navigate)
                2 -> ArchiveTab(state, navigate)
                else -> FileTab(state, navigate)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Lg.colors.surface)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = Lg.space.xs),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TABS.forEachIndexed { index, item ->
                val selected = index == tab
                val ink = if (selected) Lg.colors.ink else Lg.colors.inkMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected = selected, role = Role.Tab, onClick = { tab = index })
                        .padding(vertical = Lg.space.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LgIconView(icon = item.icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
                    Text(if (immersion) item.ru else item.en, style = Lg.type.label, color = ink)
                    Box(
                        Modifier
                            .padding(top = 2.dp)
                            .size(width = 24.dp, height = 3.dp)
                            .background(if (selected) Lg.colors.primaryEdge else Lg.colors.surface),
                    )
                }
            }
        }
    }
}
