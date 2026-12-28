package app.legenda.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val TimelineMillis = 2600
private const val XpStart = 0.10f
private const val XpEnd = 0.50f
private const val StreakAt = 0.50f
private const val OrdersAt = 0.58f
private const val RankAt = 0.66f
private const val LabelAt = 0.74f
private const val GoodAccuracy = 70
private const val TickCount = 8
private const val MinutesMillis = 60_000L
private const val StampStartScale = 1.6f
private const val StampStartTilt = -8f
private const val StampRestTilt = -3f
private const val StreakScale = 1.7f
private const val GoalAt = 0.84f
private val VoronSize = 88.dp
private val StreakFrame = 64.dp
private val LabelWidth = 180.dp
private val LabelHeight = 240.dp

/**
 * Session summary on the wall colour, with system bar insets handled here. Shown in order: title
 * and accuracy, quick facts, XP counting up, the streak match, completed orders, rank-up, the
 * matchbox label stamp and the goal line. Tapping anywhere shows the rest at once. Content is
 * centred and scrolls when it does not fit, so it also works at 200 percent font size. [onStamp]
 * fires when the label lands and [onTick] as the XP count steps, for sound and haptics.
 * [labelTitle] is the Russian title printed on the label when one is unlocked.
 */
@Composable
fun DebriefContent(
    result: SessionResult,
    reward: SessionReward,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    onStamp: () -> Unit = {},
    onTick: () -> Unit = {},
    labelTitle: String? = null,
) {
    val colors = Lg.colors
    val type = Lg.type
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val timeline = remember { Animatable(0f) }
    LaunchedEffect(result, reward, reduceMotion) {
        timeline.snapTo(0f)
        if (reduceMotion) {
            timeline.snapTo(1f)
        } else {
            timeline.animateTo(1f, tween(durationMillis = TimelineMillis, easing = LinearEasing))
        }
    }

    val t = timeline.value
    val xpEased = LinearOutSlowInEasing.transform(((t - XpStart) / (XpEnd - XpStart)).coerceIn(0f, 1f))
    val xpShown = (reward.xp * xpEased).roundToInt()
    val tickEvery = (reward.xp / TickCount).coerceAtLeast(1)
    val tickKey = xpShown / tickEvery
    LaunchedEffect(tickKey) {
        if (tickKey > 0) onTick()
    }

    val scroll = rememberScrollState()
    LaunchedEffect(result, reward, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        // Follow the rewards as they appear, so the label never lands below the fold.
        snapshotFlow { if (timeline.value >= StreakAt) scroll.maxValue else 0 }
            .filter { it in 1 until Int.MAX_VALUE }
            .collectLatest { scroll.animateScrollTo(it) }
    }

    val labelUnit = reward.labelUnlocked
    val streakLit = t >= StreakAt
    val ordersShown = t >= OrdersAt
    val rankShown = t >= RankAt
    val labelShown = labelUnit != null && t >= LabelAt
    val goalShown = t >= GoalAt

    val stampScale = remember { Animatable(1f) }
    val stampTilt = remember { Animatable(StampRestTilt) }
    LaunchedEffect(labelShown) {
        if (labelShown) {
            onStamp()
            if (reduceMotion) {
                stampScale.snapTo(1f)
                stampTilt.snapTo(StampRestTilt)
            } else {
                stampScale.snapTo(StampStartScale)
                stampTilt.snapTo(StampStartTilt)
                coroutineScope {
                    launch {
                        stampScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                    launch {
                        stampTilt.animateTo(StampRestTilt, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                }
            }
        }
    }

    val total = result.total
    val accuracy = if (total > 0) (result.correct * 100f / total).roundToInt() else 0
    val good = result.correct > 0 && accuracy >= GoodAccuracy
    val mood = if (good) VoronMood.GLAD else VoronMood.IDLE
    val title = when {
        result.correct == 0 -> "Nothing landed this time."
        accuracy == 100 -> "Clean. Nothing slipped."
        good -> "Solid work. A few to fix."
        else -> "Rough round. The weak ones come back."
    }
    val facts = buildList {
        if (result.fastAnswers > 0) add(result.fastAnswers to "quick answers")
        if (result.bestCombo >= 3) add(result.bestCombo to "best run")
        if (result.durationMs >= MinutesMillis) add((result.durationMs / MinutesMillis).toInt() to "minutes")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.wall)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { scope.launch { timeline.snapTo(1f) } })
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Lg.space.gutter),
        ) {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val viewportHeight = maxHeight
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(scroll)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = viewportHeight)
                            .padding(vertical = Lg.space.lg),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(Lg.space.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Voron(mood = mood, modifier = Modifier.size(VoronSize), interactive = false)
                            Text(
                                text = title,
                                style = type.title,
                                color = colors.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (result.correct == 0) {
                                Text(
                                    text = "The words you missed come back in later sessions. That is how they stick.",
                                    style = type.body,
                                    color = colors.inkMuted,
                                    textAlign = TextAlign.Center,
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$accuracy%",
                                        style = type.poster.copy(fontSize = 96.sp, lineHeight = 96.sp),
                                        color = colors.ink,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "${result.correct} of $total right",
                                        style = type.bodyStrong,
                                        color = colors.ink,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            if (facts.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    facts.forEach { (value, label) ->
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text("$value", style = type.heading, color = colors.ink)
                                            Text(
                                                text = label,
                                                style = type.small,
                                                color = colors.inkMuted,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "+$xpShown XP",
                                style = type.poster.copy(fontSize = 56.sp, lineHeight = 56.sp),
                                color = colors.teal,
                                textAlign = TextAlign.Center,
                            )
                            if (reward.streakExtended) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(modifier = Modifier.height(StreakFrame), contentAlignment = Alignment.Center) {
                                        StreakMatch(
                                            count = reward.streak.count,
                                            lit = streakLit,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = StreakScale
                                                scaleY = StreakScale
                                            },
                                        )
                                    }
                                    Text(if (reward.streak.count == 1) "day in a row" else "days in a row", style = type.small, color = colors.inkMuted)
                                }
                            }
                            if (reward.ordersCompleted.isNotEmpty()) {
                                Reveal(visible = ordersShown) {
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
                                                    tint = colors.teal,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                                Spacer(Modifier.width(Lg.space.sm))
                                                Text(
                                                    text = order.title,
                                                    style = type.body,
                                                    color = colors.ink,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = "+${order.reward} XP",
                                                    style = type.bodyStrong,
                                                    color = colors.ink,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            reward.rankUp?.let { rank ->
                                Reveal(visible = rankShown) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.mustardSoft, Lg.shape.medium)
                                            .padding(Lg.space.lg),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
                                    ) {
                                        Text("New rank", style = type.label, color = colors.inkMuted)
                                        Text(rank.title, style = type.heading, color = colors.ink)
                                        RussianText(text = rank.titleRu, style = type.russian, color = colors.ink)
                                    }
                                }
                            }
                            if (labelUnit != null && labelShown) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
                                ) {
                                    MatchboxLabel(
                                        unitId = labelUnit,
                                        title = labelTitle,
                                        modifier = Modifier
                                            .width(LabelWidth)
                                            .height(LabelHeight)
                                            .graphicsLayer {
                                                scaleX = stampScale.value
                                                scaleY = stampScale.value
                                                rotationZ = stampTilt.value
                                            },
                                    )
                                    Text("Label earned", style = type.label, color = colors.ink)
                                }
                            }
                            if (reward.goalReached) {
                                Reveal(visible = goalShown) {
                                    Text(
                                        text = "Daily goal reached.",
                                        style = type.bodyStrong,
                                        color = colors.teal,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            PressButton(
                text = "Continue",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().padding(bottom = Lg.space.lg),
            )
        }
    }
}

@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val enter = if (reduceMotion) {
        fadeIn(tween(durationMillis = 160))
    } else {
        fadeIn(tween(durationMillis = 160)) + expandVertically()
    }
    AnimatedVisibility(visible = visible, enter = enter) {
        content()
    }
}
