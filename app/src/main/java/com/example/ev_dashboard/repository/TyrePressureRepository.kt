package com.example.ev_dashboard.repository

import android.car.VehicleAreaWheel
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import com.example.ev_dashboard.components.status.TyrePressureData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class TyrePressureRepository {

    private val _frontLeft = MutableStateFlow(TyrePressureData("Front left", "35 PSI"))
    val frontLeft: StateFlow<TyrePressureData> = _frontLeft.asStateFlow()

    private val _frontRight = MutableStateFlow(TyrePressureData("Front right", "35 PSI"))
    val frontRight: StateFlow<TyrePressureData> = _frontRight.asStateFlow()

    private val _rearLeft = MutableStateFlow(TyrePressureData("Rear left", "34 PSI"))
    val rearLeft: StateFlow<TyrePressureData> = _rearLeft.asStateFlow()

    private val _rearRight = MutableStateFlow(TyrePressureData("Rear right", "35 PSI"))
    val rearRight: StateFlow<TyrePressureData> = _rearRight.asStateFlow()

    private var carPropertyManager: CarPropertyManager? = null

    private val tyrePressureCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            if (event.propertyId == VehiclePropertyIds.TIRE_PRESSURE) {
                val rawValueKpa = (event.value as? Float) ?: (event.value as? Number)?.toFloat() ?: return
                val areaId = event.areaId
                val psiText = convertKpaToPsiText(rawValueKpa)
                Log.d(TAG, "VHAL Event - TIRE_PRESSURE area $areaId changed: $psiText (raw: $rawValueKpa kPa)")
                updateTyreState(areaId, psiText)
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            Log.e(TAG, "VHAL error event for tyre pressure property: 0x${Integer.toHexString(propertyId)} area: $areaId")
        }
    }

    fun register(manager: CarPropertyManager) {
        this.carPropertyManager = manager
        try {
            val wheelAreas = listOf(
                VehicleAreaWheel.WHEEL_LEFT_FRONT,
                VehicleAreaWheel.WHEEL_RIGHT_FRONT,
                VehicleAreaWheel.WHEEL_LEFT_REAR,
                VehicleAreaWheel.WHEEL_RIGHT_REAR
            )

            for (areaId in wheelAreas) {
                try {
                    if (manager.isPropertyAvailable(VehiclePropertyIds.TIRE_PRESSURE, areaId)) {
                        val rawKpa = manager.getFloatProperty(VehiclePropertyIds.TIRE_PRESSURE, areaId)
                        val psiText = convertKpaToPsiText(rawKpa)
                        updateTyreState(areaId, psiText)
                        Log.d(TAG, "Initial VHAL TIRE_PRESSURE area $areaId: $psiText (raw: $rawKpa kPa)")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to read initial tyre pressure for area $areaId: ${e.message}")
                }
            }

            var isRegistered = false
            try {
                isRegistered = manager.registerCallback(
                    tyrePressureCallback,
                    VehiclePropertyIds.TIRE_PRESSURE,
                    CarPropertyManager.SENSOR_RATE_ONCHANGE
                )
            } catch (e: Exception) {
                Log.w(TAG, "SENSOR_RATE_ONCHANGE registration failed for TIRE_PRESSURE, trying SENSOR_RATE_NORMAL: ${e.message}")
            }

            if (!isRegistered) {
                manager.registerCallback(
                    tyrePressureCallback,
                    VehiclePropertyIds.TIRE_PRESSURE,
                    CarPropertyManager.SENSOR_RATE_NORMAL
                )
            }
            Log.d(TAG, "Tyre pressure property event callback registered successfully.")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException registering tyre pressure callback: CAR_TIRES permission required.", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error registering tyre pressure callback: ${e.message}", e)
        }
    }

    fun unregister() {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                manager.unregisterCallback(tyrePressureCallback)
                Log.d(TAG, "Tyre pressure property callback unregistered.")
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering tyre pressure callback: ${e.message}", e)
            }
        }
        carPropertyManager = null
    }

    private fun updateTyreState(areaId: Int, psiText: String) {
        when (areaId) {
            VehicleAreaWheel.WHEEL_LEFT_FRONT -> _frontLeft.value = TyrePressureData("Front left", psiText)
            VehicleAreaWheel.WHEEL_RIGHT_FRONT -> _frontRight.value = TyrePressureData("Front right", psiText)
            VehicleAreaWheel.WHEEL_LEFT_REAR -> _rearLeft.value = TyrePressureData("Rear left", psiText)
            VehicleAreaWheel.WHEEL_RIGHT_REAR -> _rearRight.value = TyrePressureData("Rear right", psiText)
        }
    }

    fun convertKpaToPsiText(kpa: Float): String {
        if (kpa < 0f || kpa.isNaN()) return "-- PSI"
        val psi = (kpa * 0.145038f).roundToInt()
        return "$psi PSI"
    }

    companion object {
        private const val TAG = "TyrePressureRepository"
    }
}
