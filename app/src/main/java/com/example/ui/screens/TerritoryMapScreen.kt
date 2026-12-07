package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TerritoryOwnerType
import com.example.ui.RunWarsViewModel
import com.example.ui.components.DemoModeBadge
import com.example.ui.components.TerritoryDetailSheet
import com.example.ui.map.LeafletMapView
import com.example.ui.theme.BeRealBlack
import com.example.ui.theme.BeRealWhite
import com.example.ui.theme.CyberDarkBg
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeutralTerritory
import com.example.ui.theme.RivalOrange
import com.example.ui.theme.RivalRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaterGlassMapHud

enum class TerritoryFilter {
    ALL,
    PLAYER,
    RIVALS,
    NEUTRAL
}

@Composable
fun TerritoryMapScreen(
    viewModel: RunWarsViewModel,
    onConquerTarget: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val territories by viewModel.territories.collectAsState()
    val selectedTerritory by viewModel.selectedTerritory.collectAsState()
    val currentLocation by viewModel.gpsTracker.currentLocation.collectAsState()

    var activeFilter by remember { mutableStateOf(TerritoryFilter.ALL) }

    val filteredTerritories = remember(territories, activeFilter) {
        when (activeFilter) {
            TerritoryFilter.ALL -> territories
            TerritoryFilter.PLAYER -> territories.filter { it.ownerType == TerritoryOwnerType.PLAYER }
            TerritoryFilter.RIVALS -> territories.filter { it.ownerType == TerritoryOwnerType.RIVAL_ALPHA || it.ownerType == TerritoryOwnerType.RIVAL_BETA }
            TerritoryFilter.NEUTRAL -> territories.filter { it.ownerType == TerritoryOwnerType.NEUTRAL }
        }
    }

    val topOffset = contentPadding.calculateTopPadding() + 8.dp
    val bottomOffset = contentPadding.calculateBottomPadding() + 10.dp

    Box(modifier = modifier.fillMaxSize().background(CyberDarkBg)) {
        val centerLat = selectedTerritory?.centerLat ?: currentLocation?.latitude ?: 37.7885
        val centerLng = selectedTerritory?.centerLng ?: currentLocation?.longitude ?: -122.3995

        LeafletMapView(
            centerLat = centerLat,
            centerLng = centerLng,
            currentLocation = currentLocation,
            routePoints = emptyList(),
            territories = filteredTerritories,
            selectedTerritory = selectedTerritory,
            onTerritoryClick = { territory ->
                viewModel.selectTerritory(territory)
            },
            bottomControlsPadding = if (selectedTerritory != null) bottomOffset + 230.dp else bottomOffset + 8.dp,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = topOffset, start = 16.dp, end = 16.dp)
        ) {
            val headerShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(WaterGlassMapHud)
                    .border(1.dp, CyberDarkBorder, headerShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "エリアマップ",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${filteredTerritories.size} エリア表示中 • タップで詳細",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    DemoModeBadge()
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapLegendDot(color = NeonGreen, label = "自陣")
                    MapLegendDot(color = RivalRed, label = "Vortex")
                    MapLegendDot(color = RivalOrange, label = "Solaris")
                    MapLegendDot(color = NeutralTerritory, label = "未占領")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    BeRealFilterChip(
                        selected = activeFilter == TerritoryFilter.ALL,
                        label = "すべて (${territories.size})",
                        onClick = { activeFilter = TerritoryFilter.ALL }
                    )
                }
                item {
                    val myCount = territories.count { it.ownerType == TerritoryOwnerType.PLAYER }
                    BeRealFilterChip(
                        selected = activeFilter == TerritoryFilter.PLAYER,
                        label = "自陣 ($myCount)",
                        onClick = { activeFilter = TerritoryFilter.PLAYER }
                    )
                }
                item {
                    val rivalCount = territories.count { it.ownerType == TerritoryOwnerType.RIVAL_ALPHA || it.ownerType == TerritoryOwnerType.RIVAL_BETA }
                    BeRealFilterChip(
                        selected = activeFilter == TerritoryFilter.RIVALS,
                        label = "ライバル ($rivalCount)",
                        onClick = { activeFilter = TerritoryFilter.RIVALS }
                    )
                }
                item {
                    val neutralCount = territories.count { it.ownerType == TerritoryOwnerType.NEUTRAL }
                    BeRealFilterChip(
                        selected = activeFilter == TerritoryFilter.NEUTRAL,
                        label = "未占領 ($neutralCount)",
                        onClick = { activeFilter = TerritoryFilter.NEUTRAL }
                    )
                }
            }
        }

        selectedTerritory?.let { territory ->
            TerritoryDetailSheet(
                territory = territory,
                onClose = { viewModel.selectTerritory(null) },
                onConquerShortcut = onConquerTarget,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomOffset, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BeRealFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) BeRealWhite else WaterGlassMapHud)
            .border(1.dp, if (selected) BeRealWhite else CyberDarkBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) BeRealBlack else TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
