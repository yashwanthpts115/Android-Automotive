package com.example.ev_dashboard.repository

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SpeedRepositoryTest {

    private lateinit var repository: SpeedRepository

    @Before
    fun setUp() {
        repository = SpeedRepository()
    }

    @Test
    fun convertMsToKmh_zero_returnsZero() {
        assertEquals(0, repository.convertMsToKmh(0.0f))
    }

    @Test
    fun convertMsToKmh_exactConversion() {
        // 10 m/s * 3.6 = 36 km/h
        assertEquals(36, repository.convertMsToKmh(10.0f))

        // 25 m/s * 3.6 = 90 km/h
        assertEquals(90, repository.convertMsToKmh(25.0f))
    }

    @Test
    fun convertMsToKmh_roundsToNearestInteger() {
        // 18.8889 m/s * 3.6 = 68.00004 -> 68 km/h
        assertEquals(68, repository.convertMsToKmh(18.8889f))

        // 1.2 m/s * 3.6 = 4.32 -> 4 km/h
        assertEquals(4, repository.convertMsToKmh(1.2f))

        // 1.5 m/s * 3.6 = 5.4 -> 5 km/h
        assertEquals(5, repository.convertMsToKmh(1.5f))
    }

    @Test
    fun convertMsToKmh_negativeOrNaN_returnsZero() {
        assertEquals(0, repository.convertMsToKmh(-5.0f))
        assertEquals(0, repository.convertMsToKmh(Float.NaN))
    }

    @Test
    fun defaultSpeedKmh_isZero() {
        assertEquals(0, repository.currentSpeedKmh.value)
    }
}
