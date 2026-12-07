package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.RunState
import com.example.model.TerritoryOwnerType
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.components.XpAndScoreHeaderBar
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LiveRunScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RunSummaryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.AppleWaterDropLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    MAP("Map", Icons.Filled.LocationOn, Icons.Outlined.LocationOn),
    RANKINGS("Rankings", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    HISTORY("History", Icons.Filled.History, Icons.Outlined.History),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun MainScreen(viewModel: RunWarsViewModel) {
    var currentDestination by remember { mutableStateOf(AppDestination.MAP) }
    var showSettings by remember { mutableStateOf(false) }

    val runState by viewModel.runState.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val territories by viewModel.territories.collectAsState()
    val myTerritoriesCount = territories.count { it.ownerType == TerritoryOwnerType.PLAYER }
    val trophyScore = (myTerritoriesCount * 10) + (profile.totalRuns * 5)

    BackHandler(enabled = showSettings || currentDestination != AppDestination.MAP) {
        if (showSettings) {
            showSettings = false
        } else {
            currentDestination = AppDestination.MAP
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidAmbientBackground(modifier = Modifier.fillMaxSize())

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ConquestRunnerTopHud(
                    level = profile.level,
                    currentXp = profile.currentXp,
                    xpForNextLevel = profile.xpForNextLevel,
                    trophyScore = trophyScore,
                    onOpenProfile = {
                        showSettings = false
                        currentDestination = AppDestination.PROFILE
                    }
                )
            },
            bottomBar = {
                ConquestGlassBottomBar(
                    currentDestination = currentDestination,
                    showSettings = showSettings,
                    isRunActive = runState == RunState.RUNNING || runState == RunState.PAUSED,
                    onSelectDestination = { dest ->
                        showSettings = false
                        currentDestination = dest
                    }
                )
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (showSettings) {
                    SettingsScreen(
                        viewModel = viewModel,
                        contentPadding = innerPadding
                    )
                } else if (runState == RunState.FINISHED) {
                    RunSummaryScreen(
                        viewModel = viewModel,
                        onReturnHome = {
                            currentDestination = AppDestination.MAP
                        },
                        contentPadding = innerPadding
                    )
                } else {
                    when (currentDestination) {
                        AppDestination.MAP -> LiveRunScreen(
                            viewModel = viewModel,
                            onRunFinished = {},
                            contentPadding = innerPadding
                        )
                        AppDestination.RANKINGS -> LeaderboardScreen(
                            viewModel = viewModel,
                            contentPadding = innerPadding
                        )
                        AppDestination.HISTORY -> HistoryScreen(
                            viewModel = viewModel,
                            onNavigateToMap = { currentDestination = AppDestination.MAP },
                            contentPadding = innerPadding
                        )
                        AppDestination.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            onOpenSettings = { showSettings = true },
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConquestRunnerTopHud(
    level: Int,
    currentXp: Int,
    xpForNextLevel: Int,
    trophyScore: Int,
    onOpenProfile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xEE060A14),
                        Color(0xA6060A14),
                        Color.Transparent
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Runner Silhouette + "Conquest Runner" stylized title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                    contentDescription = null,
                    tint = AppleWaterDropLight,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic
                            )
                        ) {
                            append("Conquest ")
                        }
                        withStyle(
                            SpanStyle(
                                color = AppleWaterDrop,
                                fontWeight = FontWeight.Normal,
                                fontStyle = FontStyle.Italic
                            )
                        ) {
                            append("Runner")
                        }
                    },
                    fontSize = 22.sp,
                    letterSpacing = 0.2.sp
                )
            }

            // Right: Circular Runner Avatar with glowing cyan rim + overlapping Lv.X badge
            Box(
                modifier = Modifier
                    .clickable(onClick = onOpenProfile)
                    .padding(bottom = 6.dp)
                    .testTag("top_avatar_btn"),
                contentAlignment = Alignment.BottomCenter
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_runner_avatar),
                    contentDescription = "プロフィール",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.85f), AppleWaterDrop)
                            ),
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .offset(y = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A1220))
                        .border(1.dp, Color(0x6694A3B8), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "Lv.$level",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // XP Progress & Trophy Score Glass Pill Bar
        XpAndScoreHeaderBar(
            currentXp = currentXp,
            xpForNextLevel = xpForNextLevel,
            scorePoints = trophyScore
        )
    }
}

@Composable
private fun ConquestGlassBottomBar(
    currentDestination: AppDestination,
    showSettings: Boolean,
    isRunActive: Boolean,
    onSelectDestination: (AppDestination) -> Unit
) {
    val dockShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    val topBorderBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0x33FFFFFF),
            AppleWaterDrop.copy(alpha = 0.55f),
            Color(0x44FFFFFF),
            Color(0x33FFFFFF)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(dockShape)
            .background(Color(0xDF0D1524))
            .border(1.dp, topBorderBrush, dockShape)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDestination.entries.forEach { dest ->
                val isSelected = currentDestination == dest && !showSettings

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = AppleWaterDrop),
                            onClick = { onSelectDestination(dest) }
                        )
                        .testTag("nav_${dest.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = if (isSelected) AppleWaterDrop else TextMuted,
                            modifier = Modifier.size(23.dp)
                        )
                        if (dest == AppDestination.MAP && isRunActive) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(AppleWaterDropLight)
                                    .border(1.dp, Color(0xFF060A14), CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = dest.label,
                        color = if (isSelected) AppleWaterDrop else TextMuted,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isSelected) AppleWaterDrop else Color.Transparent)
                    )
                }
            }
        }
    }
}
