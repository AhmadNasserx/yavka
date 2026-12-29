package app.legenda.feature.games

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.Screen
import app.legenda.core.design.StampMark
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route

/** The group blocks alternate black, red and gold; the pattern changes with them so neighbours never match. */
private val GroupPatterns = listOf(PosterPattern.RAYS, PosterPattern.STRIPES, PosterPattern.DOTS)

@Composable
fun CipherHubScreen(navigate: Navigate, onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: CipherHubViewModel = viewModel(factory = CipherHubViewModel.factory(application))
    val state by viewModel.state.collectAsStateWithLifecycle()
    Screen(title = null, onBack = onBack) { padding ->
        when (val current = state) {
            HubState.Loading -> CalmFrame(padding, "Opening the cipher room.")
            HubState.Failed -> CalmFrame(padding, "The cipher room did not open.", "Try again", viewModel::load)
            is HubState.Ready -> HubList(padding, current.content, navigate)
        }
    }
}

@Composable
private fun CalmFrame(padding: PaddingValues, message: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg)) {
        CalmPanel(message, action, onAction)
    }
}

@Composable
private fun HubList(padding: PaddingValues, content: HubContent, navigate: Navigate) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + Lg.space.xl),
        verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
    ) {
        item(key = "header") { HubHeader(content) }
        item(key = "sheet") {
            val line = if (content.groups.any { it.recommended }) {
                "Six small groups. Start with the one marked next."
            } else {
                "Every group is cracked. Go back over any of them."
            }
            PosterSheet(padding = PaddingValues(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
                VoronSays(mood = VoronMood.IDLE, voronSize = 72.dp) {
                    Text(line, style = Lg.type.body)
                }
            }
        }
        itemsIndexed(content.groups, key = { _, group -> group.id }) { index, group ->
            val colors = Lg.colors
            GroupRow(
                index = index,
                group = group,
                pattern = GroupPatterns[index % GroupPatterns.size],
                ink = listOf(colors.primary, colors.red, colors.mustard)[index % 3],
                onOpen = { navigate(Route.Cipher(group.id)) },
            )
        }
    }
}

@Composable
private fun HubHeader(content: HubContent) {
    Poster(ink = Lg.colors.primary, pattern = PosterPattern.RAYS, rayCentre = androidx.compose.ui.geometry.Offset(0.5f, 0.15f)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.xl),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            Text(
                "Cipher room",
                style = Lg.type.poster.copy(fontSize = 44.sp, lineHeight = 46.sp),
                modifier = Modifier.semantics { heading() },
            )
            Row {
                Text(
                    text = content.lettersDone.toString(),
                    style = Lg.type.poster.copy(fontSize = 88.sp, lineHeight = 90.sp),
                    modifier = Modifier.alignByBaseline().semantics {
                        contentDescription = "${content.lettersDone} of ${content.lettersTotal} letters"
                    },
                )
                Spacer(Modifier.width(Lg.space.sm))
                Text("of ${content.lettersTotal} letters", style = Lg.type.heading, modifier = Modifier.alignByBaseline())
            }
        }
    }
}

@Composable
private fun GroupRow(index: Int, group: HubGroup, pattern: PosterPattern, ink: Color, onOpen: () -> Unit) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .settleIn(index)
            .padding(horizontal = Lg.space.gutter)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        Poster(
            ink = ink,
            pattern = pattern,
            modifier = Modifier.weight(0.46f).fillMaxSize().heightIn(min = 76.dp),
        ) {
            Box(Modifier.fillMaxSize().padding(horizontal = Lg.space.md, vertical = Lg.space.sm), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = letterLines(group.letters).joinToString("\n"),
                    style = Lg.type.poster.copy(fontSize = 30.sp, lineHeight = 32.sp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(0.54f).padding(start = Lg.space.md, end = Lg.space.sm, top = Lg.space.sm, bottom = Lg.space.sm),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(group.title, style = Lg.type.bodyStrong, color = colors.ink)
            Spacer(Modifier.height(Lg.space.xs))
            StateMark(done = group.done, recommended = group.recommended)
        }
    }
}

/** Up to five letters stay on one line; more are split into two balanced lines, the first the longer. */
internal fun letterLines(letters: List<String>): List<String> {
    if (letters.size <= MAX_LETTERS_ON_ONE_LINE) return listOf(letters.joinToString(" "))
    val firstLine = (letters.size + 1) / 2
    return listOf(letters.take(firstLine), letters.drop(firstLine)).map { it.joinToString(" ") }
}

private const val MAX_LETTERS_ON_ONE_LINE = 5

@Composable
private fun StateMark(done: Boolean, recommended: Boolean) {
    val colors = Lg.colors
    when {
        done -> StampMark(text = "Cracked", color = colors.good, tilt = -4f)
        recommended -> Row(
            modifier = Modifier.background(colors.mustardSoft, Lg.shape.small).padding(horizontal = Lg.space.sm, vertical = Lg.space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LgIconView(icon = LgIcon.ARROW, contentDescription = null, tint = colors.ink)
            Spacer(Modifier.width(Lg.space.xs))
            Text("Next", style = Lg.type.label, color = colors.ink)
        }
        else -> Text("Open", style = Lg.type.label, color = colors.inkMuted)
    }
}
