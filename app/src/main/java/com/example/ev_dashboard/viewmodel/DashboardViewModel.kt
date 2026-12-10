package com.example.ev_dashboard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev_dashboard.repository.CarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val carRepository = CarRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {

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
            _uiState.update { current -> current.copy(frontLeftTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.frontRight.onEach { data ->
            _uiState.update { current -> current.copy(frontRightTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.rearLeft.onEach { data ->
            _uiState.update { current -> current.copy(rearLeftTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.tyrePressureRepository.rearRight.onEach { data ->
            _uiState.update { current -> current.copy(rearRightTyre = data) }
        }.launchIn(viewModelScope)

        carRepository.vehicleCheckRepository.items.onEach { items ->
            _uiState.update { current -> current.copy(vehicleCheckItems = items) }
        }.launchIn(viewModelScope)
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

    fun selectGear(targetMode: DriveMode) {
        carRepository.setGear(targetMode)
    }

    fun getGear(): DriveMode {
        return carRepository.getGear()
    }

    fun updateChargingLimit(limit: Int) {
        _uiState.update { current ->
            current.copy(chargingLimitPercent = limit.coerceIn(50, 100))
        }
    }

    fun updateSpeed(newSpeed: Int) {
        _uiState.update { current ->
            current.copy(speedKmh = newSpeed.coerceIn(0, 250))
        }
    }

    override fun onCleared() {
        carRepository.disconnect()
    }
}
