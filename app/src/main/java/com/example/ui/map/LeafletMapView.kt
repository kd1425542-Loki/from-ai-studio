package com.example.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.GpsLocationPoint
import com.example.model.Territory

/**
 * Interactive dark-matter map interface rendering CARTO/OpenStreetMap tiles,
 * polygonal glowing territory zones, route polylines, and the player runner pin marker.
 */
@Composable
fun LeafletMapView(
    centerLat: Double,
    centerLng: Double,
    currentLocation: GpsLocationPoint?,
    routePoints: List<GpsLocationPoint>,
    territories: List<Territory>,
    selectedTerritory: Territory?,
    onTerritoryClick: (Territory) -> Unit,
    modifier: Modifier = Modifier,
    zoomLevel: Int = 16,
    topControlsPadding: Dp = 152.dp,
    bottomControlsPadding: Dp = 200.dp,
    followUser: Boolean = false
) {
    OsmMapView(
        centerLat = centerLat,
        centerLng = centerLng,
        currentLocation = currentLocation,
        routePoints = routePoints,
        territories = territories,
        selectedTerritory = selectedTerritory,
        onTerritoryClick = onTerritoryClick,
        modifier = modifier,
        initialZoom = zoomLevel,
        topControlsPadding = topControlsPadding,
        bottomControlsPadding = bottomControlsPadding,
        followUser = followUser
    )
}
