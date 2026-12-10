package com.example.ev_dashboard.repository

import android.car.Car
import android.car.hardware.property.CarPropertyManager
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.example.ev_dashboard.viewmodel.DriveMode
import kotlinx.coroutines.flow.StateFlow

class CarRepository(private val context: Context) {

    private var carInstance: Car? = null
    private var carPropertyManager: CarPropertyManager? = null

    val gearRepository = GearRepository()
    val speedRepository = SpeedRepository()
    val tyrePressureRepository = TyrePressureRepository()
    val vehicleCheckRepository = VehicleCheckRepository()

    val currentGear: StateFlow<DriveMode> get() = gearRepository.currentGear
    val currentSpeedKmh: StateFlow<Int> get() = speedRepository.currentSpeedKmh

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d(TAG, "AAOS CarService connected asynchronously.")
            carInstance?.let { initializeCarPropertyManager(it) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.w(TAG, "AAOS CarService disconnected.")
            gearRepository.unregister()
            speedRepository.unregister()
            tyrePressureRepository.unregister()
            vehicleCheckRepository.unregister()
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
            gearRepository.register(manager)
            speedRepository.register(manager)
            tyrePressureRepository.register(manager)
            vehicleCheckRepository.register(manager)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing CarPropertyManager: ${e.message}", e)
        }
    }

    fun getGear(): DriveMode = gearRepository.getGear()

    fun setGear(targetMode: DriveMode) {
        gearRepository.setGear(targetMode)
    }

    fun disconnect() {
        try {
            gearRepository.unregister()
            speedRepository.unregister()
            tyrePressureRepository.unregister()
            vehicleCheckRepository.unregister()
            carInstance?.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting Car: ${e.message}", e)
        } finally {
            carInstance = null
            carPropertyManager = null
        }
    }

    companion object {
        private const val TAG = "CarRepository"
    }
}
