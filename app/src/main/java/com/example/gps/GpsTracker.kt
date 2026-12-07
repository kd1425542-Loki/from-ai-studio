package com.example.gps

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.example.model.GpsLocationPoint
import com.example.model.GpsSignalQuality
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

class GpsTracker(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _currentLocation = MutableStateFlow<GpsLocationPoint?>(null)
    val currentLocation: StateFlow<GpsLocationPoint?> = _currentLocation.asStateFlow()

    private val _signalQuality = MutableStateFlow(GpsSignalQuality.SEARCHING)
    val signalQuality: StateFlow<GpsSignalQuality> = _signalQuality.asStateFlow()

    private val _isSimulating = MutableStateFlow(false)
    val isSimulating: StateFlow<Boolean> = _isSimulating.asStateFlow()

    private var locationCallback: LocationCallback? = null
    private var isTracking = false
    private var simulationJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    // Default reference coordinates (San Francisco Embarcadero / Market St running corridor)
    private var simCenterLat = 37.7885
    private var simCenterLng = -122.3995
    private var simAngle = 0.0

    private val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500L)
        .setMinUpdateIntervalMillis(1000L)
        .setMinUpdateDistanceMeters(1.0f)
        .build()

    @SuppressLint("MissingPermission")
    fun startTracking(hasPermission: Boolean) {
        if (isTracking) return
        isTracking = true

        if (!hasPermission) {
            _signalQuality.value = GpsSignalQuality.SEARCHING
            return
        }

        try {
            locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    if (_isSimulating.value) return
                    val location = result.lastLocation ?: return
                    handleNewLocation(location)
                }
            }

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback as LocationCallback,
                Looper.getMainLooper()
            )

            // Also request last known location immediately
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && !_isSimulating.value && _currentLocation.value == null) {
                    handleNewLocation(loc)
                }
            }
        } catch (e: SecurityException) {
            _signalQuality.value = GpsSignalQuality.SEARCHING
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchInitialLocation(hasPermission: Boolean) {
        if (!hasPermission || _isSimulating.value || _currentLocation.value != null) return
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && !_isSimulating.value && _currentLocation.value == null) {
                    handleNewLocation(loc)
                }
            }
        } catch (_: SecurityException) {
            _signalQuality.value = GpsSignalQuality.SEARCHING
        }
    }

    fun stopTracking() {
        isTracking = false
        stopSimulation()
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
        }
    }

    private fun handleNewLocation(location: Location) {
        val accuracy = location.accuracy
        val speed = if (location.hasSpeed()) location.speed else 0.0f

        val quality = when {
            accuracy < 8f -> GpsSignalQuality.EXCELLENT
            accuracy < 18f -> GpsSignalQuality.GOOD
            accuracy < 35f -> GpsSignalQuality.WEAK
            else -> GpsSignalQuality.SEARCHING
        }
        _signalQuality.value = quality

        // Reject severe GPS jitter/teleportation (> 40m accuracy)
        if (accuracy > 40f) return

        val point = GpsLocationPoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = location.altitude,
            accuracy = accuracy,
            speed = speed,
            timestamp = location.time
        )
        _currentLocation.value = point
        simCenterLat = location.latitude
        simCenterLng = location.longitude
    }

    /**
     * Toggles a realistic simulated outdoor jog.
     * Moves ~3.0 meters/sec (10.8 km/h, 5'33" pace) in a tactical conquest patrol route.
     */
    fun toggleSimulation(enable: Boolean, baseLocation: GpsLocationPoint? = null) {
        _isSimulating.value = enable
        if (enable) {
            baseLocation?.let {
                simCenterLat = it.latitude
                simCenterLng = it.longitude
            }
            startSimulation()
        } else {
            stopSimulation()
        }
    }

    private fun startSimulation() {
        stopSimulation()
        _signalQuality.value = GpsSignalQuality.EXCELLENT
        simulationJob = scope.launch {
            // Patrol route radius ~ 250m
            val latRadius = 0.0022
            val lngRadius = 0.0028

            while (isActive && _isSimulating.value) {
                simAngle += 0.045
                // Lissajous-like figure-eight running route across multiple grid cells
                val lat = simCenterLat + (latRadius * sin(simAngle))
                val lng = simCenterLng + (lngRadius * sin(simAngle * 2) * 0.5 + lngRadius * cos(simAngle) * 0.5)

                _currentLocation.value = GpsLocationPoint(
                    latitude = lat,
                    longitude = lng,
                    accuracy = 4.0f,
                    speed = 3.2f, // approx 11.5 km/h
                    timestamp = System.currentTimeMillis()
                )
                delay(1200L)
            }
        }
    }

    private fun stopSimulation() {
        simulationJob?.cancel()
        simulationJob = null
    }
}
