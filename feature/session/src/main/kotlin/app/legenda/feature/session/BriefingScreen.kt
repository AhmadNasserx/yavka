package app.legenda.feature.session

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.Lg
import app.legenda.core.design.MatchboxLabel
import app.legenda.core.design.PressButton
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Navigate

/** The unit as a field note: a poster head in the stage colour, the goal on paper, the blocks and the words. */
@Composable
fun BriefingScreen(unitId: String, navigate: Navigate, onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: BriefingViewModel = viewModel(key = "briefing:$unitId", factory = BriefingViewModel.factory(unitId, application))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val unit = ui.unit
    Screen(
        title = "Briefing",
        onBack = onBack,
        bottomBar = {
            if (unit != null) {
                val next = BriefingNext.of(unit.id, ui.done)
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
                    PressButton(text = next.label, onClick = { navigate(next.route) })
                }
            }
        },
    ) { padding ->
        when {
            unit != null -> BriefingBody(unit = unit, done = ui.done, vm = vm, padding = padding)
            ui.loading -> StatePanel(message = "Opening the file.")
            else -> FailedPanel(message = ui.message.orEmpty(), onRetry = vm::load, onBack = onBack)
        }
    }
}

@Composable
private fun BriefingBody(unit: CourseUnit, done: Set<UnitStep>, vm: BriefingViewModel, padding: PaddingValues) {
    val colors = Lg.colors
    val ink = stageColor(unit.stage, colors.isDark)
    val onPlay: (String, Boolean) -> Unit = { text, slow -> vm.play(text, slow) }
    val finished = done.containsAll(UnitStep.entries)
    val labelSize = LABEL_WIDTH to LABEL_HEIGHT
    val context = LocalContext.current
    val ttsStatus by Audio.get(context).ttsStatus.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState()),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Poster(ink = ink, pattern = PosterPattern.RAYS, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.xl, bottom = Lg.space.xl),
                    verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
                ) {
                    Text(
                        text = unit.briefing.title,
                        style = Lg.type.poster,
                        color = LocalContentColor.current,
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                    )
                    RussianText(
                        text = unit.titleRu,
                        style = Lg.type.heading,
                        color = LocalContentColor.current,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            MatchboxLabel(
                unitId = unit.id,
                locked = !finished,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = Lg.space.gutter)
                    .size(labelSize.first, labelSize.second)
                    .offset(y = labelSize.second / 2),
            )
        }
        Spacer(Modifier.height(labelSize.second / 2 + Lg.space.lg))
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter),
            verticalArrangement = Arrangement.spacedBy(Lg.space.lg),
        ) {
            if (ttsStatus == TtsStatus.MISSING_VOICE || ttsStatus == TtsStatus.UNAVAILABLE) {
                VoiceMissing(onInstall = { installVoice(context) })
            }
            Text("Goal", style = Lg.type.label, color = colors.inkMuted)
            Text(unit.goal, style = Lg.type.heading, color = ink)
            unit.briefing.blocks.forEach { block -> BriefingBlockView(block = block, ink = ink, onPlay = onPlay) }
            BriefingWords(words = unit.words, onPlay = onPlay)
            Spacer(Modifier.height(Lg.space.lg))
        }
    }
}

private val LABEL_WIDTH = 88.dp
private val LABEL_HEIGHT = 116.dp
