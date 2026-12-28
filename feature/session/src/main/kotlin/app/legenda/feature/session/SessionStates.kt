package app.legenda.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.stageColor
import androidx.compose.material3.LocalContentColor
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.StampMark
import app.legenda.core.design.Voron
import app.legenda.core.design.VoronMood
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward

/** A calm block for a state that is not a session: loading, saving, empty or failed. No spinner. */
@Composable
internal fun StatePanel(
    message: String,
    modifier: Modifier = Modifier,
    mood: VoronMood? = null,
    actions: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (mood != null) {
            Voron(mood = mood, modifier = Modifier.size(120.dp), interactive = false)
            Spacer(Modifier.size(Lg.space.lg))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Lg.colors.surface, Lg.shape.medium)
                .padding(Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(message, style = Lg.type.body, color = Lg.colors.ink, textAlign = TextAlign.Center)
            actions()
        }
    }
}

@Composable
internal fun LoadingPanel() {
    StatePanel(message = "Opening the file.")
}

@Composable
internal fun EmptyPanel(message: String, onBack: () -> Unit) {
    StatePanel(message = message, mood = VoronMood.ASLEEP) {
        PressButton(text = "Back", onClick = onBack)
    }
}

@Composable
internal fun FailedPanel(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    StatePanel(message = message) {
        PressButton(text = "Try again", onClick = onRetry)
        QuietButton(text = "Back", onClick = onBack)
    }
}

@Composable
internal fun SaveFailedPanel(message: String, onRetry: () -> Unit, onLeave: () -> Unit) {
    StatePanel(message = message) {
        PressButton(text = "Try again", onClick = onRetry)
        QuietButton(text = "Leave for now", onClick = onLeave)
    }
}

/**
 * The debrief. An exam gets a banner above it that says what the result opened; the banner takes the
 * status-bar inset and the debrief below is told it has already been consumed, so the inset is not added twice.
 */
@Composable
internal fun DebriefHost(
    result: SessionResult,
    reward: SessionReward,
    examPassed: Boolean?,
    examNextStage: Int?,
    onStamp: () -> Unit,
    onTick: () -> Unit,
    onContinue: () -> Unit,
) {
    val debrief = @Composable {
        DebriefContent(
            result = result,
            reward = reward,
            onContinue = onContinue,
            modifier = Modifier.fillMaxSize(),
            onStamp = onStamp,
            onTick = onTick,
        )
    }
    if (examPassed == null) {
        Box(Modifier.fillMaxSize()) { debrief() }
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        ExamBanner(result = result, passed = examPassed, nextStage = examNextStage)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .consumeWindowInsets(WindowInsets.statusBars),
        ) {
            debrief()
        }
    }
}

@Composable
private fun ExamBanner(result: SessionResult, passed: Boolean, nextStage: Int?) {
    val colors = Lg.colors
    val title = if (passed) "Exam passed." else "Not yet passed."
    val opened = when {
        !passed -> "Nothing is lost. Finishing the stations opens it too."
        nextStage != null -> "Stage $nextStage is open."
        else -> "This was the last stage."
    }
    val ink = when {
        passed && colors.isDark -> colors.good
        passed -> colors.goodEdge
        colors.isDark -> colors.red
        else -> colors.redEdge
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(if (passed) colors.goodSoft else colors.redSoft, Lg.shape.medium)
            .padding(Lg.space.lg),
        verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Lg.type.heading, color = ink, modifier = Modifier.weight(1f))
            StampMark(
                text = if (passed) "Passed" else "Not yet",
                color = if (passed) colors.good else colors.red,
                tilt = -6f,
            )
        }
        Text(opened, style = Lg.type.body, color = colors.ink)
        Text(
            "${result.correct} of ${result.total} right. The pass mark is 80 percent.",
            style = Lg.type.small,
            color = colors.inkMuted,
        )
    }
}

/** The exam's start card: a poster in the stage colour with the title, and paper with the rules. */
@Composable
internal fun ExamStart(stage: Int, questions: Int) {
    val colors = Lg.colors
    val ink = stageColor(stage, colors.isDark)
    Column(Modifier.fillMaxSize()) {
        Poster(
            ink = ink,
            pattern = PosterPattern.RAYS,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Stage $stage exam", style = Lg.type.label, color = LocalContentColor.current)
                Text(
                    "Pass the crossing",
                    style = Lg.type.poster.copy(textAlign = TextAlign.Center),
                    color = LocalContentColor.current,
                )
            }
        }
        PosterSheet {
            Text("$questions questions", style = Lg.type.title, color = colors.ink)
            Text("80 percent to pass.", style = Lg.type.bodyStrong, color = colors.ink)
            Text("One try per question. Wrong answers are not repeated.", style = Lg.type.body, color = colors.inkMuted)
        }
    }
}
