package com.example.ev_dashboard.repository

import android.car.VehicleAreaType
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.example.ev_dashboard.components.status.VehicleCheckItem
import com.example.ev_dashboard.ui.theme.DriveDText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class VehicleCheckRepository {

    private val warningColor = Color(0xFFFF5252)

    private val doorsOpenMap = ConcurrentHashMap<Int, Boolean>()
    private val windowsOpenMap = ConcurrentHashMap<Int, Boolean>()
    private var headlightsState: Int = 2
    private val seatBeltsBuckledMap = ConcurrentHashMap<Int, Boolean>()
    private var parkingBrakeOn: Boolean = false
    private var brakePedalCompressed: Boolean = false

    private val _items = MutableStateFlow(buildCheckItems())
    val items: StateFlow<List<VehicleCheckItem>> = _items.asStateFlow()

    private var carPropertyManager: CarPropertyManager? = null

    private val vehicleCheckCallback = object : CarPropertyManager.CarPropertyEventCallback {
        override fun onChangeEvent(event: CarPropertyValue<*>) {
            when (event.propertyId) {
                VehiclePropertyIds.DOOR_POS -> {
                    val pos = (event.value as? Number)?.toInt() ?: 0
                    doorsOpenMap[event.areaId] = pos > 0
                    Log.d(TAG, "VHAL Event - DOOR_POS area ${event.areaId} changed: pos=$pos")
                    updateCheckItems()
                }
                VehiclePropertyIds.WINDOW_POS -> {
                    val pos = (event.value as? Number)?.toInt() ?: 0
                    windowsOpenMap[event.areaId] = pos > 0
                    Log.d(TAG, "VHAL Event - WINDOW_POS area ${event.areaId} changed: pos=$pos")
                    updateCheckItems()
                }
                VehiclePropertyIds.HEADLIGHTS_STATE -> {
                    val rawVal = (event.value as? Number)?.toInt() ?: 2
                    headlightsState = rawVal
                    Log.d(TAG, "VHAL Event - HEADLIGHTS_STATE changed: $rawVal")
                    updateCheckItems()
                }
                VehiclePropertyIds.SEAT_BELT_BUCKLED -> {
                    val isBuckled = (event.value as? Boolean) ?: true
                    seatBeltsBuckledMap[event.areaId] = isBuckled
                    Log.d(TAG, "VHAL Event - SEAT_BELT_BUCKLED area ${event.areaId} changed: buckled=$isBuckled")
                    updateCheckItems()
                }
                VehiclePropertyIds.PARKING_BRAKE_ON -> {
                    val isOn = (event.value as? Boolean) ?: false
                    parkingBrakeOn = isOn
                    Log.d(TAG, "VHAL Event - PARKING_BRAKE_ON changed: $isOn")
                    updateCheckItems()
                }
                VehiclePropertyIds.BRAKE_PEDAL_COMPRESSION_PERCENTAGE -> {
                    val pct = (event.value as? Number)?.toFloat() ?: 0f
                    brakePedalCompressed = pct > 0f
                    Log.d(TAG, "VHAL Event - BRAKE_PEDAL_COMPRESSION_PERCENTAGE changed: $pct%")
                    updateCheckItems()
                }
            }
        }

        override fun onErrorEvent(propertyId: Int, areaId: Int) {
            Log.e(TAG, "VHAL error event for property: 0x${Integer.toHexString(propertyId)} area: $areaId")
        }
    }

    fun register(manager: CarPropertyManager) {
        this.carPropertyManager = manager
        try {
            readInitialState(manager, VehiclePropertyIds.DOOR_POS) { areaId, value ->
                val pos = (value as? Number)?.toInt() ?: 0
                doorsOpenMap[areaId] = pos > 0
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

            val propertyIdsToRegister = listOf(
                VehiclePropertyIds.DOOR_POS,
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
                    Log.d(TAG, "Registered VHAL callback for property 0x${Integer.toHexString(propId)}")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to register callback for property 0x${Integer.toHexString(propId)}: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing VehicleCheckRepository: ${e.message}", e)
        }
    }

    fun unregister() {
        val manager = carPropertyManager
        if (manager != null) {
            try {
                manager.unregisterCallback(vehicleCheckCallback)
                Log.d(TAG, "Vehicle check property callbacks unregistered.")
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering vehicle check callbacks: ${e.message}", e)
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
            val config = manager.getCarPropertyConfig(propertyId)
            val areaIds = config?.areaIds ?: intArrayOf(VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL)
            for (areaId in areaIds) {
                if (manager.isPropertyAvailable(propertyId, areaId)) {
                    val valObj = manager.getProperty<Any>(propertyId, areaId)?.value
                    onRead(areaId, valObj)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read initial property 0x${Integer.toHexString(propertyId)}: ${e.message}")
        }
    }

    private fun updateCheckItems() {
        _items.value = buildCheckItems()
    }

    private fun buildCheckItems(): List<VehicleCheckItem> {
        val anyDoorOpen = doorsOpenMap.values.any { it }
        val anyWindowOpen = windowsOpenMap.values.any { it }
        val doorsWindowsStatus = if (anyDoorOpen || anyWindowOpen) "Open" else "Closed"
        val doorsWindowsColor = if (anyDoorOpen || anyWindowOpen) warningColor else DriveDText

        val lightsStatus = when (headlightsState) {
            0 -> "Off"
            1 -> "On"
            2 -> "Auto"
            else -> "Auto"
        }
        val lightsColor = DriveDText

        val anyUnbuckled = seatBeltsBuckledMap.values.any { !it }
        val seatBeltStatus = if (anyUnbuckled) "Unfastened" else "Fastened"
        val seatBeltColor = if (anyUnbuckled) warningColor else DriveDText

        val brakeStatus = when {
            parkingBrakeOn -> "Park Brake"
            brakePedalCompressed -> "Pressed"
            else -> "Normal"
        }
        val brakeColor = DriveDText

        return listOf(
            VehicleCheckItem("Doors & windows", doorsWindowsStatus, doorsWindowsColor),
            VehicleCheckItem("Exterior lights", lightsStatus, lightsColor),
            VehicleCheckItem("Seat belts", seatBeltStatus, seatBeltColor),
            VehicleCheckItem("Brake system", brakeStatus, brakeColor)
        )
    }

    companion object {
        private const val TAG = "VehicleCheckRepository"
    }
}
