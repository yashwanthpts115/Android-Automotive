package com.example.ev_dashboard.repository

import android.car.VehicleAreaType
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import com.example.ev_dashboard.viewmodel.DriveMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GearRepository {

    private val _currentGear = MutableStateFlow(DriveMode.DRIVE)
    val currentGear: StateFlow<DriveMode> = _currentGear.asStateFlow()

    private var carPropertyManager: CarPropertyManager? = null

    private val gearCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            val rawVal = (event.value as? Int) ?: return
            val newMode = mapRawToDriveMode(rawVal)

            when (event.propertyId) {
                VehiclePropertyIds.CURRENT_GEAR -> {
                    Log.d(TAG, "VHAL Event - CURRENT_GEAR changed to: ${newMode.label} (raw: $rawVal)")
                    _currentGear.value = newMode
                }
                VehiclePropertyIds.GEAR_SELECTION -> {
                    Log.d(TAG, "VHAL Event - GEAR_SELECTION changed to: ${newMode.label} (raw: $rawVal)")
                    _currentGear.value = newMode
                }
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            Log.e(TAG, "VHAL error event for property: 0x${Integer.toHexString(propertyId)}")
        }
    }

    fun register(manager: CarPropertyManager) {
        this.carPropertyManager = manager
        try {
            if (manager.isPropertyAvailable(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                val rawVal = manager.getIntProperty(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                _currentGear.value = mapRawToDriveMode(rawVal)
                Log.d(TAG, "Initial VHAL CURRENT_GEAR: ${_currentGear.value.label} (raw: $rawVal)")
            } else if (manager.isPropertyAvailable(VehiclePropertyIds.GEAR_SELECTION, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                val rawVal = manager.getIntProperty(VehiclePropertyIds.GEAR_SELECTION, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                _currentGear.value = mapRawToDriveMode(rawVal)
                Log.d(TAG, "Initial VHAL GEAR_SELECTION: ${_currentGear.value.label} (raw: $rawVal)")
            }

            try {
                manager.registerCallback(
                    gearCallback,
                    VehiclePropertyIds.CURRENT_GEAR,
                    CarPropertyManager.SENSOR_RATE_ONCHANGE
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register CURRENT_GEAR callback: ${e.message}")
            }

            try {
                manager.registerCallback(
                    gearCallback,
                    VehiclePropertyIds.GEAR_SELECTION,
                    CarPropertyManager.SENSOR_RATE_ONCHANGE
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register GEAR_SELECTION callback: ${e.message}")
            }

            Log.d(TAG, "Gear property event callbacks registered successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Error registering gear callbacks: ${e.message}", e)
        }
    }

    fun unregister() {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                manager.unregisterCallback(gearCallback)
                Log.d(TAG, "Gear property callbacks unregistered.")
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering gear callbacks: ${e.message}", e)
            }
        }
        carPropertyManager = null
    }

    fun getGear(): DriveMode {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                if (manager.isPropertyAvailable(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                    val rawVal = manager.getIntProperty(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                    val gear = mapRawToDriveMode(rawVal)
                    _currentGear.value = gear
                    Log.d(TAG, "getGear() retrieved VHAL CURRENT_GEAR: ${gear.label}")
                    return gear
                } else if (manager.isPropertyAvailable(VehiclePropertyIds.GEAR_SELECTION, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                    val rawVal = manager.getIntProperty(VehiclePropertyIds.GEAR_SELECTION, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                    val gear = mapRawToDriveMode(rawVal)
                    _currentGear.value = gear
                    Log.d(TAG, "getGear() retrieved VHAL GEAR_SELECTION: ${gear.label}")
                    return gear
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in getGear(): ${e.message}", e)
            }
        }
        return _currentGear.value
    }

    fun setGear(targetMode: DriveMode) {
        val manager = carPropertyManager
        val rawCode = mapDriveModeToRaw(targetMode)

        if (manager == null) {
            Log.w(TAG, "CarPropertyManager not connected. Cannot write gear selection ($targetMode). State unchanged.")
            return
        }

        try {
            val config = manager.getCarPropertyConfig(VehiclePropertyIds.GEAR_SELECTION)
            val isWritable = config != null && (
                config.access == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_WRITE ||
                config.access == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE
            )

            if (!isWritable) {
                Log.w(TAG, "GEAR_SELECTION VHAL property is READ_ONLY (access code: ${config?.access}). Gear shift requests require OEM system integration.")
                return
            }

            Log.d(TAG, "Writing GEAR_SELECTION -> ${targetMode.label} (raw: $rawCode)")
            manager.setProperty(
                Int::class.java,
                VehiclePropertyIds.GEAR_SELECTION,
                VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL,
                rawCode
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException on setProperty: CONTROL_CAR_POWERTRAIN permission required by vehicle hardware. State unchanged.")
        } catch (e: Exception) {
            Log.e(TAG, "VHAL setProperty failed: ${e.message}. State unchanged.", e)
        }
    }

    fun mapRawToDriveMode(rawVal: Int): DriveMode {
        return when (rawVal) {
            4 -> DriveMode.PARK
            2 -> DriveMode.REVERSE
            1 -> DriveMode.NEUTRAL
            8, 16, 32, 64, 128 -> DriveMode.DRIVE
            else -> DriveMode.DRIVE
        }
    }

    fun mapDriveModeToRaw(mode: DriveMode): Int {
        return when (mode) {
            DriveMode.PARK -> 4
            DriveMode.REVERSE -> 2
            DriveMode.NEUTRAL -> 1
            DriveMode.DRIVE -> 8
        }
    }

    companion object {
        private const val TAG = "GearRepository"
    }
}
