package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.gps.GeoUtils
import com.example.model.RunState
import com.example.model.TerritoryOwnerType
import com.example.ui.RunWarsViewModel
import com.example.ui.components.ConquestAlertBanner
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiveRunGpsStatusPill
import com.example.ui.components.SectorProgressBanner
import com.example.ui.components.TelemetrySummaryPillCard
import com.example.ui.components.TerritoryDetailSheet
import com.example.ui.map.LeafletMapView
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.RivalOrange
import com.example.ui.theme.RivalRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaterGlassMapHud
import com.example.ui.theme.WaterOceanBg
import java.util.Locale

@Composable
fun LiveRunScreen(
    viewModel: RunWarsViewModel,
    onRunFinished: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(hasLocationPermission) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            viewModel.refreshCurrentLocation(true)
        }
    }

    val runState by viewModel.runState.collectAsState()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsState()
    val distanceMeters by viewModel.distanceMeters.collectAsState()
    val routePoints by viewModel.liveRoutePoints.collectAsState()
    val territories by viewModel.territories.collectAsState()
    val selectedTerritory by viewModel.selectedTerritory.collectAsState()
    val conquestAlert by viewModel.conquestAlertMessage.collectAsState()
    val currentSectorProgress by viewModel.currentSectorProgress.collectAsState()
    val lastCompletedRun by viewModel.lastCompletedRun.collectAsState()
    val runsHistory by viewModel.runsHistory.collectAsState()

    val currentLocation by viewModel.gpsTracker.currentLocation.collectAsState()
    val signalQuality by viewModel.gpsTracker.signalQuality.collectAsState()
    val isSimulating by viewModel.gpsTracker.isSimulating.collectAsState()
    val capturedCount by viewModel.capturedInThisRun.collectAsState()

    var showFinishConfirmDialog by remember { mutableStateOf(false) }
    var showDemoPromptDialog by remember { mutableStateOf(false) }

    LaunchedEffect(runState) {
        if (runState == RunState.FINISHED) {
            onRunFinished()
        }
    }

    val topOffset = contentPadding.calculateTopPadding() + 6.dp
    val bottomOffset = contentPadding.calculateBottomPadding() + 10.dp
    val zoomBottomPadding = when {
        selectedTerritory != null -> bottomOffset + 380.dp
        runState != RunState.IDLE && currentSectorProgress != null -> bottomOffset + 236.dp
        else -> bottomOffset + 168.dp
    }

    val ownedCount = territories.count { it.ownerType == TerritoryOwnerType.PLAYER }
    val ownedAreaKm2 = ownedCount * 0.03
    val isRunActive = runState == RunState.RUNNING || runState == RunState.PAUSED

    val latestRecord = lastCompletedRun ?: runsHistory.firstOrNull()
    val displayDistanceKm = if (isRunActive) {
        distanceMeters / 1000.0
    } else {
        (latestRecord?.distanceMeters ?: 0.0) / 1000.0
    }
    val displayDurationSec = if (isRunActive) {
        elapsedSeconds
    } else {
        latestRecord?.durationSeconds ?: 0L
    }

    Box(modifier = modifier.fillMaxSize().background(WaterOceanBg)) {
        val mapLat = currentLocation?.latitude ?: 37.7885
        val mapLng = currentLocation?.longitude ?: -122.3995

        // Full-bleed dark polygon territory map extending beneath header & bottom dock
        LeafletMapView(
            centerLat = mapLat,
            centerLng = mapLng,
            currentLocation = currentLocation,
            routePoints = routePoints,
            territories = territories,
            selectedTerritory = selectedTerritory,
            onTerritoryClick = { territory ->
                viewModel.selectTerritory(territory)
            },
            topControlsPadding = topOffset,
            bottomControlsPadding = zoomBottomPadding,
            followUser = runState == RunState.RUNNING,
            modifier = Modifier.fillMaxSize()
        )

        // Top-left Live Run / GPS pill (sits opposite top-right circular recenter button)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = topOffset, start = 16.dp, end = 76.dp)
        ) {
            LiveRunGpsStatusPill(
                isRunning = runState == RunState.RUNNING,
                isSimulating = isSimulating,
                quality = signalQuality,
                onToggleDemo = { viewModel.toggleSimulation(!isSimulating) }
            )

            ConquestAlertBanner(
                visible = conquestAlert != null,
                message = conquestAlert ?: ""
            )

            if (!hasLocationPermission && !isSimulating && runState == RunState.IDLE) {
                Spacer(modifier = Modifier.height(8.dp))
                val warnShape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .clip(warnShape)
                        .background(WaterGlassMapHud)
                        .border(1.dp, AppleWaterDrop.copy(alpha = 0.45f), warnShape)
                        .clickable { viewModel.toggleSimulation(true) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("quick_enable_demo_btn"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = AppleWaterDrop,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "タップでデモGPSをON",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom Floating HUD Stack: Telemetry Pill Card + Glowing START RUN Pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = bottomOffset, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            selectedTerritory?.let { territory ->
                TerritoryDetailSheet(
                    territory = territory,
                    onClose = { viewModel.selectTerritory(null) },
                    onConquerShortcut = {
                        viewModel.selectTerritory(null)
                        if (runState == RunState.IDLE) {
                            if (!hasLocationPermission && !isSimulating) {
                                showDemoPromptDialog = true
                            } else {
                                viewModel.startRun(hasLocationPermission)
                            }
                        }
                    }
                )
            }

            if (isRunActive) {
                currentSectorProgress?.let { progress ->
                    SectorProgressBanner(sectorProgress = progress)
                }
            }

            // 3-Column Glass Telemetry Summary Card (Distance / Duration / Area)
            TelemetrySummaryPillCard(
                distanceKmText = String.format(Locale.US, "%.1f", displayDistanceKm),
                durationText = GeoUtils.formatDuration(displayDurationSec),
                areaKm2Text = String.format(Locale.US, "%.2f", ownedAreaKm2)
            )

            // Glowing Glass Pill CTA Button
            when (runState) {
                RunState.IDLE -> {
                    LiquidGlassButton(
                        text = "START RUN",
                        onClick = {
                            if (!hasLocationPermission && !isSimulating) {
                                showDemoPromptDialog = true
                            } else {
                                viewModel.startRun(hasLocationPermission)
                            }
                        },
                        accentColor = AppleWaterDrop,
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        height = 58.dp,
                        showChevron = true,
                        italicTitle = true,
                        testTag = "start_run_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                RunState.RUNNING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassButton(
                            text = "PAUSE",
                            onClick = { viewModel.pauseRun() },
                            accentColor = RivalOrange,
                            icon = Icons.Default.Pause,
                            height = 56.dp,
                            italicTitle = true,
                            testTag = "pause_run_button",
                            modifier = Modifier.weight(1f)
                        )
                        LiquidGlassButton(
                            text = "FINISH",
                            onClick = { showFinishConfirmDialog = true },
                            accentColor = RivalRed,
                            icon = Icons.Default.Stop,
                            height = 56.dp,
                            italicTitle = true,
                            testTag = "finish_run_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                RunState.PAUSED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassButton(
                            text = "RESUME",
                            onClick = { viewModel.resumeRun() },
                            accentColor = AppleWaterDrop,
                            icon = Icons.Default.PlayArrow,
                            height = 56.dp,
                            italicTitle = true,
                            testTag = "resume_run_button",
                            modifier = Modifier.weight(1f)
                        )
                        LiquidGlassButton(
                            text = "FINISH",
                            onClick = { showFinishConfirmDialog = true },
                            accentColor = RivalRed,
                            icon = Icons.Default.Stop,
                            height = 56.dp,
                            italicTitle = true,
                            testTag = "finish_run_paused_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                RunState.FINISHED -> {}
            }
        }
    }

    if (showFinishConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showFinishConfirmDialog = false },
            containerColor = Color(0xFF121C2D),
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("ランを終了しますか？", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "走行距離 ${String.format(Locale.US, "%.2f", distanceMeters / 1000.0)} km・制圧 ${capturedCount} エリアを保存して結果を表示します。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinishConfirmDialog = false
                        viewModel.finishRun()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = RivalRed)
                ) {
                    Text("終了して保存", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFinishConfirmDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = AppleWaterDrop)
                ) {
                    Text("走り続ける")
                }
            }
        )
    }

    if (showDemoPromptDialog) {
        AlertDialog(
            onDismissRequest = { showDemoPromptDialog = false },
            containerColor = Color(0xFF121C2D),
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("位置情報が未許可です", fontWeight = FontWeight.Bold) },
            text = {
                Text("屋内テストやエミュレータ環境では「デモ走行」をONにすると、自動でルートを走って陣地制圧を体験できます。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDemoPromptDialog = false
                        viewModel.toggleSimulation(true)
                        viewModel.startRun(hasLocationPermission)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = AppleWaterDrop)
                ) {
                    Text("デモ走行で開始", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDemoPromptDialog = false
                        viewModel.startRun(hasLocationPermission)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text("そのまま開始")
                }
            }
        )
    }
}
