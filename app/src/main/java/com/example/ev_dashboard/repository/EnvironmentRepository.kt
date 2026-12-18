package com.example.ev_dashboard.repository

import android.car.VehicleAreaType
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class EnvironmentRepository {

    private val _outsideTemperatureCelsius = MutableStateFlow<Float?>(null)
    val outsideTemperatureCelsius: StateFlow<Float?> = _outsideTemperatureCelsius.asStateFlow()

    @Volatile
    private var carPropertyManager: CarPropertyManager? = null

    private val environmentCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            if (event.propertyId == VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE) {
                val status = getEventStatus(event)
                if (status != CarPropertyValue.STATUS_AVAILABLE) {
                    logW("VHAL Event - ENV_OUTSIDE_TEMPERATURE unavailable (status=$status)")
                    _outsideTemperatureCelsius.value = null
                    return
                }
                val tempC = (event.value as? Number)?.toFloat()
                if (isValidTemperature(tempC)) {
                    logD("VHAL Event - ENV_OUTSIDE_TEMPERATURE: $tempC °C")
                    _outsideTemperatureCelsius.value = tempC
                } else {
                    logW("VHAL Event - ENV_OUTSIDE_TEMPERATURE invalid: ${event.value}")
                    _outsideTemperatureCelsius.value = null
                }
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            logE("VHAL error event for environment property: 0x${Integer.toHexString(propertyId)} area: $areaId")
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int, errorCode: Int) {
            logE("VHAL error event for environment property: 0x${Integer.toHexString(propertyId)} area: $areaId errorCode: $errorCode")
        }
    }

    fun register(manager: CarPropertyManager) {
        this.carPropertyManager = manager
        try {
            val globalArea = VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL
            val config = manager.getCarPropertyConfig(VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE)
            if (config == null) {
                logD("ENV_OUTSIDE_TEMPERATURE is not supported on this vehicle.")
                return
            }

            if (isAreaReadable(manager, config, VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE, globalArea)) {
                val initialTemp = manager.getFloatProperty(
                    VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE,
                    globalArea,
                )
                if (isValidTemperature(initialTemp)) {
                    _outsideTemperatureCelsius.value = initialTemp
                    logD("Initial VHAL ENV_OUTSIDE_TEMPERATURE: $initialTemp °C")
                }
            }

            if (config.changeMode != CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_STATIC) {
                val sampleRate = resolveSampleRate(config)
                val registered = subscribeCallbackToProperty(
                    manager,
                    VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE,
                    sampleRate,
                )
                if (registered) {
                    logD("Subscribed to ENV_OUTSIDE_TEMPERATURE (rate=${sampleRate}Hz).")
                } else {
                    logW("Failed to subscribe to ENV_OUTSIDE_TEMPERATURE.")
                }
            }
        } catch (e: SecurityException) {
            logW("SecurityException accessing ENV_OUTSIDE_TEMPERATURE: ${e.message}")
        } catch (e: Exception) {
            logE("Error registering environment callbacks: ${e.message}", e)
        }
    }

    fun unregister() {
        val manager = carPropertyManager ?: return
        try {
            @Suppress("DEPRECATION")
            manager.unregisterCallback(environmentCallback)
            logD("Environment property callbacks unregistered.")
        } catch (e: Exception) {
            logE("Error unregistering environment callbacks: ${e.message}", e)
        } finally {
            carPropertyManager = null
        }
    }

    fun formatTemperatureText(tempCelsius: Float?): String {
        if (!isValidTemperature(tempCelsius)) return UNAVAILABLE_TEMP
        return "${tempCelsius!!.roundToInt()}°C"
    }

    private fun isValidTemperature(tempCelsius: Float?): Boolean {
        return tempCelsius != null && !tempCelsius.isNaN() && tempCelsius in MIN_VALID_TEMP_C..MAX_VALID_TEMP_C
    }

    @Suppress("DEPRECATION")
    private fun subscribeCallbackToProperty(
        manager: CarPropertyManager,
        propertyId: Int,
        sampleRate: Float,
    ): Boolean {
        return manager.registerCallback(environmentCallback, propertyId, sampleRate)
    }

    @Suppress("DEPRECATION")
    private fun getEventStatus(event: CarPropertyValue<*>): Int {
        return event.status
    }

    private fun isAreaReadable(
        manager: CarPropertyManager,
        config: CarPropertyConfig<*>,
        propertyId: Int,
        areaId: Int,
    ): Boolean {
        if (areaId !in config.areaIds) return false
        val areaAccess = config.getAreaIdConfig(areaId)?.access ?: config.access
        val hasReadAccess = (
            areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ ||
                areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE
            )
        return hasReadAccess && manager.isPropertyAvailable(propertyId, areaId)
    }

    private fun resolveSampleRate(config: CarPropertyConfig<*>): Float {
        return when (config.changeMode) {
            CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_CONTINUOUS -> {
                val minRate = config.minSampleRate
                val maxRate = config.maxSampleRate
                if (maxRate > 0f && maxRate >= minRate) {
                    CarPropertyManager.SENSOR_RATE_NORMAL.coerceIn(minRate, maxRate)
                } else {
                    CarPropertyManager.SENSOR_RATE_NORMAL
                }
            }
            else -> CarPropertyManager.SENSOR_RATE_ONCHANGE
        }
    }

    private fun logD(message: String) {
        try {
            Log.d(TAG, message)
        } catch (_: RuntimeException) {
            // Safe no-op in unmocked JVM unit tests
        }
    }

    private fun logW(message: String) {
        try {
            Log.w(TAG, message)
        } catch (_: RuntimeException) {
            // Safe no-op in unmocked JVM unit tests
        }
    }

    private fun logE(message: String, throwable: Throwable? = null) {
        try {
            if (throwable != null) {
                Log.e(TAG, message, throwable)
            } else {
                Log.e(TAG, message)
            }
        } catch (_: RuntimeException) {
            // Safe no-op in unmocked JVM unit tests
        }
    }

    companion object {
        private const val TAG = "EnvironmentRepository"
        private const val UNAVAILABLE_TEMP = "--°C"
        private const val MIN_VALID_TEMP_C = -100f
        private const val MAX_VALID_TEMP_C = 100f
    }
}
