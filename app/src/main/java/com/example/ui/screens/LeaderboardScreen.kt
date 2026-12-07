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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LeaderboardUser
import com.example.ui.RunWarsViewModel
import com.example.ui.components.CyberCard
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceElevated
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaterGlassElevated
import java.util.Locale

@Composable
fun LeaderboardScreen(
    viewModel: RunWarsViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val territories by viewModel.territories.collectAsState()
    val myTerritoriesCount = territories.count { it.isOwnedByPlayer }
    val fullList = remember(userProfile, myTerritoriesCount) {
        viewModel.getLeaderboard(myTerritoriesCount)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("保有エリア", "週間距離", "月間距離")

    val sortedList = remember(fullList, selectedTab) {
        when (selectedTab) {
            0 -> fullList.sortedByDescending { it.territoriesCount }
            1 -> fullList.sortedByDescending { it.weeklyKm }
            else -> fullList.sortedByDescending { it.monthlyKm }
        }.mapIndexed { index, user -> user.copy(rank = index + 1) }
    }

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Rankings",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "エリア制圧＆走行距離リーダーボード",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Frosted Glass Segmented Pill Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CyberDarkSurface)
                    .border(1.dp, CyberDarkBorder, RoundedCornerShape(24.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) AppleWaterDrop else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) Color(0xFF041222) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (sortedList.isEmpty()) {
            item {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = AppleWaterDrop,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "まだランキングがありません",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        Text(
                            text = "Map画面の「START RUN」から走ってエリアを制圧すると、ここにあなたの記録が表示されます。",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        } else {
            items(sortedList) { entry ->
                LeaderboardCard(entry = entry, selectedTab = selectedTab)
            }
        }
    }
}

@Composable
private fun LeaderboardCard(
    entry: LeaderboardUser,
    selectedTab: Int
) {
    val isCurrentUser = entry.isCurrentUser
    val borderColor = if (isCurrentUser) AppleWaterDrop else CyberDarkBorder

    CyberCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_user_${entry.rank}"),
        borderColor = borderColor,
        backgroundColor = if (isCurrentUser) WaterGlassElevated else CyberDarkSurface,
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when (entry.rank) {
                                1 -> GoldAccent
                                2 -> Color(0xFFCBD5E1)
                                3 -> Color(0xFFD97706)
                                else -> CyberDarkSurfaceElevated
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${entry.rank}",
                        color = if (entry.rank in 1..3) Color(0xFF060A14) else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.callsign,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isCurrentUser) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AppleWaterDrop)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "YOU",
                                    color = Color(0xFF041222),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                    Text(
                        text = "Lv.${entry.level} • ${entry.faction}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                when (selectedTab) {
                    0 -> {
                        Text(
                            text = "${entry.territoriesCount}",
                            color = if (isCurrentUser) AppleWaterDrop else TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("エリア", color = TextMuted, fontSize = 10.sp)
                    }
                    1 -> {
                        Text(
                            text = String.format(Locale.US, "%.1f", entry.weeklyKm),
                            color = if (isCurrentUser) AppleWaterDrop else TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("km / 週", color = TextMuted, fontSize = 10.sp)
                    }
                    2 -> {
                        Text(
                            text = String.format(Locale.US, "%.1f", entry.monthlyKm),
                            color = if (isCurrentUser) AppleWaterDrop else TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("km / 月", color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
