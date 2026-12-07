package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.RunWarsViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.TacticalStatBox
import com.example.ui.theme.AppleWaterDrop
import com.example.ui.theme.CyberDarkBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceElevated
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleGlowAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

data class AchievementBadge(
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val unlocked: Boolean,
    val color: Color
)

@Composable
fun ProfileScreen(
    viewModel: RunWarsViewModel,
    onOpenSettings: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val profile by viewModel.userProfile.collectAsState()
    val territories by viewModel.territories.collectAsState()
    val isSimulating by viewModel.gpsTracker.isSimulating.collectAsState()
    val hapticFeedbackEnabled by viewModel.hapticFeedbackEnabled.collectAsState()
    val antiSpoofingEnabled by viewModel.antiSpoofingEnabled.collectAsState()

    val myTerritoriesCount = territories.count { it.isOwnedByPlayer }

    var privacyEnabled by remember(profile.privacyZoneEnabled) { mutableStateOf(profile.privacyZoneEnabled) }
    var privacyRadius by remember(profile.privacyRadiusMeters) { mutableFloatStateOf(profile.privacyRadiusMeters.toFloat()) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editedCallsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }

    val achievements = listOf(
        AchievementBadge("最初の一歩", "最初のエリアを制圧する", Icons.Default.Flag, myTerritoriesCount >= 1, AppleWaterDrop),
        AchievementBadge("エリアハンター", "同時に5エリア以上を保有する", Icons.Default.Shield, myTerritoriesCount >= 5, PurpleGlowAccent),
        AchievementBadge("マラソンランナー", "累計走行距離 25km を達成", Icons.AutoMirrored.Filled.DirectionsRun, profile.totalDistanceKm >= 25.0, GoldAccent),
        AchievementBadge("シティオーバーロード", "プレイヤーレベル 10 に到達", Icons.Default.EmojiEvents, profile.level >= 10, GoldAccent)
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profile",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CyberDarkSurface)
                        .border(1.dp, CyberDarkBorder, CircleShape)
                        .testTag("settings_top_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "設定",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Avatar & Rank Header with editable callsign
        item {
            CyberCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_runner_avatar),
                            contentDescription = "ランナーアバター",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, AppleWaterDrop, CircleShape)
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.callsign,
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AppleWaterDrop)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Lv.${profile.level}",
                                        color = Color(0xFF041222),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            Text(
                                text = profile.title,
                                color = AppleWaterDrop,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${profile.currentXp} / ${profile.xpForNextLevel} XP",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            editedCallsign = profile.callsign
                            showEditNameDialog = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_callsign_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "プレイヤー名を編集",
                            tint = AppleWaterDrop
                        )
                    }
                }
            }
        }

        // All Time Stats
        item {
            Column {
                Text(
                    text = "累計レコード",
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
                        label = "総距離",
                        value = String.format(Locale.US, "%.1f", profile.totalDistanceKm),
                        unit = "km",
                        accentColor = AppleWaterDrop,
                        modifier = Modifier.weight(1f)
                    )
                    TacticalStatBox(
                        label = "ラン回数",
                        value = "${profile.totalRuns}",
                        unit = "回",
                        accentColor = PurpleGlowAccent,
                        modifier = Modifier.weight(1f)
                    )
                    TacticalStatBox(
                        label = "保有",
                        value = "$myTerritoriesCount",
                        unit = "エリア",
                        accentColor = GoldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick GPS & Run Controls inside Profile
        item {
            CyberCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "GPS・ランニング設定",
                        color = AppleWaterDrop,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("デモ走行モード", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("屋内テスト用に自動でランニングルートを再現", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = isSimulating,
                            onCheckedChange = { viewModel.toggleSimulation(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF041222),
                                checkedTrackColor = AppleWaterDrop,
                                uncheckedTrackColor = Color(0xFF334155)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ワープ防止フィルタ", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("不自然な高速GPSジャンプを自動除外", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = antiSpoofingEnabled,
                            onCheckedChange = { viewModel.setAntiSpoofing(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF041222),
                                checkedTrackColor = AppleWaterDrop,
                                uncheckedTrackColor = Color(0xFF334155)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("バイブレーション通知", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("制圧成功や計測開始時に振動で通知", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = hapticFeedbackEnabled,
                            onCheckedChange = { viewModel.setHapticFeedback(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF041222),
                                checkedTrackColor = AppleWaterDrop,
                                uncheckedTrackColor = Color(0xFF334155)
                            )
                        )
                    }
                }
            }
        }

        // Achievement Badges
        item {
            Column {
                Text(
                    text = "実績・メダル",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    achievements.forEach { badge ->
                        CyberCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (badge.unlocked) badge.color.copy(alpha = 0.55f) else CyberDarkBorder,
                            backgroundColor = if (badge.unlocked) CyberDarkSurfaceElevated else CyberDarkSurface
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (badge.unlocked) badge.color.copy(alpha = 0.2f) else Color(0xFF1E293B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = badge.icon,
                                        contentDescription = null,
                                        tint = if (badge.unlocked) badge.color else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = badge.title,
                                        color = if (badge.unlocked) TextPrimary else TextMuted,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = badge.desc,
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                if (badge.unlocked) {
                                    Text(
                                        text = "達成",
                                        color = badge.color,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "未達成",
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Privacy Exclusion Zone Card
        item {
            CyberCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = PurpleGlowAccent.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = PurpleGlowAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "プライバシー保護ゾーン",
                                color = PurpleGlowAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(
                            checked = privacyEnabled,
                            onCheckedChange = {
                                privacyEnabled = it
                                viewModel.updatePrivacyZone(it, privacyRadius.toInt())
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF041222),
                                checkedTrackColor = PurpleGlowAccent,
                                uncheckedTrackColor = Color(0xFF334155)
                            )
                        )
                    }

                    Text(
                        text = "自宅や職場周辺のGPS座標をルート記録から自動的に除外します。",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    if (privacyEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "保護半径: ${privacyRadius.toInt()} m",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                        Slider(
                            value = privacyRadius,
                            onValueChange = {
                                privacyRadius = it
                                viewModel.updatePrivacyZone(privacyEnabled, it.toInt())
                            },
                            valueRange = 100f..500f,
                            steps = 7,
                            colors = SliderDefaults.colors(
                                thumbColor = PurpleGlowAccent,
                                activeTrackColor = PurpleGlowAccent
                            )
                        )
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = Color(0xFF121C2D),
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("プレイヤー名を変更", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editedCallsign,
                    onValueChange = { editedCallsign = it.take(20) },
                    singleLine = true,
                    label = { Text("プレイヤー名（最大20文字）") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AppleWaterDrop,
                        unfocusedBorderColor = CyberDarkBorder,
                        focusedLabelColor = AppleWaterDrop,
                        unfocusedLabelColor = TextSecondary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateCallsign(editedCallsign)
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = AppleWaterDrop)
                ) {
                    Text("保存", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditNameDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text("キャンセル")
                }
            }
        )
    }
}
