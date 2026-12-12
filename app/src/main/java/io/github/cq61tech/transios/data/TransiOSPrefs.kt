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

enum class IslandLongPressAction(val id: String) {
    OPEN_APP("open_app"),
    EXPAND("expand"),
    DISMISS("dismiss"),
    NONE("none");

    companion object {
        fun fromId(id: String?): IslandLongPressAction = entries.firstOrNull { it.id == id } ?: OPEN_APP
    }
}

enum class IslandBgStyle(val id: String) {
    AMOLED("amoled"),
    GRAPHITE("graphite"),
    MIDNIGHT("midnight"),
    TINTED("tinted");

    companion object {
        fun fromId(id: String?): IslandBgStyle = entries.firstOrNull { it.id == id } ?: AMOLED
    }
}

enum class IslandCornerMode(val id: String) {
    PILL("pill"),
    SQUIRCLE("squircle"),
    CUSTOM("custom");

    companion object {
        fun fromId(id: String?): IslandCornerMode = entries.firstOrNull { it.id == id } ?: PILL
    }
}

enum class IslandAccentMode(val id: String) {
    WHITE("white"),
    DYNAMIC("dynamic"),
    BLUE("blue"),
    GREEN("green"),
    PURPLE("purple"),
    RED("red");

    companion object {
        fun fromId(id: String?, fallback: IslandAccentMode = WHITE): IslandAccentMode =
            entries.firstOrNull { it.id == id } ?: fallback
    }
}

enum class IslandWaveStyle(val id: String) {
    BARS("bars"),
    SINE("sine"),
    DOTS("dots"),
    NONE("none");

    companion object {
        fun fromId(id: String?): IslandWaveStyle = entries.firstOrNull { it.id == id } ?: BARS
    }
}

enum class IslandRecordStyle(val id: String) {
    DETACHED("detached"),
    INLINE("inline");

    companion object {
        fun fromId(id: String?): IslandRecordStyle = entries.firstOrNull { it.id == id } ?: DETACHED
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
    val islandHideLandscape: Boolean = true,
    val islandHideLockscreen: Boolean = false,
    val islandIdleOpacity: Int = 100,
    val islandActiveOpacity: Int = 100,

    val islandWidthDp: Int = 122,
    val islandHeightDp: Int = 35,
    val islandOffsetXDp: Int = 0,
    val islandOffsetYDp: Int = 6,
    val islandCompactMediaWidthDp: Int = 196,
    val islandCompactNotifWidthDp: Int = 248,
    val islandExpandedWidthDp: Int = 354,
    val islandExpandedMediaHeightDp: Int = 168,
    val islandExpandedNotifHeightDp: Int = 152,

    val islandBgStyle: IslandBgStyle = IslandBgStyle.AMOLED,
    val islandCornerMode: IslandCornerMode = IslandCornerMode.PILL,
    val islandCornerRadiusDp: Int = 20,
    val islandBorderEnabled: Boolean = true,
    val islandBorderWidthTenths: Int = 8,
    val islandBorderOpacity: Int = 30,
    val islandBorderColorMode: IslandAccentMode = IslandAccentMode.WHITE,
    val islandGlowShadow: Boolean = false,

    val islandSpringStiffness: Int = 370,
    val islandSpringDamping: Int = 76,
    val islandHapticEnabled: Boolean = true,
    val islandTapAction: IslandTapAction = IslandTapAction.EXPAND,
    val islandLongPressAction: IslandLongPressAction = IslandLongPressAction.OPEN_APP,
    val islandSwipeDismiss: Boolean = true,
    val islandIdleBounce: Boolean = true,

    val islandNotifications: Boolean = true,
    val islandNotifDurationMs: Int = 4800,
    val islandNotifShowAppIcon: Boolean = true,
    val islandNotifHighPriorityOnly: Boolean = true,
    val islandNotifPrivacyHideText: Boolean = false,
    val islandNotifShowActions: Boolean = true,
    val islandNotifKeepCalls: Boolean = true,
    val islandNotifBlockedPkgs: String = "",

    val islandMedia: Boolean = true,
    val islandMediaWaveStyle: IslandWaveStyle = IslandWaveStyle.BARS,
    val islandMediaWaveColor: IslandAccentMode = IslandAccentMode.DYNAMIC,
    val islandMediaShowArt: Boolean = true,
    val islandMediaArtRound: Boolean = false,
    val islandMediaShowAppBadge: Boolean = true,
    val islandMediaShowProgress: Boolean = true,
    val islandMediaShowPaused: Boolean = false,

    val islandScreenRecord: Boolean = true,
    val islandRecordStyle: IslandRecordStyle = IslandRecordStyle.DETACHED,
    val islandRecordCircleSizeDp: Int = 34,
    val islandRecordCircleGapDp: Int = 6,
    val islandRecordPulseMs: Int = 1300,
    val islandRecordShowTimer: Boolean = true,

    val islandSystemEvents: Boolean = true,
    val islandEventDurationMs: Int = 3200,
    val islandEventCharging: Boolean = true,
    val islandEventLowBattery: Boolean = true,
    val islandEventLowBatteryPct: Int = 20,
    val islandEventRinger: Boolean = true,
    val islandEventDnd: Boolean = true,
    val islandEventBluetooth: Boolean = true,
    val islandEventPrivacyDots: Boolean = true,

    val islandPreviewTrigger: Long = 0L,

    val liquidGlassNotifEnabled: Boolean = true,
    val liquidGlassBlurDp: Int = 34,
    val liquidGlassRimStrength: Int = 85,
    val liquidGlassSurfaceOpacity: Int = 100,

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
    const val KEY_DI_HIDE_LANDSCAPE = "di_hide_landscape"
    const val KEY_DI_HIDE_LOCKSCREEN = "di_hide_lockscreen"
    const val KEY_DI_IDLE_OPACITY = "di_idle_opacity"
    const val KEY_DI_ACTIVE_OPACITY = "di_active_opacity"

    const val KEY_DI_WIDTH = "di_width_dp"
    const val KEY_DI_HEIGHT = "di_height_dp"
    const val KEY_DI_OFFSET_X = "di_offset_x"
    const val KEY_DI_OFFSET_Y = "di_offset_y"
    const val KEY_DI_COMPACT_MEDIA_W = "di_compact_media_w"
    const val KEY_DI_COMPACT_NOTIF_W = "di_compact_notif_w"
    const val KEY_DI_EXPANDED_W = "di_expanded_w"
    const val KEY_DI_EXPANDED_MEDIA_H = "di_expanded_media_h"
    const val KEY_DI_EXPANDED_NOTIF_H = "di_expanded_notif_h"

    const val KEY_DI_BG_STYLE = "di_bg_style"
    const val KEY_DI_CORNER_MODE = "di_corner_mode"
    const val KEY_DI_CORNER_RADIUS = "di_corner_radius"
    const val KEY_DI_BORDER_ENABLED = "di_border_enabled"
    const val KEY_DI_BORDER_WIDTH = "di_border_width"
    const val KEY_DI_BORDER_OPACITY = "di_border_opacity"
    const val KEY_DI_BORDER_COLOR = "di_border_color"
    const val KEY_DI_GLOW_SHADOW = "di_glow_shadow"

    const val KEY_DI_SPRING_STIFFNESS = "di_spring_stiffness"
    const val KEY_DI_SPRING_DAMPING = "di_spring_damping"
    const val KEY_DI_HAPTIC_ENABLED = "di_haptic_enabled"
    const val KEY_DI_TAP_ACTION = "di_tap_action"
    const val KEY_DI_LONG_PRESS_ACTION = "di_long_press_action"
    const val KEY_DI_SWIPE_DISMISS = "di_swipe_dismiss"
    const val KEY_DI_IDLE_BOUNCE = "di_idle_bounce"

    const val KEY_DI_NOTIFICATIONS = "di_notifications"
    const val KEY_DI_NOTIF_DURATION = "di_notif_duration_ms"
    const val KEY_DI_NOTIF_APP_ICON = "di_notif_show_app_icon"
    const val KEY_DI_NOTIF_HIGH_ONLY = "di_notif_high_priority_only"
    const val KEY_DI_NOTIF_PRIVACY = "di_notif_privacy_hide_text"
    const val KEY_DI_NOTIF_ACTIONS = "di_notif_show_actions"
    const val KEY_DI_NOTIF_KEEP_CALLS = "di_notif_keep_calls"
    const val KEY_DI_NOTIF_BLOCKED_PKGS = "di_notif_blocked_pkgs"

    const val KEY_DI_MEDIA = "di_media"
    const val KEY_DI_MEDIA_WAVE_STYLE = "di_media_wave_style"
    const val KEY_DI_MEDIA_WAVE_COLOR = "di_media_wave_color"
    const val KEY_DI_MEDIA_SHOW_ART = "di_media_show_art"
    const val KEY_DI_MEDIA_ART_ROUND = "di_media_art_round"
    const val KEY_DI_MEDIA_APP_BADGE = "di_media_show_app_badge"
    const val KEY_DI_MEDIA_PROGRESS = "di_media_show_progress"
    const val KEY_DI_MEDIA_SHOW_PAUSED = "di_media_show_paused"

    const val KEY_DI_SCREEN_RECORD = "di_screen_record"
    const val KEY_DI_RECORD_STYLE = "di_record_style"
    const val KEY_DI_RECORD_CIRCLE_SIZE = "di_record_circle_size"
    const val KEY_DI_RECORD_CIRCLE_GAP = "di_record_circle_gap"
    const val KEY_DI_RECORD_PULSE_MS = "di_record_pulse_ms"
    const val KEY_DI_RECORD_SHOW_TIMER = "di_record_show_timer"

    const val KEY_DI_SYSTEM_EVENTS = "di_system_events"
    const val KEY_DI_EVENT_DURATION = "di_event_duration_ms"
    const val KEY_DI_EVENT_CHARGING = "di_event_charging"
    const val KEY_DI_EVENT_LOW_BAT = "di_event_low_battery"
    const val KEY_DI_EVENT_LOW_BAT_PCT = "di_event_low_battery_pct"
    const val KEY_DI_EVENT_RINGER = "di_event_ringer"
    const val KEY_DI_EVENT_DND = "di_event_dnd"
    const val KEY_DI_EVENT_BLUETOOTH = "di_event_bluetooth"
    const val KEY_DI_EVENT_PRIVACY_DOTS = "di_event_privacy_dots"

    const val KEY_DI_PREVIEW_TRIGGER = "di_preview_trigger"

    const val KEY_LG_NOTIF_ENABLED = "lg_notif_enabled"
    const val KEY_LG_BLUR_DP = "lg_blur_dp"
    const val KEY_LG_RIM_STRENGTH = "lg_rim_strength"
    const val KEY_LG_SURFACE_OPACITY = "lg_surface_opacity"

    const val KEY_DOCK_STYLE = "dock_style"
    const val KEY_DOCK_FLOATING = "dock_floating"
    const val KEY_DOCK_WIDTH = "dock_width"
    const val KEY_DOCK_HEIGHT = "dock_height"
    const val KEY_DOCK_OPACITY = "dock_opacity"
    const val KEY_DOCK_FONT_SIZE = "dock_font_size"
    const val KEY_DOCK_BOTTOM_MARGIN = "dock_bottom_margin"
    const val KEY_DOCK_HIDE_SCROLL = "dock_hide_scroll"
    const val KEY_DOCK_SHOW_LABELS = "dock_show_labels"

    fun resetIslandDefaults(c: TransiOSConfig): TransiOSConfig {
        val d = TransiOSConfig()
        return c.copy(
            islandEnabled = d.islandEnabled,
            islandAlwaysOn = d.islandAlwaysOn,
            islandHideLandscape = d.islandHideLandscape,
            islandHideLockscreen = d.islandHideLockscreen,
            islandIdleOpacity = d.islandIdleOpacity,
            islandActiveOpacity = d.islandActiveOpacity,
            islandWidthDp = d.islandWidthDp,
            islandHeightDp = d.islandHeightDp,
            islandOffsetXDp = d.islandOffsetXDp,
            islandOffsetYDp = d.islandOffsetYDp,
            islandCompactMediaWidthDp = d.islandCompactMediaWidthDp,
            islandCompactNotifWidthDp = d.islandCompactNotifWidthDp,
            islandExpandedWidthDp = d.islandExpandedWidthDp,
            islandExpandedMediaHeightDp = d.islandExpandedMediaHeightDp,
            islandExpandedNotifHeightDp = d.islandExpandedNotifHeightDp,
            islandBgStyle = d.islandBgStyle,
            islandCornerMode = d.islandCornerMode,
            islandCornerRadiusDp = d.islandCornerRadiusDp,
            islandBorderEnabled = d.islandBorderEnabled,
            islandBorderWidthTenths = d.islandBorderWidthTenths,
            islandBorderOpacity = d.islandBorderOpacity,
            islandBorderColorMode = d.islandBorderColorMode,
            islandGlowShadow = d.islandGlowShadow,
            islandSpringStiffness = d.islandSpringStiffness,
            islandSpringDamping = d.islandSpringDamping,
            islandHapticEnabled = d.islandHapticEnabled,
            islandTapAction = d.islandTapAction,
            islandLongPressAction = d.islandLongPressAction,
            islandSwipeDismiss = d.islandSwipeDismiss,
            islandIdleBounce = d.islandIdleBounce,
            islandNotifications = d.islandNotifications,
            islandNotifDurationMs = d.islandNotifDurationMs,
            islandNotifShowAppIcon = d.islandNotifShowAppIcon,
            islandNotifHighPriorityOnly = d.islandNotifHighPriorityOnly,
            islandNotifPrivacyHideText = d.islandNotifPrivacyHideText,
            islandNotifShowActions = d.islandNotifShowActions,
            islandNotifKeepCalls = d.islandNotifKeepCalls,
            islandNotifBlockedPkgs = d.islandNotifBlockedPkgs,
            islandMedia = d.islandMedia,
            islandMediaWaveStyle = d.islandMediaWaveStyle,
            islandMediaWaveColor = d.islandMediaWaveColor,
            islandMediaShowArt = d.islandMediaShowArt,
            islandMediaArtRound = d.islandMediaArtRound,
            islandMediaShowAppBadge = d.islandMediaShowAppBadge,
            islandMediaShowProgress = d.islandMediaShowProgress,
            islandMediaShowPaused = d.islandMediaShowPaused,
            islandScreenRecord = d.islandScreenRecord,
            islandRecordStyle = d.islandRecordStyle,
            islandRecordCircleSizeDp = d.islandRecordCircleSizeDp,
            islandRecordCircleGapDp = d.islandRecordCircleGapDp,
            islandRecordPulseMs = d.islandRecordPulseMs,
            islandRecordShowTimer = d.islandRecordShowTimer,
            islandSystemEvents = d.islandSystemEvents,
            islandEventDurationMs = d.islandEventDurationMs,
            islandEventCharging = d.islandEventCharging,
            islandEventLowBattery = d.islandEventLowBattery,
            islandEventLowBatteryPct = d.islandEventLowBatteryPct,
            islandEventRinger = d.islandEventRinger,
            islandEventDnd = d.islandEventDnd,
            islandEventBluetooth = d.islandEventBluetooth,
            islandEventPrivacyDots = d.islandEventPrivacyDots
        )
    }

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
        islandHideLandscape = prefs.getBoolean(KEY_DI_HIDE_LANDSCAPE, true),
        islandHideLockscreen = prefs.getBoolean(KEY_DI_HIDE_LOCKSCREEN, false),
        islandIdleOpacity = prefs.getInt(KEY_DI_IDLE_OPACITY, 100),
        islandActiveOpacity = prefs.getInt(KEY_DI_ACTIVE_OPACITY, 100),
        islandWidthDp = prefs.getInt(KEY_DI_WIDTH, 122),
        islandHeightDp = prefs.getInt(KEY_DI_HEIGHT, 35),
        islandOffsetXDp = prefs.getInt(KEY_DI_OFFSET_X, 0),
        islandOffsetYDp = prefs.getInt(KEY_DI_OFFSET_Y, 6),
        islandCompactMediaWidthDp = prefs.getInt(KEY_DI_COMPACT_MEDIA_W, 196),
        islandCompactNotifWidthDp = prefs.getInt(KEY_DI_COMPACT_NOTIF_W, 248),
        islandExpandedWidthDp = prefs.getInt(KEY_DI_EXPANDED_W, 354),
        islandExpandedMediaHeightDp = prefs.getInt(KEY_DI_EXPANDED_MEDIA_H, 168),
        islandExpandedNotifHeightDp = prefs.getInt(KEY_DI_EXPANDED_NOTIF_H, 152),
        islandBgStyle = IslandBgStyle.fromId(prefs.getString(KEY_DI_BG_STYLE, IslandBgStyle.AMOLED.id)),
        islandCornerMode = IslandCornerMode.fromId(prefs.getString(KEY_DI_CORNER_MODE, IslandCornerMode.PILL.id)),
        islandCornerRadiusDp = prefs.getInt(KEY_DI_CORNER_RADIUS, 20),
        islandBorderEnabled = prefs.getBoolean(KEY_DI_BORDER_ENABLED, true),
        islandBorderWidthTenths = prefs.getInt(KEY_DI_BORDER_WIDTH, 8),
        islandBorderOpacity = prefs.getInt(KEY_DI_BORDER_OPACITY, 30),
        islandBorderColorMode = IslandAccentMode.fromId(prefs.getString(KEY_DI_BORDER_COLOR, IslandAccentMode.WHITE.id), IslandAccentMode.WHITE),
        islandGlowShadow = prefs.getBoolean(KEY_DI_GLOW_SHADOW, false),
        islandSpringStiffness = prefs.getInt(KEY_DI_SPRING_STIFFNESS, 370),
        islandSpringDamping = prefs.getInt(KEY_DI_SPRING_DAMPING, 76),
        islandHapticEnabled = prefs.getBoolean(KEY_DI_HAPTIC_ENABLED, true),
        islandTapAction = IslandTapAction.fromId(prefs.getString(KEY_DI_TAP_ACTION, IslandTapAction.EXPAND.id)),
        islandLongPressAction = IslandLongPressAction.fromId(prefs.getString(KEY_DI_LONG_PRESS_ACTION, IslandLongPressAction.OPEN_APP.id)),
        islandSwipeDismiss = prefs.getBoolean(KEY_DI_SWIPE_DISMISS, true),
        islandIdleBounce = prefs.getBoolean(KEY_DI_IDLE_BOUNCE, true),
        islandNotifications = prefs.getBoolean(KEY_DI_NOTIFICATIONS, true),
        islandNotifDurationMs = prefs.getInt(KEY_DI_NOTIF_DURATION, 4800),
        islandNotifShowAppIcon = prefs.getBoolean(KEY_DI_NOTIF_APP_ICON, true),
        islandNotifHighPriorityOnly = prefs.getBoolean(KEY_DI_NOTIF_HIGH_ONLY, true),
        islandNotifPrivacyHideText = prefs.getBoolean(KEY_DI_NOTIF_PRIVACY, false),
        islandNotifShowActions = prefs.getBoolean(KEY_DI_NOTIF_ACTIONS, true),
        islandNotifKeepCalls = prefs.getBoolean(KEY_DI_NOTIF_KEEP_CALLS, true),
        islandNotifBlockedPkgs = prefs.getString(KEY_DI_NOTIF_BLOCKED_PKGS, "") ?: "",
        islandMedia = prefs.getBoolean(KEY_DI_MEDIA, true),
        islandMediaWaveStyle = IslandWaveStyle.fromId(prefs.getString(KEY_DI_MEDIA_WAVE_STYLE, IslandWaveStyle.BARS.id)),
        islandMediaWaveColor = IslandAccentMode.fromId(prefs.getString(KEY_DI_MEDIA_WAVE_COLOR, IslandAccentMode.DYNAMIC.id), IslandAccentMode.DYNAMIC),
        islandMediaShowArt = prefs.getBoolean(KEY_DI_MEDIA_SHOW_ART, true),
        islandMediaArtRound = prefs.getBoolean(KEY_DI_MEDIA_ART_ROUND, false),
        islandMediaShowAppBadge = prefs.getBoolean(KEY_DI_MEDIA_APP_BADGE, true),
        islandMediaShowProgress = prefs.getBoolean(KEY_DI_MEDIA_PROGRESS, true),
        islandMediaShowPaused = prefs.getBoolean(KEY_DI_MEDIA_SHOW_PAUSED, false),
        islandScreenRecord = prefs.getBoolean(KEY_DI_SCREEN_RECORD, true),
        islandRecordStyle = IslandRecordStyle.fromId(prefs.getString(KEY_DI_RECORD_STYLE, IslandRecordStyle.DETACHED.id)),
        islandRecordCircleSizeDp = prefs.getInt(KEY_DI_RECORD_CIRCLE_SIZE, 34),
        islandRecordCircleGapDp = prefs.getInt(KEY_DI_RECORD_CIRCLE_GAP, 6),
        islandRecordPulseMs = prefs.getInt(KEY_DI_RECORD_PULSE_MS, 1300),
        islandRecordShowTimer = prefs.getBoolean(KEY_DI_RECORD_SHOW_TIMER, true),
        islandSystemEvents = prefs.getBoolean(KEY_DI_SYSTEM_EVENTS, true),
        islandEventDurationMs = prefs.getInt(KEY_DI_EVENT_DURATION, 3200),
        islandEventCharging = prefs.getBoolean(KEY_DI_EVENT_CHARGING, true),
        islandEventLowBattery = prefs.getBoolean(KEY_DI_EVENT_LOW_BAT, true),
        islandEventLowBatteryPct = prefs.getInt(KEY_DI_EVENT_LOW_BAT_PCT, 20),
        islandEventRinger = prefs.getBoolean(KEY_DI_EVENT_RINGER, true),
        islandEventDnd = prefs.getBoolean(KEY_DI_EVENT_DND, true),
        islandEventBluetooth = prefs.getBoolean(KEY_DI_EVENT_BLUETOOTH, true),
        islandEventPrivacyDots = prefs.getBoolean(KEY_DI_EVENT_PRIVACY_DOTS, true),
        islandPreviewTrigger = prefs.getLong(KEY_DI_PREVIEW_TRIGGER, 0L),
        liquidGlassNotifEnabled = prefs.getBoolean(KEY_LG_NOTIF_ENABLED, true),
        liquidGlassBlurDp = prefs.getInt(KEY_LG_BLUR_DP, 34),
        liquidGlassRimStrength = prefs.getInt(KEY_LG_RIM_STRENGTH, 85),
        liquidGlassSurfaceOpacity = prefs.getInt(KEY_LG_SURFACE_OPACITY, 100),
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
            .putBoolean(KEY_DI_HIDE_LANDSCAPE, c.islandHideLandscape)
            .putBoolean(KEY_DI_HIDE_LOCKSCREEN, c.islandHideLockscreen)
            .putInt(KEY_DI_IDLE_OPACITY, c.islandIdleOpacity)
            .putInt(KEY_DI_ACTIVE_OPACITY, c.islandActiveOpacity)
            .putInt(KEY_DI_WIDTH, c.islandWidthDp)
            .putInt(KEY_DI_HEIGHT, c.islandHeightDp)
            .putInt(KEY_DI_OFFSET_X, c.islandOffsetXDp)
            .putInt(KEY_DI_OFFSET_Y, c.islandOffsetYDp)
            .putInt(KEY_DI_COMPACT_MEDIA_W, c.islandCompactMediaWidthDp)
            .putInt(KEY_DI_COMPACT_NOTIF_W, c.islandCompactNotifWidthDp)
            .putInt(KEY_DI_EXPANDED_W, c.islandExpandedWidthDp)
            .putInt(KEY_DI_EXPANDED_MEDIA_H, c.islandExpandedMediaHeightDp)
            .putInt(KEY_DI_EXPANDED_NOTIF_H, c.islandExpandedNotifHeightDp)
            .putString(KEY_DI_BG_STYLE, c.islandBgStyle.id)
            .putString(KEY_DI_CORNER_MODE, c.islandCornerMode.id)
            .putInt(KEY_DI_CORNER_RADIUS, c.islandCornerRadiusDp)
            .putBoolean(KEY_DI_BORDER_ENABLED, c.islandBorderEnabled)
            .putInt(KEY_DI_BORDER_WIDTH, c.islandBorderWidthTenths)
            .putInt(KEY_DI_BORDER_OPACITY, c.islandBorderOpacity)
            .putString(KEY_DI_BORDER_COLOR, c.islandBorderColorMode.id)
            .putBoolean(KEY_DI_GLOW_SHADOW, c.islandGlowShadow)
            .putInt(KEY_DI_SPRING_STIFFNESS, c.islandSpringStiffness)
            .putInt(KEY_DI_SPRING_DAMPING, c.islandSpringDamping)
            .putBoolean(KEY_DI_HAPTIC_ENABLED, c.islandHapticEnabled)
            .putString(KEY_DI_TAP_ACTION, c.islandTapAction.id)
            .putString(KEY_DI_LONG_PRESS_ACTION, c.islandLongPressAction.id)
            .putBoolean(KEY_DI_SWIPE_DISMISS, c.islandSwipeDismiss)
            .putBoolean(KEY_DI_IDLE_BOUNCE, c.islandIdleBounce)
            .putBoolean(KEY_DI_NOTIFICATIONS, c.islandNotifications)
            .putInt(KEY_DI_NOTIF_DURATION, c.islandNotifDurationMs)
            .putBoolean(KEY_DI_NOTIF_APP_ICON, c.islandNotifShowAppIcon)
            .putBoolean(KEY_DI_NOTIF_HIGH_ONLY, c.islandNotifHighPriorityOnly)
            .putBoolean(KEY_DI_NOTIF_PRIVACY, c.islandNotifPrivacyHideText)
            .putBoolean(KEY_DI_NOTIF_ACTIONS, c.islandNotifShowActions)
            .putBoolean(KEY_DI_NOTIF_KEEP_CALLS, c.islandNotifKeepCalls)
            .putString(KEY_DI_NOTIF_BLOCKED_PKGS, c.islandNotifBlockedPkgs)
            .putBoolean(KEY_DI_MEDIA, c.islandMedia)
            .putString(KEY_DI_MEDIA_WAVE_STYLE, c.islandMediaWaveStyle.id)
            .putString(KEY_DI_MEDIA_WAVE_COLOR, c.islandMediaWaveColor.id)
            .putBoolean(KEY_DI_MEDIA_SHOW_ART, c.islandMediaShowArt)
            .putBoolean(KEY_DI_MEDIA_ART_ROUND, c.islandMediaArtRound)
            .putBoolean(KEY_DI_MEDIA_APP_BADGE, c.islandMediaShowAppBadge)
            .putBoolean(KEY_DI_MEDIA_PROGRESS, c.islandMediaShowProgress)
            .putBoolean(KEY_DI_MEDIA_SHOW_PAUSED, c.islandMediaShowPaused)
            .putBoolean(KEY_DI_SCREEN_RECORD, c.islandScreenRecord)
            .putString(KEY_DI_RECORD_STYLE, c.islandRecordStyle.id)
            .putInt(KEY_DI_RECORD_CIRCLE_SIZE, c.islandRecordCircleSizeDp)
            .putInt(KEY_DI_RECORD_CIRCLE_GAP, c.islandRecordCircleGapDp)
            .putInt(KEY_DI_RECORD_PULSE_MS, c.islandRecordPulseMs)
            .putBoolean(KEY_DI_RECORD_SHOW_TIMER, c.islandRecordShowTimer)
            .putBoolean(KEY_DI_SYSTEM_EVENTS, c.islandSystemEvents)
            .putInt(KEY_DI_EVENT_DURATION, c.islandEventDurationMs)
            .putBoolean(KEY_DI_EVENT_CHARGING, c.islandEventCharging)
            .putBoolean(KEY_DI_EVENT_LOW_BAT, c.islandEventLowBattery)
            .putInt(KEY_DI_EVENT_LOW_BAT_PCT, c.islandEventLowBatteryPct)
            .putBoolean(KEY_DI_EVENT_RINGER, c.islandEventRinger)
            .putBoolean(KEY_DI_EVENT_DND, c.islandEventDnd)
            .putBoolean(KEY_DI_EVENT_BLUETOOTH, c.islandEventBluetooth)
            .putBoolean(KEY_DI_EVENT_PRIVACY_DOTS, c.islandEventPrivacyDots)
            .putLong(KEY_DI_PREVIEW_TRIGGER, c.islandPreviewTrigger)
            .putBoolean(KEY_LG_NOTIF_ENABLED, c.liquidGlassNotifEnabled)
            .putInt(KEY_LG_BLUR_DP, c.liquidGlassBlurDp)
            .putInt(KEY_LG_RIM_STRENGTH, c.liquidGlassRimStrength)
            .putInt(KEY_LG_SURFACE_OPACITY, c.liquidGlassSurfaceOpacity)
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
