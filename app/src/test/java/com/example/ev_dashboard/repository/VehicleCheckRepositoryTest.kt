package com.example.ev_dashboard.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VehicleCheckRepositoryTest {

    private lateinit var repository: VehicleCheckRepository

    @Before
    fun setUp() {
        repository = VehicleCheckRepository()
    }

    @Test
    fun defaultIsDoorsLocked_isTrue() {
        assertTrue(repository.isDoorsLocked.value)
    }

    @Test
    fun evaluateDoorsLocked_anyDoorOpen_returnsFalseEvenIfLocked() {
        assertFalse(repository.evaluateDoorsLocked(anyDoorOpen = true, doorLocks = listOf(true, true)))
        assertFalse(repository.evaluateDoorsLocked(anyDoorOpen = true, doorLocks = emptyList()))
    }

    @Test
    fun evaluateDoorsLocked_allDoorsClosedAndLocked_returnsTrue() {
        assertTrue(repository.evaluateDoorsLocked(anyDoorOpen = false, doorLocks = listOf(true, true, true, true)))
        assertTrue(repository.evaluateDoorsLocked(anyDoorOpen = false, doorLocks = emptyList()))
    }

    @Test
    fun evaluateDoorsLocked_anyDoorUnlocked_returnsFalse() {
        assertFalse(repository.evaluateDoorsLocked(anyDoorOpen = false, doorLocks = listOf(true, false, true, true)))
    }
}
