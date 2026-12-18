package com.example.ev_dashboard.repository

import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import com.example.ev_dashboard.components.status.VehicleCheckItem
import com.example.ev_dashboard.ui.theme.CriticalWarningRed
import com.example.ev_dashboard.ui.theme.DriveDText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class VehicleCheckRepository {

    private val doorsOpenMap = ConcurrentHashMap<Int, Boolean>()
    private val doorsLockedMap = ConcurrentHashMap<Int, Boolean>()
    private val windowsOpenMap = ConcurrentHashMap<Int, Boolean>()
    private var headlightsState: Int = 2
    private val seatBeltsBuckledMap = ConcurrentHashMap<Int, Boolean>()
    private var parkingBrakeOn: Boolean = false
    private var brakePedalCompressed: Boolean = false

    private val _items = MutableStateFlow(buildCheckItems())
    val items: StateFlow<List<VehicleCheckItem>> = _items.asStateFlow()

    private val _isDoorsLocked = MutableStateFlow(true)
    val isDoorsLocked: StateFlow<Boolean> = _isDoorsLocked.asStateFlow()

    private var carPropertyManager: CarPropertyManager? = null

    private val vehicleCheckCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            when (event.propertyId) {
                VehiclePropertyIds.DOOR_POS -> {
                    val pos = (event.value as? Number)?.toInt() ?: 0
                    doorsOpenMap[event.areaId] = pos > 0
                    logD("VHAL Event - DOOR_POS area ${event.areaId} changed: pos=$pos")
                    updateCheckItems()
                    updateDoorsLockedState()
                }
                VehiclePropertyIds.DOOR_LOCK -> {
                    val isLocked = (event.value as? Boolean) ?: return
                    doorsLockedMap[event.areaId] = isLocked
                    logD("VHAL Event - DOOR_LOCK area ${event.areaId} changed: locked=$isLocked")
                    updateDoorsLockedState()
                }
                VehiclePropertyIds.WINDOW_POS -> {
                    val pos = (event.value as? Number)?.toInt() ?: 0
                    windowsOpenMap[event.areaId] = pos > 0
                    logD("VHAL Event - WINDOW_POS area ${event.areaId} changed: pos=$pos")
                    updateCheckItems()
                }
                VehiclePropertyIds.HEADLIGHTS_STATE -> {
                    val rawVal = (event.value as? Number)?.toInt() ?: 2
                    headlightsState = rawVal
                    logD("VHAL Event - HEADLIGHTS_STATE changed: $rawVal")
                    updateCheckItems()
                }
                VehiclePropertyIds.SEAT_BELT_BUCKLED -> {
                    val isBuckled = (event.value as? Boolean) ?: true
                    seatBeltsBuckledMap[event.areaId] = isBuckled
                    logD("VHAL Event - SEAT_BELT_BUCKLED area ${event.areaId} changed: buckled=$isBuckled")
                    updateCheckItems()
                }
                VehiclePropertyIds.PARKING_BRAKE_ON -> {
                    val isOn = (event.value as? Boolean) ?: false
                    parkingBrakeOn = isOn
                    logD("VHAL Event - PARKING_BRAKE_ON changed: $isOn")
                    updateCheckItems()
                }
                VehiclePropertyIds.BRAKE_PEDAL_COMPRESSION_PERCENTAGE -> {
                    val pct = (event.value as? Number)?.toFloat() ?: 0f
                    brakePedalCompressed = pct > 0f
                    logD("VHAL Event - BRAKE_PEDAL_COMPRESSION_PERCENTAGE changed: $pct%")
                    updateCheckItems()
                }
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            logE("VHAL error event for property: 0x${Integer.toHexString(propertyId)} area: $areaId")
        }
    }

    fun register(manager: CarPropertyManager) {
        this.carPropertyManager = manager
        try {
            readInitialState(manager, VehiclePropertyIds.DOOR_POS) { areaId, value ->
                val pos = (value as? Number)?.toInt() ?: 0
                doorsOpenMap[areaId] = pos > 0
            }

            readInitialState(manager, VehiclePropertyIds.DOOR_LOCK) { areaId, value ->
                (value as? Boolean)?.let { isLocked ->
                    doorsLockedMap[areaId] = isLocked
                }
            }

            readInitialState(manager, VehiclePropertyIds.WINDOW_POS) { areaId, value ->
                val pos = (value as? Number)?.toInt() ?: 0
                windowsOpenMap[areaId] = pos > 0
            }

            readInitialState(manager, VehiclePropertyIds.HEADLIGHTS_STATE) { _, value ->
                headlightsState = (value as? Number)?.toInt() ?: 2
            }

            readInitialState(manager, VehiclePropertyIds.SEAT_BELT_BUCKLED) { areaId, value ->
                seatBeltsBuckledMap[areaId] = (value as? Boolean) ?: true
            }

            readInitialState(manager, VehiclePropertyIds.PARKING_BRAKE_ON) { _, value ->
                parkingBrakeOn = (value as? Boolean) ?: false
            }

            readInitialState(manager, VehiclePropertyIds.BRAKE_PEDAL_COMPRESSION_PERCENTAGE) { _, value ->
                val pct = (value as? Number)?.toFloat() ?: 0f
                brakePedalCompressed = pct > 0f
            }

            updateCheckItems()
            updateDoorsLockedState()

            val propertyIdsToRegister = listOf(
                VehiclePropertyIds.DOOR_POS,
                VehiclePropertyIds.DOOR_LOCK,
                VehiclePropertyIds.WINDOW_POS,
                VehiclePropertyIds.HEADLIGHTS_STATE,
                VehiclePropertyIds.SEAT_BELT_BUCKLED,
                VehiclePropertyIds.PARKING_BRAKE_ON,
                VehiclePropertyIds.BRAKE_PEDAL_COMPRESSION_PERCENTAGE
            )

            for (propId in propertyIdsToRegister) {
                try {
                    val registered = manager.registerCallback(
                        vehicleCheckCallback,
                        propId,
                        CarPropertyManager.SENSOR_RATE_ONCHANGE
                    )
                    if (!registered) {
                        manager.registerCallback(
                            vehicleCheckCallback,
                            propId,
                            CarPropertyManager.SENSOR_RATE_NORMAL
                        )
                    }
                    logD("Registered VHAL callback for property 0x${Integer.toHexString(propId)}")
                } catch (e: Exception) {
                    logW("Failed to register callback for property 0x${Integer.toHexString(propId)}: ${e.message}")
                }
            }
        } catch (e: Exception) {
            logE("Error initializing VehicleCheckRepository: ${e.message}", e)
        }
    }

    fun unregister() {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                manager.unregisterCallback(vehicleCheckCallback)
                logD("Vehicle check property callbacks unregistered.")
            } catch (e: Exception) {
                logE("Error unregistering vehicle check callbacks: ${e.message}", e)
            }
        }
        carPropertyManager = null
    }

    private fun readInitialState(
        manager: CarPropertyManager,
        propertyId: Int,
        onRead: (areaId: Int, value: Any?) -> Unit
    ) {
        try {
            val config = manager.getCarPropertyConfig(propertyId) ?: return
            val areaIds = config.areaIds
            for (areaId in areaIds) {
                if (isAreaReadable(manager, config, propertyId, areaId)) {
                    val valObj = manager.getProperty<Any>(propertyId, areaId)?.value
                    onRead(areaId, valObj)
                }
            }
        } catch (e: Exception) {
            logW("Could not read initial property 0x${Integer.toHexString(propertyId)}: ${e.message}")
        }
    }

    private fun isAreaReadable(
        manager: CarPropertyManager,
        config: CarPropertyConfig<*>,
        propertyId: Int,
        areaId: Int
    ): Boolean {
        if (areaId !in config.areaIds) return false
        val areaAccess = config.getAreaIdConfig(areaId)?.access ?: config.access
        val hasReadAccess = areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ ||
            areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE
        return hasReadAccess && manager.isPropertyAvailable(propertyId, areaId)
    }

    private fun updateCheckItems() {
        _items.value = buildCheckItems()
    }

    private fun updateDoorsLockedState() {
        val anyDoorOpen = doorsOpenMap.values.any { it }
        _isDoorsLocked.value = evaluateDoorsLocked(anyDoorOpen, doorsLockedMap.values)
    }

    fun evaluateDoorsLocked(anyDoorOpen: Boolean, doorLocks: Collection<Boolean>): Boolean {
        if (anyDoorOpen) return false
        return doorLocks.all { it }
    }

    private fun buildCheckItems(): List<VehicleCheckItem> {
        val anyDoorOpen = doorsOpenMap.values.any { it }
        val anyWindowOpen = windowsOpenMap.values.any { it }
        val isDoorOrWindowOpen = anyDoorOpen || anyWindowOpen
        val doorsWindowsStatus = if (isDoorOrWindowOpen) "Open" else "Closed"
        val doorsWindowsColor = if (isDoorOrWindowOpen) CriticalWarningRed else DriveDText

        val lightsStatus = when (headlightsState) {
            0 -> "Off"
            1 -> "On"
            else -> "Auto"
        }

        val anyUnbuckled = seatBeltsBuckledMap.values.any { !it }
        val seatBeltStatus = if (anyUnbuckled) "Unfastened" else "Fastened"
        val seatBeltColor = if (anyUnbuckled) CriticalWarningRed else DriveDText

        val brakeStatus = when {
            parkingBrakeOn -> "Park Brake"
            brakePedalCompressed -> "Pressed"
            else -> "Normal"
        }

        return listOf(
            VehicleCheckItem("Doors & windows", doorsWindowsStatus, doorsWindowsColor, isWarning = isDoorOrWindowOpen),
            VehicleCheckItem("Exterior lights", lightsStatus, DriveDText, isWarning = false),
            VehicleCheckItem("Seat belts", seatBeltStatus, seatBeltColor, isWarning = anyUnbuckled),
            VehicleCheckItem("Brake system", brakeStatus, DriveDText, isWarning = false),
        )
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
        private const val TAG = "VehicleCheckRepository"
    }
}
