package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RunWarsRepository
import com.example.gps.GeoUtils
import com.example.gps.GpsTracker
import com.example.model.ActiveSectorProgress
import com.example.model.GpsLocationPoint
import com.example.model.GpsSignalQuality
import com.example.model.LeaderboardUser
import com.example.model.RunRecord
import com.example.model.RunState
import com.example.model.Territory
import com.example.model.TerritoryOwnerType
import com.example.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class RunWarsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RunWarsRepository(application)
    val gpsTracker = GpsTracker(application)

    // Repository flows
    val territories: StateFlow<List<Territory>> = repository.territoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfile> = repository.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val runsHistory: StateFlow<List<RunRecord>> = repository.runsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Run State
    private val _runState = MutableStateFlow(RunState.IDLE)
    val runState: StateFlow<RunState> = _runState.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _distanceMeters = MutableStateFlow(0.0)
    val distanceMeters: StateFlow<Double> = _distanceMeters.asStateFlow()

    private val _currentPaceSecPerKm = MutableStateFlow(0.0)
    val currentPaceSecPerKm: StateFlow<Double> = _currentPaceSecPerKm.asStateFlow()

    private val _caloriesBurned = MutableStateFlow(0)
    val caloriesBurned: StateFlow<Int> = _caloriesBurned.asStateFlow()

    private val _liveRoutePoints = MutableStateFlow<List<GpsLocationPoint>>(emptyList())
    val liveRoutePoints: StateFlow<List<GpsLocationPoint>> = _liveRoutePoints.asStateFlow()

    private val _capturedInThisRun = MutableStateFlow(0)
    val capturedInThisRun: StateFlow<Int> = _capturedInThisRun.asStateFlow()

    private val _stolenInThisRun = MutableStateFlow(0)
    val stolenInThisRun: StateFlow<Int> = _stolenInThisRun.asStateFlow()

    // Completed Run for Summary screen
    private val _lastCompletedRun = MutableStateFlow<RunRecord?>(null)
    val lastCompletedRun: StateFlow<RunRecord?> = _lastCompletedRun.asStateFlow()

    // Interactive selection
    private val _selectedTerritory = MutableStateFlow<Territory?>(null)
    val selectedTerritory: StateFlow<Territory?> = _selectedTerritory.asStateFlow()

    // Conquest celebration banner
    private val _conquestAlertMessage = MutableStateFlow<String?>(null)
    val conquestAlertMessage: StateFlow<String?> = _conquestAlertMessage.asStateFlow()

    // Live sector conquest progress during run
    private val _currentSectorProgress = MutableStateFlow<ActiveSectorProgress?>(null)
    val currentSectorProgress: StateFlow<ActiveSectorProgress?> = _currentSectorProgress.asStateFlow()

    // Settings state
    private val _antiSpoofingEnabled = MutableStateFlow(true)
    val antiSpoofingEnabled: StateFlow<Boolean> = _antiSpoofingEnabled.asStateFlow()

    private val _hapticFeedbackEnabled = MutableStateFlow(true)
    val hapticFeedbackEnabled: StateFlow<Boolean> = _hapticFeedbackEnabled.asStateFlow()

    // Territory progress map during current run: territoryId -> accumulatedMeters
    private val territoryProgressMap = mutableMapOf<String, Float>()

    private var runTimerJob: Job? = null
    private var runStartTime = 0L

    init {
        // Collect GPS updates
        viewModelScope.launch {
            gpsTracker.currentLocation.collect { point ->
                if (point != null) {
                    onGpsPointReceived(point)
                }
            }
        }
    }

    fun refreshCurrentLocation(hasPermission: Boolean) {
        gpsTracker.fetchInitialLocation(hasPermission)
    }

    fun startRun(hasPermission: Boolean) {
        if (_runState.value == RunState.RUNNING) return
        gpsTracker.startTracking(hasPermission)

        _runState.value = RunState.RUNNING
        runStartTime = System.currentTimeMillis()
        _elapsedSeconds.value = 0L
        _distanceMeters.value = 0.0
        _currentPaceSecPerKm.value = 0.0
        _caloriesBurned.value = 0
        _liveRoutePoints.value = emptyList()
        _capturedInThisRun.value = 0
        _stolenInThisRun.value = 0
        _currentSectorProgress.value = null
        territoryProgressMap.clear()

        triggerHaptic()
        startTimer()
    }

    fun pauseRun() {
        if (_runState.value == RunState.RUNNING) {
            _runState.value = RunState.PAUSED
            runTimerJob?.cancel()
            triggerHaptic()
        }
    }

    fun resumeRun() {
        if (_runState.value == RunState.PAUSED) {
            _runState.value = RunState.RUNNING
            triggerHaptic()
            startTimer()
        }
    }

    fun finishRun() {
        if (_runState.value == RunState.IDLE) return
        _runState.value = RunState.FINISHED
        runTimerJob?.cancel()
        triggerHaptic()

        val record = RunRecord(
            id = UUID.randomUUID().toString(),
            startTime = runStartTime,
            endTime = System.currentTimeMillis(),
            distanceMeters = _distanceMeters.value,
            durationSeconds = _elapsedSeconds.value,
            avgPaceSecPerKm = if (_distanceMeters.value > 50) (_elapsedSeconds.value / (_distanceMeters.value / 1000.0)) else 0.0,
            calories = _caloriesBurned.value,
            capturedCount = _capturedInThisRun.value,
            stolenCount = _stolenInThisRun.value,
            routePoints = _liveRoutePoints.value
        )
        _lastCompletedRun.value = record

        viewModelScope.launch {
            repository.saveRun(record)
        }
    }

    fun resetRunState() {
        _runState.value = RunState.IDLE
        _elapsedSeconds.value = 0L
        _distanceMeters.value = 0.0
        _currentPaceSecPerKm.value = 0.0
        _caloriesBurned.value = 0
        _capturedInThisRun.value = 0
        _stolenInThisRun.value = 0
        _currentSectorProgress.value = null
        _liveRoutePoints.value = emptyList()
    }

    fun selectTerritory(territory: Territory?) {
        _selectedTerritory.value = territory
    }

    fun toggleSimulation(enable: Boolean) {
        gpsTracker.toggleSimulation(enable, gpsTracker.currentLocation.value)
    }

    fun setAntiSpoofing(enabled: Boolean) {
        _antiSpoofingEnabled.value = enabled
    }

    fun setHapticFeedback(enabled: Boolean) {
        _hapticFeedbackEnabled.value = enabled
    }

    fun updateCallsign(newCallsign: String) {
        val trimmed = newCallsign.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateProfile(userProfile.value.copy(callsign = trimmed.take(20)))
        }
    }

    fun updatePrivacyZone(enabled: Boolean, radiusMeters: Int) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.updateProfile(
                current.copy(
                    privacyZoneEnabled = enabled,
                    privacyRadiusMeters = radiusMeters
                )
            )
        }
    }

    fun getLeaderboard(liveTerritoriesCount: Int = territories.value.count { it.isOwnedByPlayer }): List<LeaderboardUser> {
        return repository.getLeaderboardEntries(userProfile.value, liveTerritoriesCount)
    }

    private fun startTimer() {
        runTimerJob?.cancel()
        runTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _elapsedSeconds.value += 1
            }
        }
    }

    private fun onGpsPointReceived(newPoint: GpsLocationPoint) {
        // Privacy zone check
        val profile = userProfile.value
        if (profile.privacyZoneEnabled && GeoUtils.isInsidePrivacyZone(
                newPoint.latitude, newPoint.longitude,
                profile.privacyCenterLat, profile.privacyCenterLng,
                profile.privacyRadiusMeters
            )) {
            // Point is inside privacy zone - mask from tracking
            return
        }

        if (_runState.value == RunState.RUNNING) {
            val currentList = _liveRoutePoints.value
            val lastPoint = currentList.lastOrNull()

            if (lastPoint != null) {
                val deltaDist = GeoUtils.haversineDistanceMeters(
                    lastPoint.latitude, lastPoint.longitude,
                    newPoint.latitude, newPoint.longitude
                )

                // Anti-spoofing / GPS jump filter (reject jumps > 25 m/s = 90 km/h)
                val timeDiffSec = (newPoint.timestamp - lastPoint.timestamp) / 1000.0
                if (_antiSpoofingEnabled.value && timeDiffSec > 0 && (deltaDist / timeDiffSec) > 25.0) {
                    return
                }

                if (deltaDist >= 1.5) {
                    _distanceMeters.value += deltaDist
                    _caloriesBurned.value = GeoUtils.estimateCalories(_distanceMeters.value / 1000.0)

                    // Update live pace
                    if (_distanceMeters.value > 10.0 && _elapsedSeconds.value > 0) {
                        _currentPaceSecPerKm.value = _elapsedSeconds.value / (_distanceMeters.value / 1000.0)
                    }

                    // Territory conquest processing
                    checkTerritoryConquest(newPoint, deltaDist.toFloat())
                } else {
                    updateCurrentSectorIndicator(newPoint)
                }
            } else {
                updateCurrentSectorIndicator(newPoint)
            }
            _liveRoutePoints.value = currentList + newPoint
        }
    }

    private fun resolveOrCreateSector(point: GpsLocationPoint): Territory {
        val existing = territories.value.firstOrNull { GeoUtils.isPointInTerritory(point, it) }
        if (existing != null) return existing
        val newSector = GeoUtils.createSectorForLocation(point.latitude, point.longitude)
        viewModelScope.launch {
            repository.ensureTerritoryExists(newSector)
        }
        return newSector
    }

    private fun updateCurrentSectorIndicator(point: GpsLocationPoint) {
        val inTerritory = resolveOrCreateSector(point)
        _currentSectorProgress.value = ActiveSectorProgress(
            territory = inTerritory,
            progressMeters = territoryProgressMap[inTerritory.id] ?: 0f,
            targetMeters = inTerritory.conquestDistanceRequiredM
        )
    }

    private fun checkTerritoryConquest(point: GpsLocationPoint, distanceTraversed: Float) {
        val inTerritory = resolveOrCreateSector(point)

        // Accumulate progress in this sector
        val progress = (territoryProgressMap[inTerritory.id] ?: 0f) + distanceTraversed
        territoryProgressMap[inTerritory.id] = progress
        _currentSectorProgress.value = ActiveSectorProgress(
            territory = inTerritory,
            progressMeters = progress,
            targetMeters = inTerritory.conquestDistanceRequiredM
        )

        if (progress >= inTerritory.conquestDistanceRequiredM && inTerritory.ownerType != TerritoryOwnerType.PLAYER) {
            // CONQUEST SUCCESS!
            val wasRival = inTerritory.ownerType == TerritoryOwnerType.RIVAL_ALPHA ||
                    inTerritory.ownerType == TerritoryOwnerType.RIVAL_BETA

            viewModelScope.launch {
                val playerName = userProfile.value.callsign
                repository.captureTerritory(inTerritory, playerName)
                _capturedInThisRun.value += 1
                if (wasRival) {
                    _stolenInThisRun.value += 1
                }
                showConquestAlert("${inTerritory.sectorCode}（${inTerritory.name}）を制圧しました！")
                triggerConquestVibration()
            }
            // Reset local tracker for this sector
            territoryProgressMap[inTerritory.id] = 0f
            _currentSectorProgress.value = ActiveSectorProgress(
                territory = inTerritory.copy(ownerType = TerritoryOwnerType.PLAYER),
                progressMeters = 0f,
                targetMeters = inTerritory.conquestDistanceRequiredM
            )
        }
    }

    private fun showConquestAlert(msg: String) {
        _conquestAlertMessage.value = msg
        viewModelScope.launch {
            delay(4000L)
            if (_conquestAlertMessage.value == msg) {
                _conquestAlertMessage.value = null
            }
        }
    }

    private fun triggerHaptic() {
        if (!_hapticFeedbackEnabled.value) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getApplication<Application>().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }

    private fun triggerConquestVibration() {
        if (!_hapticFeedbackEnabled.value) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getApplication<Application>().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            val timings = longArrayOf(0, 100, 100, 200)
            val amplitudes = intArrayOf(0, 255, 0, 255)
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        gpsTracker.stopTracking()
        runTimerJob?.cancel()
    }
}
