package app.legenda.feature.home

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Screen
import app.legenda.core.engine.model.MethodCard
import kotlinx.coroutines.CancellationException

/**
 * How agents learn: a frank opening on a red block, then one card per method with its claim, how the app
 * uses it and a source that opens in the browser.
 */
@Composable
fun MethodsScreen(onBack: () -> Unit) {
    val graph = AppGraph.get(LocalContext.current.applicationContext as Application)
    var load by remember { mutableStateOf<Load<List<MethodCard>>>(Load.Loading) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        load = Load.Loading
        load = try {
            Load.Ready(graph.course.methods().cards)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Load.Failed(readableError(error))
        }
    }

    Screen(title = "How agents learn", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            MethodsPoster()
            PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                when (val state = load) {
                    Load.Loading -> LoadingPlaceholder()
                    is Load.Failed -> FailedNote(state.message, onRetry = { attempt++ })
                    is Load.Ready<List<MethodCard>> -> Column(verticalArrangement = Arrangement.spacedBy(Lg.space.md)) {
                        state.value.forEach { card -> MethodPanel(card) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodsPoster() {
    Poster(ink = Lg.colors.red, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.STRIPES) {
        val on = LocalContentColor.current
        Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
            Text("No secret trick", style = Lg.type.poster, color = on)
            Spacer(Modifier.height(Lg.space.sm))
            Text(
                "Trainees study full time, about 40 hours a week for most of a year, in small groups with native " +
                    "teachers. An app can copy the methods, not the hours or the people.",
                style = Lg.type.bodyStrong,
                color = on,
            )
        }
    }
}

@Composable
private fun MethodPanel(card: MethodCard) {
    val uri = LocalUriHandler.current
    Panel {
        Text(card.title, style = Lg.type.heading, color = Lg.colors.ink, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Lg.space.xs))
        Text(card.claim, style = Lg.type.body, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.sm))
        Text("In Legenda", style = Lg.type.label, color = Lg.colors.inkMuted)
        Text(card.inApp, style = Lg.type.body, color = Lg.colors.ink)
        QuietButton(
            text = card.source,
            icon = LgIcon.BOOK,
            onClick = {
                try {
                    uri.openUri(card.url)
                } catch (_: IllegalArgumentException) {
                    Unit
                }
            },
        )
    }
}
