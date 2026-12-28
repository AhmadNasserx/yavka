package app.legenda.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.legenda.core.engine.progress.SessionReward

private const val StreakScale = 1.7f
internal const val StampStartScale = 1.6f
private val StreakFrame = 64.dp
private val LabelWidth = 210.dp
private val LabelHeight = 280.dp
private val StampNudgeX = 12.dp
private val StampNudgeY = 8.dp

/** Which parts of the debrief have landed so far on the timeline. */
internal class DebriefShown(
    val streakLit: Boolean,
    val ordersShown: Boolean,
    val rankShown: Boolean,
    val labelShown: Boolean,
    val earnedShown: Boolean,
    val goalShown: Boolean,
)

/**
 * The paper below the poster: streak, completed orders, the rank-up poster block, the matchbox
 * label with its "Earned" stamp landing across the lower corner, and the goal line.
 */
@Composable
internal fun DebriefRewards(
    reward: SessionReward,
    shown: DebriefShown,
    labelScale: Float,
    labelTilt: Float,
    labelTitle: String?,
) {
    val colors = Lg.colors
    val type = Lg.type
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
        verticalArrangement = Arrangement.spacedBy(Lg.space.md),
    ) {
        if (reward.streakExtended) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(StreakFrame), contentAlignment = Alignment.Center) {
                        StreakMatch(
                            count = reward.streak.count,
                            lit = shown.streakLit,
                            modifier = Modifier.graphicsLayer {
                                scaleX = StreakScale
                                scaleY = StreakScale
                            },
                        )
                    }
                    Spacer(Modifier.width(Lg.space.md))
                    Text(
                        text = if (reward.streak.count == 1) "day in a row" else "days in a row",
                        style = type.label,
                        color = colors.inkMuted,
                    )
                }
            }
        }
        if (reward.ordersCompleted.isNotEmpty()) {
            Reveal(visible = shown.ordersShown) {
                Panel(modifier = Modifier.fillMaxWidth()) {
                    Text("Orders completed", style = type.label, color = colors.inkMuted)
                    reward.ordersCompleted.forEach { order ->
                        Row(
                            modifier = Modifier.padding(top = Lg.space.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LgIconView(
                                icon = LgIcon.CHECK,
                                contentDescription = null,
                                tint = colors.good,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(Lg.space.sm))
                            Text(
                                text = order.title,
                                style = type.body,
                                color = colors.ink,
                                modifier = Modifier.weight(1f),
                            )
                            Text(text = "+${order.reward} XP", style = type.bodyStrong, color = colors.ink)
                        }
                    }
                }
            }
        }
        reward.rankUp?.let { rank ->
            Reveal(visible = shown.rankShown) {
                RankBlock(title = rank.title, titleRu = rank.titleRu)
            }
        }
        reward.labelUnlocked?.let { unit ->
            if (shown.labelShown) {
                LabelBlock(
                    unitId = unit,
                    title = labelTitle,
                    scale = labelScale,
                    tilt = labelTilt,
                    earned = shown.earnedShown,
                )
            }
        }
        if (reward.goalReached) {
            Reveal(visible = shown.goalShown) {
                Text(
                    text = "Daily goal reached.",
                    style = type.bodyStrong,
                    color = colors.good,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun RankBlock(title: String, titleRu: String) {
    Poster(
        ink = Lg.colors.mustard,
        modifier = Modifier.fillMaxWidth().clip(Lg.shape.medium),
        pattern = PosterPattern.STRIPES,
    ) {
        val on = LocalContentColor.current
        Column(
            modifier = Modifier.fillMaxWidth().padding(Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text("New rank", style = Lg.type.label, color = on)
            Text(title, style = Lg.type.poster, color = on)
            RussianText(text = titleRu, style = Lg.type.russian, color = on)
        }
    }
}

@Composable
private fun LabelBlock(unitId: String, title: String?, scale: Float, tilt: Float, earned: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
    ) {
        Box(
            modifier = Modifier
                .size(LabelWidth, LabelHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = tilt
                },
        ) {
            MatchboxLabel(unitId = unitId, title = title, modifier = Modifier.fillMaxSize())
            if (earned) {
                EarnedStamp(Modifier.align(Alignment.BottomEnd).offset(x = StampNudgeX, y = StampNudgeY))
            }
        }
        Text("Label earned", style = Lg.type.label, color = Lg.colors.ink)
    }
}

@Composable
private fun EarnedStamp(modifier: Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val scale = remember { Animatable(if (reduceMotion) 1f else StampStartScale) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    StampMark(
        text = "Earned",
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        backing = Lg.colors.surface,
    )
}

@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val enter = if (reduceMotion) {
        fadeIn(tween(durationMillis = 160))
    } else {
        fadeIn(tween(durationMillis = 160)) + expandVertically(clip = false)
    }
    AnimatedVisibility(visible = visible, enter = enter) {
        content()
    }
}
