package app.legenda.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

enum class VoronMood { IDLE, TALKING, GLAD, ALERT, ASLEEP }

/**
 * The raven, your handler. Drawn from the layer data in art/voron/voron.json on a 200 by 232
 * viewport. He breathes, blinks and shifts his weight; a press makes him squash and look at the
 * finger, and a tap starts a reaction. With [LocalReduceMotion] set he does not move, but a tap
 * still changes his face. Pass [interactive] false inside a clickable parent so that taps reach the
 * parent.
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
    val animator = remember { VoronAnimator(mood) }
    val surface = remember { VoronSurface() }
    val press = remember { Animatable(0f) }
    val currentOnTap by rememberUpdatedState(onTap)
    var pressed by remember { mutableStateOf(false) }
    var reducedTaps by remember { mutableIntStateOf(0) }
    var reducedReaction by remember { mutableStateOf(VoronReaction.HOP) }
    var reducedFace by remember { mutableStateOf<VoronMood?>(null) }

    LaunchedEffect(mood) {
        animator.setMood(mood, surface.now())
    }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            while (true) {
                withFrameNanos { surface.seconds.floatValue = surface.at(it) }
            }
        }
    }

    LaunchedEffect(pressed) {
        press.animateTo(if (pressed) 1f else 0f, PRESS_SPRING)
    }

    LaunchedEffect(reducedTaps) {
        if (reduceMotion && reducedTaps > 0) {
            var age = REDUCED_FACE_START
            while (true) {
                val face = reactionFace(reducedReaction, age)
                reducedFace = face
                if (face == null) break
                delay(REDUCED_FACE_STEP_MILLIS)
                age += REDUCED_FACE_STEP_SECONDS
            }
        }
    }

    val tapModifier = if (interactive) {
        Modifier.pointerInput(reduceMotion) {
            detectTapGestures(
                onPress = { offset ->
                    if (!reduceMotion) {
                        val point = surface.toArt(offset)
                        animator.aim(point.x, point.y)
                        pressed = true
                    }
                    try {
                        tryAwaitRelease()
                    } finally {
                        pressed = false
                    }
                },
                onTap = { offset ->
                    val point = surface.toArt(offset)
                    val reaction = animator.tap(point.x, point.y, surface.now())
                    if (reduceMotion) {
                        reducedReaction = reaction
                        reducedTaps += 1
                    }
                    currentOnTap?.invoke()
                },
            )
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(DEFAULT_SIZE)
            .onSizeChanged { surface.setSize(it) }
            .then(tapModifier)
            .semantics { contentDescription = "Voron" },
    ) {
        if (reduceMotion) {
            val face = reducedFace ?: mood
            val open = if (face == VoronMood.TALKING || face == VoronMood.GLAD) 1f else 0f
            drawVoron(face, restingPose(mood), open, dark)
        } else {
            val now = surface.seconds.floatValue
            val face = animator.face(now)
            val pose = animator.pose(now, press.value)
            drawVoron(face, pose, mouthOpen(face, mood, pose.beakOpen), dark)
        }
    }
}

private val DEFAULT_SIZE = 96.dp
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val REDUCED_FACE_START = .1f
private const val REDUCED_FACE_STEP_SECONDS = .05f
private const val REDUCED_FACE_STEP_MILLIS = 50L
private const val GLAD_DROP = 9f
private const val WING_SHIFT = .13f
private const val MOUTH_TOP = 108f
private const val BLINK_SQUASH = 0.92f
private const val OUTLINE_WIDTH = 4f
private const val OUTLINE_ALPHA = 0.55f
private const val VIEW_BOX_WIDTH = 200f
private const val VIEW_BOX_HEIGHT = 232f
private const val VIEW_BOX_TOP = -14f
private val OUTLINE_COLOUR = Color(0xFFF2B51D)
private val DARK_BODY_COLOUR = Color(0xFF0C0C0E)
private val DARK_OUTLINE_PARTS = setOf(VoronPart.TAIL, VoronPart.BODY, VoronPart.HEAD, VoronPart.TUFT)
private val LEG_PARTS = setOf(VoronPart.LEG_LEFT, VoronPart.LEG_RIGHT, VoronPart.FOOT_LEFT, VoronPart.FOOT_RIGHT)
private val HEAD_PARTS = setOf(
    VoronPart.TUFT,
    VoronPart.HEAD,
    VoronPart.EYE_LEFT,
    VoronPart.PUPIL_LEFT,
    VoronPart.EYE_RIGHT,
    VoronPart.PUPIL_RIGHT,
    VoronPart.BEAK_BOTTOM,
    VoronPart.BEAK_TOP,
    VoronPart.MOUTH,
    VoronPart.TONGUE,
)
private val GROUND_PIVOT = Offset(100f, 206f)
private val HEAD_PIVOT = Offset(100f, 134f)
private val CREST_PIVOT = Offset(100f, 38f)
private val TAIL_PIVOT = Offset(120f, 186f)
private val WING_LEFT_PIVOT = Offset(64f, 143f)
private val WING_RIGHT_PIVOT = Offset(136f, 143f)
private val EYE_LEFT_CENTRE = Offset(72f, 84f)
private val EYE_RIGHT_CENTRE = Offset(128f, 84f)
private val PRESS_SPRING = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow,
)

/** Where the canvas is, and the clock the frames drive, in seconds from the first frame. */
private class VoronSurface {
    val seconds = mutableFloatStateOf(0f)
    private var origin = Long.MIN_VALUE
    private var frameSeconds = 0f
    private var frameMark = TimeSource.Monotonic.markNow()
    private var width = 0f
    private var height = 0f

    /** Seconds at a frame. The first frame carries on from [now], so taps before it keep their place. */
    fun at(nanos: Long): Float {
        if (origin == Long.MIN_VALUE) origin = nanos - (now() * NANOS_PER_SECOND).toLong()
        frameSeconds = (nanos - origin) / NANOS_PER_SECOND
        frameMark = TimeSource.Monotonic.markNow()
        return frameSeconds
    }

    /** Seconds since the last frame, added to it: the frame clock itself differs between platforms. */
    fun now(): Float = frameSeconds + frameMark.elapsedNow().inWholeNanoseconds / NANOS_PER_SECOND

    fun setSize(size: IntSize) {
        width = size.width.toFloat()
        height = size.height.toFloat()
    }

    fun toArt(point: Offset): Offset = artPoint(point, width, height)
}

private fun fitOf(width: Float, height: Float): Float = min(width / VIEW_BOX_WIDTH, height / VIEW_BOX_HEIGHT)

/** Converts a point on the canvas to art units, the inverse of how the art is drawn. */
private fun artPoint(point: Offset, width: Float, height: Float): Offset {
    val fit = fitOf(width, height)
    if (fit <= 0f) return Offset.Zero
    val originX = (width - VIEW_BOX_WIDTH * fit) / 2f
    val originY = (height - VIEW_BOX_HEIGHT * fit) / 2f
    return Offset((point.x - originX) / fit, (point.y - originY) / fit + VIEW_BOX_TOP)
}

private fun layersOf(face: VoronMood, open: Float): List<VoronLayer> = when (face) {
    VoronMood.IDLE -> voronIdleArt
    VoronMood.TALKING -> if (open < CLOSED_BEAK) voronTalkClosedArt else voronTalkArt
    VoronMood.GLAD -> voronGladArt
    VoronMood.ALERT -> voronAlertArt
    VoronMood.ASLEEP -> voronAsleepArt
}

private fun DrawScope.drawVoron(face: VoronMood, pose: VoronPose, open: Float, dark: Boolean) {
    val fit = fitOf(size.width, size.height)
    val originX = (size.width - VIEW_BOX_WIDTH * fit) / 2f
    val originY = (size.height - VIEW_BOX_HEIGHT * fit) / 2f
    withTransform({
        translate(originX, originY)
        scale(fit, fit, Offset.Zero)
        translate(0f, -VIEW_BOX_TOP)
        translate(0f, pose.lift)
    }) {
        for (layer in layersOf(face, open)) {
            drawVoronLayer(layer, face, pose, open, dark)
        }
    }
}

private fun DrawScope.drawVoronLayer(
    layer: VoronLayer,
    face: VoronMood,
    pose: VoronPose,
    open: Float,
    dark: Boolean,
) {
    withTransform({ partTransform(layer.part, face, pose, open) }) {
        val outlined = dark && layer.part in DARK_OUTLINE_PARTS
        if (outlined) {
            drawPath(
                path = layer.path,
                color = OUTLINE_COLOUR,
                alpha = OUTLINE_ALPHA,
                style = Stroke(width = OUTLINE_WIDTH, join = StrokeJoin.Round),
            )
        }
        drawPath(
            path = layer.path,
            color = if (outlined) DARK_BODY_COLOUR else layer.color,
        )
    }
}

/**
 * Every layer is drawn in the frame of the idle art. The GLAD art is drawn 9 units higher, so its
 * non-wing layers are moved down first; the wings are idle paths and never move that way.
 */
private fun DrawTransform.partTransform(part: VoronPart, face: VoronMood, pose: VoronPose, open: Float) {
    val wing = part == VoronPart.WING_LEFT || part == VoronPart.WING_RIGHT
    if (face == VoronMood.GLAD && !wing) translate(0f, GLAD_DROP)
    if (part !in LEG_PARTS) scale(1f + pose.scaleX, 1f + pose.scaleY, GROUND_PIVOT)
    when (part) {
        VoronPart.WING_LEFT -> {
            translate(-WING_SHIFT * max(0f, pose.wingLeft), 0f)
            rotate(pose.wingLeft, WING_LEFT_PIVOT)
        }
        VoronPart.WING_RIGHT -> {
            translate(WING_SHIFT * max(0f, -pose.wingRight), 0f)
            rotate(pose.wingRight, WING_RIGHT_PIVOT)
        }
        VoronPart.TAIL -> rotate(pose.tail, TAIL_PIVOT)
        in HEAD_PARTS -> headTransform(part, pose, open)
        else -> Unit
    }
}

private fun DrawTransform.headTransform(part: VoronPart, pose: VoronPose, open: Float) {
    translate(pose.headX, pose.headY)
    rotate(pose.head, HEAD_PIVOT)
    when (part) {
        VoronPart.TUFT -> {
            rotate(pose.tuftTilt, CREST_PIVOT)
            translate(0f, 2f)
            scale(1f - .04f * pose.tuftStretch, 1f + .18f * pose.tuftStretch, CREST_PIVOT)
        }
        VoronPart.EYE_LEFT -> scale(1f, 1f - BLINK_SQUASH * pose.blink, EYE_LEFT_CENTRE)
        VoronPart.EYE_RIGHT -> scale(1f, 1f - BLINK_SQUASH * pose.blink, EYE_RIGHT_CENTRE)
        VoronPart.PUPIL_LEFT -> {
            scale(1f, 1f - BLINK_SQUASH * pose.blink, EYE_LEFT_CENTRE)
            translate(pose.gazeX, pose.gazeY)
        }
        VoronPart.PUPIL_RIGHT -> {
            scale(1f, 1f - BLINK_SQUASH * pose.blink, EYE_RIGHT_CENTRE)
            translate(pose.gazeX, pose.gazeY)
        }
        VoronPart.MOUTH, VoronPart.TONGUE -> {
            if (open < 1f) scale(1f, .35f + .65f * open, Offset(0f, MOUTH_TOP))
        }
        else -> Unit
    }
}
