package io.github.cq61tech.transios.ui

import android.app.LocaleManager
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cq61tech.transios.ModuleServiceState
import io.github.cq61tech.transios.R
import io.github.cq61tech.transios.data.BatteryPercentMode
import io.github.cq61tech.transios.data.ClockPosition
import io.github.cq61tech.transios.data.CutoutPosition
import io.github.cq61tech.transios.data.DockStyle
import io.github.cq61tech.transios.data.IslandTapAction
import io.github.cq61tech.transios.data.StatusBarEra
import io.github.cq61tech.transios.data.TransiOSConfig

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

@Composable
fun DynamicIslandScreen(
    config: TransiOSConfig,
    topPadding: Dp,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onUpdateConfig: ((TransiOSConfig) -> TransiOSConfig) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "islandPreview")
    val recPulse by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680),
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BackToCustomizeRow(onBack = onBack)
        }

        item {
            val previewAlpha = if (config.islandEnabled && config.masterEnabled) 1f else 0.42f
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
                    .padding(vertical = 18.dp, horizontal = 16.dp)
                    .alpha(previewAlpha),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val pillW = config.islandWidthDp.coerceIn(80, 200).dp
                val pillH = config.islandHeightDp.coerceIn(24, 50).dp
                val showMedia = config.islandMedia
                val effectiveW = if (showMedia) (pillW + 52.dp).coerceAtMost(236.dp) else pillW

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(effectiveW)
                            .height(pillH)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black)
                            .border(0.75.dp, Color(0x2AFFFFFF), RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showMedia) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((pillH - 12.dp).coerceIn(16.dp, 26.dp))
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFFBF5AF2), Color(0xFF0A84FF))
                                            )
                                        )
                                )
                                Canvas(modifier = Modifier.size(width = 21.dp, height = 14.dp)) {
                                    val count = 5
                                    val gap = 1.8.dp.toPx()
                                    val bw = (size.width - gap * (count - 1)) / count
                                    for (i in 0 until count) {
                                        val amp = ((kotlin.math.sin(wavePhase + i * 1.1f) + 1f) * 0.5f)
                                        val h = size.height * (0.25f + 0.65f * amp)
                                        drawRoundRect(
                                            color = Color(0xFFBF5AF2),
                                            topLeft = Offset(i * (bw + gap), (size.height - h) / 2f),
                                            size = Size(bw, h),
                                            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (config.islandScreenRecord) {
                        Spacer(Modifier.width(6.5.dp))
                        val circleSize = pillH.coerceIn(26.dp, 36.dp)
                        Box(
                            modifier = Modifier
                                .size(circleSize)
                                .clip(CircleShape)
                                .background(Color.Black)
                                .border(0.75.dp, Color(0x28FFFFFF), CircleShape),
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

                Spacer(Modifier.height(14.dp))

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
            GlassSectionCard {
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
            }
        }

        item {
            GlassSectionCard(title = stringResource(R.string.di_activities_section)) {
                IosToggleRow(
                    title = stringResource(R.string.di_media),
                    subtitle = stringResource(R.string.di_media_sub),
                    checked = config.islandMedia,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandMedia = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_screen_record),
                    subtitle = stringResource(R.string.di_screen_record_sub),
                    checked = config.islandScreenRecord,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandScreenRecord = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_notifications),
                    subtitle = stringResource(R.string.di_notifications_sub),
                    checked = config.islandNotifications,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandNotifications = v) } }
                )
                GlassDivider()
                IosToggleRow(
                    title = stringResource(R.string.di_system_events),
                    subtitle = stringResource(R.string.di_system_events_sub),
                    checked = config.islandSystemEvents,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(islandSystemEvents = v) } }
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
            }
        }

        item {
            GlassSectionCard(title = stringResource(R.string.di_geometry_section)) {
                IosSliderRow(
                    title = stringResource(R.string.di_width),
                    valueLabel = "${config.islandWidthDp} dp",
                    value = config.islandWidthDp.toFloat(),
                    valueRange = 80f..200f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandWidthDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_height),
                    valueLabel = "${config.islandHeightDp} dp",
                    value = config.islandHeightDp.toFloat(),
                    valueRange = 24f..50f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandHeightDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_offset_x),
                    valueLabel = "${config.islandOffsetXDp} dp",
                    value = config.islandOffsetXDp.toFloat(),
                    valueRange = -80f..80f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandOffsetXDp = v.roundToIntSafe()) } }
                )
                GlassDivider()
                IosSliderRow(
                    title = stringResource(R.string.di_offset_y),
                    valueLabel = "${config.islandOffsetYDp} dp",
                    value = config.islandOffsetYDp.toFloat(),
                    valueRange = 0f..32f,
                    onValueChange = { v -> onUpdateConfig { it.copy(islandOffsetYDp = v.roundToIntSafe()) } }
                )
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
                    Color(0x68141418)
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
