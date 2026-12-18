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

    private val connectionLock = Any()

    private var carInstance: Car? = null
    private var carPropertyManager: CarPropertyManager? = null

    @Volatile
    private var isDisconnected = false

    val gearRepository = GearRepository()
    val speedRepository = SpeedRepository()
    val tyrePressureRepository = TyrePressureRepository()
    val vehicleCheckRepository = VehicleCheckRepository()
    val environmentRepository = EnvironmentRepository()

    val currentGear: StateFlow<DriveMode> get() = gearRepository.currentGear
    val currentSpeedKmh: StateFlow<Int> get() = speedRepository.currentSpeedKmh
    val outsideTemperatureCelsius: StateFlow<Float?> get() = environmentRepository.outsideTemperatureCelsius

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d(TAG, "AAOS CarService connected asynchronously.")
            synchronized(connectionLock) {
                if (isDisconnected) {
                    Log.w(TAG, "Already disconnected; ignoring late onServiceConnected.")
                    return
                }
                carInstance?.let { initializeCarPropertyManager(it) }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.w(TAG, "AAOS CarService disconnected.")
            synchronized(connectionLock) {
                unregisterAllRepositories()
                carPropertyManager = null
            }
        }
    }

    init {
        Log.d(TAG, "CarRepository created.")
        connectToCarService()
    }

    private fun connectToCarService() {
        synchronized(connectionLock) {
            if (isDisconnected) return
            try {
                Log.d(TAG, "Attempting synchronous Car.createCar(context)...")
                val car = Car.createCar(context)
                if (car != null) {
                    this.carInstance = car
                    Log.d(TAG, "Synchronous Car object created.")
                    initializeCarPropertyManager(car)
                } else {
                    Log.w(TAG, "Synchronous createCar returned null. Binding asynchronously...")
                    carInstance = Car.createCar(context, serviceConnection)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error creating Car instance: ${e.message}", e)
            }
        }
    }

    private fun initializeCarPropertyManager(car: Car) {
        if (isDisconnected) return
        try {
            val manager = car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager
            if (manager == null) {
                Log.e(TAG, "CarPropertyManager service unavailable.")
                return
            }
            if (carPropertyManager === manager) {
                Log.d(TAG, "CarPropertyManager already initialized; skipping duplicate setup.")
                return
            }
            if (carPropertyManager != null) {
                unregisterAllRepositories()
            }
            this.carPropertyManager = manager
            gearRepository.register(manager)
            speedRepository.register(manager)
            tyrePressureRepository.register(manager)
            vehicleCheckRepository.register(manager)
            environmentRepository.register(manager)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing CarPropertyManager: ${e.message}", e)
        }
    }

    private fun unregisterAllRepositories() {
        gearRepository.unregister()
        speedRepository.unregister()
        tyrePressureRepository.unregister()
        vehicleCheckRepository.unregister()
        environmentRepository.unregister()
    }

    fun setGear(targetMode: DriveMode) {
        gearRepository.setGear(targetMode)
    }

    fun disconnect() {
        synchronized(connectionLock) {
            if (isDisconnected) {
                Log.d(TAG, "disconnect() skipped: already disconnected.")
                return
            }
            isDisconnected = true
            try {
                Log.d(TAG, "Disconnecting and unregistering repositories...")
                unregisterAllRepositories()
                carInstance?.disconnect()
            } catch (e: Exception) {
                Log.e(TAG, "Error disconnecting Car: ${e.message}", e)
            } finally {
                carInstance = null
                carPropertyManager = null
            }
        }
    }

    companion object {
        private const val TAG = "CarRepository"
    }
}
