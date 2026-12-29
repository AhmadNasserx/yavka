package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Screen
import app.legenda.core.engine.model.MethodCard

/** The methods the course borrows: a poster head with the frank opening, then a card per method with its source. */
@Composable
fun MethodsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val model: MethodsViewModel = viewModel { MethodsViewModel(AppGraph.get(context.applicationContext)) }
    val state by model.state.collectAsStateWithLifecycle()
    var linkNote by rememberSaveable { mutableStateOf<String?>(null) }

    Screen(title = "How agents learn", onBack = onBack) { padding ->
        when (val loaded = state) {
            Load.Loading -> LoadingPlaceholder(modifier = Modifier.padding(padding).padding(Lg.space.gutter))
            is Load.Failed -> FailedNote(
                message = loaded.message,
                onRetry = model::retry,
                modifier = Modifier.padding(padding),
            )
            is Load.Ready -> LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(padding),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(Lg.space.md),
            ) {
                item(key = "opening") {
                    Poster(
                        ink = Lg.colors.primary,
                        modifier = Modifier.fillMaxWidth(),
                        pattern = PosterPattern.STRIPES,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.xl),
                            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
                        ) {
                            Text(OPENING, style = Lg.type.heading, color = LocalContentColor.current)
                        }
                    }
                }
                item(key = "note") {
                    linkNote?.let {
                        Text(
                            it,
                            style = Lg.type.small,
                            color = Lg.colors.inkMuted,
                            modifier = Modifier.padding(horizontal = Lg.space.gutter),
                        )
                    }
                }
                items(loaded.value, key = { it.id }) { card ->
                    MethodCardView(card, modifier = Modifier.padding(horizontal = Lg.space.gutter)) {
                        if (!openLink(context, card.url)) {
                            linkNote = "No app on this device can open ${card.url}. Copy the address into a browser you have."
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodCardView(card: MethodCard, modifier: Modifier, onOpenSource: () -> Unit) {
    val colors = Lg.colors
    HomePanel(modifier = modifier) {
        Text(card.title, style = Lg.type.heading, color = colors.ink)
        Text("The claim", style = Lg.type.label, color = colors.inkMuted)
        Text(card.claim, style = Lg.type.body, color = colors.ink)
        Text("How the app uses it", style = Lg.type.label, color = colors.inkMuted)
        Text(card.inApp, style = Lg.type.body, color = colors.ink)
        Text("Source: ${card.source}", style = Lg.type.small, color = colors.inkMuted)
        QuietButton(text = "Open the source", onClick = onOpenSource, icon = LgIcon.ARROW)
    }
}

private const val OPENING =
    "No secret trick turned up. Trainees study full time, about 40 hours a week for most of a year, " +
        "in small groups with native teachers. An app can copy the methods. It cannot copy the hours or the people."
