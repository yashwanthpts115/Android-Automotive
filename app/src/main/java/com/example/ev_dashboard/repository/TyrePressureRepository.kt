package com.example.ev_dashboard.repository

import android.car.VehicleAreaType
import android.car.VehicleAreaWheel
import android.car.VehiclePropertyIds
import android.car.VehicleUnit
import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.os.Build
import android.util.Log
import com.example.ev_dashboard.components.status.TyrePressureData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

class TyrePressureRepository {

    private val registrationLock = Any()

    private val _frontLeft = MutableStateFlow(TyrePressureData("Front left", UNAVAILABLE_PRESSURE))
    val frontLeft: StateFlow<TyrePressureData> = _frontLeft.asStateFlow()

    private val _frontRight = MutableStateFlow(TyrePressureData("Front right", UNAVAILABLE_PRESSURE))
    val frontRight: StateFlow<TyrePressureData> = _frontRight.asStateFlow()

    private val _rearLeft = MutableStateFlow(TyrePressureData("Rear left", UNAVAILABLE_PRESSURE))
    val rearLeft: StateFlow<TyrePressureData> = _rearLeft.asStateFlow()

    private val _rearRight = MutableStateFlow(TyrePressureData("Rear right", UNAVAILABLE_PRESSURE))
    val rearRight: StateFlow<TyrePressureData> = _rearRight.asStateFlow()

    private val latestPressuresKpa = ConcurrentHashMap<Int, Float>()
    private val criticalLowThresholdsKpa = ConcurrentHashMap<Int, Float>()

    @Volatile
    private var currentDisplayUnit: Int = VehicleUnit.PSI

    @Volatile
    private var carPropertyManager: CarPropertyManager? = null

    @Volatile
    private var isCallbackRegistered: Boolean = false

    private val tyrePressureCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            val status = getEventStatus(event)
            when (event.propertyId) {
                VehiclePropertyIds.TIRE_PRESSURE -> {
                    val areaId = event.areaId
                    if (status != CarPropertyValue.STATUS_AVAILABLE) {
                        logW("VHAL Event - TIRE_PRESSURE area $areaId unavailable (status=$status)")
                        latestPressuresKpa.remove(areaId)
                        updateTyreState(areaId, UNAVAILABLE_PRESSURE, isCriticalLow = false)
                        return
                    }
                    val rawValueKpa = (event.value as? Number)?.toFloat()
                    if (rawValueKpa == null || rawValueKpa < 0f || rawValueKpa.isNaN()) {
                        logW("VHAL Event - TIRE_PRESSURE area $areaId invalid value=${event.value}")
                        latestPressuresKpa.remove(areaId)
                        updateTyreState(areaId, UNAVAILABLE_PRESSURE, isCriticalLow = false)
                        return
                    }
                    latestPressuresKpa[areaId] = rawValueKpa
                    logD("VHAL Event - TIRE_PRESSURE area $areaId: $rawValueKpa kPa")
                    refreshWheelState(areaId)
                }
                VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS -> {
                    if (status != CarPropertyValue.STATUS_AVAILABLE) {
                        logW("VHAL Event - TIRE_PRESSURE_DISPLAY_UNITS unavailable (status=$status)")
                        return
                    }
                    val unit = (event.value as? Number)?.toInt() ?: return
                    if (isSupportedPressureUnit(unit)) {
                        currentDisplayUnit = unit
                        logD("VHAL Event - TIRE_PRESSURE_DISPLAY_UNITS changed: $unit")
                        refreshAllWheelStates()
                    } else {
                        logW("VHAL Event - unsupported TIRE_PRESSURE_DISPLAY_UNITS: $unit")
                    }
                }
                VehiclePropertyIds.CRITICALLY_LOW_TIRE_PRESSURE -> {
                    val areaId = event.areaId
                    if (status != CarPropertyValue.STATUS_AVAILABLE) {
                        logW("VHAL Event - CRITICALLY_LOW_TIRE_PRESSURE area $areaId unavailable (status=$status)")
                        criticalLowThresholdsKpa.remove(areaId)
                        refreshWheelState(areaId)
                        return
                    }
                    val thresholdKpa = (event.value as? Number)?.toFloat() ?: return
                    criticalLowThresholdsKpa[areaId] = thresholdKpa
                    logD("VHAL Event - CRITICALLY_LOW_TIRE_PRESSURE area $areaId: $thresholdKpa kPa")
                    refreshWheelState(areaId)
                }
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            logE(
                "VHAL error event for property: 0x${Integer.toHexString(propertyId)} area: $areaId"
            )
        }
    }

    fun register(manager: CarPropertyManager) {
        synchronized(registrationLock) {
            if (isCallbackRegistered && carPropertyManager === manager) {
                logW("Duplicate register() ignored: callback already registered.")
                return
            }

            if (isCallbackRegistered && carPropertyManager != null && carPropertyManager !== manager) {
                logW("New CarPropertyManager provided; unregistering previous callback first.")
                unregisterInternal()
            }

            this.carPropertyManager = manager

            var anyRegistered = false
            if (registerDisplayUnits(manager)) anyRegistered = true
            if (registerCriticalLowThresholds(manager)) anyRegistered = true
            if (registerTirePressure(manager)) anyRegistered = true

            isCallbackRegistered = anyRegistered
            if (!isCallbackRegistered) {
                logW("No tyre pressure callbacks were registered; clearing CarPropertyManager reference.")
                this.carPropertyManager = null
            } else {
                logD("Tyre pressure callback registration complete.")
            }
        }
    }

    fun unregister() {
        synchronized(registrationLock) {
            unregisterInternal()
        }
    }

    private fun unregisterInternal() {
        val manager = carPropertyManager
        if (manager == null || !isCallbackRegistered) {
            isCallbackRegistered = false
            carPropertyManager = null
            return
        }

        try {
            unsubscribeCallbackFromManager(manager)
            logD("Tyre pressure callbacks unregistered.")
        } catch (e: Exception) {
            logE("Error unregistering tyre pressure callbacks: ${e.message}", e)
        } finally {
            isCallbackRegistered = false
            carPropertyManager = null
        }
    }

    private fun registerDisplayUnits(manager: CarPropertyManager): Boolean {
        return try {
            val globalArea = VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL
            val config = manager.getCarPropertyConfig(VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS)
            if (isAreaReadable(manager, config, VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS, globalArea)) {
                val unit = manager.getIntProperty(
                    VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS,
                    globalArea
                )
                if (isSupportedPressureUnit(unit)) {
                    currentDisplayUnit = unit
                    logD("Initial VHAL TIRE_PRESSURE_DISPLAY_UNITS: $unit")
                }
            }

            if (config != null && config.changeMode != CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_STATIC) {
                val sampleRate = resolveSampleRate(config)
                val registered = subscribeCallbackToProperty(
                    manager,
                    VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS,
                    sampleRate
                )
                if (registered) {
                    logD("Subscribed to TIRE_PRESSURE_DISPLAY_UNITS (rate=${sampleRate}Hz).")
                } else {
                    logW("Failed to subscribe to TIRE_PRESSURE_DISPLAY_UNITS (missing READ_CAR_DISPLAY_UNITS?).")
                }
                registered
            } else {
                false
            }
        } catch (e: SecurityException) {
            logW("SecurityException accessing TIRE_PRESSURE_DISPLAY_UNITS: ${e.message}")
            false
        } catch (e: Exception) {
            logW("Failed to initialize TIRE_PRESSURE_DISPLAY_UNITS: ${e.message}")
            false
        }
    }

    private fun registerCriticalLowThresholds(manager: CarPropertyManager): Boolean {
        return try {
            val config = manager.getCarPropertyConfig(VehiclePropertyIds.CRITICALLY_LOW_TIRE_PRESSURE)
            if (config == null) {
                logD("CRITICALLY_LOW_TIRE_PRESSURE is not supported on this vehicle.")
                return false
            }

            for (areaId in WHEEL_AREAS) {
                try {
                    if (isAreaReadable(manager, config, VehiclePropertyIds.CRITICALLY_LOW_TIRE_PRESSURE, areaId)) {
                        val thresholdKpa = manager.getFloatProperty(
                            VehiclePropertyIds.CRITICALLY_LOW_TIRE_PRESSURE,
                            areaId
                        )
                        criticalLowThresholdsKpa[areaId] = thresholdKpa
                        logD("Initial CRITICALLY_LOW_TIRE_PRESSURE area $areaId: $thresholdKpa kPa")
                    }
                } catch (e: SecurityException) {
                    logW("No permission to read CRITICALLY_LOW_TIRE_PRESSURE for area $areaId: ${e.message}")
                } catch (e: Exception) {
                    logW("Failed to read CRITICALLY_LOW_TIRE_PRESSURE for area $areaId: ${e.message}")
                }
            }

            if (config.changeMode != CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_STATIC) {
                val sampleRate = resolveSampleRate(config)
                val registered = subscribeCallbackToProperty(
                    manager,
                    VehiclePropertyIds.CRITICALLY_LOW_TIRE_PRESSURE,
                    sampleRate
                )
                if (!registered) {
                    logW("Failed to subscribe to CRITICALLY_LOW_TIRE_PRESSURE (CAR_TIRES required).")
                }
                registered
            } else {
                false
            }
        } catch (e: SecurityException) {
            logW("SecurityException accessing CRITICALLY_LOW_TIRE_PRESSURE: ${e.message}")
            false
        } catch (e: Exception) {
            logW("Error initializing CRITICALLY_LOW_TIRE_PRESSURE: ${e.message}")
            false
        }
    }

    private fun registerTirePressure(manager: CarPropertyManager): Boolean {
        return try {
            val config = manager.getCarPropertyConfig(VehiclePropertyIds.TIRE_PRESSURE)
            if (config == null) {
                logW("TIRE_PRESSURE is not supported on this vehicle.")
                return false
            }

            for (areaId in WHEEL_AREAS) {
                try {
                    if (isAreaReadable(manager, config, VehiclePropertyIds.TIRE_PRESSURE, areaId)) {
                        val rawKpa = manager.getFloatProperty(VehiclePropertyIds.TIRE_PRESSURE, areaId)
                        if (rawKpa >= 0f && !rawKpa.isNaN()) {
                            latestPressuresKpa[areaId] = rawKpa
                            refreshWheelState(areaId)
                            logD("Initial VHAL TIRE_PRESSURE area $areaId: $rawKpa kPa")
                        } else {
                            logW("Initial VHAL TIRE_PRESSURE area $areaId invalid: $rawKpa")
                        }
                    } else {
                        logW("TIRE_PRESSURE area $areaId is not readable or unavailable.")
                    }
                } catch (e: SecurityException) {
                    logW("No permission to read TIRE_PRESSURE for area $areaId (CAR_TIRES required): ${e.message}")
                } catch (e: Exception) {
                    logW("Failed to read initial TIRE_PRESSURE for area $areaId: ${e.message}")
                }
            }

            if (config.changeMode == CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_STATIC) {
                logD("TIRE_PRESSURE is STATIC; skipping callback subscription.")
                return false
            }

            val sampleRate = resolveSampleRate(config)
            val isRegistered = subscribeCallbackToProperty(
                manager,
                VehiclePropertyIds.TIRE_PRESSURE,
                sampleRate
            )

            if (isRegistered) {
                logD(
                    "Tyre pressure callback subscribed successfully (changeMode=${config.changeMode}, rate=${sampleRate}Hz, api=${Build.VERSION.SDK_INT})."
                )
            } else {
                logW(
                    "Tyre pressure callback registration returned false (CAR_TIRES permission missing or property unsupported)."
                )
            }
            isRegistered
        } catch (e: SecurityException) {
            logE("SecurityException registering tyre pressure callback: CAR_TIRES permission required.", e)
            false
        } catch (e: Exception) {
            logE("Error registering tyre pressure callback: ${e.message}", e)
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun subscribeCallbackToProperty(
        manager: CarPropertyManager,
        propertyId: Int,
        sampleRate: Float
    ): Boolean {
        return manager.registerCallback(tyrePressureCallback, propertyId, sampleRate)
    }

    @Suppress("DEPRECATION")
    private fun unsubscribeCallbackFromManager(manager: CarPropertyManager) {
        manager.unregisterCallback(tyrePressureCallback)
    }

    @Suppress("DEPRECATION")
    private fun getEventStatus(event: CarPropertyValue<*>): Int {
        return event.status
    }

    private fun isAreaReadable(
        manager: CarPropertyManager,
        config: CarPropertyConfig<*>?,
        propertyId: Int,
        areaId: Int
    ): Boolean {
        if (config == null) return false
        if (areaId !in config.areaIds) return false

        val areaAccess = config.getAreaIdConfig(areaId)?.access ?: config.access
        val hasReadAccess = areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ ||
            areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE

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

    private fun isSupportedPressureUnit(unit: Int): Boolean {
        return unit == VehicleUnit.KILOPASCAL ||
            unit == VehicleUnit.PSI ||
            unit == VehicleUnit.BAR
    }

    private fun refreshAllWheelStates() {
        for (areaId in WHEEL_AREAS) {
            if (latestPressuresKpa.containsKey(areaId)) {
                refreshWheelState(areaId)
            }
        }
    }

    private fun refreshWheelState(areaId: Int) {
        val rawKpa = latestPressuresKpa[areaId] ?: return
        val formattedText = formatPressureText(rawKpa, currentDisplayUnit)
        val isCriticalLow = isCriticallyLowPressure(rawKpa, criticalLowThresholdsKpa[areaId])
        updateTyreState(areaId, formattedText, isCriticalLow)
    }

    private fun updateTyreState(areaId: Int, pressureText: String, isCriticalLow: Boolean) {
        when (areaId) {
            VehicleAreaWheel.WHEEL_LEFT_FRONT ->
                _frontLeft.value = TyrePressureData("Front left", pressureText, isCriticalLow)
            VehicleAreaWheel.WHEEL_RIGHT_FRONT ->
                _frontRight.value = TyrePressureData("Front right", pressureText, isCriticalLow)
            VehicleAreaWheel.WHEEL_LEFT_REAR ->
                _rearLeft.value = TyrePressureData("Rear left", pressureText, isCriticalLow)
            VehicleAreaWheel.WHEEL_RIGHT_REAR ->
                _rearRight.value = TyrePressureData("Rear right", pressureText, isCriticalLow)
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

    fun formatPressureText(kpa: Float, displayUnit: Int = VehicleUnit.PSI): String {
        if (kpa < 0f || kpa.isNaN()) return UNAVAILABLE_PRESSURE
        return when (displayUnit) {
            VehicleUnit.KILOPASCAL -> "${kpa.roundToInt()} kPa"
            VehicleUnit.BAR -> String.format(Locale.US, "%.1f bar", kpa * KPA_TO_BAR)
            else -> "${(kpa * KPA_TO_PSI).roundToInt()} PSI"
        }
    }

    fun isCriticallyLowPressure(pressureKpa: Float, thresholdKpa: Float?): Boolean {
        if (thresholdKpa == null || pressureKpa.isNaN() || thresholdKpa.isNaN()) return false
        if (pressureKpa < 0f || thresholdKpa <= 0f) return false
        return pressureKpa <= thresholdKpa
    }

    companion object {
        private const val TAG = "TyrePressureRepository"
        private const val UNAVAILABLE_PRESSURE = "--"
        private const val KPA_TO_PSI = 0.145038f
        private const val KPA_TO_BAR = 0.01f

        private val WHEEL_AREAS = listOf(
            VehicleAreaWheel.WHEEL_LEFT_FRONT,
            VehicleAreaWheel.WHEEL_RIGHT_FRONT,
            VehicleAreaWheel.WHEEL_LEFT_REAR,
            VehicleAreaWheel.WHEEL_RIGHT_REAR
        )
    }
}
