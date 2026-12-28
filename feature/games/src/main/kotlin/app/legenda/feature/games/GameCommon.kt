package app.legenda.feature.games

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.LabelValue
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LocalReduceMotion
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.StampMark
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.core.design.stageColor
import app.legenda.core.engine.progress.SessionReward
import kotlinx.coroutines.delay

/** Numbers station ground: stage 4 blue, as on the metro line. */
fun stationInk(dark: Boolean) = stageColor(4, dark)

/** A calm panel for loading and failure states. There is no spinner; the action, if any, is the way forward. */
@Composable
fun CalmPanel(message: String, actionText: String? = null, onAction: () -> Unit = {}) {
    Panel {
        Text(message, style = Lg.type.body, color = Lg.colors.ink)
        if (actionText != null) {
            Spacer(Modifier.height(Lg.space.md))
            PressButton(text = actionText, onClick = onAction)
        }
    }
}

/** One quiet line and an install button when there is no Russian voice. Nothing shows while the check runs. */
@Composable
fun VoiceNotice(status: TtsStatus, modifier: Modifier = Modifier) {
    if (status != TtsStatus.MISSING_VOICE && status != TtsStatus.UNAVAILABLE) return
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "No Russian voice on this phone",
            style = Lg.type.small,
            color = Lg.colors.inkMuted,
            modifier = Modifier.weight(1f),
        )
        InstallVoiceAction(primary = false)
    }
}

/** For games that need the voice: says so, and offers the install. The caller keeps its play button disabled. */
@Composable
fun VoiceRequired(status: TtsStatus) {
    if (status != TtsStatus.MISSING_VOICE && status != TtsStatus.UNAVAILABLE) return
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.md)) {
        Text(
            "This game is played through the voice. Install a Russian voice on this phone to tune in.",
            style = Lg.type.body,
            color = Lg.colors.ink,
        )
        InstallVoiceAction(primary = true)
    }
}

@Composable
private fun InstallVoiceAction(primary: Boolean) {
    val context = LocalContext.current
    val audio = remember(context) { Audio.get(context) }
    var noInstaller by remember { mutableStateOf(false) }
    if (primary) {
        PressButton(
            text = "Install a Russian voice",
            onClick = { noInstaller = !installVoice(context, audio) },
            tone = Tone.MUSTARD,
        )
    } else {
        QuietButton(
            text = "Install",
            onClick = { noInstaller = !installVoice(context, audio) },
            icon = LgIcon.SPEAKER,
        )
    }
    if (noInstaller) {
        Text(
            text = "This phone has no voice installer. Check text to speech in the system settings.",
            style = Lg.type.small,
            color = Lg.colors.inkMuted,
        )
    }
}

/** Opens the voice data installer. Returns false when the phone has no screen for it. */
fun installVoice(context: Context, audio: Audio): Boolean = try {
    context.startActivity(audio.installVoiceIntent())
    true
} catch (error: ActivityNotFoundException) {
    false
}

/** Three marks for the lives; a lit mark is a life left. The text beside them carries the count. */
@Composable
fun LivesMarks(lives: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Row(
        modifier = modifier.semantics { contentDescription = "$lives of $total lives left" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
    ) {
        repeat(total) { index ->
            val alive = index < lives
            Canvas(Modifier.size(width = 10.dp, height = 26.dp)) {
                val stick = if (alive) colors.mustardEdge else colors.line
                val head = if (alive) colors.mustard else colors.line
                drawRoundRect(
                    color = stick,
                    topLeft = Offset(0f, 8.dp.toPx()),
                    size = Size(size.width, size.height - 8.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                drawCircle(color = head, radius = 5.dp.toPx(), center = Offset(size.width / 2f, 5.dp.toPx()))
            }
        }
        Spacer(Modifier.width(Lg.space.xs))
        Text("$lives left", style = Lg.type.label, color = LocalContentColor.current)
    }
}

/** The top of a result: a poster with the score in poster type, and a stamp when it is a new best. */
@Composable
fun ResultPoster(ink: androidx.compose.ui.graphics.Color, title: String, score: Int, best: Int, newBest: Boolean, mood: VoronMood) {
    Poster(ink = ink, pattern = PosterPattern.RAYS, rayCentre = Offset(0.85f, 0.25f)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.xl),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VoronMedallion(mood = mood, size = 72.dp)
                Spacer(Modifier.width(Lg.space.md))
                Text(title, style = Lg.type.title)
            }
            Text(
                text = score.toString(),
                style = Lg.type.poster.copy(fontSize = 72.sp, lineHeight = 74.sp),
                modifier = Modifier.semantics { contentDescription = "Score $score" },
            )
            if (newBest) {
                StampMark(text = "New best", color = LocalContentColor.current)
            } else {
                Text("Best $best", style = Lg.type.bodyStrong)
            }
        }
    }
}

/** The paper under a result poster: experience earned and the game's own facts. */
@Composable
fun ResultSheet(reward: SessionReward?, facts: @Composable ColumnScope.() -> Unit) {
    PosterSheet(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = Lg.space.gutter, vertical = Lg.space.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            if (reward != null && reward.xp > 0) {
                LabelValue("Experience earned", "+${reward.xp} XP")
            }
            facts()
        }
    }
}

/** The one primary action of a result, pinned at the bottom. */
@Composable
fun ResultActions(onAgain: () -> Unit, onDone: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm),
        verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
    ) {
        PressButton(text = "Again", onClick = onAgain)
        QuietButton(text = "Done", onClick = onDone, modifier = Modifier.fillMaxWidth())
    }
}

/** One line of a result list: the Russian form with its stress, and a line of detail under it. */
@Composable
fun MissedLine(russian: String, detail: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = Lg.space.xs)) {
        RussianText(russian, style = Lg.type.russian, color = Lg.colors.ink)
        Text(detail, style = Lg.type.small, color = Lg.colors.inkMuted)
    }
}

/**
 * Settles a subject in once: it scales in from 0.92 on a spring, [index] rows apart by 40 ms,
 * at most six rows. With reduced motion it only fades.
 */
@Composable
fun Modifier.settleIn(index: Int = 0): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(SETTLE_STEP_MS * index.coerceIn(0, SETTLE_MAX_ROWS).toLong())
        progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    val value = progress.value
    return graphicsLayer {
        alpha = value
        if (!reduceMotion) {
            scaleX = 0.92f + 0.08f * value
            scaleY = 0.92f + 0.08f * value
        }
    }
}

private const val SETTLE_STEP_MS = 40L
private const val SETTLE_MAX_ROWS = 6
