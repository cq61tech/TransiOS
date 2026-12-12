package io.github.cq61tech.transios.data

import android.content.SharedPreferences

enum class StatusBarEra(val id: String) {
    IOS_6("ios6"),
    IOS_10("ios10"),
    IOS_26("ios26"),
    IOS_27("ios27"),
    IPADOS("ipados");

    companion object {
        fun fromId(id: String?): StatusBarEra = entries.firstOrNull { it.id == id } ?: IOS_26
    }
}

enum class CutoutPosition(val id: String) {
    AUTO("auto"),
    NONE("none"),
    LEFT("left"),
    CENTER("center"),
    RIGHT("right");

    companion object {
        fun fromId(id: String?): CutoutPosition = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class ClockPosition(val id: String) {
    LEFT("left"),
    CENTER("center"),
    RIGHT("right");

    companion object {
        fun fromId(id: String?): ClockPosition = entries.firstOrNull { it.id == id } ?: LEFT
    }
}

enum class BatteryPercentMode(val id: String) {
    HIDDEN("hidden"),
    INSIDE("inside"),
    BESIDE("beside");

    companion object {
        fun fromId(id: String?): BatteryPercentMode = entries.firstOrNull { it.id == id } ?: INSIDE
    }
}

enum class DockStyle(val id: String) {
    BLUR("blur"),
    LIQUID_GLASS("liquid_glass");

    companion object {
        fun fromId(id: String?): DockStyle = entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
    }
}

enum class IslandTapAction(val id: String) {
    EXPAND("expand"),
    OPEN_APP("open_app");

    companion object {
        fun fromId(id: String?): IslandTapAction = entries.firstOrNull { it.id == id } ?: EXPAND
    }
}

data class TransiOSConfig(
    val masterEnabled: Boolean = true,
    val romWarningDismissed: Boolean = false,
    val watchdogResetToken: Long = 0L,

    val statusBarEnabled: Boolean = true,
    val statusBarEra: StatusBarEra = StatusBarEra.IOS_26,
    val batteryPercentMode: BatteryPercentMode = BatteryPercentMode.INSIDE,
    val cutoutPosition: CutoutPosition = CutoutPosition.AUTO,
    val clockPosition: ClockPosition = ClockPosition.LEFT,
    val clockSizeSp: Float = 15f,
    val clockBold: Boolean = true,
    val clockBluePill: Boolean = false,
    val clockShowSeconds: Boolean = false,
    val padStartDp: Int = 14,
    val padEndDp: Int = 14,
    val cutoutMarginDp: Int = 8,

    val islandEnabled: Boolean = true,
    val islandAlwaysOn: Boolean = true,
    val islandNotifications: Boolean = true,
    val islandMedia: Boolean = true,
    val islandScreenRecord: Boolean = true,
    val islandSystemEvents: Boolean = true,
    val islandTapAction: IslandTapAction = IslandTapAction.EXPAND,
    val islandWidthDp: Int = 122,
    val islandHeightDp: Int = 35,
    val islandOffsetXDp: Int = 0,
    val islandOffsetYDp: Int = 6,
    val islandPreviewTrigger: Long = 0L,

    val liquidGlassNotifEnabled: Boolean = true,
    val liquidGlassBlurDp: Int = 34,
    val liquidGlassRimStrength: Int = 85,

    val dockStyle: DockStyle = DockStyle.LIQUID_GLASS,
    val dockFloating: Boolean = true,
    val dockWidthPercent: Int = 90,
    val dockHeightDp: Int = 72,
    val dockOpacityPercent: Int = 100,
    val dockFontSizeSp: Int = 12,
    val dockBottomMarginDp: Int = 12,
    val dockHideOnScroll: Boolean = true,
    val dockShowLabels: Boolean = true
)

object TransiOSPrefs {
    const val PREFS_NAME = "transios_config"
    const val LOCAL_STATE_PREFS = "transios_local_state"
    const val ACTION_WATCHDOG_TRIPPED = "io.github.cq61tech.transios.ACTION_WATCHDOG_TRIPPED"

    const val KEY_MASTER_ENABLED = "master_enabled"
    const val KEY_ROM_WARN_DISMISSED = "rom_warn_dismissed"
    const val KEY_WATCHDOG_RESET_TOKEN = "watchdog_reset_token"
    const val KEY_WATCHDOG_TRIPPED = "watchdog_tripped"

    const val KEY_SB_ENABLED = "sb_enabled"
    const val KEY_SB_ERA = "sb_era"
    const val KEY_SB_BATTERY_PERCENT = "sb_battery_percent"
    const val KEY_SB_CUTOUT_POS = "sb_cutout_pos"
    const val KEY_SB_CLOCK_POS = "sb_clock_pos"
    const val KEY_SB_CLOCK_SIZE = "sb_clock_size"
    const val KEY_SB_CLOCK_BOLD = "sb_clock_bold"
    const val KEY_SB_CLOCK_PILL = "sb_clock_pill"
    const val KEY_SB_CLOCK_SECONDS = "sb_clock_seconds"
    const val KEY_SB_PAD_START = "sb_pad_start"
    const val KEY_SB_PAD_END = "sb_pad_end"
    const val KEY_SB_CUTOUT_MARGIN = "sb_cutout_margin"

    const val KEY_DI_ENABLED = "di_enabled"
    const val KEY_DI_ALWAYS_ON = "di_always_on"
    const val KEY_DI_NOTIFICATIONS = "di_notifications"
    const val KEY_DI_MEDIA = "di_media"
    const val KEY_DI_SCREEN_RECORD = "di_screen_record"
    const val KEY_DI_SYSTEM_EVENTS = "di_system_events"
    const val KEY_DI_TAP_ACTION = "di_tap_action"
    const val KEY_DI_WIDTH = "di_width_dp"
    const val KEY_DI_HEIGHT = "di_height_dp"
    const val KEY_DI_OFFSET_X = "di_offset_x"
    const val KEY_DI_OFFSET_Y = "di_offset_y"
    const val KEY_DI_PREVIEW_TRIGGER = "di_preview_trigger"

    const val KEY_LG_NOTIF_ENABLED = "lg_notif_enabled"
    const val KEY_LG_BLUR_DP = "lg_blur_dp"
    const val KEY_LG_RIM_STRENGTH = "lg_rim_strength"

    const val KEY_DOCK_STYLE = "dock_style"
    const val KEY_DOCK_FLOATING = "dock_floating"
    const val KEY_DOCK_WIDTH = "dock_width"
    const val KEY_DOCK_HEIGHT = "dock_height"
    const val KEY_DOCK_OPACITY = "dock_opacity"
    const val KEY_DOCK_FONT_SIZE = "dock_font_size"
    const val KEY_DOCK_BOTTOM_MARGIN = "dock_bottom_margin"
    const val KEY_DOCK_HIDE_SCROLL = "dock_hide_scroll"
    const val KEY_DOCK_SHOW_LABELS = "dock_show_labels"

    fun load(prefs: SharedPreferences): TransiOSConfig = TransiOSConfig(
        masterEnabled = prefs.getBoolean(KEY_MASTER_ENABLED, true),
        romWarningDismissed = prefs.getBoolean(KEY_ROM_WARN_DISMISSED, false),
        watchdogResetToken = prefs.getLong(KEY_WATCHDOG_RESET_TOKEN, 0L),
        statusBarEnabled = prefs.getBoolean(KEY_SB_ENABLED, true),
        statusBarEra = StatusBarEra.fromId(prefs.getString(KEY_SB_ERA, StatusBarEra.IOS_26.id)),
        batteryPercentMode = BatteryPercentMode.fromId(
            prefs.getString(KEY_SB_BATTERY_PERCENT, BatteryPercentMode.INSIDE.id)
        ),
        cutoutPosition = CutoutPosition.fromId(prefs.getString(KEY_SB_CUTOUT_POS, CutoutPosition.AUTO.id)),
        clockPosition = ClockPosition.fromId(prefs.getString(KEY_SB_CLOCK_POS, ClockPosition.LEFT.id)),
        clockSizeSp = prefs.getFloat(KEY_SB_CLOCK_SIZE, 15f),
        clockBold = prefs.getBoolean(KEY_SB_CLOCK_BOLD, true),
        clockBluePill = prefs.getBoolean(KEY_SB_CLOCK_PILL, false),
        clockShowSeconds = prefs.getBoolean(KEY_SB_CLOCK_SECONDS, false),
        padStartDp = prefs.getInt(KEY_SB_PAD_START, 14),
        padEndDp = prefs.getInt(KEY_SB_PAD_END, 14),
        cutoutMarginDp = prefs.getInt(KEY_SB_CUTOUT_MARGIN, 8),
        islandEnabled = prefs.getBoolean(KEY_DI_ENABLED, true),
        islandAlwaysOn = prefs.getBoolean(KEY_DI_ALWAYS_ON, true),
        islandNotifications = prefs.getBoolean(KEY_DI_NOTIFICATIONS, true),
        islandMedia = prefs.getBoolean(KEY_DI_MEDIA, true),
        islandScreenRecord = prefs.getBoolean(KEY_DI_SCREEN_RECORD, true),
        islandSystemEvents = prefs.getBoolean(KEY_DI_SYSTEM_EVENTS, true),
        islandTapAction = IslandTapAction.fromId(prefs.getString(KEY_DI_TAP_ACTION, IslandTapAction.EXPAND.id)),
        islandWidthDp = prefs.getInt(KEY_DI_WIDTH, 122),
        islandHeightDp = prefs.getInt(KEY_DI_HEIGHT, 35),
        islandOffsetXDp = prefs.getInt(KEY_DI_OFFSET_X, 0),
        islandOffsetYDp = prefs.getInt(KEY_DI_OFFSET_Y, 6),
        islandPreviewTrigger = prefs.getLong(KEY_DI_PREVIEW_TRIGGER, 0L),
        liquidGlassNotifEnabled = prefs.getBoolean(KEY_LG_NOTIF_ENABLED, true),
        liquidGlassBlurDp = prefs.getInt(KEY_LG_BLUR_DP, 34),
        liquidGlassRimStrength = prefs.getInt(KEY_LG_RIM_STRENGTH, 85),
        dockStyle = DockStyle.fromId(prefs.getString(KEY_DOCK_STYLE, DockStyle.LIQUID_GLASS.id)),
        dockFloating = prefs.getBoolean(KEY_DOCK_FLOATING, true),
        dockWidthPercent = prefs.getInt(KEY_DOCK_WIDTH, 90),
        dockHeightDp = prefs.getInt(KEY_DOCK_HEIGHT, 72),
        dockOpacityPercent = prefs.getInt(KEY_DOCK_OPACITY, 100),
        dockFontSizeSp = prefs.getInt(KEY_DOCK_FONT_SIZE, 12),
        dockBottomMarginDp = prefs.getInt(KEY_DOCK_BOTTOM_MARGIN, 12),
        dockHideOnScroll = prefs.getBoolean(KEY_DOCK_HIDE_SCROLL, true),
        dockShowLabels = prefs.getBoolean(KEY_DOCK_SHOW_LABELS, true)
    )

    fun save(prefs: SharedPreferences, c: TransiOSConfig) {
        prefs.edit()
            .putBoolean(KEY_MASTER_ENABLED, c.masterEnabled)
            .putBoolean(KEY_ROM_WARN_DISMISSED, c.romWarningDismissed)
            .putLong(KEY_WATCHDOG_RESET_TOKEN, c.watchdogResetToken)
            .putBoolean(KEY_SB_ENABLED, c.statusBarEnabled)
            .putString(KEY_SB_ERA, c.statusBarEra.id)
            .putString(KEY_SB_BATTERY_PERCENT, c.batteryPercentMode.id)
            .putString(KEY_SB_CUTOUT_POS, c.cutoutPosition.id)
            .putString(KEY_SB_CLOCK_POS, c.clockPosition.id)
            .putFloat(KEY_SB_CLOCK_SIZE, c.clockSizeSp)
            .putBoolean(KEY_SB_CLOCK_BOLD, c.clockBold)
            .putBoolean(KEY_SB_CLOCK_PILL, c.clockBluePill)
            .putBoolean(KEY_SB_CLOCK_SECONDS, c.clockShowSeconds)
            .putInt(KEY_SB_PAD_START, c.padStartDp)
            .putInt(KEY_SB_PAD_END, c.padEndDp)
            .putInt(KEY_SB_CUTOUT_MARGIN, c.cutoutMarginDp)
            .putBoolean(KEY_DI_ENABLED, c.islandEnabled)
            .putBoolean(KEY_DI_ALWAYS_ON, c.islandAlwaysOn)
            .putBoolean(KEY_DI_NOTIFICATIONS, c.islandNotifications)
            .putBoolean(KEY_DI_MEDIA, c.islandMedia)
            .putBoolean(KEY_DI_SCREEN_RECORD, c.islandScreenRecord)
            .putBoolean(KEY_DI_SYSTEM_EVENTS, c.islandSystemEvents)
            .putString(KEY_DI_TAP_ACTION, c.islandTapAction.id)
            .putInt(KEY_DI_WIDTH, c.islandWidthDp)
            .putInt(KEY_DI_HEIGHT, c.islandHeightDp)
            .putInt(KEY_DI_OFFSET_X, c.islandOffsetXDp)
            .putInt(KEY_DI_OFFSET_Y, c.islandOffsetYDp)
            .putLong(KEY_DI_PREVIEW_TRIGGER, c.islandPreviewTrigger)
            .putBoolean(KEY_LG_NOTIF_ENABLED, c.liquidGlassNotifEnabled)
            .putInt(KEY_LG_BLUR_DP, c.liquidGlassBlurDp)
            .putInt(KEY_LG_RIM_STRENGTH, c.liquidGlassRimStrength)
            .putString(KEY_DOCK_STYLE, c.dockStyle.id)
            .putBoolean(KEY_DOCK_FLOATING, c.dockFloating)
            .putInt(KEY_DOCK_WIDTH, c.dockWidthPercent)
            .putInt(KEY_DOCK_HEIGHT, c.dockHeightDp)
            .putInt(KEY_DOCK_OPACITY, c.dockOpacityPercent)
            .putInt(KEY_DOCK_FONT_SIZE, c.dockFontSizeSp)
            .putInt(KEY_DOCK_BOTTOM_MARGIN, c.dockBottomMarginDp)
            .putBoolean(KEY_DOCK_HIDE_SCROLL, c.dockHideOnScroll)
            .putBoolean(KEY_DOCK_SHOW_LABELS, c.dockShowLabels)
            .apply()
    }
}
