package app.legenda.feature.field

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.LegendProfile
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.StampMark
import app.legenda.core.design.Tile
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.Island
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.feature.field.logic.IslandSlots
import app.legenda.feature.field.logic.LegendIdentity

/** The cover identity on a plum poster, and the fourteen islands by level. */
@Composable
fun LegendScreen(navigate: Navigate, onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: LegendViewModel = viewModel(factory = LegendViewModel.factory(application))
    val state by vm.ui.collectAsStateWithLifecycle()

    Screen(title = "Legend", onBack = onBack) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            val pack = state.pack
            val profile = state.profile
            when {
                state.loading -> CalmPanel(title = "Getting your legend", body = "Loading the legend.")
                state.failed -> CalmPanel(
                    title = "The legend did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                )
                pack == null || profile == null -> Unit
                else -> LegendBody(
                    pack = pack,
                    profile = profile,
                    owned = { id -> IslandSlots.isOwned(id, profile.slots) },
                    actions = LegendActions(
                        onGender = vm::setGender,
                        onName = vm::nextName,
                        onTown = vm::nextTown,
                        onJob = vm::nextJob,
                        onIsland = { navigate(Route.Island(it.id)) },
                    ),
                )
            }
        }
    }
}

data class LegendActions(
    val onGender: (String) -> Unit = {},
    val onName: () -> Unit = {},
    val onTown: () -> Unit = {},
    val onJob: () -> Unit = {},
    val onIsland: (Island) -> Unit = {},
)

/** Plum head with the identity document, then the editing controls and the islands on paper. */
@Composable
fun LegendBody(
    pack: LegendPack,
    profile: LegendProfile,
    owned: (String) -> Boolean,
    actions: LegendActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Poster(ink = Lg.colors.primary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
                Text("Your legend", style = Lg.type.poster, color = LocalContentColor.current)
                Spacer(Modifier.height(Lg.space.xs))
                Text(
                    "Islands are passages you know by heart. In a conversation you can always retreat to one.",
                    style = Lg.type.body,
                    color = LocalContentColor.current,
                )
                Spacer(Modifier.height(Lg.space.lg))
                IdentityDocument(pack = pack, profile = profile, ink = Lg.colors.red)
            }
        }
        PosterSheet(overlap = 20.dp, padding = androidx.compose.foundation.layout.PaddingValues(Lg.space.gutter)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                Tile("Male", { actions.onGender(LegendIdentity.MALE) }, Modifier.weight(1f), if (profile.gender == LegendIdentity.MALE) ChoiceState.SELECTED else ChoiceState.IDLE)
                Tile("Female", { actions.onGender(LegendIdentity.FEMALE) }, Modifier.weight(1f), if (profile.gender == LegendIdentity.FEMALE) ChoiceState.SELECTED else ChoiceState.IDLE)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                QuietButton(text = "Next name", onClick = actions.onName)
                QuietButton(text = "Next town", onClick = actions.onTown)
                QuietButton(text = "Next job", onClick = actions.onJob)
            }
            Caption("Every change is saved as you make it.")
            Spacer(Modifier.height(Lg.space.lg))
            pack.islands.groupBy { it.cefr }.forEach { (level, islands) ->
                FieldHeading("Level $level")
                Spacer(Modifier.height(Lg.space.sm))
                islands.forEach { island ->
                    IslandRow(island, owned(island.id)) { actions.onIsland(island) }
                    Spacer(Modifier.height(Lg.space.sm))
                }
                Spacer(Modifier.height(Lg.space.md))
            }
        }
    }
}

@Composable
private fun IslandRow(island: Island, owned: Boolean, onClick: () -> Unit) {
    val colors = Lg.colors
    Panel(onClick = onClick, padding = androidx.compose.foundation.layout.PaddingValues(Lg.space.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = island.id.removePrefix("i"),
                style = Lg.type.poster,
                color = colors.ink,
                modifier = Modifier.width(48.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(island.title, style = Lg.type.bodyStrong, color = colors.ink)
                RussianText(island.titleRu, style = Lg.type.small, color = colors.inkMuted)
                Caption(island.whenToUse)
                Caption(if (island.id in AS_YOURSELF) "As yourself" else "In cover")
            }
            if (owned) StampMark(text = "Owned", color = colors.good, tilt = -6f)
        }
    }
}

/** Islands i5 and i13 are spoken as a learner of Russian, not as the cover. */
private val AS_YOURSELF = setOf("i5", "i13")
