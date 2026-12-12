package io.github.cq61tech.transios.ui

import android.app.LocaleManager
import android.os.LocaleList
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
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onOpenStatusBar: () -> Unit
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
                    iconBg = Color(0xFF32ADE6),
                    title = stringResource(R.string.customize_cc_title),
                    subtitle = stringResource(R.string.customize_cc_sub),
                    badge = soonText
                )
                GlassDivider()
                CustomizeModuleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    iconBg = Color(0xFFBF5AF2),
                    title = stringResource(R.string.customize_island_title),
                    subtitle = stringResource(R.string.customize_island_sub),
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
