package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveSectorProgress
import com.example.model.GpsSignalQuality
import com.example.model.Territory
import com.example.model.TerritoryOwnerType
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.AppleWaterDropLight
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceElevated
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GpsGood
import com.example.ui.theme.GpsSearching
import com.example.ui.theme.GpsWeak
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeutralTerritory
import com.example.ui.theme.PurpleGlowAccent
import com.example.ui.theme.RivalOrange
import com.example.ui.theme.RivalRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaterGlassElevated
import com.example.ui.theme.WaterGlassMapHud
import com.example.ui.theme.WaterGlassSpecularBottom
import com.example.ui.theme.WaterGlassSpecularTop
import com.example.ui.theme.WaterOceanBg
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiquidAmbientBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1120),
                        WaterOceanBg,
                        Color(0xFF050811)
                    )
                )
            )
    )
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyberDarkBorder,
    backgroundColor: Color = CyberDarkSurface,
    cornerRadius: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            WaterGlassSpecularTop.copy(alpha = 0.45f),
            borderColor,
            WaterGlassSpecularBottom
        )
    )
    val glassSheen = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.08f),
            Color.Transparent,
            Color.Black.copy(alpha = 0.16f)
        )
    )

    Surface(
        modifier = modifier
            .clip(shape)
            .border(BorderStroke(1.dp, borderBrush), shape),
        color = backgroundColor,
        shape = shape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.background(glassSheen)) {
            content()
        }
    }
}

/**
 * Glowing frosted glass pill button inspired by the Conquest Runner "START RUN >" capsule.
 */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppleWaterDrop,
    icon: ImageVector? = Icons.AutoMirrored.Filled.DirectionsRun,
    height: Dp = 56.dp,
    showChevron: Boolean = false,
    italicTitle: Boolean = false,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(30.dp)
    val borderBrush = if (accentColor == AppleWaterDrop) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                AppleWaterDrop.copy(alpha = 0.85f),
                PurpleGlowAccent.copy(alpha = 0.8f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.7f),
                accentColor.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.55f)
            )
        )
    }

    val fillBrush = Brush.horizontalGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.24f),
            Color(0xCC162238),
            if (accentColor == AppleWaterDrop) PurpleGlowAccent.copy(alpha = 0.24f) else accentColor.copy(alpha = 0.20f)
        )
    )

    val btnModifier = modifier
        .height(height)
        .minimumInteractiveComponentSize()
        .let { if (testTag != null) it.testTag(testTag) else it }
        .clip(shape)
        .background(Color(0xD80D1524))
        .background(fillBrush)
        .border(width = 1.5.dp, brush = borderBrush, shape = shape)

    Button(
        onClick = onClick,
        modifier = btnModifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = TextPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        shape = shape
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontStyle = if (italicTitle) FontStyle.Italic else FontStyle.Normal,
                    letterSpacing = if (italicTitle) 2.2.sp else 0.5.sp
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(22.dp)
                )
            }
        }
    }
}

/**
 * Top XP progress & trophy score glass bar matching the Conquest Runner HUD.
 */
@Composable
fun XpAndScoreHeaderBar(
    currentXp: Int,
    xpForNextLevel: Int,
    scorePoints: Int,
    modifier: Modifier = Modifier
) {
    val progress = if (xpForNextLevel > 0) {
        (currentXp.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val formattedCurrent = NumberFormat.getNumberInstance(Locale.US).format(currentXp)
    val formattedNext = NumberFormat.getNumberInstance(Locale.US).format(xpForNextLevel)

    CyberCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = Color(0xC8141E30),
        borderColor = Color(0x40FFFFFF),
        cornerRadius = 20.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = "レベル進捗",
                tint = GoldAccent,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Medium)) {
                            append("Next Level : ")
                        }
                        withStyle(SpanStyle(color = AppleWaterDrop, fontWeight = FontWeight.Bold)) {
                            append(formattedCurrent)
                        }
                        withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold)) {
                            append(" / $formattedNext XP")
                        }
                    },
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AppleWaterDrop,
                    trackColor = Color(0x44475569)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color(0x33FFFFFF))
            )
            Spacer(modifier = Modifier.width(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "制圧スコア",
                    tint = GoldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$scorePoints",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Top-left map status pill ("LIVE RUN" / "DEMO GPS" + GPS 4-bar signal meter).
 */
@Composable
fun LiveRunGpsStatusPill(
    isRunning: Boolean,
    isSimulating: Boolean,
    quality: GpsSignalQuality,
    onToggleDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBars = when {
        isSimulating -> 4
        quality == GpsSignalQuality.EXCELLENT -> 4
        quality == GpsSignalQuality.GOOD -> 3
        quality == GpsSignalQuality.WEAK -> 2
        else -> 1
    }
    val statusDotColor = when {
        isRunning -> AppleWaterDrop
        isSimulating -> NeonGreen
        else -> Color(0xFF94A3B8)
    }
    val statusTitle = when {
        isRunning && isSimulating -> "LIVE DEMO"
        isRunning -> "LIVE RUN"
        isSimulating -> "DEMO GPS"
        else -> "READY"
    }

    CyberCard(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggleDemo)
            .testTag("toggle_simulation_pill"),
        backgroundColor = Color(0xCE121B2B),
        borderColor = Color(0x3DFFFFFF),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusTitle,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isSimulating) "GPS (DEMO)" else "GPS",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(7.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(4) { idx ->
                        val barColor = if (idx < activeBars) AppleWaterDrop else Color(0x5564748B)
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((5 + idx * 3).dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(barColor)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3-column floating frosted glass telemetry card (Distance, Duration, Area).
 */
@Composable
fun TelemetrySummaryPillCard(
    distanceKmText: String,
    durationText: String,
    areaKm2Text: String,
    modifier: Modifier = Modifier
) {
    CyberCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = Color(0xD60E1624),
        borderColor = Color(0x42FFFFFF),
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Column 1: Distance
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = AppleWaterDrop,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Distance",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = distanceKmText,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "km",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(42.dp)
                    .background(Color(0x2EFFFFFF))
            )

            // Column 2: Duration
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = AppleWaterDrop,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Duration",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = durationText,
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(42.dp)
                    .background(Color(0x2EFFFFFF))
            )

            // Column 3: Area
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRoundRect(
                                color = AppleWaterDrop,
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                style = Stroke(
                                    width = 1.3.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = AppleWaterDrop,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Area",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = areaKm2Text,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "km²",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TacticalStatBox(
    label: String,
    value: String,
    unit: String = "",
    icon: ImageVector? = null,
    accentColor: Color = AppleWaterDrop,
    modifier: Modifier = Modifier
) {
    CyberCard(
        modifier = modifier,
        borderColor = CyberDarkBorder,
        backgroundColor = CyberDarkSurfaceElevated,
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        color = if (accentColor == TextPrimary) TextMuted else accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GpsQualityBadge(
    quality: GpsSignalQuality,
    isSimulating: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (dotColor, text) = when {
        isSimulating -> Pair(CyberCyan, "デモGPS")
        quality == GpsSignalQuality.EXCELLENT -> Pair(GpsGood, "GPS 高精度")
        quality == GpsSignalQuality.GOOD -> Pair(GpsGood, "GPS 接続中")
        quality == GpsSignalQuality.WEAK -> Pair(GpsWeak, "GPS 弱")
        else -> Pair(GpsSearching, "GPS 捕捉中...")
    }

    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(WaterGlassMapHud)
            .border(1.dp, CyberDarkBorder, shape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DemoModeBadge(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(CyberDarkSurfaceElevated)
            .border(1.dp, CyberDarkBorder, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = AppleWaterDropLight,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "DEMO",
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun SectorProgressBanner(
    sectorProgress: ActiveSectorProgress,
    modifier: Modifier = Modifier
) {
    val territory = sectorProgress.territory
    val isMine = territory.ownerType == TerritoryOwnerType.PLAYER
    val accentColor = when (territory.ownerType) {
        TerritoryOwnerType.PLAYER -> AppleWaterDrop
        TerritoryOwnerType.RIVAL_ALPHA -> RivalRed
        TerritoryOwnerType.RIVAL_BETA -> RivalOrange
        TerritoryOwnerType.NEUTRAL -> AppleWaterDropLight
    }

    CyberCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = accentColor.copy(alpha = 0.55f),
        backgroundColor = WaterGlassMapHud,
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${territory.sectorCode} ${territory.name}",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (isMine) {
                        "自陣防衛中"
                    } else {
                        "${sectorProgress.progressMeters.toInt()}m / ${sectorProgress.targetMeters.toInt()}m"
                    },
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!isMine) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { sectorProgress.ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = accentColor,
                    trackColor = Color(0x44334155)
                )
            }
        }
    }
}

@Composable
fun TerritoryDetailSheet(
    territory: Territory,
    onClose: () -> Unit,
    onConquerShortcut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (ownerColor, ownerStatus) = when (territory.ownerType) {
        TerritoryOwnerType.PLAYER -> Pair(AppleWaterDrop, "自陣（あなたが防衛中）")
        TerritoryOwnerType.RIVAL_ALPHA -> Pair(RivalRed, "ライバル「Vortex」が占領中")
        TerritoryOwnerType.RIVAL_BETA -> Pair(RivalOrange, "ライバル「Solaris」が占領中")
        TerritoryOwnerType.NEUTRAL -> Pair(NeutralTerritory, "未占領エリア（中立）")
    }

    CyberCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = ownerColor.copy(alpha = 0.6f),
        backgroundColor = WaterGlassMapHud,
        cornerRadius = 22.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(ownerColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = territory.sectorCode,
                        color = ownerColor,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize().size(38.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "閉じる", tint = TextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = territory.name,
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = ownerStatus,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("防衛レベル", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.padding(top = 3.dp)) {
                        repeat(5) { i ->
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (i < territory.defenseLevel) ownerColor else Color(0xFF334155),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("制圧条件", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "エリア内で ${territory.conquestDistanceRequiredM.toInt()}m 走る",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "最終制圧: " + SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(territory.capturedAt)),
                color = TextMuted,
                fontSize = 11.sp
            )

            if (onConquerShortcut != null && territory.ownerType != TerritoryOwnerType.PLAYER) {
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassButton(
                    text = "このエリアを制圧しに走る",
                    onClick = onConquerShortcut,
                    accentColor = ownerColor,
                    icon = Icons.Default.Flag,
                    height = 48.dp,
                    testTag = "claim_target_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ConquestAlertBanner(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        val shape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .clip(shape)
                .background(WaterGlassElevated)
                .border(1.dp, AppleWaterDrop.copy(alpha = 0.8f), shape)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = AppleWaterDrop,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "エリア制圧成功！",
                        color = AppleWaterDrop,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = message,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
