package com.example

import com.example.model.UltrasonicState
import com.example.ui.components.ultrasonic.UltrasonicProximityMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UltrasonicProximityMathTest {

    @Test
    fun arcLevels_mapsDangerCautionAndSafeThresholds() {
        assertEquals(0, UltrasonicProximityMath.arcLevels(10, enabled = false))
        assertEquals(0, UltrasonicProximityMath.arcLevels(null, enabled = true))
        assertEquals(3, UltrasonicProximityMath.arcLevels(15, enabled = true))
        assertEquals(2, UltrasonicProximityMath.arcLevels(35, enabled = true))
        assertEquals(1, UltrasonicProximityMath.arcLevels(120, enabled = true))
    }

    @Test
    fun hasCloseObstacle_triggersOnlyWhenEnabledAndBelowDangerThreshold() {
        assertTrue(UltrasonicProximityMath.hasCloseObstacle(UltrasonicState(frontLeftCm = 12, frontRightCm = 90, sensorsEnabled = true)))
        assertTrue(UltrasonicProximityMath.hasCloseObstacle(UltrasonicState(frontLeftCm = 80, frontRightCm = 18, sensorsEnabled = true)))
        assertFalse(UltrasonicProximityMath.hasCloseObstacle(UltrasonicState(frontLeftCm = 12, frontRightCm = 12, sensorsEnabled = false)))
        assertFalse(UltrasonicProximityMath.hasCloseObstacle(UltrasonicState(frontLeftCm = 45, frontRightCm = 60, sensorsEnabled = true)))
    }

    @Test
    fun formatDistance_displaysOffPlaceholderOrCentimeters() {
        assertEquals("OFF", UltrasonicProximityMath.formatDistance(20, enabled = false))
        assertEquals("— cm", UltrasonicProximityMath.formatDistance(null, enabled = true))
        assertEquals("28 cm", UltrasonicProximityMath.formatDistance(28, enabled = true))
    }
}
