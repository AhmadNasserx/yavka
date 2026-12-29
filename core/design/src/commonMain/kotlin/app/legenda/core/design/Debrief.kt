package app.legenda.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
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
private const val EarnedAt = 0.82f
private const val GoalAt = 0.90f
private const val TickCount = 8
private const val MinutesMillis = 60_000L
private const val StampStartTilt = -8f
private const val StampRestTilt = -3f

/**
 * Session summary: a poster with the accuracy and a paper sheet with the XP, then the rewards on the
 * wall colour, with system bar insets handled here. Shown in order: XP counting up, the streak
 * match, completed orders, rank-up, the matchbox label stamp and the goal line. Tapping anywhere
 * shows the rest at once. Content scrolls when it does not fit, so it also works at 200 percent
 * font size. [onStamp] fires when the label lands and [onTick] as the XP count steps, for sound and
 * haptics. [labelTitle] is the Russian title printed on the label when one is unlocked.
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
    val shown = DebriefShown(
        streakLit = t >= StreakAt,
        ordersShown = t >= OrdersAt,
        rankShown = t >= RankAt,
        labelShown = labelUnit != null && t >= LabelAt,
        earnedShown = labelUnit != null && t >= EarnedAt,
        goalShown = t >= GoalAt,
    )

    val labelScale = remember { Animatable(1f) }
    val labelTilt = remember { Animatable(StampRestTilt) }
    LaunchedEffect(shown.labelShown) {
        if (shown.labelShown) {
            onStamp()
            if (reduceMotion) {
                labelScale.snapTo(1f)
                labelTilt.snapTo(StampRestTilt)
            } else {
                labelScale.snapTo(StampStartScale)
                labelTilt.snapTo(StampStartTilt)
                coroutineScope {
                    launch {
                        labelScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                    launch {
                        labelTilt.animateTo(StampRestTilt, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                }
            }
        }
    }

    val total = result.total
    val accuracy = if (total > 0) (result.correct * 100f / total).roundToInt() else 0
    val good = result.correct > 0 && accuracy >= GoodAccuracy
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
            .pointerInput(Unit) {
                detectTapGestures(onTap = { scope.launch { timeline.snapTo(1f) } })
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                DebriefTop(
                    result = result,
                    accuracy = accuracy,
                    title = title,
                    mood = if (good) VoronMood.GLAD else VoronMood.IDLE,
                    xp = xpShown,
                    facts = facts,
                )
                DebriefRewards(
                    reward = reward,
                    shown = shown,
                    labelScale = labelScale.value,
                    labelTilt = labelTilt.value,
                    labelTitle = labelTitle,
                )
            }
            PressButton(
                text = "Continue",
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    )
                    .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            )
        }
    }
}
