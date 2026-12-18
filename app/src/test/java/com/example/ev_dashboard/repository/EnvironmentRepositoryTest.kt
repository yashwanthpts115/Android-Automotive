package com.example.ev_dashboard.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class EnvironmentRepositoryTest {

    private lateinit var repository: EnvironmentRepository

    @Before
    fun setUp() {
        repository = EnvironmentRepository()
    }

    @Test
    fun defaultOutsideTemperature_isNull() {
        assertNull(repository.outsideTemperatureCelsius.value)
    }

    @Test
    fun formatTemperatureText_validTemperatures_roundsToCelsius() {
        assertEquals("24°C", repository.formatTemperatureText(23.6f))
        assertEquals("0°C", repository.formatTemperatureText(0.2f))
        assertEquals("-5°C", repository.formatTemperatureText(-4.7f))
    }

    @Test
    fun formatTemperatureText_nullOrOutOfRange_returnsUnavailable() {
        assertEquals("--°C", repository.formatTemperatureText(null))
        assertEquals("--°C", repository.formatTemperatureText(Float.NaN))
        assertEquals("--°C", repository.formatTemperatureText(-150f))
        assertEquals("--°C", repository.formatTemperatureText(150f))
    }
}
