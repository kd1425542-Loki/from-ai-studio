package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gps.GeoUtils
import com.example.model.RunRecord
import com.example.ui.RunWarsViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.TacticalStatBox
import com.example.ui.map.LeafletMapView
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleGlowAccent
import com.example.ui.theme.RivalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaterGlassElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RunSummaryScreen(
    viewModel: RunWarsViewModel,
    onReturnHome: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val runRecord by viewModel.lastCompletedRun.collectAsState()
    val territories by viewModel.territories.collectAsState()

    val run = runRecord ?: RunRecord(
        id = "demo_fallback",
        startTime = System.currentTimeMillis() - 1800000L,
        endTime = System.currentTimeMillis(),
        distanceMeters = 3450.0,
        durationSeconds = 1140L,
        avgPaceSecPerKm = 330.0,
        calories = 235,
        capturedCount = 2,
        stolenCount = 1,
        routePoints = emptyList()
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Run Summary",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(run.endTime)),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        item {
            CyberCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AppleWaterDrop.copy(alpha = 0.7f),
                backgroundColor = WaterGlassElevated
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ミッション完了！",
                            color = AppleWaterDrop,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "+${(run.distanceMeters / 10).toInt() + run.capturedCount * 250} XP 獲得",
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CyberCard(
                    modifier = Modifier.weight(1f),
                    borderColor = AppleWaterDrop.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("新規制圧エリア", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${run.capturedCount}",
                            color = AppleWaterDrop,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text("自陣に追加", color = TextMuted, fontSize = 10.sp)
                    }
                }

                CyberCard(
                    modifier = Modifier.weight(1f),
                    borderColor = RivalRed.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("奪取エリア", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${run.stolenCount}",
                            color = RivalRed,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text("ライバルから奪還", color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }

        item {
            Column {
                Text(
                    text = "走行データ",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TacticalStatBox(
                        label = "走行距離",
                        value = String.format(Locale.US, "%.2f", run.distanceMeters / 1000.0),
                        unit = "km",
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        accentColor = AppleWaterDrop,
                        modifier = Modifier.weight(1f)
                    )
                    TacticalStatBox(
                        label = "走行時間",
                        value = GeoUtils.formatDuration(run.durationSeconds),
                        unit = "",
                        icon = Icons.Default.Timer,
                        accentColor = PurpleGlowAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TacticalStatBox(
                        label = "平均ペース",
                        value = GeoUtils.formatPace(run.avgPaceSecPerKm),
                        unit = "/km",
                        icon = Icons.Default.FlashOn,
                        accentColor = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TacticalStatBox(
                        label = "消費カロリー",
                        value = "${run.calories}",
                        unit = "kcal",
                        icon = Icons.Default.LocalFireDepartment,
                        accentColor = GoldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Text(
                text = "走行ルート",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val mapShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(mapShape)
                    .border(1.dp, CyberDarkBorder, mapShape)
            ) {
                val centerLat = run.routePoints.firstOrNull()?.latitude ?: 37.7885
                val centerLng = run.routePoints.firstOrNull()?.longitude ?: -122.3995

                LeafletMapView(
                    centerLat = centerLat,
                    centerLng = centerLng,
                    currentLocation = run.routePoints.lastOrNull(),
                    routePoints = run.routePoints,
                    territories = territories,
                    selectedTerritory = null,
                    onTerritoryClick = {},
                    topControlsPadding = 12.dp,
                    bottomControlsPadding = 12.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        item {
            LiquidGlassButton(
                text = "SAVE & RETURN",
                onClick = {
                    viewModel.resetRunState()
                    onReturnHome()
                },
                accentColor = AppleWaterDrop,
                icon = Icons.Default.Check,
                height = 56.dp,
                showChevron = true,
                italicTitle = true,
                testTag = "summary_done_btn",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
