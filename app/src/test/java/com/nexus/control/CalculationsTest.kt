package com.nexus.control

import com.nexus.control.system.Calculations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculationsTest {
    @Test
    fun brightnessRoundTripsAtTheEnds() {
        for (max in listOf(255, 2047, 4095)) {
            assertEquals(1, Calculations.fractionToBrightness(0f, 1, max))
            assertEquals(max, Calculations.fractionToBrightness(1f, 1, max))
            assertEquals(1f, Calculations.brightnessToFraction(max, 1, max), 0.001f)
        }
    }

    @Test
    fun brightnessRoundTripsInTheMiddle() {
        val raw = Calculations.fractionToBrightness(0.5f, 1, 4095)
        assertEquals(0.5f, Calculations.brightnessToFraction(raw, 1, 4095), 0.001f)
    }

    @Test
    fun unknownBatteryLevelIsNull() {
        assertNull(Calculations.batteryPercent(-1, 100))
        assertNull(Calculations.batteryPercent(50, 0))
        assertEquals(76, Calculations.batteryPercent(76, 100))
    }

    @Test
    fun volumeRespectsStreamMinimum() {
        assertEquals(1, Calculations.fractionToVolume(0f, 1, 15))
        assertEquals(15, Calculations.fractionToVolume(2f, 1, 15))
        assertEquals(0f, Calculations.volumeFraction(1, 1, 15), 0.001f)
        assertEquals(0f, Calculations.volumeFraction(0, 0, 0), 0.001f)
    }
}
