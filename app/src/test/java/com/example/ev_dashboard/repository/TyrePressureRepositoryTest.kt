package com.example.ev_dashboard.repository

import android.car.VehicleUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TyrePressureRepositoryTest {

    private lateinit var repository: TyrePressureRepository

    @Before
    fun setUp() {
        repository = TyrePressureRepository()
    }

    @Test
    fun defaultWheelPressures_areUnavailablePlaceholder() {
        assertEquals("--", repository.frontLeft.value.pressure)
        assertEquals("--", repository.frontRight.value.pressure)
        assertEquals("--", repository.rearLeft.value.pressure)
        assertEquals("--", repository.rearRight.value.pressure)
        assertFalse(repository.frontLeft.value.isCriticalLow)
    }

    @Test
    fun formatPressureText_defaultUnit_convertsValidKpaToPsi() {
        // 241.3 kPa * 0.145038 = 34.997 -> 35 PSI
        assertEquals("35 PSI", repository.formatPressureText(241.3f))
    }

    @Test
    fun formatPressureText_supportsPsiKpaAndBar() {
        assertEquals("35 PSI", repository.formatPressureText(241.3f, VehicleUnit.PSI))
        assertEquals("241 kPa", repository.formatPressureText(241.3f, VehicleUnit.KILOPASCAL))
        assertEquals("2.4 bar", repository.formatPressureText(241.3f, VehicleUnit.BAR))
    }

    @Test
    fun formatPressureText_negativeOrNaN_returnsUnavailable() {
        assertEquals("--", repository.formatPressureText(-10f, VehicleUnit.PSI))
        assertEquals("--", repository.formatPressureText(Float.NaN, VehicleUnit.KILOPASCAL))
    }

    @Test
    fun isCriticallyLowPressure_evaluatesThresholdCorrectly() {
        assertTrue(repository.isCriticallyLowPressure(137.0f, 137.0f))
        assertTrue(repository.isCriticallyLowPressure(120.0f, 137.0f))
        assertFalse(repository.isCriticallyLowPressure(241.0f, 137.0f))
        assertFalse(repository.isCriticallyLowPressure(241.0f, null))
        assertFalse(repository.isCriticallyLowPressure(-1.0f, 137.0f))
        assertFalse(repository.isCriticallyLowPressure(Float.NaN, 137.0f))
    }

    @Test
    fun unregisterBeforeRegister_isSafeAndPreservesDefaultState() {
        repository.unregister()

        assertEquals("--", repository.frontLeft.value.pressure)
        assertFalse(repository.frontLeft.value.isCriticalLow)
    }
}
