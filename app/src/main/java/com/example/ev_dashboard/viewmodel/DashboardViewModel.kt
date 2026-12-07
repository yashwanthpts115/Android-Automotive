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

/**
 * ViewModel managing reactive state and business logic for EV Dashboard,
 * integrated with AAOS CarRepository for vehicle gear operations.
 */
class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val carRepository = CarRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        // Observe gear updates from CarRepository (Car API / VHAL)
        carRepository.currentGear.onEach { gear ->
            _uiState.update { current ->
                current.copy(driveMode = gear)
            }
        }.launchIn(viewModelScope)
    }

    /**
     * Cycles drive mode (PARK -> REVERSE -> NEUTRAL -> DRIVE) via CarRepository setGear.
     */
    fun cycleDriveMode() {
        val nextMode = when (_uiState.value.driveMode) {
            DriveMode.PARK -> DriveMode.REVERSE
            DriveMode.REVERSE -> DriveMode.NEUTRAL
            DriveMode.NEUTRAL -> DriveMode.DRIVE
            DriveMode.DRIVE -> DriveMode.PARK
        }
        carRepository.setGear(nextMode)
    }

    /**
     * Directly sets target gear mode via CarRepository.
     */
    fun selectGear(targetMode: DriveMode) {
        carRepository.setGear(targetMode)
    }

    /**
     * Explicitly queries current vehicle gear via CarRepository.
     */
    fun getGear(): DriveMode {
        return carRepository.getGear()
    }

    /**
     * Updates target charging limit percentage.
     */
    fun updateChargingLimit(limit: Int) {
        _uiState.update { current ->
            current.copy(chargingLimitPercent = limit.coerceIn(50, 100))
        }
    }

    /**
     * Updates current vehicle speed.
     */
    fun updateSpeed(newSpeed: Int) {
        _uiState.update { current ->
            current.copy(speedKmh = newSpeed.coerceIn(0, 250))
        }
    }

    override fun onCleared() {
        carRepository.disconnect()
    }
}
