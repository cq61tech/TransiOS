package io.github.cq61tech.transios.ui

import android.app.LocaleManager
import android.content.Intent
import android.os.LocaleList
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.cq61tech.transios.ModuleServiceState
import io.github.cq61tech.transios.R
import io.github.cq61tech.transios.data.BatteryPercentMode
import io.github.cq61tech.transios.data.ClockPosition
import io.github.cq61tech.transios.data.CutoutPosition
import io.github.cq61tech.transios.data.DockStyle
import io.github.cq61tech.transios.data.IslandAccentMode
import io.github.cq61tech.transios.data.IslandBgStyle
import io.github.cq61tech.transios.data.IslandCornerMode
import io.github.cq61tech.transios.data.IslandLongPressAction
import io.github.cq61tech.transios.data.IslandRecordStyle
import io.github.cq61tech.transios.data.IslandTapAction
import io.github.cq61tech.transios.data.IslandWaveStyle
import io.github.cq61tech.transios.data.StatusBarEra
import io.github.cq61tech.transios.data.TransiOSConfig
import io.github.cq61tech.transios.data.TransiOSPrefs
import java.util.Locale

@Composable
fun HomeScreen(
    config: TransiOSConfig,
    serviceState: ModuleServiceState,
    watchdogTripped: Boolean,
    rootGranted: Boolean?,
    topPadding: Dp,
    bottomPadding: Dp,
    onUpdateConfig: ((TransiOSConfig) -> TransiOSConfig) -> Unit,
    onReenableWatchdog: () -> Unit,
    onRecheckRoot: () -> Unit,
    onRestartSystemUI: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SkyQuoteBanner(quote = stringResource(R.string.banner_quote))
        }

        if (watchdogTripped) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF1D1010))
                        .border(0.9.dp, Color(0x66FF453A), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = IosColors.SystemRed,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.watchdog_title),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.watchdog_desc),
                        color = Color(0xFFD1A9A7),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(IosColors.SystemBlue)
                            .clickable(onClick = onReenableWatchdog)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.watchdog_reenable),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (rootGranted == false) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF1C120E))
                        .border(0.9.dp, Color(0x66FF9F0A), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = IosColors.SystemOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = stringResource(R.string.root_warn_title),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.root_warn_desc),
                        color = Color(0xFFD4C4B4),
                        fontSize = 12.8.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0x28FF9F0A))
                            .border(0.8.dp, Color(0x66FF9F0A), RoundedCornerShape(13.dp))
                            .clickable(onClick = onRecheckRoot)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.root_warn_retry),
                            color = IosColors.SystemOrange,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            val active = serviceState.isActive
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            if (active) {
                                listOf(Color(0xFF0A331C), Color(0xFF072112))
                            } else {
                                listOf(Color(0xFF1C1C1E), Color(0xFF141416))
                            }
                        )
                    )
                    .border(
                        0.9.dp,
                        if (active) Color(0x5530D158) else Color(0x26FFFFFF),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (active) Color(0x2630D158) else Color(0x22FF9F0A)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (active) IosColors.SystemGreen else IosColors.SystemOrange,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(if (active) R.string.status_active else R.string.status_inactive),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (active) {
                            stringResource(R.string.status_active_sub, serviceState.apiVersion)
                        } else {
                            stringResource(R.string.status_inactive_sub)
                        },
                        color = IosColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        item {
            GlassSectionCard {
                IosToggleRow(
                    title = stringResource(R.string.master_switch),
                    subtitle = stringResource(R.string.master_switch_sub),
                    checked = config.masterEnabled,
                    onCheckedChange = { enabled -> onUpdateConfig { it.copy(masterEnabled = enabled) } }
                )
                GlassDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color(0x1F0A84FF))
                        .border(0.85.dp, Color(0x550A84FF), RoundedCornerShape(15.dp))
                        .clickable(onClick = onRestartSystemUI)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(IosColors.SystemBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.restart_systemui),
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = stringResource(R.string.restart_systemui_sub),
                            color = Color(0xFFB5C7DE),
                            fontSize = 11.8.sp
                        )
                    }
                }
            }
        }

        if (!config.romWarningDismissed) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF19150E))
                        .border(0.9.dp, Color(0x44FF9F0A), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = IosColors.SystemOrange,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.rom_warn_title),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.rom_warn_desc),
                        color = Color(0xFFB8B8BE),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.dismiss),
                        color = IosColors.SystemBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.End)
                            .clickable { onUpdateConfig { it.copy(romWarningDismissed = true) } }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomizeScreen(
    config: TransiOSConfig,
    topPadding: Dp,
    bottomPadding: Dp,
    onOpenStatusBar: () -> Unit,
    onOpenDynamicIsland: () -> Unit,
    onOpenLiquidGlass: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StatusBarLivePreview(config = config)
        }

        item {
            GlassSectionCard(title = stringResource(R.string.customize_active_section)) {
                CustomizeModuleRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    iconBg = IosColors.SystemBlue,
                    title = stringResource(R.string.sb_enable),
                    subtitle = stringResource(R.string.customize_sb_sub),
                    onClick = onOpenStatusBar
                )
                GlassDivider()
                CustomizeModuleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    iconBg = Color(0xFFBF5AF2),
                    title = stringResource(R.string.di_title),
                    subtitle = stringResource(R.string.di_enable_sub),
                    onClick = onOpenDynamicIsland
                )
                GlassDivider()
                CustomizeModuleRow(
                    icon = Icons.Rounded.BlurOn,
                    iconBg = Color(0xFF32ADE6),
                    title = stringResource(R.string.lg_title),
                    subtitle = stringResource(R.string.lg_sub),
                    onClick = onOpenLiquidGlass
                )
            }
        }

        item {
            val soonText = stringResource(R.string.customize_soon_badge)
            GlassSectionCard(title = stringResource(R.string.customize_upcoming_section)) {
                CustomizeModuleRow(
                    icon = Icons.Rounded.Lock,
                    iconBg = Color(0xFF5E5CE6),
                    title = stringResource(R.string.customize_lockscreen_title),
                    subtitle = stringResource(R.string.customize_lockscreen_sub),
                    badge = soonText
                )
                GlassDivider()
                CustomizeModuleRow(
                    icon = Icons.Rounded.Tune,
                    iconBg = Color(0xFF0A84FF),
                    title = stringResource(R.string.customize_cc_title),
                    subtitle = stringResource(R.string.customize_cc_sub),
                    badge = soonText
                )
                GlassDivider()
                CustomizeModuleRow(
                    icon = Icons.Rounded.AutoAwesomeMosaic,
                    iconBg = IosColors.SystemGreen,
                    title = stringResource(R.string.customize_launcher_title),
                    subtitle = stringResource(R.string.customize_launcher_sub),
                    badge = soonText
                )
            }
        }
    }
}

@Composable
private fun BackToCustomizeRow(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onBack)
            .padding(end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = null,
            tint = IosColors.SystemBlue,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = stringResource(R.string.tab_customize),
            color = IosColors.SystemBlue,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CustomizeModuleRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (onClick != null) IosColors.TextPrimary else Color(0xFFD1D1D6),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = IosColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF232326))
                    .border(0.6.dp, Color(0x22FFFFFF), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badge,
                    color = IosColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = IosColors.TextTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun previewAccentColor(mode: IslandAccentMode, dynamicColor: Color): Color = when (mode) {
    IslandAccentMode.WHITE -> Color.White
    IslandAccentMode.BLUE -> IosColors.SystemBlue
    IslandAccentMode.GREEN -> IosColors.SystemGreen
    IslandAccentMode.PURPLE -> Color(0xFFBF5AF2)
    IslandAccentMode.RED -> IosColors.SystemRed
    IslandAccentMode.DYNAMIC -> dynamicColor
}

private fun previewCapsuleFill(style: IslandBgStyle, accent: Color): Color = when (style) {
    IslandBgStyle.AMOLED -> Color.Black
    IslandBgStyle.GRAPHITE -> Color(0xFF141417)
    IslandBgStyle.MIDNIGHT -> Color(0xFF0A0E18)
    IslandBgStyle.TINTED -> Color(
        red = (accent.red * 0.14f + 0.025f).coerceIn(0f, 1f),
        green = (accent.green * 0.14f + 0.025f).coerceIn(0f, 1f),
        blue = (accent.blue * 0.14f + 0.032f).coerceIn(0f, 1f),
        alpha = 1f
    )
}

@Composable
fun DynamicIslandScreen(
    config: TransiOSConfig,
    topPadding: Dp,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onUpdateConfig: ((TransiOSConfig) -> TransiOSConfig) -> Unit
) {
    var previewMode by remember { mutableIntStateOf(0) }
    var secCore by remember { mutableStateOf(true) }
    var secGeometry by remember { mutableStateOf(false) }
    var secAppearance by remember { mutableStateOf(false) }
    var secPhysics by remember { mutableStateOf(false) }
    var secNotifications by remember { mutableStateOf(false) }
    var secMedia by remember { mutableStateOf(false) }
    var secRecord by remember { mutableStateOf(false) }
    var secEvents by remember { mutableStateOf(false) }
    var showBlockedAppsDialog by remember { mutableStateOf(false) }

    val blockedSet = remember(config.islandNotifBlockedPkgs) {
        config.islandNotifBlockedPkgs.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    val infinite = rememberInfiniteTransition(label = "islandPreview")
    val recPulse by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (config.islandRecordPulseMs / 2).coerceIn(240, 1400)),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recDotPulse"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveAnim"
    )

    if (showBlockedAppsDialog) {
        BlockedAppsPickerDialog(
            blockedPackages = blockedSet,
            onDismiss = { showBlockedAppsDialog = false },
            onSave = { updated ->
                onUpdateConfig { it.copy(islandNotifBlockedPkgs = updated.sorted().joinToString(",")) }
                showBlockedAppsDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BackToCustomizeRow(onBack = onBack)
        }

        item {
            val enabledAlpha = if (config.islandEnabled && config.masterEnabled) 1f else 0.40f
            val modeOpacity = if (previewMode == 3) {
                (config.islandIdleOpacity / 100f).coerceIn(0.2f, 1f)
            } else {
                (config.islandActiveOpacity / 100f).coerceIn(0.5f, 1f)
            }
            val dynamicAccent = when (previewMode) {
                0 -> Color(0xFFBF5AF2)
                1 -> IosColors.SystemGreen
                2 -> Color(0xFFFF3B30)
                else -> IosColors.SystemBlue
            }
            val capsuleBg = previewCapsuleFill(config.islandBgStyle, dynamicAccent).copy(alpha = modeOpacity)
            val borderBase = previewAccentColor(config.islandBorderColorMode, dynamicAccent)
            val borderAlpha = (config.islandBorderOpacity / 100f).coerceIn(0f, 1f)
            val borderWidth = (config.islandBorderWidthTenths / 10f).coerceIn(0.2f, 3f).dp

            val pillH = config.islandHeightDp.coerceIn(22, 54).dp
            val pillW = when (previewMode) {
                0 -> config.islandCompactMediaWidthDp.coerceIn(150, 240).dp
                1 -> config.islandCompactNotifWidthDp.coerceIn(170, 250).dp
                2 -> if (config.islandRecordStyle == IslandRecordStyle.INLINE) {
                    (config.islandWidthDp + 64).coerceIn(150, 224).dp
                } else {
                    config.islandWidthDp.coerceIn(80, 180).dp
                }
                else -> config.islandWidthDp.coerceIn(76, 196).dp
            }
            val cornerShape = when (config.islandCornerMode) {
                IslandCornerMode.PILL -> RoundedCornerShape(999.dp)
                IslandCornerMode.SQUIRCLE -> RoundedCornerShape((config.islandHeightDp * 0.34f).dp)
                IslandCornerMode.CUSTOM -> RoundedCornerShape(config.islandCornerRadiusDp.coerceIn(4, 44).dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1D1D24), Color(0xFF101014))
                        )
                    )
                    .border(0.9.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
                    .padding(vertical = 16.dp, horizontal = 14.dp)
                    .alpha(enabledAlpha),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.height(60.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(pillW)
                            .height(pillH)
                            .clip(cornerShape)
                            .background(capsuleBg)
                            .then(
                                if (config.islandBorderEnabled) {
                                    Modifier.border(
                                        width = borderWidth,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                borderBase.copy(alpha = (borderAlpha * 0.85f).coerceIn(0f, 1f)),
                                                borderBase.copy(alpha = (borderAlpha * 0.25f).coerceIn(0f, 1f)),
                                                borderBase.copy(alpha = (borderAlpha * 0.55f).coerceIn(0f, 1f))
                                            )
                                        ),
                                        shape = cornerShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (previewMode) {
                            0 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (config.islandMediaShowArt) {
                                        val artShape = if (config.islandMediaArtRound) CircleShape else RoundedCornerShape(6.dp)
                                        Box(
                                            modifier = Modifier
                                                .size((pillH - 12.dp).coerceIn(16.dp, 26.dp))
                                                .clip(artShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFFBF5AF2), Color(0xFF0A84FF))
                                                    )
                                                )
                                        )
                                    } else {
                                        Spacer(Modifier.size(16.dp))
                                    }

                                    val waveCol = previewAccentColor(config.islandMediaWaveColor, Color(0xFFBF5AF2))
                                    if (config.islandMediaWaveStyle != IslandWaveStyle.NONE) {
                                        Canvas(modifier = Modifier.size(width = 23.dp, height = 14.dp)) {
                                            when (config.islandMediaWaveStyle) {
                                                IslandWaveStyle.BARS -> {
                                                    val count = 5
                                                    val gap = 1.8.dp.toPx()
                                                    val bw = (size.width - gap * (count - 1)) / count
                                                    for (i in 0 until count) {
                                                        val amp = ((kotlin.math.sin(wavePhase + i * 1.1f) + 1f) * 0.5f)
                                                        val h = size.height * (0.25f + 0.65f * amp)
                                                        drawRoundRect(
                                                            color = waveCol,
                                                            topLeft = Offset(i * (bw + gap), (size.height - h) / 2f),
                                                            size = Size(bw, h),
                                                            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                                                        )
                                                    }
                                                }
                                                IslandWaveStyle.SINE -> {
                                                    val p = Path()
                                                    val steps = 16
                                                    val cy = size.height / 2f
                                                    for (i in 0..steps) {
                                                        val f = i / steps.toFloat()
                                                        val x = f * size.width
                                                        val env = kotlin.math.sin(f * Math.PI).toFloat()
                                                        val y = cy + kotlin.math.sin(f * Math.PI * 3.0 - wavePhase).toFloat() * size.height * 0.42f * env
                                                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                                                    }
                                                    drawPath(
                                                        path = p,
                                                        color = waveCol,
                                                        style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                                                    )
                                                }
                                                IslandWaveStyle.DOTS -> {
                                                    val dots = 4
                                                    val sp = size.width / dots
                                                    val cy = size.height / 2f
                                                    for (i in 0 until dots) {
                                                        val w = ((kotlin.math.sin(wavePhase + i * 1.2f) + 1f) * 0.5f)
                                                        val r = 1.4.dp.toPx() + w * 1.7.dp.toPx()
                                                        val y = cy + kotlin.math.sin(wavePhase + i * 1.4f) * (size.height * 0.22f)
                                                        drawCircle(color = waveCol, radius = r, center = Offset(sp * (i + 0.5f), y))
                                                    }
                                                }
                                                IslandWaveStyle.NONE -> {}
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size((pillH - 12.dp).coerceIn(16.dp, 24.dp))
                                            .clip(if (config.islandNotifShowAppIcon) RoundedCornerShape(6.dp) else CircleShape)
                                            .background(IosColors.SystemGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = if (config.islandNotifPrivacyHideText) "Messages" else "TransiOS",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            2 -> {
                                if (config.islandRecordStyle == IslandRecordStyle.INLINE && config.islandScreenRecord) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Canvas(modifier = Modifier.size(16.dp)) {
                                            val r = size.minDimension / 2f
                                            drawCircle(color = Color(0xFFFF3B30).copy(alpha = 0.22f + 0.2f * recPulse), radius = r)
                                            drawCircle(color = Color(0xFFFF3B30).copy(alpha = recPulse), radius = r * 0.52f)
                                        }
                                        if (config.islandRecordShowTimer) {
                                            Text(
                                                text = "00:14",
                                                color = Color(0xFFFF453A),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                if (config.islandEventPrivacyDots && config.islandSystemEvents) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(IosColors.SystemOrange)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(IosColors.SystemGreen)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (config.islandScreenRecord && config.islandRecordStyle == IslandRecordStyle.DETACHED
                        && (previewMode == 0 || previewMode == 2)
                    ) {
                        Spacer(Modifier.width(config.islandRecordCircleGapDp.coerceIn(2, 18).dp))
                        val circleSize = config.islandRecordCircleSizeDp.coerceIn(22, 44).dp
                        Box(
                            modifier = Modifier
                                .size(circleSize)
                                .clip(CircleShape)
                                .background(capsuleBg)
                                .then(
                                    if (config.islandBorderEnabled) {
                                        Modifier.border(borderWidth, borderBase.copy(alpha = borderAlpha * 0.8f), CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f
                                drawCircle(
                                    color = Color(0xFFFF3B30).copy(alpha = 0.16f + 0.20f * recPulse),
                                    radius = r * (0.50f + 0.16f * recPulse)
                                )
                                drawCircle(
                                    color = Color(0xFFFF3B30).copy(alpha = recPulse),
                                    radius = r * (0.31f + 0.06f * recPulse)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                IosSegmentedRow(
                    items = listOf(
                        0 to stringResource(R.string.di_prev_media),
                        1 to stringResource(R.string.di_prev_notif),
                        2 to stringResource(R.string.di_prev_record),
                        3 to stringResource(R.string.di_prev_idle)
                    ),
                    selected = previewMode,
                    onSelect = { previewMode = it }
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x240A84FF))
                        .border(0.8.dp, Color(0x550A84FF), RoundedCornerShape(999.dp))
                        .clickable {
                            onUpdateConfig { it.copy(islandPreviewTrigger = System.currentTimeMillis()) }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = IosColors.SystemBlue,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.di_preview_test),
                        color = IosColors.SystemBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_core),
                subtitle = stringResource(R.string.di_sec_core_sub),
                icon = Icons.Rounded.Visibility,
                accentColor = IosColors.SystemBlue,
                expanded = secCore,
                onToggle = { secCore = !secCore }
            ) {
                IosToggleRow(
                    title = stringResource(R.string.di_enable),
                    subtitle = stringResource(R.string.di_enable_sub),
                    checked = config.islandEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEnabled = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_always_on),
                    subtitle = stringResource(R.string.di_always_on_sub),
                    checked = config.islandAlwaysOn,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandAlwaysOn = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_hide_landscape),
                    subtitle = stringResource(R.string.di_hide_landscape_sub),
                    checked = config.islandHideLandscape,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandHideLandscape = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_hide_lockscreen),
                    subtitle = stringResource(R.string.di_hide_lockscreen_sub),
                    checked = config.islandHideLockscreen,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandHideLockscreen = v) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_idle_opacity),
                    valueLabel = "${config.islandIdleOpacity}%",
                    value = config.islandIdleOpacity.toFloat(),
                    valueRange = 20f..100f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandIdleOpacity = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_active_opacity),
                    valueLabel = "${config.islandActiveOpacity}%",
                    value = config.islandActiveOpacity.toFloat(),
                    valueRange = 50f..100f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandActiveOpacity = v.roundToIntSafe()) } }
                )
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_geometry_section),
                subtitle = stringResource(R.string.di_sec_geometry_sub),
                icon = Icons.Rounded.AspectRatio,
                accentColor = Color(0xFF32ADE6),
                expanded = secGeometry,
                onToggle = { secGeometry = !secGeometry }
            ) {
                IosSliderRow(
                    title = stringResource(R.string.di_width),
                    valueLabel = "${config.islandWidthDp} dp",
                    value = config.islandWidthDp.toFloat(),
                    valueRange = 70f..220f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandWidthDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_height),
                    valueLabel = "${config.islandHeightDp} dp",
                    value = config.islandHeightDp.toFloat(),
                    valueRange = 22f..54f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandHeightDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_offset_x),
                    valueLabel = "${config.islandOffsetXDp} dp",
                    value = config.islandOffsetXDp.toFloat(),
                    valueRange = -120f..120f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandOffsetXDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_offset_y),
                    valueLabel = "${config.islandOffsetYDp} dp",
                    value = config.islandOffsetYDp.toFloat(),
                    valueRange = 0f..48f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandOffsetYDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_compact_media_w),
                    valueLabel = "${config.islandCompactMediaWidthDp} dp",
                    value = config.islandCompactMediaWidthDp.toFloat(),
                    valueRange = 160f..300f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandCompactMediaWidthDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_compact_notif_w),
                    valueLabel = "${config.islandCompactNotifWidthDp} dp",
                    value = config.islandCompactNotifWidthDp.toFloat(),
                    valueRange = 190f..340f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandCompactNotifWidthDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_expanded_w),
                    valueLabel = "${config.islandExpandedWidthDp} dp",
                    value = config.islandExpandedWidthDp.toFloat(),
                    valueRange = 260f..380f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandExpandedWidthDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_expanded_media_h),
                    valueLabel = "${config.islandExpandedMediaHeightDp} dp",
                    value = config.islandExpandedMediaHeightDp.toFloat(),
                    valueRange = 135f..220f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandExpandedMediaHeightDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_expanded_notif_h),
                    valueLabel = "${config.islandExpandedNotifHeightDp} dp",
                    value = config.islandExpandedNotifHeightDp.toFloat(),
                    valueRange = 110f..210f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandExpandedNotifHeightDp = v.roundToIntSafe()) } }
                )
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_appearance),
                subtitle = stringResource(R.string.di_sec_appearance_sub),
                icon = Icons.Rounded.Palette,
                accentColor = Color(0xFFBF5AF2),
                expanded = secAppearance,
                onToggle = { secAppearance = !secAppearance }
            ) {
                Text(
                    text = stringResource(R.string.di_bg_style),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandBgStyle.AMOLED to stringResource(R.string.di_bg_amoled),
                        IslandBgStyle.GRAPHITE to stringResource(R.string.di_bg_graphite),
                        IslandBgStyle.MIDNIGHT to stringResource(R.string.di_bg_midnight),
                        IslandBgStyle.TINTED to stringResource(R.string.di_bg_tinted)
                    ),
                    selected = config.islandBgStyle,
                    onSelect = { s -> onUpdateConfig { it.copy(islandBgStyle = s) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.di_corner_mode),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandCornerMode.PILL to stringResource(R.string.di_corner_pill),
                        IslandCornerMode.SQUIRCLE to stringResource(R.string.di_corner_squircle),
                        IslandCornerMode.CUSTOM to stringResource(R.string.di_corner_custom)
                    ),
                    selected = config.islandCornerMode,
                    onSelect = { m -> onUpdateConfig { it.copy(islandCornerMode = m) } }
                )
                if (config.islandCornerMode == IslandCornerMode.CUSTOM) {
                    GlassDivider()
                    IosSliderRow(
                        title = stringResource(R.string.di_corner_radius),
                        valueLabel = "${config.islandCornerRadiusDp} dp",
                        value = config.islandCornerRadiusDp.toFloat(),
                        valueRange = 4f..44f,
                        onValueChange = { v -> onUpdateConfig { it.copy(islandCornerRadiusDp = v.roundToIntSafe()) } }
                    )
                }
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_border_enabled),
                    subtitle = stringResource(R.string.di_border_enabled_sub),
                    checked = config.islandBorderEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandBorderEnabled = v) } }
                )
                if (config.islandBorderEnabled) {
                    GlassDivider()
                    IosSliderRow(
                        title = stringResource(R.string.di_border_width),
                        valueLabel = String.format(Locale.US, "%.1f dp", config.islandBorderWidthTenths / 10f),
                        value = config.islandBorderWidthTenths.toFloat(),
                        valueRange = 2f..30f,
                        onValueChange = { v -> onUpdateConfig { it.copy(islandBorderWidthTenths = v.roundToIntSafe()) } }
                    )
                    GlassDivider()
                    IosSliderRow(
                        title = stringResource(R.string.di_border_opacity),
                        valueLabel = "${config.islandBorderOpacity}%",
                        value = config.islandBorderOpacity.toFloat(),
                        valueRange = 5f..100f,
                        onValueChange = { v -> onUpdateConfig { it.copy(islandBorderOpacity = v.roundToIntSafe()) } }
                    )
                    GlassDivider()
                    Text(
                        text = stringResource(R.string.di_border_color),
                        color = IosColors.TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    IosSegmentedRow(
                        items = listOf(
                            IslandAccentMode.WHITE to stringResource(R.string.di_col_white),
                            IslandAccentMode.DYNAMIC to stringResource(R.string.di_col_dynamic),
                            IslandAccentMode.BLUE to stringResource(R.string.di_col_blue)
                        ),
                        selected = config.islandBorderColorMode,
                        onSelect = { c -> onUpdateConfig { it.copy(islandBorderColorMode = c) } }
                    )
                    Spacer(Modifier.height(6.dp))
                    IosSegmentedRow(
                        items = listOf(
                            IslandAccentMode.GREEN to stringResource(R.string.di_col_green),
                            IslandAccentMode.PURPLE to stringResource(R.string.di_col_purple),
                            IslandAccentMode.RED to stringResource(R.string.di_col_red)
                        ),
                        selected = config.islandBorderColorMode,
                        onSelect = { c -> onUpdateConfig { it.copy(islandBorderColorMode = c) } }
                    )
                }
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_glow_shadow),
                    subtitle = stringResource(R.string.di_glow_shadow_sub),
                    checked = config.islandGlowShadow,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandGlowShadow = v) } }
                )
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_physics),
                subtitle = stringResource(R.string.di_sec_physics_sub),
                icon = Icons.Rounded.TouchApp,
                accentColor = IosColors.SystemOrange,
                expanded = secPhysics,
                onToggle = { secPhysics = !secPhysics }
            ) {
                IosSliderRow(
                    title = stringResource(R.string.di_spring_stiffness),
                    valueLabel = "${config.islandSpringStiffness}",
                    value = config.islandSpringStiffness.toFloat(),
                    valueRange = 150f..700f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandSpringStiffness = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_spring_damping),
                    valueLabel = "${config.islandSpringDamping}%",
                    value = config.islandSpringDamping.toFloat(),
                    valueRange = 45f..100f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandSpringDamping = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_haptic),
                    subtitle = stringResource(R.string.di_haptic_sub),
                    checked = config.islandHapticEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandHapticEnabled = v) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.di_tap_title),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandTapAction.EXPAND to stringResource(R.string.di_tap_expand),
                        IslandTapAction.OPEN_APP to stringResource(R.string.di_tap_open)
                    ),
                    selected = config.islandTapAction,
                    onSelect = { act -> onUpdateConfig { it.copy(islandTapAction = act) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.di_long_press_title),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandLongPressAction.OPEN_APP to stringResource(R.string.di_tap_open),
                        IslandLongPressAction.EXPAND to stringResource(R.string.di_tap_expand),
                        IslandLongPressAction.DISMISS to stringResource(R.string.di_action_dismiss),
                        IslandLongPressAction.NONE to stringResource(R.string.di_action_none)
                    ),
                    selected = config.islandLongPressAction,
                    onSelect = { act -> onUpdateConfig { it.copy(islandLongPressAction = act) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_swipe_dismiss),
                    subtitle = stringResource(R.string.di_swipe_dismiss_sub),
                    checked = config.islandSwipeDismiss,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandSwipeDismiss = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_idle_bounce),
                    subtitle = stringResource(R.string.di_idle_bounce_sub),
                    checked = config.islandIdleBounce,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandIdleBounce = v) } }
                )
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_notifications),
                subtitle = stringResource(R.string.di_sec_notifications_sub),
                icon = Icons.Rounded.NotificationsActive,
                accentColor = IosColors.SystemGreen,
                expanded = secNotifications,
                onToggle = { secNotifications = !secNotifications }
            ) {
                IosToggleRow(
                    title = stringResource(R.string.di_notifications),
                    subtitle = stringResource(R.string.di_notifications_sub),
                    checked = config.islandNotifications,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifications = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_notif_app_icon),
                    subtitle = stringResource(R.string.di_notif_app_icon_sub),
                    checked = config.islandNotifShowAppIcon,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifShowAppIcon = v) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_notif_duration),
                    valueLabel = String.format(Locale.US, "%.1f s", config.islandNotifDurationMs / 1000f),
                    value = config.islandNotifDurationMs.toFloat(),
                    valueRange = 2000f..12000f,
                    onValueChange = { v ->
                        val snapped = ((v / 250f).roundToIntSafe() * 250).coerceIn(2000, 12000)
                        onUpdateConfig { it.copy(islandNotifDurationMs = snapped) }
                    }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_notif_high_only),
                    subtitle = stringResource(R.string.di_notif_high_only_sub),
                    checked = config.islandNotifHighPriorityOnly,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifHighPriorityOnly = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_notif_privacy),
                    subtitle = stringResource(R.string.di_notif_privacy_sub),
                    checked = config.islandNotifPrivacyHideText,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifPrivacyHideText = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_notif_actions),
                    subtitle = stringResource(R.string.di_notif_actions_sub),
                    checked = config.islandNotifShowActions,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifShowActions = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_notif_keep_calls),
                    subtitle = stringResource(R.string.di_notif_keep_calls_sub),
                    checked = config.islandNotifKeepCalls,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifKeepCalls = v) } }
                )
                GlassDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBlockedAppsDialog = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = IosColors.SystemRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.di_blocked_apps),
                            color = IosColors.TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.di_blocked_apps_count, blockedSet.size),
                            color = IosColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = IosColors.TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_media),
                subtitle = stringResource(R.string.di_sec_media_sub),
                icon = Icons.Rounded.MusicNote,
                accentColor = Color(0xFFFF2D55),
                expanded = secMedia,
                onToggle = { secMedia = !secMedia }
            ) {
                IosToggleRow(
                    title = stringResource(R.string.di_media),
                    subtitle = stringResource(R.string.di_media_sub),
                    checked = config.islandMedia,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMedia = v) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.di_media_wave_style),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandWaveStyle.BARS to stringResource(R.string.di_wave_bars),
                        IslandWaveStyle.SINE to stringResource(R.string.di_wave_sine),
                        IslandWaveStyle.DOTS to stringResource(R.string.di_wave_dots),
                        IslandWaveStyle.NONE to stringResource(R.string.di_action_none)
                    ),
                    selected = config.islandMediaWaveStyle,
                    onSelect = { s -> onUpdateConfig { it.copy(islandMediaWaveStyle = s) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.di_media_wave_color),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandAccentMode.DYNAMIC to stringResource(R.string.di_col_dynamic),
                        IslandAccentMode.WHITE to stringResource(R.string.di_col_white),
                        IslandAccentMode.BLUE to stringResource(R.string.di_col_blue)
                    ),
                    selected = config.islandMediaWaveColor,
                    onSelect = { c -> onUpdateConfig { it.copy(islandMediaWaveColor = c) } }
                )
                Spacer(Modifier.height(6.dp))
                IosSegmentedRow(
                    items = listOf(
                        IslandAccentMode.GREEN to stringResource(R.string.di_col_green),
                        IslandAccentMode.PURPLE to stringResource(R.string.di_col_purple),
                        IslandAccentMode.RED to stringResource(R.string.di_col_red)
                    ),
                    selected = config.islandMediaWaveColor,
                    onSelect = { c -> onUpdateConfig { it.copy(islandMediaWaveColor = c) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_media_show_art),
                    checked = config.islandMediaShowArt,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMediaShowArt = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_media_art_round),
                    checked = config.islandMediaArtRound,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMediaArtRound = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_media_app_badge),
                    checked = config.islandMediaShowAppBadge,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMediaShowAppBadge = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_media_progress),
                    checked = config.islandMediaShowProgress,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMediaShowProgress = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_media_show_paused),
                    subtitle = stringResource(R.string.di_media_show_paused_sub),
                    checked = config.islandMediaShowPaused,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMediaShowPaused = v) } }
                )
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_record),
                subtitle = stringResource(R.string.di_sec_record_sub),
                icon = Icons.Rounded.FiberManualRecord,
                accentColor = IosColors.SystemRed,
                expanded = secRecord,
                onToggle = { secRecord = !secRecord }
            ) {
                IosToggleRow(
                    title = stringResource(R.string.di_screen_record),
                    subtitle = stringResource(R.string.di_screen_record_sub),
                    checked = config.islandScreenRecord,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandScreenRecord = v) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.di_record_style),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        IslandRecordStyle.DETACHED to stringResource(R.string.di_record_detached),
                        IslandRecordStyle.INLINE to stringResource(R.string.di_record_inline)
                    ),
                    selected = config.islandRecordStyle,
                    onSelect = { s -> onUpdateConfig { it.copy(islandRecordStyle = s) } }
                )
                if (config.islandRecordStyle == IslandRecordStyle.DETACHED) {
                    GlassDivider()
                    IosSliderRow(
                        title = stringResource(R.string.di_record_circle_size),
                        valueLabel = "${config.islandRecordCircleSizeDp} dp",
                        value = config.islandRecordCircleSizeDp.toFloat(),
                        valueRange = 22f..44f,
                        onValueChange = { v -> onUpdateConfig { it.copy(islandRecordCircleSizeDp = v.roundToIntSafe()) } }
                    )
                    GlassDivider()
                    IosSliderRow(
                        title = stringResource(R.string.di_record_circle_gap),
                        valueLabel = "${config.islandRecordCircleGapDp} dp",
                        value = config.islandRecordCircleGapDp.toFloat(),
                        valueRange = 2f..18f,
                        onValueChange = { v -> onUpdateConfig { it.copy(islandRecordCircleGapDp = v.roundToIntSafe()) } }
                    )
                }
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_record_pulse),
                    valueLabel = "${config.islandRecordPulseMs} ms",
                    value = config.islandRecordPulseMs.toFloat(),
                    valueRange = 500f..2400f,
                    onValueChange = { v ->
                        val snapped = ((v / 50f).roundToIntSafe() * 50).coerceIn(500, 2400)
                        onUpdateConfig { it.copy(islandRecordPulseMs = snapped) }
                    }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_record_timer),
                    checked = config.islandRecordShowTimer,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandRecordShowTimer = v) } }
                )
            }
        }

        item {
            CollapsibleGlassSectionCard(
                title = stringResource(R.string.di_sec_events),
                subtitle = stringResource(R.string.di_sec_events_sub),
                icon = Icons.Rounded.BatteryChargingFull,
                accentColor = Color(0xFF5E5CE6),
                expanded = secEvents,
                onToggle = { secEvents = !secEvents }
            ) {
                IosToggleRow(
                    title = stringResource(R.string.di_system_events),
                    subtitle = stringResource(R.string.di_system_events_sub),
                    checked = config.islandSystemEvents,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandSystemEvents = v) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_event_duration),
                    valueLabel = String.format(Locale.US, "%.1f s", config.islandEventDurationMs / 1000f),
                    value = config.islandEventDurationMs.toFloat(),
                    valueRange = 1500f..7000f,
                    onValueChange = { v ->
                        val snapped = ((v / 250f).roundToIntSafe() * 250).coerceIn(1500, 7000)
                        onUpdateConfig { it.copy(islandEventDurationMs = snapped) }
                    }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_ev_charging),
                    checked = config.islandEventCharging,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEventCharging = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_ev_low_bat),
                    checked = config.islandEventLowBattery,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEventLowBattery = v) } }
                )
                if (config.islandEventLowBattery) {
                    GlassDivider()
                    IosSliderRow(
                        title = stringResource(R.string.di_ev_low_bat_pct),
                        valueLabel = "${config.islandEventLowBatteryPct}%",
                        value = config.islandEventLowBatteryPct.toFloat(),
                        valueRange = 5f..35f,
                        onValueChange = { v -> onUpdateConfig { it.copy(islandEventLowBatteryPct = v.roundToIntSafe()) } }
                    )
                }
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_ev_ringer),
                    checked = config.islandEventRinger,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEventRinger = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_ev_dnd),
                    checked = config.islandEventDnd,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEventDnd = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_ev_bluetooth),
                    checked = config.islandEventBluetooth,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEventBluetooth = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_ev_privacy_dots),
                    checked = config.islandEventPrivacyDots,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandEventPrivacyDots = v) } }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x1AFF453A))
                    .border(0.8.dp, Color(0x44FF453A), RoundedCornerShape(18.dp))
                    .clickable {
                        onUpdateConfig { TransiOSPrefs.resetIslandDefaults(it) }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = IosColors.SystemRed,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.di_reset_defaults),
                    color = IosColors.SystemRed,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private data class InstalledAppEntry(
    val label: String,
    val packageName: String
)

@Composable
private fun BlockedAppsPickerDialog(
    blockedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    val apps = remember(context) {
        runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    val lbl = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                    InstalledAppEntry(lbl, pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }.getOrDefault(emptyList())
    }

    var searchQuery by remember { mutableStateOf("") }
    var selected by remember(blockedPackages) { mutableStateOf(blockedPackages) }

    val filtered = remember(apps, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.76f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF121215))
                .border(0.9.dp, Color(0x2AFFFFFF), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.di_blocked_apps),
                    color = IosColors.TextPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = IosColors.TextSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1C1C20))
                    .border(0.7.dp, Color(0x20FFFFFF), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = IosColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.di_search_apps),
                            color = IosColors.TextTertiary,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(IosColors.SystemBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isBlocked = selected.contains(app.packageName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selected = if (isBlocked) selected - app.packageName else selected + app.packageName
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                color = IosColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                color = IosColors.TextTertiary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isBlocked) IosColors.SystemRed else Color(0xFF2C2C30))
                                .border(0.8.dp, if (isBlocked) IosColors.SystemRed else Color(0x33FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isBlocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF232327))
                        .clickable { selected = emptySet() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.di_clear_all),
                        color = IosColors.TextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IosColors.SystemBlue)
                        .clickable { onSave(selected) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.di_save),
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidGlassScreen(
    config: TransiOSConfig,
    topPadding: Dp,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onUpdateConfig: ((TransiOSConfig) -> TransiOSConfig) -> Unit
) {
    val rimAlpha = (config.liquidGlassRimStrength / 100f).coerceIn(0.2f, 1f)
    val surfScale = (config.liquidGlassSurfaceOpacity / 100f).coerceIn(0.45f, 1.5f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BackToCustomizeRow(onBack = onBack)
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF0A1D3B),
                                Color(0xFF1F1147),
                                Color(0xFF0A2E38)
                            )
                        )
                    )
                    .border(0.9.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = Color(0x5532ADE6),
                        radius = 48.dp.toPx(),
                        center = Offset(size.width * 0.22f, size.height * 0.45f)
                    )
                    drawCircle(
                        color = Color(0x55BF5AF2),
                        radius = 54.dp.toPx(),
                        center = Offset(size.width * 0.78f, size.height * 0.55f)
                    )
                }

                val cardBg = if (config.liquidGlassNotifEnabled && config.masterEnabled) {
                    Color(0xFF141418).copy(alpha = (0.40f * surfScale).coerceIn(0.18f, 0.85f))
                } else {
                    Color(0xFF232327)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg)
                        .then(
                            if (config.liquidGlassNotifEnabled && config.masterEnabled) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        0.0f to Color.White.copy(alpha = 0.74f * rimAlpha),
                                        0.22f to Color.White.copy(alpha = 0.12f * rimAlpha),
                                        0.50f to Color.White.copy(alpha = 0.04f * rimAlpha),
                                        0.80f to Color.White.copy(alpha = 0.09f * rimAlpha),
                                        1.0f to Color.White.copy(alpha = 0.38f * rimAlpha)
                                    ),
                                    shape = RoundedCornerShape(22.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF32ADE6), Color(0xFF0A84FF))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lg_title),
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.lg_sub),
                            color = Color(0xFFD8D8E0),
                            fontSize = 12.2.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        item {
            GlassSectionCard {
                IosToggleRow(
                    title = stringResource(R.string.lg_enable),
                    subtitle = stringResource(R.string.lg_enable_sub),
                    checked = config.liquidGlassNotifEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(liquidGlassNotifEnabled = v) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.lg_blur_radius),
                    valueLabel = "${config.liquidGlassBlurDp} dp",
                    value = config.liquidGlassBlurDp.toFloat(),
                    valueRange = 12f..54f,
                    onValueChange = { v -> onUpdateConfig { it.copy(liquidGlassBlurDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.lg_rim_strength),
                    valueLabel = "${config.liquidGlassRimStrength}%",
                    value = config.liquidGlassRimStrength.toFloat(),
                    valueRange = 20f..100f,
                    onValueChange = { v -> onUpdateConfig { it.copy(liquidGlassRimStrength = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.lg_surface_opacity),
                    valueLabel = "${config.liquidGlassSurfaceOpacity}%",
                    value = config.liquidGlassSurfaceOpacity.toFloat(),
                    valueRange = 50f..150f,
                    onValueChange = { v -> onUpdateConfig { it.copy(liquidGlassSurfaceOpacity = v.roundToIntSafe()) } }
                )
            }
        }
    }
}

@Composable
fun StatusBarScreen(
    config: TransiOSConfig,
    topPadding: Dp,
    bottomPadding: Dp,
    onBack: (() -> Unit)? = null,
    onUpdateConfig: ((TransiOSConfig) -> TransiOSConfig) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (onBack != null) {
            item {
                BackToCustomizeRow(onBack = onBack)
            }
        }

        item {
            StatusBarLivePreview(config = config)
        }

        item {
            GlassSectionCard {
                IosToggleRow(
                    title = stringResource(R.string.sb_enable),
                    subtitle = stringResource(R.string.sb_enable_sub),
                    checked = config.statusBarEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(statusBarEnabled = v) } }
                )
            }
        }

        item {
            GlassSectionCard(title = stringResource(R.string.sb_era_title)) {
                IosSegmentedRow(
                    items = listOf(
                        StatusBarEra.IOS_6 to stringResource(R.string.sb_era_ios6),
                        StatusBarEra.IOS_10 to stringResource(R.string.sb_era_ios10),
                        StatusBarEra.IOS_26 to stringResource(R.string.sb_era_ios26)
                    ),
                    selected = config.statusBarEra,
                    onSelect = { era -> onUpdateConfig { it.copy(statusBarEra = era) } }
                )
                Spacer(Modifier.height(8.dp))
                IosSegmentedRow(
                    items = listOf(
                        StatusBarEra.IOS_27 to stringResource(R.string.sb_era_ios27),
                        StatusBarEra.IPADOS to stringResource(R.string.sb_era_ipados)
                    ),
                    selected = config.statusBarEra,
                    onSelect = { era -> onUpdateConfig { it.copy(statusBarEra = era) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.sb_battery_percent_title),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        BatteryPercentMode.HIDDEN to stringResource(R.string.sb_battery_percent_hidden),
                        BatteryPercentMode.INSIDE to stringResource(R.string.sb_battery_percent_inside),
                        BatteryPercentMode.BESIDE to stringResource(R.string.sb_battery_percent_beside)
                    ),
                    selected = config.batteryPercentMode,
                    onSelect = { mode -> onUpdateConfig { it.copy(batteryPercentMode = mode) } }
                )
            }
        }

        item {
            GlassSectionCard(title = stringResource(R.string.sb_cutout_title)) {
                IosSegmentedRow(
                    items = listOf(
                        CutoutPosition.AUTO to stringResource(R.string.sb_cutout_auto),
                        CutoutPosition.NONE to stringResource(R.string.sb_cutout_none),
                        CutoutPosition.LEFT to stringResource(R.string.sb_cutout_left),
                        CutoutPosition.CENTER to stringResource(R.string.sb_cutout_center),
                        CutoutPosition.RIGHT to stringResource(R.string.sb_cutout_right)
                    ),
                    selected = config.cutoutPosition,
                    onSelect = { pos -> onUpdateConfig { it.copy(cutoutPosition = pos) } }
                )
                GlassDivider()
                Text(
                    text = stringResource(R.string.sb_clock_pos),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        ClockPosition.LEFT to stringResource(R.string.sb_cutout_left),
                        ClockPosition.CENTER to stringResource(R.string.sb_cutout_center),
                        ClockPosition.RIGHT to stringResource(R.string.sb_cutout_right)
                    ),
                    selected = config.clockPosition,
                    onSelect = { pos -> onUpdateConfig { it.copy(clockPosition = pos) } }
                )
            }
        }

        item {
            GlassSectionCard {
                IosSliderRow(
                    title = stringResource(R.string.sb_clock_size),
                    valueLabel = "${config.clockSizeSp.roundToIntSafe()} sp",
                    value = config.clockSizeSp,
                    valueRange = 11f..20f,
                    onValueChange = { v -> onUpdateConfig { it.copy(clockSizeSp = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.sb_clock_bold),
                    checked = config.clockBold,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(clockBold = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.sb_clock_pill),
                    checked = config.clockBluePill,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(clockBluePill = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.sb_clock_seconds),
                    checked = config.clockShowSeconds,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(clockShowSeconds = v) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.sb_pad_start),
                    valueLabel = "${config.padStartDp} dp",
                    value = config.padStartDp.toFloat(),
                    valueRange = 0f..36f,
                    onValueChange = { v -> onUpdateConfig { it.copy(padStartDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.sb_pad_end),
                    valueLabel = "${config.padEndDp} dp",
                    value = config.padEndDp.toFloat(),
                    valueRange = 0f..36f,
                    onValueChange = { v -> onUpdateConfig { it.copy(padEndDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.sb_cutout_margin),
                    valueLabel = "${config.cutoutMarginDp} dp",
                    value = config.cutoutMarginDp.toFloat(),
                    valueRange = 0f..40f,
                    onValueChange = { v -> onUpdateConfig { it.copy(cutoutMarginDp = v.roundToIntSafe()) } }
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    config: TransiOSConfig,
    topPadding: Dp,
    bottomPadding: Dp,
    onUpdateConfig: ((TransiOSConfig) -> TransiOSConfig) -> Unit
) {
    val context = LocalContext.current
    val localeManager = remember(context) {
        context.getSystemService(LocaleManager::class.java)
    }
    val currentLangTag = run {
        val appLocales = localeManager?.applicationLocales
        if (appLocales == null || appLocales.isEmpty) {
            ""
        } else {
            when (appLocales.get(0)?.language) {
                "en" -> "en"
                "tr" -> "tr"
                "ru" -> "ru"
                else -> ""
            }
        }
    }

    val languageOptions = listOf(
        "" to stringResource(R.string.lang_system),
        "en" to "English",
        "tr" to "Türkçe",
        "ru" to "Русский"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassSectionCard(title = stringResource(R.string.lang_section)) {
                languageOptions.forEachIndexed { index, (tag, label) ->
                    if (index > 0) {
                        GlassDivider()
                    }
                    val selected = currentLangTag == tag
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                localeManager?.applicationLocales = if (tag.isEmpty()) {
                                    LocaleList.getEmptyLocaleList()
                                } else {
                                    LocaleList.forLanguageTags(tag)
                                }
                            }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = IosColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = IosColors.SystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassSectionCard(title = stringResource(R.string.dock_section)) {
                Text(
                    text = stringResource(R.string.dock_style),
                    color = IosColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                IosSegmentedRow(
                    items = listOf(
                        DockStyle.BLUR to stringResource(R.string.dock_style_blur),
                        DockStyle.LIQUID_GLASS to stringResource(R.string.dock_style_liquid)
                    ),
                    selected = config.dockStyle,
                    onSelect = { style -> onUpdateConfig { it.copy(dockStyle = style) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.dock_floating),
                    subtitle = stringResource(R.string.dock_floating_sub),
                    checked = config.dockFloating,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(dockFloating = v) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.dock_width),
                    valueLabel = "${config.dockWidthPercent}%",
                    value = config.dockWidthPercent.toFloat(),
                    valueRange = 60f..100f,
                    onValueChange = { v -> onUpdateConfig { it.copy(dockWidthPercent = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.dock_height),
                    valueLabel = "${config.dockHeightDp} dp",
                    value = config.dockHeightDp.toFloat(),
                    valueRange = 54f..90f,
                    onValueChange = { v -> onUpdateConfig { it.copy(dockHeightDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.dock_opacity),
                    valueLabel = "${config.dockOpacityPercent}%",
                    value = config.dockOpacityPercent.toFloat(),
                    valueRange = 25f..100f,
                    onValueChange = { v -> onUpdateConfig { it.copy(dockOpacityPercent = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.dock_font_size),
                    valueLabel = "${config.dockFontSizeSp} sp",
                    value = config.dockFontSizeSp.toFloat(),
                    valueRange = 9f..16f,
                    onValueChange = { v -> onUpdateConfig { it.copy(dockFontSizeSp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.dock_bottom_margin),
                    valueLabel = "${config.dockBottomMarginDp} dp",
                    value = config.dockBottomMarginDp.toFloat(),
                    valueRange = 0f..36f,
                    onValueChange = { v -> onUpdateConfig { it.copy(dockBottomMarginDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.dock_hide_scroll),
                    subtitle = stringResource(R.string.dock_hide_scroll_sub),
                    checked = config.dockHideOnScroll,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(dockHideOnScroll = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.dock_show_labels),
                    checked = config.dockShowLabels,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(dockShowLabels = v) } }
                )
            }
        }
    }
}
