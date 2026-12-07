package com.example.ev_dashboard.repository

import android.car.Car
import android.car.VehicleAreaType
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.example.ev_dashboard.viewmodel.DriveMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository responsible for connecting to AAOS Car Service and managing vehicle gear properties.
 */
class CarRepository(private val context: Context) {

    private var carInstance: Car? = null
    private var carPropertyManager: CarPropertyManager? = null

    private val _currentGear = MutableStateFlow(DriveMode.DRIVE)
    val currentGear: StateFlow<DriveMode> = _currentGear.asStateFlow()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d(TAG, "AAOS CarService connected asynchronously.")
            carInstance?.let { initializeCarPropertyManager(it) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.w(TAG, "AAOS CarService disconnected.")
            carPropertyManager = null
        }
    }

    init {
        connectToCarService()
    }

    private fun connectToCarService() {
        try {
            Log.d(TAG, "Attempting synchronous Car.createCar(context)...")
            val car = Car.createCar(context)
            if (car != null) {
                this.carInstance = car
                Log.d(TAG, "Synchronous Car object created successfully.")
                initializeCarPropertyManager(car)
            } else {
                Log.w(TAG, "Synchronous createCar returned null. Binding asynchronously...")
                carInstance = Car.createCar(context, serviceConnection)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating Car instance: ${e.message}", e)
        }
    }

    private fun initializeCarPropertyManager(car: Car) {
        try {
            val manager = car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager
            if (manager == null) {
                Log.e(TAG, "CarPropertyManager service unavailable.")
                return
            }
            this.carPropertyManager = manager

            // Read initial gear selection or current gear from VHAL
            if (manager.isPropertyAvailable(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                val rawVal = manager.getIntProperty(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                _currentGear.value = mapRawToDriveMode(rawVal)
                Log.d(TAG, "Initial VHAL CURRENT_GEAR: ${_currentGear.value.label} (raw: $rawVal)")
            } else if (manager.isPropertyAvailable(VehiclePropertyIds.GEAR_SELECTION, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                val rawVal = manager.getIntProperty(VehiclePropertyIds.GEAR_SELECTION, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                _currentGear.value = mapRawToDriveMode(rawVal)
                Log.d(TAG, "Initial VHAL GEAR_SELECTION: ${_currentGear.value.label} (raw: $rawVal)")
            }

            // Shared callback handling both CURRENT_GEAR (Extended Control) & GEAR_SELECTION
            val gearCallback = object : CarPropertyManager.CarPropertyEventCallback {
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

            // Register callbacks for BOTH CURRENT_GEAR and GEAR_SELECTION
            manager.registerCallback(
                gearCallback,
                VehiclePropertyIds.CURRENT_GEAR,
                CarPropertyManager.SENSOR_RATE_ONCHANGE
            )
            manager.registerCallback(
                gearCallback,
                VehiclePropertyIds.GEAR_SELECTION,
                CarPropertyManager.SENSOR_RATE_ONCHANGE
            )
            Log.d(TAG, "CarPropertyEventCallbacks registered successfully for gear properties.")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing CarPropertyManager: ${e.message}", e)
        }
    }

    /**
     * Explicitly queries CarPropertyManager VHAL for the current GEAR_SELECTION,
     * updates internal state, and returns the current DriveMode.
     */
    fun getGear(): DriveMode {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                if (manager.isPropertyAvailable(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                    val rawVal = manager.getIntProperty(VehiclePropertyIds.CURRENT_GEAR, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                    val gear = mapRawToDriveMode(rawVal)
                    _currentGear.value = gear
                    Log.d(TAG, "getGear() retrieved VHAL value: ${gear.label}")
                    return gear
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in getGear(): ${e.message}", e)
            }
        }
        return _currentGear.value
    }

    /**
     * Sets target gear via CarPropertyManager.setProperty(...) if supported,
     * otherwise updates internal reactive state for UI responsiveness.
     */
    fun setGear(targetMode: DriveMode) {
        val manager = carPropertyManager
        val rawCode = mapDriveModeToRaw(targetMode)

        if (manager != null) {
            try {
                Log.d(TAG, "Calling setProperty for GEAR_SELECTION -> ${targetMode.label} (code: $rawCode)")
                manager.setProperty(
                    Int::class.java,
                    VehiclePropertyIds.GEAR_SELECTION,
                    VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL,
                    rawCode
                )
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException on setProperty (requires CONTROL_CAR_POWERTRAIN permission). Updating local state.")
                _currentGear.value = targetMode
            } catch (e: Exception) {
                Log.e(TAG, "Error on setProperty: ${e.message}. Updating local state.", e)
                _currentGear.value = targetMode
            }
        } else {
            Log.d(TAG, "CarPropertyManager not connected yet. Updating local gear state to: ${targetMode.label}")
            _currentGear.value = targetMode
        }
    }

    fun disconnect() {
        try {
            carInstance?.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting Car: ${e.message}", e)
        } finally {
            carInstance = null
            carPropertyManager = null
        }
    }

    private fun mapRawToDriveMode(rawVal: Int): DriveMode {
        return when (rawVal) {
            4 -> DriveMode.PARK          // VehicleGear.GEAR_PARK = 4
            2 -> DriveMode.REVERSE       // VehicleGear.GEAR_REVERSE = 2
            1 -> DriveMode.NEUTRAL       // VehicleGear.GEAR_NEUTRAL = 1
            8, 16, 32, 64, 128 -> DriveMode.DRIVE // VehicleGear.GEAR_DRIVE = 8, GEAR_FIRST = 16...
            else -> DriveMode.DRIVE
        }
    }

    private fun mapDriveModeToRaw(mode: DriveMode): Int {
        return when (mode) {
            DriveMode.PARK -> 4          // VehicleGear.GEAR_PARK = 4
            DriveMode.REVERSE -> 2       // VehicleGear.GEAR_REVERSE = 2
            DriveMode.NEUTRAL -> 1       // VehicleGear.GEAR_NEUTRAL = 1
            DriveMode.DRIVE -> 8         // VehicleGear.GEAR_DRIVE = 8
        }
    }

    companion object {
        private const val TAG = "CarRepository"
    }
}
