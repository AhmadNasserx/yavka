package app.legenda.feature.games

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.engine.model.LetterGroup
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CipherHubUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val groups: List<LetterGroup> = emptyList(),
    val done: Set<String> = emptySet(),
) {
    /** The first group not cracked yet, in course order. */
    val next: LetterGroup? get() = groups.firstOrNull { it.id !in done }
}

class CipherHubViewModel(private val graph: AppGraph) : ViewModel() {
    private val mutable = MutableStateFlow(CipherHubUi())
    val ui: StateFlow<CipherHubUi> = mutable.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        mutable.value = mutable.value.copy(loading = true, failed = false)
        viewModelScope.launch {
            try {
                val groups = graph.course.alphabet().groups
                mutable.value = mutable.value.copy(loading = false, groups = groups)
                graph.progress.state.collect { progress ->
                    mutable.value = mutable.value.copy(done = progress.cipherDone)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(loading = false, failed = true)
            }
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { CipherHubViewModel(AppGraph.get(application)) }
        }
    }
}

/** The cipher room: the alphabet in six groups on a black poster with gold rays. */
@Composable
fun CipherHubScreen(navigate: Navigate, onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: CipherHubViewModel = viewModel(key = "cipher-hub", factory = CipherHubViewModel.factory(application))
    val state by vm.ui.collectAsStateWithLifecycle()
    val next = state.next

    Screen(
        title = "Cipher room",
        onBack = onBack,
        bottomBar = {
            if (next != null) {
                PinnedBar {
                    PressButton(
                        text = "Crack: ${next.title}",
                        onClick = { navigate(Route.Cipher(next.id)) },
                        icon = LgIcon.CIPHER,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            when {
                state.loading -> CalmPanel(title = "Opening the cipher", body = "Loading the alphabet.")
                state.failed -> CalmPanel(
                    title = "The alphabet did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onBack,
                )
                else -> {
                    HubPoster(state)
                    PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                            state.groups.forEachIndexed { index, group ->
                                GroupRow(index + 1, group, done = group.id in state.done) {
                                    navigate(Route.Cipher(group.id))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubPoster(state: CipherHubUi) {
    val cracked = state.groups.count { it.id in state.done }
    Poster(ink = Lg.colors.ink, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS) {
        val on = LocalContentColor.current
        Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
            Text("$cracked of ${state.groups.size}", style = Lg.type.poster, color = on)
            Text("groups of letters cracked", style = Lg.type.heading, color = on)
            Spacer(Modifier.height(Lg.space.md))
            val sample = state.next?.letters ?: state.groups.lastOrNull()?.letters.orEmpty()
            RussianText(
                text = sample.joinToString("  ") { it.upper },
                style = Lg.type.russianHero,
                color = Lg.colors.mustard,
            )
        }
    }
}

/** One dense row per group: number, title, its letters, and a check once cracked. */
@Composable
private fun GroupRow(number: Int, group: LetterGroup, done: Boolean, onClick: () -> Unit) {
    Panel(onClick = onClick, padding = PaddingValues(horizontal = Lg.space.lg, vertical = Lg.space.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(number.toString(), style = Lg.type.title, color = Lg.colors.inkMuted)
            Column(modifier = Modifier.weight(1f).padding(start = Lg.space.lg)) {
                Text(group.title, style = Lg.type.bodyStrong, color = Lg.colors.ink)
                RussianText(text = group.letters.joinToString(" ") { it.upper + it.lower }, style = Lg.type.label, color = Lg.colors.inkMuted)
            }
            if (done) {
                LgIconView(
                    icon = LgIcon.CHECK,
                    contentDescription = "Cracked",
                    modifier = Modifier.size(24.dp),
                    tint = verdictColor(true, Lg.colors),
                )
            }
        }
    }
}
