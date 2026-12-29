package app.legenda.core.design

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoronMotionTest {

    private val moods = VoronMood.entries
    private val reactions = VoronReaction.entries
    private val sides = listOf(-1f, 0f, 1f)

    @Test
    fun all_poses_are_finite_for_every_mood_pair_and_reaction_over_twelve_seconds() {
        var t = 0f
        while (t <= 12f) {
            for (mood in moods) {
                for (previous in moods) {
                    assertFinite(moodPose(mood, previous, t), "$mood from $previous at $t")
                }
            }
            for (reaction in reactions) {
                for (side in sides) {
                    assertFinite(reactionPose(reaction, t, side), "$reaction at $t side $side")
                }
            }
            t += 1f / 60f
        }
    }

    @Test
    fun every_reaction_is_at_rest_at_its_start_and_its_end() {
        for (reaction in reactions) {
            for (side in sides) {
                assertNear(VoronPose(), reactionPose(reaction, 0f, side), 1e-6f, "$reaction at 0")
                assertNear(VoronPose(), reactionPose(reaction, reaction.seconds, side), 1e-6f, "$reaction at end")
                assertNear(
                    VoronPose(),
                    reactionPose(reaction, reaction.seconds - .001f, side),
                    .05f,
                    "$reaction just before its end",
                )
            }
        }
    }

    @Test
    fun a_mood_change_does_not_jump_the_pose() {
        for (from in moods) {
            for (to in moods) {
                if (from == to) continue
                val settled = VoronAnimator(from)
                assertInterruptIsSmooth("$from to $to", settled, 2f) { settled.setMood(to, 2f) }

                val moving = VoronAnimator(from)
                moving.setMood(to, 1f)
                assertInterruptIsSmooth("$from to $to, interrupted", moving, 1.03f) {
                    moving.setMood(from, 1.03f)
                }
            }
        }
    }

    @Test
    fun a_reaction_in_the_middle_of_another_does_not_jump_the_pose() {
        for (first in reactions) {
            for (second in reactions) {
                val animator = VoronAnimator(VoronMood.TALKING)
                animator.react(first, -1f, 1f)
                assertInterruptIsSmooth("$first then $second", animator, 1.3f) {
                    animator.react(second, 1f, 1.3f)
                }
            }
        }
    }

    @Test
    fun a_mood_change_during_a_reaction_does_not_jump_the_pose() {
        for (mood in moods) {
            for (reaction in reactions) {
                val animator = VoronAnimator(mood)
                animator.react(reaction, .5f, 2f)
                assertInterruptIsSmooth("$mood during $reaction", animator, 2.4f) {
                    animator.setMood(VoronMood.ALERT, 2.4f)
                }
            }
        }
    }

    @Test
    fun press_zones_pick_the_reaction() {
        assertEquals(VoronReaction.WAKE, reactionFor(100f, 150f, VoronMood.ASLEEP, 1))
        assertEquals(VoronReaction.WAKE, reactionFor(10f, 10f, VoronMood.ASLEEP, 4))
        assertEquals(VoronReaction.RUFFLE, reactionFor(100f, 150f, VoronMood.IDLE, 4))
        assertEquals(VoronReaction.PET, reactionFor(100f, 100f, VoronMood.IDLE, 1))
        assertEquals(VoronReaction.PET, reactionFor(20f, 100f, VoronMood.IDLE, 1))
        assertEquals(VoronReaction.WAVE_LEFT, reactionFor(40f, 160f, VoronMood.IDLE, 1))
        assertEquals(VoronReaction.WAVE_RIGHT, reactionFor(160f, 160f, VoronMood.IDLE, 1))
        assertEquals(VoronReaction.HOP, reactionFor(100f, 180f, VoronMood.IDLE, 1))
    }

    @Test
    fun three_quick_taps_do_not_ruffle_but_four_do() {
        assertTrue(VoronReaction.RUFFLE != reactionFor(100f, 180f, VoronMood.IDLE, 3))
        val animator = VoronAnimator(VoronMood.IDLE)
        val results = listOf(0f, .3f, .6f, .9f).map { animator.tap(100f, 180f, it) }
        assertEquals(listOf(VoronReaction.HOP, VoronReaction.HOP, VoronReaction.HOP, VoronReaction.RUFFLE), results)
    }

    @Test
    fun slow_taps_never_ruffle() {
        val animator = VoronAnimator(VoronMood.IDLE)
        for (index in 0 until 10) {
            val reaction = animator.tap(100f, 180f, index.toFloat())
            assertTrue("tap $index", reaction != VoronReaction.RUFFLE)
        }
    }

    @Test
    fun waking_shows_idle_then_goes_back_to_asleep() {
        val animator = VoronAnimator(VoronMood.ASLEEP)
        val reaction = animator.tap(100f, 180f, 10f)
        assertEquals(VoronReaction.WAKE, reaction)
        assertEquals(VoronMood.IDLE, animator.face(10f))
        assertEquals(VoronMood.IDLE, animator.face(11.5f))
        assertEquals(VoronMood.ASLEEP, animator.face(11.8f))
    }

    @Test
    fun raised_wings_always_turn_outward() {
        for (mood in moods) {
            for (previous in moods) {
                var t = 0f
                while (t <= 12f) {
                    assertOutward(moodPose(mood, previous, t), "$mood from $previous at $t")
                    for (reaction in reactions) {
                        for (side in sides) {
                            val combined = moodPose(mood, previous, t) + reactionPose(reaction, t, side)
                            assertOutward(combined, "$mood from $previous with $reaction at $t")
                        }
                    }
                    t += 1f / 30f
                }
            }
        }
    }

    @Test
    fun glad_keeps_an_open_beak_once_settled() {
        for (from in moods) {
            val animator = VoronAnimator(from)
            animator.setMood(VoronMood.GLAD, 1f)
            var now = 1.16f
            while (now <= 12f) {
                val pose = animator.pose(now, 0f)
                assertEquals(VoronMood.GLAD, animator.face(now))
                assertTrue("beak $from at $now is ${pose.beakOpen}", pose.beakOpen >= .8f)
                now += 1f / 30f
            }
        }
    }

    @Test
    fun glad_face_from_a_press_keeps_its_mouth_open() {
        for (mood in moods) {
            val animator = VoronAnimator(mood)
            animator.react(VoronReaction.PET, 0f, 1f)
            var now = 1.16f
            while (now <= 1.9f) {
                if (animator.face(now) == VoronMood.GLAD) {
                    val floor = if (mood == VoronMood.GLAD) .8f else .95f
                    val open = mouthOpen(VoronMood.GLAD, mood, animator.pose(now, 0f).beakOpen)
                    assertTrue("mouth on $mood at $now is $open", open >= floor)
                }
                now += 1f / 30f
            }
        }
    }

    /** The pose on screen just before a change must equal the pose at the instant of the change. */
    private fun assertInterruptIsSmooth(label: String, animator: VoronAnimator, now: Float, change: () -> Unit) {
        val before = animator.pose(now, 0f)
        change()
        val after = animator.pose(now, 0f)
        assertNear(before, after, 1e-4f, label)
    }

    private fun fields(pose: VoronPose): FloatArray = floatArrayOf(
        pose.scaleX,
        pose.scaleY,
        pose.lift,
        pose.wingLeft,
        pose.wingRight,
        pose.head,
        pose.headX,
        pose.headY,
        pose.tuftStretch,
        pose.tuftTilt,
        pose.tail,
        pose.gazeX,
        pose.gazeY,
        pose.blink,
        pose.beakOpen,
    )

    private fun assertFinite(pose: VoronPose, label: String) {
        for (value in fields(pose)) {
            assertTrue("$label is not finite: $value", value.isFinite())
        }
    }

    private fun assertNear(expected: VoronPose, actual: VoronPose, tolerance: Float, label: String) {
        val want = fields(expected)
        val got = fields(actual)
        for (index in want.indices) {
            assertTrue("$label field $index: ${want[index]} vs ${got[index]}", abs(want[index] - got[index]) <= tolerance)
        }
    }

    private fun assertOutward(pose: VoronPose, label: String) {
        assertTrue("$label left wing ${pose.wingLeft}", pose.wingLeft >= -10f)
        assertTrue("$label right wing ${pose.wingRight}", pose.wingRight <= 10f)
    }
}
