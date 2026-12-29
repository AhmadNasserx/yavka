package app.legenda.core.design

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offsets of the raven's parts from rest. Angles are degrees, clockwise positive; scales are deltas
 * from 1, so a zero pose draws the art as it is.
 */
internal class VoronPose(
    val scaleX: Float = 0f,
    val scaleY: Float = 0f,
    val lift: Float = 0f,
    val wingLeft: Float = 0f,
    val wingRight: Float = 0f,
    val head: Float = 0f,
    val headX: Float = 0f,
    val headY: Float = 0f,
    val tuftStretch: Float = 0f,
    val tuftTilt: Float = 0f,
    val tail: Float = 0f,
    val gazeX: Float = 0f,
    val gazeY: Float = 0f,
    val blink: Float = 0f,
    val beakOpen: Float = 0f,
) {
    operator fun plus(other: VoronPose): VoronPose = VoronPose(
        scaleX + other.scaleX,
        scaleY + other.scaleY,
        lift + other.lift,
        wingLeft + other.wingLeft,
        wingRight + other.wingRight,
        head + other.head,
        headX + other.headX,
        headY + other.headY,
        tuftStretch + other.tuftStretch,
        tuftTilt + other.tuftTilt,
        tail + other.tail,
        gazeX + other.gazeX,
        gazeY + other.gazeY,
        blink + other.blink,
        beakOpen + other.beakOpen,
    )

    operator fun minus(other: VoronPose): VoronPose = this + other * -1f

    operator fun times(factor: Float): VoronPose = VoronPose(
        scaleX * factor,
        scaleY * factor,
        lift * factor,
        wingLeft * factor,
        wingRight * factor,
        head * factor,
        headX * factor,
        headY * factor,
        tuftStretch * factor,
        tuftTilt * factor,
        tail * factor,
        gazeX * factor,
        gazeY * factor,
        blink * factor,
        beakOpen * factor,
    )
}

internal enum class VoronReaction(val seconds: Float) {
    HOP(1f),
    WAVE_LEFT(1.1f),
    WAVE_RIGHT(1.1f),
    PET(1.1f),
    RUFFLE(.9f),
    WAKE(1.9f),
}

private class Rest(val wingLeft: Float, val wingRight: Float, val head: Float, val tuft: Float)

/** Resting targets, indexed by [VoronMood.ordinal]. */
private val RESTS = arrayOf(
    Rest(0f, 0f, 0f, 0f),
    Rest(0f, -22f, 0f, 0f),
    Rest(14f, -14f, -3f, 0f),
    Rest(8f, -8f, -2f, 1f),
    Rest(0f, 0f, 4f, 0f),
)

private val TAU = (2.0 * PI).toFloat()
private val PI_F = PI.toFloat()
private val IDLE_BLINKS = floatArrayOf(1.55f, 4.3f, 4.56f, 7.65f, 9.8f)

/** Syllables of the talk cycle: start, length and the most the beak opens. */
private val SYLLABLES = arrayOf(
    floatArrayOf(.05f, .17f, .8f),
    floatArrayOf(.24f, .13f, .5f),
    floatArrayOf(.4f, .22f, 1f),
    floatArrayOf(.7f, .14f, .6f),
    floatArrayOf(.86f, .2f, .9f),
    floatArrayOf(1.1f, .13f, .5f),
    floatArrayOf(1.28f, .27f, 1f),
    floatArrayOf(1.95f, .15f, .7f),
    floatArrayOf(2.13f, .24f, 1f),
    floatArrayOf(2.42f, .18f, .6f),
)

private const val GLAD_BEAK_BASE = .9f
private const val GLAD_BEAK_SWING = .1f

/** The least the beak opens while the GLAD art shows on another mood (a PET reaction). */
private const val GLAD_PET_MOUTH = .95f

/** Below this the talk art uses its closed beak. */
internal const val CLOSED_BEAK = .12f

private const val SETTLED_SECONDS = 100f
private const val CARRY_SECONDS = .16f
private const val SWAP_SECONDS = .07f
private const val QUICK_TAP_SECONDS = .7f
private const val RUFFLE_TAPS = 4
private const val PRESS_SQUASH = .06f
private const val PRESS_GAZE_X = 5f
private const val PRESS_GAZE_Y = 3f
private const val SIDE_SPAN = 70f
private const val HEAD_ZONE_BOTTOM = 132f
private const val WING_ZONE_LEFT = 70f
private const val WING_ZONE_RIGHT = 130f
private const val AIM_EYE_LEVEL = 84f
private const val AIM_SPAN = 60f

private fun smooth(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

/** Underdamped step response, as the prototype's spring. */
private fun spring(t: Float, stiffness: Float, damping: Float): Float {
    if (t <= 0f) return 0f
    val w = sqrt(stiffness)
    val d = w * sqrt(1f - damping * damping)
    return 1f - exp(-damping * w * t) * (cos(d * t) + damping * w / d * sin(d * t))
}

private fun win(t: Float, from: Float, to: Float, ramp: Float = .16f): Float =
    smooth((t - from) / ramp) * (1f - smooth((t - to) / ramp))

private fun blinkAt(t: Float, at: Float): Float = when {
    t < at || t > at + .2f -> 0f
    t < at + .06f -> smooth((t - at) / .06f)
    else -> 1f - smooth((t - at - .06f) / .14f)
}

/** A hop turned into offsets, applied the same way for every mood and reaction. */
private fun hopOffsets(lift: Float, squash: Float, wing: Float): VoronPose = VoronPose(
    scaleX = -.7f * squash,
    scaleY = squash,
    lift = lift,
    wingLeft = wing,
    wingRight = -wing,
    headY = -22f * squash,
    tuftTilt = .08f * wing,
    tail = .15f * wing,
)

/** A crouch, a flight of [air] seconds up to [height] units, and a landing with a small settle. */
private fun hopPose(t: Float, height: Float, air: Float): VoronPose {
    if (t < 0f) return VoronPose()
    val crouch = .11f
    if (t < crouch) {
        val k = smooth(t / crouch)
        return hopOffsets(0f, -.09f * k, -4f * k)
    }
    val f = t - crouch
    if (f < air) {
        val u = f / air
        val squash = -.09f * (1f - smooth(f / .05f)) + .05f * sin(PI_F * u) * (1f - u)
        val wing = 55f * sin(PI_F * (u * 1.15f).coerceIn(0f, 1f))
        return hopOffsets(-4f * height * u * (1f - u), squash, wing)
    }
    val q = f - air
    val squash = -.11f * exp(-11f * q) * cos(17f * q) * smooth(q / .03f)
    val wing = 5f * exp(-9f * q) * sin(20f * q)
    return hopOffsets(0f, squash, wing)
}

private fun wingShift(mood: VoronMood): Float = when (mood) {
    VoronMood.GLAD -> 26f
    VoronMood.ALERT -> 44f
    else -> 0f
}

/**
 * Where the raven is in his mood, [t] seconds after the mood began and coming from [previous].
 * Tap hops are not part of it; see [reactionPose].
 */
internal fun moodPose(mood: VoronMood, previous: VoronMood, t: Float): VoronPose {
    val s = spring(t - .07f, 380f, .55f)
    val from = RESTS[previous.ordinal]
    val to = RESTS[mood.ordinal]
    val shift = wingShift(previous) + (wingShift(mood) - wingShift(previous)) * s

    val per = when (mood) {
        VoronMood.ASLEEP -> 4.8f
        VoronMood.GLAD -> 2.4f
        VoronMood.ALERT -> 1.9f
        else -> 3.4f
    }
    val amp = when (mood) {
        VoronMood.ASLEEP -> .03f
        VoronMood.ALERT -> .012f
        else -> .017f
    }
    val phase = TAU * t / per
    val breath = .5f - .5f * cos(phase)
    val lag = .5f - .5f * cos(phase - .7f)

    var squash = amp * breath
    if (mood != previous) {
        squash -= if (t < .07f) .07f * smooth(t / .07f) else .07f * exp(-12f * (t - .07f)) * cos(19f * (t - .07f))
    }

    var wingLeft = from.wingLeft + (to.wingLeft - from.wingLeft) * s + 1.6f * lag + shift
    var wingRight = from.wingRight + (to.wingRight - from.wingRight) * s - 1.6f * lag - shift
    var head = from.head + (to.head - from.head) * s
    val tuft = from.tuft + (to.tuft - from.tuft) * s
    var headX = 0f
    var headY = -amp * 70f * lag
    var gazeX = 0f
    var gazeY = 0f
    var tuftTilt = 0f
    var tail = 0f
    var blink = 0f
    var beak = 0f
    var hops = VoronPose()

    when (mood) {
        VoronMood.IDLE -> {
            val u = t % 11f
            val left = win(u, 1.6f, 2.9f)
            val right = win(u, 6.4f, 7.7f)
            gazeX = -5f * left + 5f * right
            gazeY = -2.5f * right
            head += -4f * win(u, 1.68f, 2.95f, .26f) + 5f * win(u, 6.48f, 7.75f, .26f)
            headX = -2f * left + 2f * right
            tuftTilt = -3f * left + 3f * right
            for (at in IDLE_BLINKS) blink = max(blink, blinkAt(u, at))
            val f = u - 5f
            if (f > 0f) tail = 11f * exp(-4f * f) * sin(15f * f)
        }
        VoronMood.TALKING -> {
            val u = t % 3.1f
            for (syllable in SYLLABLES) {
                val start = syllable[0]
                val length = syllable[1]
                if (u > start && u < start + length) {
                    beak = max(beak, syllable[2] * sin(PI_F * (u - start) / length))
                }
            }
            val sp = win(u, .02f, 1.5f, .2f) + win(u, 1.9f, 2.55f, .2f)
            headY += 1.8f * beak
            head += sp * 2.6f * sin(TAU * u / 1.5f) + 3f * win(u, 1.62f, 1.95f, .12f)
            wingRight += 10f - sp * (58f + 15f * sin(TAU * u / .95f))
            wingLeft += sp * 3f * (1f - cos(TAU * u / 1.5f)) * .5f
            tuftTilt = -1.4f * beak
            blink = max(blinkAt(u, 1.6f), blinkAt(u, 2.72f))
        }
        VoronMood.GLAD -> {
            beak = GLAD_BEAK_BASE + GLAD_BEAK_SWING * sin(TAU * t / 1.6f)
            head += 3.5f * sin(TAU * t / 1.6f)
            val u = (t - .12f) % 3.2f
            hops = hopPose(u, 15f, .32f) + hopPose(u - .6f, 8f, .24f)
        }
        VoronMood.ALERT -> {
            hops = hopPose(t, 7f, .2f)
            val u = (t - 1f) % 4.2f
            if (t > 1f) {
                val left = win(u, .1f, .7f, .07f)
                val right = win(u, .85f, 1.5f, .07f)
                gazeX = -6f * left + 6f * right
                head += -2.5f * win(u, .16f, .74f, .14f) + 2.5f * win(u, .91f, 1.55f, .14f)
            }
            blink = blinkAt(u, 2.4f)
            tuftTilt = 5f * exp(-5f * t) * sin(24f * t)
        }
        VoronMood.ASLEEP -> {
            val u = t % 9.6f
            val n = smooth((u - 3.6f) / 3.2f) * (1f - smooth((u - 7.1f) / .22f))
            val q = u - 7.3f
            head += 2f + 5f * n - (if (q > 0f) 2.5f * exp(-5f * q) * sin(16f * q) else 0f)
            headY += 2f + 5f * n
            tuftTilt = 2f * n
        }
    }

    return VoronPose(
        scaleX = -.7f * squash,
        scaleY = squash,
        wingLeft = wingLeft,
        wingRight = wingRight,
        head = head,
        headX = headX,
        headY = headY,
        tuftStretch = tuft,
        tuftTilt = tuftTilt,
        tail = tail,
        gazeX = gazeX,
        gazeY = gazeY,
        blink = blink,
        beakOpen = beak,
    ) + hops
}

/** Extra motion for a reaction, [t] seconds after it began. Zero before it starts and after it ends. */
internal fun reactionPose(reaction: VoronReaction, t: Float, side: Float): VoronPose {
    if (t <= 0f || t >= reaction.seconds) return VoronPose()
    return when (reaction) {
        VoronReaction.HOP -> hopPose(t, 12f, .3f)
        VoronReaction.WAVE_LEFT -> wavePose(t, left = true)
        VoronReaction.WAVE_RIGHT -> wavePose(t, left = false)
        VoronReaction.PET -> petPose(t, side)
        VoronReaction.RUFFLE -> rufflePose(t)
        VoronReaction.WAKE -> hopPose(t, 6f, .2f) + VoronPose(
            gazeX = -5f * win(t, .4f, .85f, .08f) + 5f * win(t, .95f, 1.4f, .08f),
            tuftStretch = .8f * win(t, 0f, 1.5f, .12f),
        )
    }
}

private fun wavePose(t: Float, left: Boolean): VoronPose {
    val wing = (72f + 18f * sin(TAU * t / .28f)) * win(t, .02f, .8f, .14f)
    val tilt = 4f * win(t, .05f, .8f, .18f)
    val brow = 3f * win(t, .05f, .8f, .18f)
    return if (left) {
        VoronPose(wingLeft = wing, head = -tilt, tuftTilt = -brow)
    } else {
        VoronPose(wingRight = -wing, head = tilt, tuftTilt = brow)
    }
}

private fun petPose(t: Float, side: Float): VoronPose {
    val e = win(t, 0f, .8f, .16f)
    return VoronPose(
        scaleY = -.035f * e,
        head = (7f * side + 2f * sin(TAU * t / .36f)) * e,
        headX = 3f * side * e,
        headY = 4f * e,
        tuftStretch = -.5f * e,
        wingLeft = 8f * e,
        wingRight = -8f * e,
    )
}

private fun rufflePose(t: Float): VoronPose {
    val e = win(t, 0f, .65f, .08f)
    val wing = (46f + 14f * sin(TAU * t / .11f)) * e
    return VoronPose(
        scaleY = .03f * e,
        wingLeft = wing,
        wingRight = -wing,
        head = 5f * sin(TAU * t / .13f) * e,
        tail = 9f * sin(TAU * t / .12f) * e,
        tuftStretch = e,
        tuftTilt = 6f * sin(TAU * t / .12f) * e,
    )
}

/** The mood's resting pose with no movement, for reduced motion. */
internal fun restingPose(mood: VoronMood): VoronPose {
    val rest = RESTS[mood.ordinal]
    return VoronPose(
        wingLeft = rest.wingLeft,
        wingRight = rest.wingRight,
        head = rest.head,
        tuftStretch = rest.tuft,
        beakOpen = if (mood == VoronMood.TALKING || mood == VoronMood.GLAD) 1f else 0f,
    )
}

/** The face to show meanwhile for a reaction, or null to keep the mood's own face. */
internal fun reactionFace(reaction: VoronReaction, t: Float): VoronMood? = when (reaction) {
    VoronReaction.PET -> if (t > .05f && t < .95f) VoronMood.GLAD else null
    VoronReaction.RUFFLE -> if (t < .75f) VoronMood.ALERT else null
    VoronReaction.WAKE -> if (t < 1.7f) VoronMood.IDLE else null
    else -> null
}

/** The mouth opening used to draw the art: GLAD art on another mood keeps its beak open. */
internal fun mouthOpen(face: VoronMood, mood: VoronMood, beakOpen: Float): Float =
    if (face == VoronMood.GLAD && mood != VoronMood.GLAD) max(beakOpen, GLAD_PET_MOUTH) else beakOpen

/** Picks a reaction for a press at art position ([x], [y]). [quickTaps] counts taps close together. */
internal fun reactionFor(x: Float, y: Float, mood: VoronMood, quickTaps: Int): VoronReaction = when {
    mood == VoronMood.ASLEEP -> VoronReaction.WAKE
    quickTaps >= RUFFLE_TAPS -> VoronReaction.RUFFLE
    y < HEAD_ZONE_BOTTOM -> VoronReaction.PET
    x < WING_ZONE_LEFT -> VoronReaction.WAVE_LEFT
    x > WING_ZONE_RIGHT -> VoronReaction.WAVE_RIGHT
    else -> VoronReaction.HOP
}

private fun sideOf(x: Float): Float = ((x - 100f) / SIDE_SPAN).coerceIn(-1f, 1f)

/**
 * Plays the mood and reaction motion over time. Every change of mood or reaction starts from the
 * pose on screen at that moment, so nothing jumps when he is interrupted.
 */
internal class VoronAnimator(initial: VoronMood) {
    private var mood = initial
    private var previous = initial
    private var moodStart = -SETTLED_SECONDS
    private var reaction: VoronReaction? = null
    private var reactionStart = -SETTLED_SECONDS
    private var reactionSide = 0f
    private var aimSide = 0f
    private var aimDown = 0f
    private var lastTap = -SETTLED_SECONDS
    private var quickTaps = 0
    private var carry = VoronPose()
    private var carryStart = -SETTLED_SECONDS

    fun setMood(next: VoronMood, now: Float) {
        if (next == mood) return
        val shown = shown(now)
        previous = mood
        mood = next
        moodStart = now
        carry = shown - raw(now)
        carryStart = now
    }

    fun react(next: VoronReaction, side: Float, now: Float) {
        val shown = shown(now)
        reaction = next
        reactionStart = now
        reactionSide = side
        carry = shown - raw(now)
        carryStart = now
    }

    /** Counts the tap, chooses its reaction and starts it. Returns the reaction. */
    fun tap(x: Float, y: Float, now: Float): VoronReaction {
        quickTaps = if (now - lastTap <= QUICK_TAP_SECONDS) quickTaps + 1 else 1
        lastTap = now
        val next = reactionFor(x, y, mood, quickTaps)
        if (next == VoronReaction.RUFFLE) quickTaps = 0
        react(next, sideOf(x), now)
        return next
    }

    /** Where a finger is held, for the pupils to look toward while pressed. */
    fun aim(x: Float, y: Float) {
        aimSide = sideOf(x)
        aimDown = ((y - AIM_EYE_LEVEL) / AIM_SPAN).coerceIn(-1f, 1f)
    }

    /** The pose at [now]. [press] is how far the finger is down, 0 to 1. */
    fun pose(now: Float, press: Float): VoronPose {
        val total = if (press == 0f) {
            shown(now)
        } else {
            shown(now) + VoronPose(
                scaleX = .7f * PRESS_SQUASH * press,
                scaleY = -PRESS_SQUASH * press,
                gazeX = PRESS_GAZE_X * aimSide * press,
                gazeY = PRESS_GAZE_Y * aimDown * press,
            )
        }
        return VoronPose(
            scaleX = total.scaleX,
            scaleY = total.scaleY,
            lift = total.lift,
            wingLeft = total.wingLeft,
            wingRight = total.wingRight,
            head = total.head,
            headX = total.headX,
            headY = total.headY,
            tuftStretch = total.tuftStretch,
            tuftTilt = total.tuftTilt,
            tail = total.tail,
            gazeX = total.gazeX,
            gazeY = total.gazeY,
            blink = total.blink.coerceIn(0f, 1f),
            beakOpen = total.beakOpen.coerceIn(0f, 1f),
        )
    }

    /** The face to draw at [now]. */
    fun face(now: Float): VoronMood {
        val current = reaction
        if (current != null) {
            val age = now - reactionStart
            if (age >= 0f) reactionFace(current, age)?.let { return it }
        }
        return if (now - moodStart < SWAP_SECONDS) previous else mood
    }

    private fun raw(now: Float): VoronPose {
        val base = moodPose(mood, previous, now - moodStart)
        val current = reaction ?: return base
        return base + reactionPose(current, now - reactionStart, reactionSide)
    }

    private fun shown(now: Float): VoronPose {
        val fade = 1f - smooth((now - carryStart) / CARRY_SECONDS)
        return raw(now) + carry * fade
    }
}
