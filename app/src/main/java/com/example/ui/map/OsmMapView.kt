package com.example.ui.map

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GpsLocationPoint
import com.example.model.Territory
import com.example.model.TerritoryOwnerType
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.AppleWaterDropLight
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.NeutralTerritory
import com.example.ui.theme.RivalOrange
import com.example.ui.theme.RivalRed
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaterGlassMapHud
import com.example.ui.theme.WaterOceanBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

data class CachedTile(
    val bitmap: ImageBitmap,
    val needsDarkInvert: Boolean
)

/**
 * Bounded LRU memory cache for keyless OpenStreetMap raster tiles
 * with automatic multi-provider fallback.
 */
object TileCache {
    private val lruCache = object : LruCache<String, CachedTile>(160) {}
    private val failedKeys = ConcurrentHashMap<String, Long>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    fun get(key: String): CachedTile? = synchronized(lruCache) { lruCache.get(key) }

    fun put(key: String, tile: CachedTile) {
        synchronized(lruCache) { lruCache.put(key, tile) }
    }

    fun clearFailures() {
        failedKeys.clear()
    }

    suspend fun getOrFetchTile(z: Int, x: Int, y: Int): CachedTile? {
        val maxIdx = (1 shl z)
        if (y < 0 || y >= maxIdx) return null
        val wrappedX = ((x % maxIdx) + maxIdx) % maxIdx
        val key = "$z/$wrappedX/$y"
        get(key)?.let { return it }

        val lastFail = failedKeys[key]
        if (lastFail != null && System.currentTimeMillis() - lastFail < 10_000L) {
            return null
        }

        return withContext(Dispatchers.IO) {
            val providers = listOf(
                "https://tile.openstreetmap.org/$z/$wrappedX/$y.png" to true,
                "https://a.tile.openstreetmap.fr/hot/$z/$wrappedX/$y.png" to true,
                "https://b.tile.openstreetmap.fr/hot/$z/$wrappedX/$y.png" to true
            )
            for ((url, invert) in providers) {
                try {
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "ConquestRunner-Android/1.0")
                        .header("Accept", "image/png,image/*;q=0.8")
                        .build()
                    client.newCall(request).execute().use { response ->
                        val contentType = response.header("Content-Type").orEmpty()
                        if (response.isSuccessful && (contentType.isEmpty() || contentType.startsWith("image/"))) {
                            val bytes = response.body?.bytes()
                            if (bytes != null && bytes.isNotEmpty() && bytes.size <= 2_097_152) {
                                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                if (bitmap != null) {
                                    val cached = CachedTile(bitmap.asImageBitmap(), invert)
                                    put(key, cached)
                                    failedKeys.remove(key)
                                    return@withContext cached
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Try next provider
                }
            }
            failedKeys[key] = System.currentTimeMillis()
            null
        }
    }
}

private val DarkMapColorMatrix = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.35f, -0.55f, -0.12f, 0.0f, 260f,
            -0.30f, -0.50f, -0.12f, 0.0f, 250f,
            -0.22f, -0.38f, -0.14f, 0.0f, 235f,
            0.0f, 0.0f, 0.0f, 1.0f, 0f
        )
    )
)

@Composable
fun OsmMapView(
    centerLat: Double,
    centerLng: Double,
    currentLocation: GpsLocationPoint?,
    routePoints: List<GpsLocationPoint>,
    territories: List<Territory>,
    selectedTerritory: Territory?,
    onTerritoryClick: (Territory) -> Unit,
    modifier: Modifier = Modifier,
    initialZoom: Int = 16,
    topControlsPadding: Dp = 152.dp,
    bottomControlsPadding: Dp = 200.dp,
    followUser: Boolean = false,
    privacyCenterLat: Double? = null,
    privacyCenterLng: Double? = null,
    privacyRadiusM: Int = 200
) {
    val density = LocalDensity.current
    val tileSizePx = remember(density) {
        with(density) { 256.dp.toPx().coerceAtLeast(384f) }
    }

    var mapCenterLat by remember { mutableDoubleStateOf(centerLat) }
    var mapCenterLng by remember { mutableDoubleStateOf(centerLng) }
    var zoomLevel by remember { mutableFloatStateOf(initialZoom.toFloat().coerceIn(12f, 19f)) }
    var isFollowingUser by remember(followUser) { mutableStateOf(followUser) }
    var hasUserPanned by remember { mutableStateOf(false) }
    var canvasWidthPx by remember { mutableFloatStateOf(1080f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1920f) }
    var tileDrawRevision by remember { mutableIntStateOf(0) }
    var manualRetryTick by remember { mutableIntStateOf(0) }
    var tileNetworkUnavailable by remember { mutableStateOf(false) }

    val latestTerritories by rememberUpdatedState(territories)
    val latestOnTerritoryClick by rememberUpdatedState(onTerritoryClick)
    val latestTileSizePx by rememberUpdatedState(tileSizePx)

    val sectorLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
        }
    }

    LaunchedEffect(currentLocation, isFollowingUser) {
        if (currentLocation != null && (isFollowingUser || !hasUserPanned)) {
            mapCenterLat = currentLocation.latitude
            mapCenterLng = currentLocation.longitude
        }
    }

    LaunchedEffect(selectedTerritory?.id) {
        selectedTerritory?.let { t ->
            mapCenterLat = t.centerLat
            mapCenterLng = t.centerLng
        }
    }

    val intZoom = zoomLevel.roundToInt().coerceIn(12, 19)

    // Fetch visible OpenStreetMap tiles off the UI thread whenever viewport changes
    LaunchedEffect(mapCenterLat, mapCenterLng, intZoom, canvasWidthPx, canvasHeightPx, tileSizePx, manualRetryTick) {
        val centerTileX = lonToTileX(mapCenterLng, intZoom)
        val centerTileY = latToTileY(mapCenterLat, intZoom)
        val tilesXCount = (canvasWidthPx / tileSizePx).toInt() + 2
        val tilesYCount = (canvasHeightPx / tileSizePx).toInt() + 2
        val minTileX = (centerTileX - tilesXCount / 2.0).toInt()
        val maxTileX = (centerTileX + tilesXCount / 2.0).toInt()
        val minTileY = (centerTileY - tilesYCount / 2.0).toInt()
        val maxTileY = (centerTileY + tilesYCount / 2.0).toInt()

        val maxIdx = 1 shl intZoom
        var cachedCount = 0
        val missing = mutableListOf<Pair<Int, Int>>()
        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                if (ty !in 0 until maxIdx) continue
                val wrappedX = ((tx % maxIdx) + maxIdx) % maxIdx
                if (TileCache.get("$intZoom/$wrappedX/$ty") != null) {
                    cachedCount++
                } else {
                    missing.add(tx to ty)
                }
            }
        }
        if (missing.isNotEmpty()) {
            val results = coroutineScope {
                missing.map { (tx, ty) ->
                    async { TileCache.getOrFetchTile(intZoom, tx, ty) }
                }.awaitAll()
            }
            val loadedCount = results.count { it != null }
            tileNetworkUnavailable = (cachedCount == 0 && loadedCount == 0)
            if (loadedCount > 0) {
                tileDrawRevision++
            }
        } else {
            tileNetworkUnavailable = false
        }
    }

    Box(modifier = modifier.background(WaterOceanBg)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
                    canvasHeightPx = size.height.toFloat().coerceAtLeast(1f)
                }
                .testTag("osm_map_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        isFollowingUser = false
                        hasUserPanned = true
                        val zoomDelta = if (zoom != 1f) (ln(zoom.toDouble()) / ln(2.0)).toFloat() else 0f
                        zoomLevel = (zoomLevel + zoomDelta).coerceIn(12.0f, 19.0f)

                        val currentZoom = zoomLevel.roundToInt().coerceIn(12, 19)
                        val numTiles = 2.0.pow(currentZoom.toDouble())
                        val degreesPerPixelLng = 360.0 / (numTiles * latestTileSizePx)
                        val latScale = cos(Math.toRadians(mapCenterLat)).coerceAtLeast(0.2)
                        val degreesPerPixelLat = degreesPerPixelLng * latScale

                        mapCenterLng -= pan.x * degreesPerPixelLng
                        mapCenterLat = (mapCenterLat + pan.y * degreesPerPixelLat).coerceIn(-85.0, 85.0)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val tappedCoord = screenToLatLng(
                            tapOffset,
                            size.width.toFloat(),
                            size.height.toFloat(),
                            mapCenterLat,
                            mapCenterLng,
                            zoomLevel.roundToInt().coerceIn(12, 19),
                            latestTileSizePx
                        )
                        val clicked = latestTerritories
                            .filter { it.ownerType != TerritoryOwnerType.NEUTRAL }
                            .firstOrNull { t ->
                                tappedCoord.first in t.minLat..t.maxLat &&
                                    tappedCoord.second in t.minLng..t.maxLng
                            }
                        if (clicked != null) {
                            latestOnTerritoryClick(clicked)
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tileDrawRevision

            val canvasW = size.width
            val canvasH = size.height

            // 1. Tactical dark city road/grid overlay underneath tiles (visible immediately or offline)
            drawTacticalCityGrid(canvasW, canvasH, tileSizePx / 4f)

            // 2. Draw cached map tiles
            val centerTileX = lonToTileX(mapCenterLng, intZoom)
            val centerTileY = latToTileY(mapCenterLat, intZoom)

            val tilesXCount = (canvasW / tileSizePx).toInt() + 2
            val tilesYCount = (canvasH / tileSizePx).toInt() + 2
            val minTileX = (centerTileX - tilesXCount / 2.0).toInt()
            val maxTileX = (centerTileX + tilesXCount / 2.0).toInt()
            val minTileY = (centerTileY - tilesYCount / 2.0).toInt()
            val maxTileY = (centerTileY + tilesYCount / 2.0).toInt()
            val maxIdx = 1 shl intZoom
            val tileDrawSize = tileSizePx.roundToInt() + 1

            for (tx in minTileX..maxTileX) {
                for (ty in minTileY..maxTileY) {
                    if (ty !in 0 until maxIdx) continue
                    val wrappedX = ((tx % maxIdx) + maxIdx) % maxIdx
                    val cached = TileCache.get("$intZoom/$wrappedX/$ty")
                    if (cached != null) {
                        val screenPos = tileToScreenOffset(tx, ty, centerTileX, centerTileY, canvasW, canvasH, tileSizePx)
                        drawImage(
                            image = cached.bitmap,
                            dstOffset = IntOffset(screenPos.x.roundToInt(), screenPos.y.roundToInt()),
                            dstSize = IntSize(tileDrawSize, tileDrawSize),
                            colorFilter = if (cached.needsDarkInvert) DarkMapColorMatrix else null
                        )
                    }
                }
            }

            // 3. Draw Luminous Polygonal Territory Zones (only captured/owned zones)
            territories
                .filter { it.ownerType != TerritoryOwnerType.NEUTRAL }
                .forEach { territory ->
                val strokeColor = when (territory.ownerType) {
                    TerritoryOwnerType.PLAYER -> AppleWaterDrop
                    TerritoryOwnerType.RIVAL_ALPHA -> RivalRed
                    TerritoryOwnerType.RIVAL_BETA -> RivalOrange
                    TerritoryOwnerType.NEUTRAL -> NeutralTerritory
                }
                val isSelected = selectedTerritory?.id == territory.id
                val polygonCoords = buildTerritoryPolygon(territory)
                val screenPoints = polygonCoords.map { (lat, lng) ->
                    latLngToScreen(
                        lat, lng,
                        mapCenterLat, mapCenterLng, intZoom, canvasW, canvasH, tileSizePx
                    )
                }

                if (screenPoints.size >= 3) {
                    val polyPath = Path().apply {
                        moveTo(screenPoints[0].x, screenPoints[0].y)
                        for (i in 1 until screenPoints.size) {
                            lineTo(screenPoints[i].x, screenPoints[i].y)
                        }
                        close()
                    }

                    // Translucent fill
                    drawPath(
                        path = polyPath,
                        color = strokeColor.copy(alpha = if (isSelected) 0.36f else 0.20f),
                        style = Fill
                    )

                    // Outer neon aura glow
                    drawPath(
                        path = polyPath,
                        color = strokeColor.copy(alpha = if (isSelected) 0.48f else 0.28f),
                        style = Stroke(width = if (isSelected) 12f else 8f, join = StrokeJoin.Round)
                    )

                    // Crisp inner bright perimeter
                    drawPath(
                        path = polyPath,
                        color = if (isSelected) Color.White else strokeColor.copy(alpha = 0.95f),
                        style = Stroke(width = if (isSelected) 3.5f else 2.2f, join = StrokeJoin.Round)
                    )

                    // Glowing vertex nodes at polygon corners (matching mockup dots)
                    val topLeft = screenPoints.first()
                    val spanPx = abs(screenPoints[screenPoints.size / 2].x - topLeft.x)
                    if (spanPx > 32f && territory.ownerType != TerritoryOwnerType.NEUTRAL) {
                        screenPoints.forEachIndexed { idx, pt ->
                            if (idx % 2 == 0 || isSelected) {
                                drawCircle(
                                    color = strokeColor.copy(alpha = 0.45f),
                                    radius = 6f,
                                    center = pt
                                )
                                drawCircle(
                                    color = if (territory.ownerType == TerritoryOwnerType.PLAYER) Color.White else strokeColor,
                                    radius = 3.2f,
                                    center = pt
                                )
                            }
                        }
                    }

                    // Center Shield + Crown Emblem (when zone isn't covered by player marker or zoomed out)
                    val centerScreen = latLngToScreen(
                        territory.centerLat, territory.centerLng,
                        mapCenterLat, mapCenterLng, intZoom, canvasW, canvasH, tileSizePx
                    )
                    if (spanPx > 64f) {
                        if (territory.ownerType != TerritoryOwnerType.NEUTRAL) {
                            drawShieldCrownEmblem(centerScreen, strokeColor, sizePx = (spanPx * 0.22f).coerceIn(24f, 40f))
                        } else {
                            drawIntoCanvas { canvas ->
                                sectorLabelPaint.color = strokeColor.copy(alpha = 0.7f).toArgb()
                                sectorLabelPaint.textSize = (spanPx * 0.14f).coerceIn(18f, 26f)
                                canvas.nativeCanvas.drawText(
                                    territory.sectorCode,
                                    centerScreen.x,
                                    centerScreen.y + sectorLabelPaint.textSize * 0.35f,
                                    sectorLabelPaint
                                )
                            }
                        }
                    }
                }
            }

            // 4. Draw Live Route Polyline with glowing blue trail + terminal node
            if (routePoints.size > 1) {
                val path = Path()
                var lastScreenPt = Offset.Zero
                routePoints.forEachIndexed { index, pt ->
                    val screenPt = latLngToScreen(
                        pt.latitude, pt.longitude,
                        mapCenterLat, mapCenterLng, intZoom, canvasW, canvasH, tileSizePx
                    )
                    if (index == 0) path.moveTo(screenPt.x, screenPt.y)
                    else path.lineTo(screenPt.x, screenPt.y)
                    lastScreenPt = screenPt
                }
                drawPath(
                    path = path,
                    color = AppleWaterDrop.copy(alpha = 0.32f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.9f),
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = Color.White,
                    radius = 9f,
                    center = lastScreenPt
                )
                drawCircle(
                    color = AppleWaterDrop,
                    radius = 6f,
                    center = lastScreenPt
                )
            }

            // 5. Draw Privacy Zone circle if configured
            if (privacyCenterLat != null && privacyCenterLng != null) {
                val privacyScreen = latLngToScreen(
                    privacyCenterLat, privacyCenterLng,
                    mapCenterLat, mapCenterLng, intZoom, canvasW, canvasH, tileSizePx
                )
                drawCircle(
                    color = Color(0x286366F1),
                    radius = 52f,
                    center = privacyScreen
                )
                drawCircle(
                    color = Color(0xFF818CF8),
                    radius = 52f,
                    center = privacyScreen,
                    style = Stroke(width = 1.8f)
                )
            }

            // 6. Draw Center Player Location Pin Marker only when GPS/demo location is active
            currentLocation?.let { loc ->
                val playerScreen = latLngToScreen(
                    loc.latitude, loc.longitude,
                    mapCenterLat, mapCenterLng, intZoom, canvasW, canvasH, tileSizePx
                )
                drawPlayerRunnerPin(playerScreen)
            }
        }

        // Top-Right Circular Frosted Crosshair Recenter Button (matching mockup)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = topControlsPadding, end = 16.dp)
        ) {
            val btnShape = CircleShape
            IconButton(
                onClick = {
                    isFollowingUser = true
                    hasUserPanned = false
                    val targetLat = currentLocation?.latitude ?: centerLat
                    val targetLng = currentLocation?.longitude ?: centerLng
                    mapCenterLat = targetLat
                    mapCenterLng = targetLng
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(46.dp)
                    .clip(btnShape)
                    .background(if (isFollowingUser) Color(0xD61A2B44) else Color(0xCE121B2B))
                    .border(
                        width = 1.25.dp,
                        color = if (isFollowingUser) AppleWaterDrop else Color(0x40FFFFFF),
                        shape = btnShape
                    )
                    .testTag("leaflet_recenter_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "現在地に移動",
                    tint = if (isFollowingUser) AppleWaterDropLight else Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Subtle offline tile retry pill on bottom-left only if tile network is unreachable
        if (tileNetworkUnavailable) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = bottomControlsPadding, start = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(WaterGlassMapHud)
                    .border(1.dp, CyberDarkBorder, RoundedCornerShape(18.dp))
                    .clickable {
                        TileCache.clearFailures()
                        manualRetryTick++
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "地図タイルを再読込",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "再読込",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Middle-Right Vertical Frosted Zoom Pill (+ / -) matching mockup
        val zoomShape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = bottomControlsPadding, end = 16.dp)
                .width(44.dp)
                .clip(zoomShape)
                .background(Color(0xCE121B2B))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color(0x22FFFFFF))),
                    zoomShape
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable { zoomLevel = (zoomLevel + 1.0f).coerceAtMost(19.0f) }
                    .testTag("leaflet_zoom_in_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "拡大",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(1.dp)
                    .background(Color(0x33FFFFFF))
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable { zoomLevel = (zoomLevel - 1.0f).coerceAtLeast(12.0f) }
                    .testTag("leaflet_zoom_out_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "縮小",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Generates deterministic 10-vertex organic polygon around a territory cell
 * so zones look like tactical city districts rather than plain squares.
 */
private fun buildTerritoryPolygon(t: Territory): List<Pair<Double, Double>> {
    val cLat = t.centerLat
    val cLng = t.centerLng
    val halfLat = (t.maxLat - t.minLat) * 0.47
    val halfLng = (t.maxLng - t.minLng) * 0.47
    val seed = abs(t.id.hashCode())
    val vertices = 10
    val pts = ArrayList<Pair<Double, Double>>(vertices)
    for (i in 0 until vertices) {
        val angle = (2.0 * PI * i / vertices) + ((seed % 17) * 0.03)
        val jitter = 0.80 + (((seed + i * 37) % 100) / 100.0) * 0.24
        val lat = cLat + sin(angle) * halfLat * jitter
        val lng = cLng + cos(angle) * halfLng * jitter
        pts.add(lat to lng)
    }
    return pts
}

private fun DrawScope.drawShieldCrownEmblem(center: Offset, accentColor: Color, sizePx: Float) {
    val halfW = sizePx * 0.45f
    val halfH = sizePx * 0.52f
    val shieldPath = Path().apply {
        moveTo(center.x, center.y - halfH)
        lineTo(center.x + halfW, center.y - halfH * 0.65f)
        lineTo(center.x + halfW * 0.86f, center.y + halfH * 0.22f)
        quadraticTo(center.x, center.y + halfH, center.x, center.y + halfH)
        quadraticTo(center.x, center.y + halfH, center.x - halfW * 0.86f, center.y + halfH * 0.22f)
        lineTo(center.x - halfW, center.y - halfH * 0.65f)
        close()
    }
    drawPath(
        path = shieldPath,
        color = accentColor.copy(alpha = 0.88f),
        style = Fill
    )
    drawPath(
        path = shieldPath,
        color = Color.White.copy(alpha = 0.9f),
        style = Stroke(width = 2.2f, join = StrokeJoin.Round)
    )

    // Mini white crown inside shield
    val cw = halfW * 0.52f
    val ch = halfH * 0.34f
    val cy = center.y + halfH * 0.05f
    val crownPath = Path().apply {
        moveTo(center.x - cw, cy + ch)
        lineTo(center.x - cw, cy - ch * 0.4f)
        lineTo(center.x - cw * 0.45f, cy + ch * 0.1f)
        lineTo(center.x, cy - ch)
        lineTo(center.x + cw * 0.45f, cy + ch * 0.1f)
        lineTo(center.x + cw, cy - ch * 0.4f)
        lineTo(center.x + cw, cy + ch)
        close()
    }
    drawPath(path = crownPath, color = Color.White, style = Fill)
}

private fun DrawScope.drawPlayerRunnerPin(basePoint: Offset) {
    // Concentric radar ripples on the ground
    drawCircle(
        color = AppleWaterDrop.copy(alpha = 0.16f),
        radius = 52f,
        center = basePoint
    )
    drawCircle(
        color = AppleWaterDrop.copy(alpha = 0.28f),
        radius = 30f,
        center = basePoint
    )

    // Teardrop pin floating above basePoint
    val headCenter = Offset(basePoint.x, basePoint.y - 26f)
    val pinRadius = 21f
    val pinPath = Path().apply {
        moveTo(basePoint.x, basePoint.y)
        cubicTo(
            basePoint.x - pinRadius * 0.95f, basePoint.y - 12f,
            headCenter.x - pinRadius, headCenter.y + 8f,
            headCenter.x - pinRadius, headCenter.y
        )
        cubicTo(
            headCenter.x - pinRadius, headCenter.y - pinRadius * 1.15f,
            headCenter.x + pinRadius, headCenter.y - pinRadius * 1.15f,
            headCenter.x + pinRadius, headCenter.y
        )
        cubicTo(
            headCenter.x + pinRadius, headCenter.y + 8f,
            basePoint.x + pinRadius * 0.95f, basePoint.y - 12f,
            basePoint.x, basePoint.y
        )
        close()
    }

    drawPath(
        path = pinPath,
        color = AppleWaterDrop.copy(alpha = 0.45f),
        style = Stroke(width = 7f, join = StrokeJoin.Round)
    )
    drawPath(
        path = pinPath,
        color = Color(0xFF0A1B33),
        style = Fill
    )
    drawPath(
        path = pinPath,
        color = Color.White,
        style = Stroke(width = 2.6f, join = StrokeJoin.Round)
    )

    // Stylized white running figure inside the pin
    val cx = headCenter.x
    val cy = headCenter.y
    drawCircle(color = Color.White, radius = 3.2f, center = Offset(cx + 3f, cy - 8f))
    val runnerStroke = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val runnerPath = Path().apply {
        // Torso + front/back legs + arms
        moveTo(cx + 2f, cy - 4f)
        lineTo(cx - 1f, cy + 3f)
        lineTo(cx + 5f, cy + 7f)
        lineTo(cx + 4f, cy + 12f)
        moveTo(cx - 1f, cy + 3f)
        lineTo(cx - 6f, cy + 9f)
        lineTo(cx - 10f, cy + 8f)
        moveTo(cx + 2f, cy - 3f)
        lineTo(cx + 8f, cy - 1f)
        moveTo(cx + 2f, cy - 3f)
        lineTo(cx - 5f, cy - 2f)
        lineTo(cx - 7f, cy + 2f)
    }
    drawPath(path = runnerPath, color = Color.White, style = runnerStroke)
}

private fun DrawScope.drawTacticalCityGrid(width: Float, height: Float, stepPx: Float) {
    val step = stepPx.coerceAtLeast(48f)
    var x = 0f
    while (x < width) {
        drawLine(
            color = Color(0xFF101929),
            start = Offset(x, 0f),
            end = Offset(x, height),
            strokeWidth = 1f
        )
        x += step
    }
    var y = 0f
    while (y < height) {
        drawLine(
            color = Color(0xFF101929),
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1f
        )
        y += step
    }
}

private fun lonToTileX(lon: Double, zoom: Int): Double {
    return (lon + 180.0) / 360.0 * (1 shl zoom)
}

private fun latToTileY(lat: Double, zoom: Int): Double {
    val rad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - asinh(tan(rad)) / PI) / 2.0 * (1 shl zoom)
}

private fun tileXToLon(x: Double, zoom: Int): Double {
    return x / (1 shl zoom) * 360.0 - 180.0
}

private fun tileYToLat(y: Double, zoom: Int): Double {
    val n = PI - 2.0 * PI * y / (1 shl zoom)
    return Math.toDegrees(kotlin.math.atan(sinh(n)))
}

private fun latLngToScreen(
    lat: Double,
    lon: Double,
    centerLat: Double,
    centerLon: Double,
    zoom: Int,
    canvasW: Float,
    canvasH: Float,
    tileSizePx: Float
): Offset {
    val cTileX = lonToTileX(centerLon, zoom)
    val cTileY = latToTileY(centerLat, zoom)

    val pTileX = lonToTileX(lon, zoom)
    val pTileY = latToTileY(lat, zoom)

    val px = (canvasW / 2f) + ((pTileX - cTileX) * tileSizePx).toFloat()
    val py = (canvasH / 2f) + ((pTileY - cTileY) * tileSizePx).toFloat()

    return Offset(px, py)
}

private fun tileToScreenOffset(
    tileX: Int,
    tileY: Int,
    centerTileX: Double,
    centerTileY: Double,
    canvasW: Float,
    canvasH: Float,
    tileSizePx: Float
): Offset {
    val px = (canvasW / 2f) + ((tileX - centerTileX) * tileSizePx).toFloat()
    val py = (canvasH / 2f) + ((tileY - centerTileY) * tileSizePx).toFloat()
    return Offset(px, py)
}

private fun screenToLatLng(
    offset: Offset,
    canvasW: Float,
    canvasH: Float,
    centerLat: Double,
    centerLon: Double,
    zoom: Int,
    tileSizePx: Float
): Pair<Double, Double> {
    val cTileX = lonToTileX(centerLon, zoom)
    val cTileY = latToTileY(centerLat, zoom)

    val pTileX = cTileX + (offset.x - (canvasW / 2f)) / tileSizePx
    val pTileY = cTileY + (offset.y - (canvasH / 2f)) / tileSizePx

    val lon = tileXToLon(pTileX, zoom)
    val lat = tileYToLat(pTileY, zoom)
    return Pair(lat, lon)
}
