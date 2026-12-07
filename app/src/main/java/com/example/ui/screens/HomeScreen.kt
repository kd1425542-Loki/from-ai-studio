package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gps.GeoUtils
import com.example.model.RunState
import com.example.model.Territory
import com.example.model.TerritoryOwnerType
import com.example.ui.RunWarsViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.BeRealBlack
import com.example.ui.theme.BeRealWhite
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceElevated
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.RivalOrange
import com.example.ui.theme.RivalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: RunWarsViewModel,
    onNavigateToRun: () -> Unit,
    onNavigateToTerritories: () -> Unit,
    onSelectTerritoryAndNavigate: (Territory) -> Unit = { onNavigateToTerritories() },
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val profile by viewModel.userProfile.collectAsState()
    val territories by viewModel.territories.collectAsState()
    val runState by viewModel.runState.collectAsState()
    val distanceMeters by viewModel.distanceMeters.collectAsState()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsState()

    val myTerritoriesCount = territories.count { it.ownerType == TerritoryOwnerType.PLAYER }
    val rivalAlphaCount = territories.count { it.ownerType == TerritoryOwnerType.RIVAL_ALPHA }
    val rivalBetaCount = territories.count { it.ownerType == TerritoryOwnerType.RIVAL_BETA }
    val isRunActive = runState == RunState.RUNNING || runState == RunState.PAUSED

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // BeReal-style Feed Post Author Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CyberDarkSurfaceElevated)
                        .border(1.5.dp, BeRealWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.callsign.take(1).uppercase(Locale.US),
                        color = BeRealWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = profile.callsign,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isRunActive) "ランニング計測中 • ライブ" else "周辺 ${territories.size} エリア • いつでも出発可能",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            // BeReal-style live/status pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isRunActive) NeonGreen.copy(alpha = 0.2f) else CyberDarkSurface)
                    .border(1.dp, if (isRunActive) NeonGreen else CyberDarkBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isRunActive) "LIVE" else "Lv.${profile.level}",
                    color = if (isRunActive) NeonGreen else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // BeReal Signature Dual-Camera Style Hero Card (Territory Radar + Top-Left PiP Self Window)
        Column(modifier = Modifier.fillMaxWidth()) {
            val frameShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(224.dp)
                    .clip(frameShape)
                    .background(Color(0xFF121215))
                    .border(1.dp, CyberDarkBorder, frameShape)
                    .clickable { onNavigateToTerritories() }
            ) {
                // Main canvas: minimalist dark sector grid visualization (no fake images)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 5
                    val rows = 3
                    val padX = 24.dp.toPx()
                    val padY = 22.dp.toPx()
                    val gap = 10.dp.toPx()
                    val cellW = (size.width - padX * 2 - gap * (cols - 1)) / cols
                    val cellH = (size.height - padY * 2 - gap * (rows - 1)) / rows

                    territories.take(cols * rows).forEachIndexed { idx, t ->
                        val col = idx % cols
                        val row = idx / cols
                        val left = padX + col * (cellW + gap)
                        val top = padY + row * (cellH + gap)
                        val fillColor = when (t.ownerType) {
                            TerritoryOwnerType.PLAYER -> AppleWaterDrop.copy(alpha = 0.42f)
                            TerritoryOwnerType.RIVAL_ALPHA -> RivalRed.copy(alpha = 0.36f)
                            TerritoryOwnerType.RIVAL_BETA -> RivalOrange.copy(alpha = 0.36f)
                            TerritoryOwnerType.NEUTRAL -> Color(0xFF232328)
                        }
                        val strokeColor = when (t.ownerType) {
                            TerritoryOwnerType.PLAYER -> AppleWaterDrop
                            TerritoryOwnerType.RIVAL_ALPHA -> RivalRed
                            TerritoryOwnerType.RIVAL_BETA -> RivalOrange
                            TerritoryOwnerType.NEUTRAL -> Color(0xFF3A3A40)
                        }
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(left, top),
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        drawRoundRect(
                            color = strokeColor.copy(alpha = 0.65f),
                            topLeft = Offset(left, top),
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                // BeReal Iconic Top-Left PiP Selfie/Stats Window with thick black border
                val pipShape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .width(96.dp)
                        .clip(pipShape)
                        .background(Color(0xFF1F1F24))
                        .border(2.5.dp, BeRealBlack, pipShape)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(AppleWaterDrop.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = BeRealWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$myTerritoriesCount",
                        color = BeRealWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "保有エリア",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Subtle bottom-right map tap pill inside the frame
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BeRealBlack.copy(alpha = 0.78f))
                        .border(1.dp, CyberDarkBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = BeRealWhite,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "マップを開く",
                        color = BeRealWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // BeReal Caption directly below the frame
            Text(
                text = "走って、エリアを制圧しよう",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "エリア内を120m走ると自分の領地になります",
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // BeReal High-Contrast Pure White Primary CTA Pill
        val ctaText = if (isRunActive) {
            val distKm = String.format(Locale.US, "%.2f", distanceMeters / 1000.0)
            val timeStr = GeoUtils.formatDuration(elapsedSeconds)
            "計測中のランに戻る ($distKm km • $timeStr)"
        } else {
            "ランを開始する"
        }
        LiquidGlassButton(
            text = ctaText,
            onClick = onNavigateToRun,
            accentColor = BeRealWhite,
            icon = if (isRunActive) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Default.PlayArrow,
            height = 54.dp,
            testTag = "home_start_run_btn",
            modifier = Modifier.fillMaxWidth()
        )

        // Clean BeReal Charcoal Summary Card
        val totalClaimed = (myTerritoriesCount + rivalAlphaCount + rivalBetaCount).coerceAtLeast(1)
        CyberCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BeRealMetricItem(
                        label = "保有エリア",
                        value = "$myTerritoriesCount",
                        accent = AppleWaterDrop,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(CyberDarkBorder)
                    )
                    BeRealMetricItem(
                        label = "累計距離",
                        value = "${String.format(Locale.US, "%.1f", profile.totalDistanceKm)} km",
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(CyberDarkBorder)
                    )
                    BeRealMetricItem(
                        label = "次のレベル",
                        value = "${((profile.currentXp.toFloat() / profile.xpForNextLevel.toFloat()).coerceIn(0f, 1f) * 100).toInt()}%",
                        accent = NeonGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF2C2C2E))
                ) {
                    val playerWeight = (myTerritoriesCount.toFloat() / totalClaimed).coerceAtLeast(0.05f)
                    val rivalAWeight = (rivalAlphaCount.toFloat() / totalClaimed).coerceAtLeast(0.05f)
                    val rivalBWeight = (rivalBetaCount.toFloat() / totalClaimed).coerceAtLeast(0.05f)

                    Box(modifier = Modifier.weight(playerWeight).fillMaxSize().background(AppleWaterDrop))
                    Box(modifier = Modifier.weight(rivalAWeight).fillMaxSize().background(RivalRed))
                    Box(modifier = Modifier.weight(rivalBWeight).fillMaxSize().background(RivalOrange))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BeRealLegendDot(color = AppleWaterDrop, label = "あなた $myTerritoriesCount")
                    BeRealLegendDot(color = RivalRed, label = "Vortex $rivalAlphaCount")
                    BeRealLegendDot(color = RivalOrange, label = "Solaris $rivalBetaCount")
                }
            }
        }

        // Clean Shortcut Row Card to Map
        CyberCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { onNavigateToTerritories() }
                .testTag("view_all_sectors_btn"),
            cornerRadius = 20.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CyberDarkSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            tint = BeRealWhite,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "エリアマップを見る",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "周辺の ${territories.size} エリアの戦況を確認",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "マップへ移動",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun BeRealMetricItem(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = accent,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BeRealLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
    }
}
