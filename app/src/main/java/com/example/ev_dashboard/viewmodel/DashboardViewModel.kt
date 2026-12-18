package com.example.ev_dashboard.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev_dashboard.repository.CarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicInteger
//difference between android view model & view model
class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val instanceId = INSTANCE_COUNTER.incrementAndGet()
    private val carRepository = CarRepository(application.applicationContext) //instantiates

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        Log.d(TAG, "DashboardViewModel[id=$instanceId] created; subscribing to CarRepository flows.")

        carRepository.currentGear.onEach { gear ->
            _uiState.update { current ->
                current.copy(driveMode = gear)
            }
        }.launchIn(viewModelScope)

        carRepository.currentSpeedKmh.onEach { speed ->
            _uiState.update { current ->
                current.copy(speedKmh = speed)
            }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.frontLeft.onEach { data ->
            updateTyreUiState { current -> current.copy(frontLeftTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.frontRight.onEach { data ->
            updateTyreUiState { current -> current.copy(frontRightTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.rearLeft.onEach { data ->
            updateTyreUiState { current -> current.copy(rearLeftTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.rearRight.onEach { data ->
            updateTyreUiState { current -> current.copy(rearRightTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.vehicleCheckRepository.items.onEach { items ->
            _uiState.update { current -> current.copy(vehicleCheckItems = items) }
        }.launchIn(viewModelScope)

        carRepository.vehicleCheckRepository.isDoorsLocked.onEach { locked ->
            _uiState.update { current ->
                current.copy(
                    isDoorsLocked = locked,
                    vehicleHealthStatus = resolveVehicleHealthStatus(
                        isDoorsLocked = locked,
                        isTyresOk = current.isTyresOk,
                    ),
                )
            }
        }.launchIn(viewModelScope)

        carRepository.outsideTemperatureCelsius.onEach { tempC ->
            val formatted = carRepository.environmentRepository.formatTemperatureText(tempC)
            _uiState.update { current ->
                current.copy(outsideTemperatureText = formatted)
            }
        }.launchIn(viewModelScope)
    }

    private fun updateTyreUiState(transform: (DashboardUiState) -> DashboardUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val tyresOk = !updated.frontLeftTyre.isCriticalLow &&
                !updated.frontRightTyre.isCriticalLow &&
                !updated.rearLeftTyre.isCriticalLow &&
                !updated.rearRightTyre.isCriticalLow
            updated.copy(
                isTyresOk = tyresOk,
                vehicleHealthStatus = resolveVehicleHealthStatus(
                    isDoorsLocked = updated.isDoorsLocked,
                    isTyresOk = tyresOk,
                ),
            )
        }
    }

    private fun resolveVehicleHealthStatus(isDoorsLocked: Boolean, isTyresOk: Boolean): String {
        return if (isDoorsLocked && isTyresOk) STATUS_ALL_NORMAL else STATUS_ATTENTION
    }

    fun cycleDriveMode() {
        val nextMode = when (_uiState.value.driveMode) {
            DriveMode.PARK -> DriveMode.REVERSE
            DriveMode.REVERSE -> DriveMode.NEUTRAL
            DriveMode.NEUTRAL -> DriveMode.DRIVE
            DriveMode.DRIVE -> DriveMode.PARK
        }
        carRepository.setGear(nextMode)
    }

    fun updateChargingLimit(limit: Int) {
        _uiState.update { current ->
            current.copy(chargingLimitPercent = limit.coerceIn(50, 100))
        }
    }

    override fun onCleared() {
        Log.d(TAG, "DashboardViewModel[id=$instanceId] onCleared(); disconnecting CarRepository.")
        carRepository.disconnect()
    }

    companion object {
        private const val TAG = "DashboardViewModel"
        private const val STATUS_ALL_NORMAL = "ALL NORMAL"
        private const val STATUS_ATTENTION = "ATTENTION"
        private val INSTANCE_COUNTER = AtomicInteger(0)
    }
}
