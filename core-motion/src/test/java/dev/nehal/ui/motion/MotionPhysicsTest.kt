package dev.nehal.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPhysicsTest {

    @Test
    fun snapWaveEasingBoundariesAndMonotonicity() {
        assertEquals(0f, NehalEasings.SnapWave.transform(0f), 0.0001f)
        assertEquals(0.16f, NehalEasings.SnapWave.transform(0.25f), 0.001f)
        assertEquals(1f, NehalEasings.SnapWave.transform(1f), 0.0001f)

        var previous = 0f
        for (step in 1..100) {
            val current = NehalEasings.SnapWave.transform(step / 100f)
            assertTrue("SnapWave must be monotonic at step $step", current >= previous)
            previous = current
        }
    }

    @Test
    fun rubberBandPassesThroughInsideLimitAndDampsBeyond() {
        assertEquals(20f, TactilePhysics.rubberBand(20f, limit = 50f), 0.0001f)
        assertEquals(-50f, TactilePhysics.rubberBand(-50f, limit = 50f), 0.0001f)

        val stretched = TactilePhysics.rubberBand(150f, limit = 50f)
        assertTrue(stretched > 50f)
        assertTrue(stretched < 100f)

        val negativeStretched = TactilePhysics.rubberBand(-150f, limit = 50f)
        assertEquals(-stretched, negativeStretched, 0.0001f)
    }

    @Test
    fun flingToggleTargetHonorsVelocityOverMidpoint() {
        assertTrue(TactilePhysics.resolveFlingToggleTarget(progress = 0.2f, velocityPxPerSec = 900f))
        assertFalse(TactilePhysics.resolveFlingToggleTarget(progress = 0.85f, velocityPxPerSec = -900f))
        assertTrue(TactilePhysics.resolveFlingToggleTarget(progress = 0.6f, velocityPxPerSec = 0f))
        assertFalse(TactilePhysics.resolveFlingToggleTarget(progress = 0.4f, velocityPxPerSec = 0f))
    }

    @Test
    fun segmentIndexClampsAndProjectsVelocity() {
        assertEquals(0, TactilePhysics.resolveSegmentIndex(-0.5f, -2000f, itemCount = 4))
        assertEquals(3, TactilePhysics.resolveSegmentIndex(1.5f, 2000f, itemCount = 4))
        assertEquals(2, TactilePhysics.resolveSegmentIndex(0.35f, 3000f, itemCount = 4))
    }

    @Test
    fun stretchFactorIsBounded() {
        assertEquals(0f, TactilePhysics.computeStretchFactor(0f, maxStretch = 0.24f), 0.0001f)
        assertEquals(0.24f, TactilePhysics.computeStretchFactor(10000f, maxStretch = 0.24f), 0.0001f)
    }

    @Test
    fun reducedMotionStateTweenCollapsesToZeroDuration() {
        val tokens = MotionTokens.fromPersonality(MotionPersonality.Playful)
        assertEquals(0, tokens.stateTween<Float>(reducedMotion = true).durationMillis)
        assertEquals(320, tokens.stateTween<Float>(reducedMotion = false).durationMillis)
    }
}
