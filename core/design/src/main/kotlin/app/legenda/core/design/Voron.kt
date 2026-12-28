package app.legenda.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class VoronMood { IDLE, TALKING, GLAD, ALERT, ASLEEP }

/**
 * The raven, your handler. Drawn from the layer data in art/voron/voron.json on a 200 by 232
 * viewport. The mood cross-fades, and motion is skipped when [LocalReduceMotion] is set.
 * Pass [interactive] false inside a clickable parent so that taps reach the parent.
 */
@Composable
fun Voron(
    mood: VoronMood,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    interactive: Boolean = true,
) {
    val dark = Lg.colors.isDark
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val motion = remember { VoronMotion(mood) }
    var previous by remember { mutableStateOf(mood) }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            while (true) {
                withFrameNanos { motion.clock.floatValue = it / NANOS_PER_SECOND }
            }
        }
    }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            while (true) {
                delay(Random.nextLong(BLINK_MIN_MILLIS, BLINK_MAX_MILLIS))
                motion.blink.animateTo(1f, tween(BLINK_CLOSE_MILLIS))
                motion.blink.animateTo(0f, tween(BLINK_OPEN_MILLIS))
            }
        }
    }

    LaunchedEffect(mood, reduceMotion) {
        if (mood == VoronMood.GLAD && !reduceMotion) {
            while (true) {
                motion.hop.hop()
                delay(HOP_GAP_MILLIS)
                motion.hop.hop()
                delay(GLAD_PAUSE_MILLIS)
            }
        }
    }

    LaunchedEffect(mood, reduceMotion) {
        if (mood != motion.shown) {
            previous = motion.shown
            motion.shown = mood
            motion.fade.snapTo(0f)
        }
        launch { motion.wingLeft.settle(wingLeftTarget(mood), reduceMotion) }
        launch { motion.wingRight.settle(wingRightTarget(mood), reduceMotion) }
        launch { motion.head.settle(headTarget(mood), reduceMotion) }
        launch { motion.tuft.settle(tuftTarget(mood), reduceMotion) }
        motion.fade.animateTo(1f, tween(CROSSFADE_MILLIS))
    }

    val tapModifier = if (interactive) {
        Modifier.pointerInput(reduceMotion, onTap) {
            detectTapGestures {
                if (!reduceMotion) scope.launch { motion.hop.hop() }
                onTap?.invoke()
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(DEFAULT_SIZE)
            .then(tapModifier)
            .semantics { contentDescription = "Voron" },
    ) {
        drawVoron(motion, mood, previous, dark, reduceMotion)
    }
}

private val DEFAULT_SIZE = 96.dp
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val BLINK_MIN_MILLIS = 4_000L
private const val BLINK_MAX_MILLIS = 7_001L
private const val BLINK_CLOSE_MILLIS = 70
private const val BLINK_OPEN_MILLIS = 110
private const val HOP_GAP_MILLIS = 120L
private const val GLAD_PAUSE_MILLIS = 2_600L
private const val CROSSFADE_MILLIS = 160
private const val BLINK_SQUASH = 0.92f
private const val TUFT_LIFT = 5f
private const val HOP_HEIGHT = -10f
private const val OUTLINE_WIDTH = 4f
private const val OUTLINE_ALPHA = 0.55f
private const val VIEW_BOX_WIDTH = 200f
private const val VIEW_BOX_HEIGHT = 232f
private const val VIEW_BOX_TOP = -14f

private val BODY_PIVOT = Offset(100f, 203f)
private val HEAD_PIVOT = Offset(100f, 134f)
private val WING_LEFT_PIVOT = Offset(64f, 143f)
private val WING_RIGHT_PIVOT = Offset(136f, 143f)
private val EYE_LEFT_CENTRE = Offset(72f, 84f)
private val EYE_RIGHT_CENTRE = Offset(128f, 84f)
private val OUTLINE_COLOUR = Color(0xFF55B8AE)
private val DARK_BODY_COLOUR = Color(0xFF0A1211)
private val DARK_OUTLINE_PARTS = setOf(VoronPart.TAIL, VoronPart.BODY, VoronPart.HEAD, VoronPart.TUFT)
private val SPRING_SPEC = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow,
)

private class VoronMotion(mood: VoronMood) {
    val clock = mutableFloatStateOf(0f)
    val blink = Animatable(0f)
    val hop = Animatable(0f)
    val fade = Animatable(1f)
    val wingLeft = Animatable(wingLeftTarget(mood))
    val wingRight = Animatable(wingRightTarget(mood))
    val head = Animatable(headTarget(mood))
    val tuft = Animatable(tuftTarget(mood))
    var shown = mood
}

private class VoronPose(
    val breath: Float,
    val lift: Float,
    val wingLeft: Float,
    val wingRight: Float,
    val head: Float,
    val tuft: Float,
    val blink: Float,
    val beakOpen: Boolean,
)

private suspend fun Animatable<Float, AnimationVector1D>.hop() {
    animateTo(1f, tween(140, easing = FastOutSlowInEasing))
    animateTo(0f, tween(180, easing = FastOutSlowInEasing))
}

private suspend fun Animatable<Float, AnimationVector1D>.settle(target: Float, reduceMotion: Boolean) {
    if (reduceMotion) snapTo(target) else animateTo(target, SPRING_SPEC)
}

private fun wingLeftTarget(mood: VoronMood): Float = when (mood) {
    VoronMood.GLAD -> 14f
    VoronMood.ALERT -> 8f
    else -> 0f
}

private fun wingRightTarget(mood: VoronMood): Float = when (mood) {
    VoronMood.TALKING -> -22f
    VoronMood.GLAD -> -14f
    VoronMood.ALERT -> -8f
    else -> 0f
}

private fun headTarget(mood: VoronMood): Float = when (mood) {
    VoronMood.GLAD -> -3f
    VoronMood.ALERT -> -2f
    VoronMood.ASLEEP -> 4f
    else -> 0f
}

private fun tuftTarget(mood: VoronMood): Float = if (mood == VoronMood.ALERT) 1f else 0f

private fun breathAmplitude(mood: VoronMood): Float = when (mood) {
    VoronMood.ASLEEP -> 0.015f
    VoronMood.ALERT -> 0.010f
    else -> 0.012f
}

private fun breathPeriod(mood: VoronMood): Float = when (mood) {
    VoronMood.ASLEEP -> 5.2f
    VoronMood.GLAD -> 2.4f
    VoronMood.ALERT -> 2.2f
    else -> 3.2f
}

private fun hasOpenEyes(mood: VoronMood): Boolean =
    mood == VoronMood.IDLE || mood == VoronMood.TALKING || mood == VoronMood.ALERT

private fun layersOf(mood: VoronMood, beakOpen: Boolean): List<VoronLayer> = when (mood) {
    VoronMood.IDLE -> voronIdleArt
    VoronMood.TALKING -> if (beakOpen) voronTalkArt else voronTalkClosedArt
    VoronMood.GLAD -> voronGladArt
    VoronMood.ALERT -> voronAlertArt
    VoronMood.ASLEEP -> voronAsleepArt
}

private fun DrawScope.drawVoron(
    motion: VoronMotion,
    mood: VoronMood,
    previous: VoronMood,
    dark: Boolean,
    reduceMotion: Boolean,
) {
    val t = motion.clock.floatValue
    val fit = min(size.width / VIEW_BOX_WIDTH, size.height / VIEW_BOX_HEIGHT)
    val originX = (size.width - VIEW_BOX_WIDTH * fit) / 2f
    val originY = (size.height - VIEW_BOX_HEIGHT * fit) / 2f
    val wave = if (mood == VoronMood.TALKING && !reduceMotion) sin(TAU * t / 1.6f) * 5f else 0f
    val breath = if (reduceMotion) {
        1f
    } else {
        1f + breathAmplitude(mood) * (0.5f + 0.5f * sin(TAU * t / breathPeriod(mood)))
    }
    val pose = VoronPose(
        breath = breath,
        lift = HOP_HEIGHT * motion.hop.value,
        wingLeft = motion.wingLeft.value,
        wingRight = motion.wingRight.value + wave,
        head = motion.head.value,
        tuft = motion.tuft.value,
        blink = if (hasOpenEyes(mood) || hasOpenEyes(previous)) motion.blink.value else 0f,
        beakOpen = mood == VoronMood.TALKING && (reduceMotion || floor(t * 6f).toInt() % 2 == 0),
    )
    val fade = motion.fade.value
    withTransform({
        translate(originX, originY)
        scale(fit, fit, Offset.Zero)
        translate(0f, -VIEW_BOX_TOP)
    }) {
        if (fade < 1f) {
            drawMoodLayers(previous, pose, 1f - fade, dark)
        }
        drawMoodLayers(mood, pose, fade, dark)
    }
}

private fun DrawScope.drawMoodLayers(mood: VoronMood, pose: VoronPose, alpha: Float, dark: Boolean) {
    withTransform({
        translate(0f, pose.lift)
        scale(pose.breath, pose.breath, BODY_PIVOT)
    }) {
        for (layer in layersOf(mood, pose.beakOpen)) {
            drawVoronLayer(layer, pose, alpha, dark)
        }
    }
}

private fun DrawScope.drawVoronLayer(layer: VoronLayer, pose: VoronPose, alpha: Float, dark: Boolean) {
    withTransform({ partTransform(layer.part, pose) }) {
        val outlined = dark && layer.part in DARK_OUTLINE_PARTS
        if (outlined) {
            drawPath(
                path = layer.path,
                color = OUTLINE_COLOUR,
                alpha = OUTLINE_ALPHA * alpha,
                style = Stroke(width = OUTLINE_WIDTH, join = StrokeJoin.Round),
            )
        }
        drawPath(
            path = layer.path,
            color = if (outlined) DARK_BODY_COLOUR else layer.color,
            alpha = alpha,
        )
    }
}

private fun DrawTransform.partTransform(part: VoronPart, pose: VoronPose) {
    when (part) {
        VoronPart.WING_LEFT -> rotate(pose.wingLeft, WING_LEFT_PIVOT)
        VoronPart.WING_RIGHT -> rotate(pose.wingRight, WING_RIGHT_PIVOT)
        VoronPart.TUFT -> {
            rotate(pose.head, HEAD_PIVOT)
            translate(0f, -TUFT_LIFT * pose.tuft)
        }
        VoronPart.EYE_LEFT, VoronPart.PUPIL_LEFT -> {
            rotate(pose.head, HEAD_PIVOT)
            scale(1f, 1f - BLINK_SQUASH * pose.blink, EYE_LEFT_CENTRE)
        }
        VoronPart.EYE_RIGHT, VoronPart.PUPIL_RIGHT -> {
            rotate(pose.head, HEAD_PIVOT)
            scale(1f, 1f - BLINK_SQUASH * pose.blink, EYE_RIGHT_CENTRE)
        }
        VoronPart.HEAD, VoronPart.BEAK_BOTTOM, VoronPart.BEAK_TOP, VoronPart.MOUTH, VoronPart.TONGUE ->
            rotate(pose.head, HEAD_PIVOT)
        else -> Unit
    }
}

private val TAU = 2f * PI.toFloat()
