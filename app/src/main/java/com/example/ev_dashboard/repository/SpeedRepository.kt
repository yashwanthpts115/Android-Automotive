package com.example.ev_dashboard.repository

import android.car.VehicleAreaType
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class SpeedRepository {

    private val _currentSpeedKmh = MutableStateFlow(0)
    val currentSpeedKmh: StateFlow<Int> = _currentSpeedKmh.asStateFlow()

    private var carPropertyManager: CarPropertyManager? = null

    private val speedCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            if (event.propertyId == VehiclePropertyIds.PERF_VEHICLE_SPEED) {
                val rawVal = (event.value as? Float) ?: (event.value as? Number)?.toFloat() ?: return
                val kmh = convertMsToKmh(rawVal)
                Log.d(TAG, "VHAL Event - PERF_VEHICLE_SPEED changed: $kmh km/h (raw: $rawVal m/s)")
                _currentSpeedKmh.value = kmh
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            Log.e(TAG, "VHAL error event for speed property: 0x${Integer.toHexString(propertyId)}")
        }
    }
    fun register(manager: CarPropertyManager) {
        this.carPropertyManager = manager
        try {
            if (manager.isPropertyAvailable(VehiclePropertyIds.PERF_VEHICLE_SPEED, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)) {
                val rawVal = manager.getFloatProperty(VehiclePropertyIds.PERF_VEHICLE_SPEED, VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
                _currentSpeedKmh.value = convertMsToKmh(rawVal)
                Log.d(TAG, "Initial VHAL PERF_VEHICLE_SPEED: ${_currentSpeedKmh.value} km/h (raw: $rawVal m/s)")
            }
            var isRegistered = false
            try {
                isRegistered = manager.registerCallback(
                    speedCallback,
                    VehiclePropertyIds.PERF_VEHICLE_SPEED,
                    CarPropertyManager.SENSOR_RATE_ONCHANGE
                )
            } catch (e: Exception) {
                Log.w(TAG, "SENSOR_RATE_ONCHANGE registration failed, trying SENSOR_RATE_NORMAL: ${e.message}")
            }

            if (!isRegistered) {
                manager.registerCallback(
                    speedCallback,
                    VehiclePropertyIds.PERF_VEHICLE_SPEED,
                    CarPropertyManager.SENSOR_RATE_NORMAL
                )
            }
            Log.d(TAG, "Speed property event callback registered successfully.")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException registering speed callback: CAR_SPEED permission required.", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error registering speed callback: ${e.message}", e)
        }
    }

    fun unregister() {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                manager.unregisterCallback(speedCallback)
                Log.d(TAG, "Speed property callback unregistered.")
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering speed callback: ${e.message}", e)
            }
        }
        carPropertyManager = null
    }

    fun convertMsToKmh(speedMs: Float): Int {
        if ((speedMs < 0f) || speedMs.isNaN()) return 0
        return (speedMs * 3.6f).roundToInt()
    }

    companion object {
        private const val TAG = "SpeedRepository"
    }
}
