package com.example.ev_dashboard.repository

import com.example.ev_dashboard.viewmodel.DriveMode
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GearRepositoryTest {

    private lateinit var repository: GearRepository

    @Before
    fun setUp() {
        repository = GearRepository()
    }

    @Test
    fun mapRawToDriveMode_correctlyMapsVhalGearValues() {
        // VehicleGear.GEAR_PARK = 4
        assertEquals(DriveMode.PARK, repository.mapRawToDriveMode(4))

        // VehicleGear.GEAR_REVERSE = 2
        assertEquals(DriveMode.REVERSE, repository.mapRawToDriveMode(2))

        // VehicleGear.GEAR_NEUTRAL = 1
        assertEquals(DriveMode.NEUTRAL, repository.mapRawToDriveMode(1))

        // VehicleGear.GEAR_DRIVE = 8, GEAR_FIRST = 16, GEAR_SECOND = 32...
        assertEquals(DriveMode.DRIVE, repository.mapRawToDriveMode(8))
        assertEquals(DriveMode.DRIVE, repository.mapRawToDriveMode(16))
        assertEquals(DriveMode.DRIVE, repository.mapRawToDriveMode(32))
    }

    @Test
    fun mapDriveModeToRaw_correctlyMapsDriveModeEnumsToVhalIntegers() {
        assertEquals(4, repository.mapDriveModeToRaw(DriveMode.PARK))
        assertEquals(2, repository.mapDriveModeToRaw(DriveMode.REVERSE))
        assertEquals(1, repository.mapDriveModeToRaw(DriveMode.NEUTRAL))
        assertEquals(8, repository.mapDriveModeToRaw(DriveMode.DRIVE))
    }

    @Test
    fun defaultGear_isDrive() {
        assertEquals(DriveMode.DRIVE, repository.currentGear.value)
    }
}
