package com.example

import com.example.model.CommandMap
import com.example.model.DriveDirection
import com.example.viewmodel.DriveAxisController
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveAxisControllerTest {

    @Test
    fun scaleAxis_respectsLimitsAndBounds() {
        assertEquals(0.5f, DriveAxisController.scaleAxis(1f, 50), 0.001f)
        assertEquals(-0.6f, DriveAxisController.scaleAxis(-1f, 60), 0.001f)
        // Clamps below minimum (10%) and above maximum (100%)
        assertEquals(0.1f, DriveAxisController.scaleAxis(1f, 0), 0.001f)
        assertEquals(1.0f, DriveAxisController.scaleAxis(2.5f, 150), 0.001f)
    }

    @Test
    fun resolveDirection_mapsAllEightDirectionsAndStopDeadzone() {
        assertEquals(DriveDirection.STOP, DriveAxisController.resolveDirection(0.1f, -0.2f))
        assertEquals(DriveDirection.FORWARD, DriveAxisController.resolveDirection(0f, 0.8f))
        assertEquals(DriveDirection.BACKWARD, DriveAxisController.resolveDirection(0f, -0.8f))
        assertEquals(DriveDirection.LEFT, DriveAxisController.resolveDirection(-0.8f, 0f))
        assertEquals(DriveDirection.RIGHT, DriveAxisController.resolveDirection(0.8f, 0f))
        assertEquals(DriveDirection.FORWARD_LEFT, DriveAxisController.resolveDirection(-0.7f, 0.7f))
        assertEquals(DriveDirection.FORWARD_RIGHT, DriveAxisController.resolveDirection(0.7f, 0.7f))
        assertEquals(DriveDirection.BACKWARD_LEFT, DriveAxisController.resolveDirection(-0.7f, -0.7f))
        assertEquals(DriveDirection.BACKWARD_RIGHT, DriveAxisController.resolveDirection(0.7f, -0.7f))
    }

    @Test
    fun sanitizeCommandMap_stripsControlCharsAndPreservesTokens() {
        val dirty = CommandMap(
            forward = "F\r\n",
            stop = "S\u0000\u001B",
            hornOn = "V\t!",
            ultrasonicOn = "U_ON\nDROP"
        )
        val clean = DriveAxisController.sanitizeCommandMap(dirty)
        assertEquals("F", clean.forward)
        assertEquals("S", clean.stop)
        assertEquals("V!", clean.hornOn)
        assertEquals("U_ONDROP", clean.ultrasonicOn)
    }
}
